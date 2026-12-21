package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.ColorSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.WorldRender;

public class SafeWalk extends Module {
    private final SliderSetting fallDistance = register(
            new SliderSetting("Minimum Fall Distance", "The minimum number of blocks you are expected to fall before the module activates",
                    1.0f, 1.0f, 256.0f, 1.0f)
    );
    private final BooleanSetting sneak = register(
            new BooleanSetting("Sneak", "Sneak when approaching edge of block", false)
    );
    private final BooleanSetting safeSneak = register(
            new BooleanSetting("Safe Sneak", "Prevent you from falling if sneak doesn't trigger correctly", true)
    );
    private final BooleanSetting sneakSprint = register(
            new BooleanSetting("Sneak On Sprint", "Sneak even when sprinting at the block edge", true)
    );
    private final SliderSetting edgeDistance = register(
            new SliderSetting("Edge Distance", "Distance offset before reaching an edge", 0.30f, 0.0f, 0.30f, 0.01f)
    );
    private final BooleanSetting render = register(
            new BooleanSetting("Render", "Render edge distance helper", false)
    );
    private final BooleanSetting renderPlayerBox = register(
            new BooleanSetting("Render Player Box", "Render player box helper", false)
    );
    private final ColorSetting lineColor = register(
            new ColorSetting("Line Color", "Color of the rendered helper boxes", 0xFFC589E8)
    );

    public SafeWalk() {
        super("SafeWalk", "Prevents you from walking off blocks", Category.MOVEMENT);
    }

    /**
     * @return TRUE/FALSE to override clip-at-ledge, or null to keep vanilla behaviour.
     */
    public Boolean clipAtLedge() {
        if (mc.player == null || mc.level == null || mc.options == null) return null;

        float minFall = fallDistance.getValue();
        if (minFall > 1.0f) {
            BlockHitResult raycastResult = mc.level.clip(new ClipContext(
                    mc.player.position(),
                    new Vec3(mc.player.getX(), mc.level.getMinY(), mc.player.getZ()),
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.WATER,
                    mc.player));
            if (raycastResult.getType() != HitResult.Type.MISS) {
                if ((int) (mc.player.getY() - raycastResult.getBlockPos().above().getY()) < minFall) {
                    return null;
                }
            }
        }

        if (sneak.getValue()) {
            boolean isSprinting = !sneakSprint.getValue() && mc.options.keySprint.isDown();
            AABB playerBox = mc.player.getBoundingBox();
            AABB adjustedBox = getAdjustedPlayerBox(playerBox);

            boolean closeToEdge = mc.level.noCollision(mc.player, adjustedBox) && mc.player.onGround();

            if (!isSprinting) {
                if (closeToEdge) {
                    Input keys = mc.player.input.keyPresses;
                    mc.player.input.keyPresses = new Input(
                            keys.forward(),
                            keys.backward(),
                            keys.left(),
                            keys.right(),
                            keys.jump(),
                            true,
                            keys.sprint()
                    );
                } else if (safeSneak.getValue()) {
                    return true;
                }
            }
            return null;
        }

        return mc.player.isShiftKeyDown() ? null : true;
    }

    private AABB getAdjustedPlayerBox(AABB playerBox) {
        return playerBox
                .expandTowards(0, -mc.player.maxUpStep(), 0)
                .inflate(-edgeDistance.getValue(), 0, -edgeDistance.getValue());
    }

    @Override
    public void onHudRender(GuiGraphics graphics, float partialTick) {
        if (!render.getValue() || mc.player == null || mc.level == null) return;

        AABB playerBox = mc.player.getBoundingBox();
        AABB adjustedBox = getAdjustedPlayerBox(playerBox);
        WorldRender.drawBox(graphics, adjustedBox, lineColor.getValue(), 1);
        if (renderPlayerBox.getValue()) {
            WorldRender.drawBox(graphics, playerBox, lineColor.getValue(), 1);
        }
    }
}
