package org.superclient.superClient.client.modules.visual;

import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.RenderUtils;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.ColorSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

import java.util.ArrayList;
import java.util.List;

public class Trajectories extends Module {

    private final ColorSetting color = register(
            new ColorSetting("Color", "Color of the trajectory line", 0xCC00FFFF)
    );
    private final SliderSetting thickness = register(
            new SliderSetting("Thickness", "Thickness of the trajectory line", 1.5f, 1.0f, 4.0f, 0.5f)
    );
    private final SliderSetting maxTicks = register(
            new SliderSetting("Max Ticks", "Maximum number of ticks to simulate", 80.0f, 10.0f, 200.0f, 5.0f)
    );
    private final BooleanSetting previewBow = register(
            new BooleanSetting("Preview Bow", "Show a full-charge trajectory even while not drawing the bow", false)
    );
    private final BooleanSetting showImpact = register(
            new BooleanSetting("Show Impact", "Mark where the projectile will land", true)
    );

    public Trajectories() {
        super("Trajectories", "Shows the predicted path of held projectiles", Category.VISUAL);
    }

    @Override
    public void onHudRender(GuiGraphics graphics, float partialTick) {
        if (mc.level == null || mc.player == null || mc.getWindow() == null) return;
        Shot shot = computeShot();
        if (shot == null) return;

        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getLookAngle();
        Vec3 pos = eye.add(look.scale(0.2));
        Vec3 vel = look.scale(shot.speed);
        List<Vec3> points = new ArrayList<>();
        points.add(pos);
        Vec3 impact = null;

        int ticks = Math.round(maxTicks.getValue());
        for (int i = 0; i < ticks; i++) {
            Vec3 next = pos.add(vel);
            BlockHitResult hit = mc.level.clip(new ClipContext(pos, next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() != HitResult.Type.MISS) {
                impact = hit.getLocation();
                points.add(impact);
                break;
            }
            points.add(next);
            pos = next;
            vel = vel.scale(shot.drag);
            vel = new Vec3(vel.x, vel.y - shot.gravity, vel.z);
            if (pos.y < mc.level.getMinY() - 16.0) break;
        }

        int lineColor = color.getValue();
        int lineThickness = Math.max(1, Math.round(thickness.getValue()));
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        double[] previous = null;
        for (Vec3 point : points) {
            double[] screen = RenderUtils.projectPoint(point.x, point.y, point.z);
            if (screen != null && previous != null) {
                RenderUtils.drawClippedLine(graphics, previous[0], previous[1], screen[0], screen[1],
                        lineThickness, lineColor, screenW, screenH);
            }
            previous = screen;
        }

        if (showImpact.getValue() && impact != null) {
            double[] p = RenderUtils.projectPoint(impact.x, impact.y, impact.z);
            if (p != null) {
                double size = 4.0;
                RenderUtils.drawLine(graphics, p[0] - size, p[1], p[0] + size, p[1], lineThickness, lineColor);
                RenderUtils.drawLine(graphics, p[0], p[1] - size, p[0], p[1] + size, lineThickness, lineColor);
            }
        }
    }

    private Shot computeShot() {
        LocalPlayer player = mc.player;
        if (player == null) return null;
        ItemStack held = player.getMainHandItem();
        ItemStack useStack = player.getUseItem();
        boolean using = player.isUsingItem();

        if (using && useStack.getItem() instanceof BowItem) {
            float power = BowItem.getPowerForTime(player.getTicksUsingItem());
            if (power <= 0.1f) return null;
            return new Shot(power * 3.0f, 0.05, 0.99);
        }
        if (using && useStack.getItem() instanceof TridentItem) {
            return new Shot(2.5f, 0.05, 0.99);
        }
        if (held.getItem() instanceof BowItem && previewBow.getValue()) {
            return new Shot(3.0f, 0.05, 0.99);
        }
        if (held.getItem() instanceof CrossbowItem) {
            return CrossbowItem.isCharged(held) ? new Shot(3.15f, 0.05, 0.99) : null;
        }
        if (isThrowable(held.getItem())) {
            return new Shot(1.5f, 0.03, 0.99);
        }
        return null;
    }

    private static boolean isThrowable(Item item) {
        return item == Items.SNOWBALL
                || item == Items.EGG
                || item == Items.BLUE_EGG
                || item == Items.BROWN_EGG
                || item == Items.ENDER_PEARL
                || item == Items.SPLASH_POTION
                || item == Items.LINGERING_POTION
                || item == Items.EXPERIENCE_BOTTLE;
    }

    private record Shot(double speed, double gravity, double drag) {}
}
