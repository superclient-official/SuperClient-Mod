package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.RenderUtils;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorStandItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.ColorSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class AirPlace extends Module {

    private static final int[][] BOX_EDGES = {
            {0, 1}, {1, 3}, {3, 2}, {2, 0},
            {4, 5}, {5, 7}, {7, 6}, {6, 4},
            {0, 4}, {1, 5}, {2, 6}, {3, 7}
    };

    private final BooleanSetting render = register(
            new BooleanSetting("Render", "Render an outline where the block will be placed", true)
    );
    private final ColorSetting lineColor = register(
            new ColorSetting("Line Color", "Color of the placement outline", 0xFFFF0000)
    );
    private final SliderSetting thickness = register(
            new SliderSetting("Thickness", "Thickness of the placement outline", 1.5f, 1.0f, 4.0f, 0.5f)
    );
    private final BooleanSetting customRange = register(
            new BooleanSetting("Custom Range", "Use a custom reach for air place", false)
    );
    private final SliderSetting range = register(
            new SliderSetting("Range", "Custom place range", 5.0f, 1.0f, 8.0f, 0.5f)
    );

    private HitResult hitResult;

    public AirPlace() {
        super("AirPlace", "Places blocks where your crosshair is pointing in mid-air", Category.UTILITY);
    }

    @Override
    protected void onDisable() {
        hitResult = null;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) {
            hitResult = null;
            return;
        }
        if (mc.player.isSpectator()) {
            hitResult = null;
            return;
        }
        if (!hasPlaceableItem()) {
            hitResult = null;
            return;
        }
        if (mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS) {
            hitResult = null;
            return;
        }

        double reach = customRange.getValue() ? range.getValue() : mc.player.blockInteractionRange();
        hitResult = mc.getCameraEntity() != null ? mc.getCameraEntity().pick(reach, 0.0f, false) : null;
        if (hitResult != null && hitResult.getType() != HitResult.Type.BLOCK) {
            hitResult = null;
        }
    }

    /**
     * Called from the MultiPlayerGameMode mixin before the normal item use.
     * Returns null when AirPlace does not handle the interaction.
     */
    public InteractionResult tryAirPlace(Player player, InteractionHand hand) {
        if (!(hitResult instanceof BlockHitResult target)) return null;
        if (mc.player == null || mc.level == null || mc.gameMode == null || player != mc.player) return null;
        if (mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS) return null;

        ItemStack stack = player.getItemInHand(hand);
        if (!isPlaceable(stack)) return null;

        BlockPos pos = target.getBlockPos();
        if (!mc.level.getBlockState(pos).canBeReplaced()) return null;

        Vec3 hitPos = Vec3.atCenterOf(pos);
        BlockHitResult placeHit = new BlockHitResult(hitPos,
                mc.player.getMotionDirection().getOpposite(), pos, false);
        return mc.gameMode.useItemOn(mc.player, hand, placeHit);
    }

    @Override
    public void onHudRender(GuiGraphics graphics, float partialTick) {
        if (!render.getValue() || mc.level == null || mc.player == null || mc.getWindow() == null) return;
        if (!(hitResult instanceof BlockHitResult target)) return;
        if (mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS) return;
        if (!hasPlaceableItem()) return;

        BlockPos pos = target.getBlockPos();
        if (!mc.level.getBlockState(pos).canBeReplaced()) return;

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        int color = lineColor.getValue();
        int lineThickness = Math.max(1, Math.round(thickness.getValue()));

        double x = pos.getX(), y = pos.getY(), z = pos.getZ();
        double[][] world = {
                {x, y, z}, {x + 1, y, z}, {x, y, z + 1}, {x + 1, y, z + 1},
                {x, y + 1, z}, {x + 1, y + 1, z}, {x, y + 1, z + 1}, {x + 1, y + 1, z + 1}
        };
        double[][] screen = new double[8][];
        for (int i = 0; i < 8; i++) {
            screen[i] = RenderUtils.projectPoint(world[i][0], world[i][1], world[i][2]);
        }
        for (int[] edge : BOX_EDGES) {
            double[] a = screen[edge[0]];
            double[] b = screen[edge[1]];
            if (a == null || b == null) continue;
            RenderUtils.drawClippedLine(graphics, a[0], a[1], b[0], b[1],
                    lineThickness, color, screenW, screenH);
        }
    }

    private boolean hasPlaceableItem() {
        return mc.player != null && (isPlaceable(mc.player.getMainHandItem()) || isPlaceable(mc.player.getOffhandItem()));
    }

    private boolean isPlaceable(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        var item = stack.getItem();
        return item instanceof BlockItem
                || item instanceof SpawnEggItem
                || (item instanceof FireworkRocketItem && mc.player != null && !mc.player.isFallFlying())
                || item instanceof ArmorStandItem;
    }
}
