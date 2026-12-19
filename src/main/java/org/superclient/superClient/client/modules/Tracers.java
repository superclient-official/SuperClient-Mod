package org.superclient.superClient.client.modules;

import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.ColorSetting;
import org.superclient.superClient.client.modules.settings.EntitySelectorSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class Tracers extends Module {
    private final ColorSetting color = register(
            new ColorSetting("Color", "Tracer line color", 0xFF00FFFF)
    );
    private final SliderSetting lineWidth = register(
            new SliderSetting("Line Width", "Thickness of the Tracer lines", 1.0f, 0.5f, 3.0f, 0.5f)
    );
    private final SliderSetting range = register(
            new SliderSetting("Range", "Maximum target distance", 64.0f, 8.0f, 256.0f, 1.0f)
    );
    private final EntitySelectorSetting targets = register(
            new EntitySelectorSetting("Targets", "Entities to draw lines for", EntityType.PLAYER)
    );
    private final BooleanSetting teamCheck = register(
            new BooleanSetting("Team Check", "Skip players on your team", true)
    );

    public Tracers() {
        super("Tracers", "Draws lines to entities", Category.VISUAL);
    }

    @Override
    public void onHudRender(GuiGraphics graphics, float partialTick) {
        if (mc.level == null || mc.player == null) return;
        double maxDistSq = range.getValue() * range.getValue();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == mc.player || !entity.isAlive()) continue;
            if (entity.isInvisibleTo(mc.player)) continue;
            if (entity instanceof Player player) {
                if (player.isSpectator()) continue;
                if (teamCheck.getValue() && isSameTeam(player)) continue;
            }
            if (!targets.isSelected(entity.getType())) continue;
            if (mc.player.distanceToSqr(entity) > maxDistSq) continue;
            onRender(graphics, entity, partialTick);
        }
    }

    public void onRender(GuiGraphics graphics, Entity entity, float partialTick) {
        if (!isEnabled()) return;
        double[][] corners = getScreenCorners(entity, partialTick);
        if (corners == null) return;
        int col = color.getValue();
        int thickness = Math.max(1, Math.round(lineWidth.getValue()));
        drawTracer(graphics, getBounds(corners), col, thickness);
    }

    private static double[] getBounds(double[][] corners) {
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (double[] c : corners) {
            minX = Math.min(minX, c[0]);
            minY = Math.min(minY, c[1]);
            maxX = Math.max(maxX, c[0]);
            maxY = Math.max(maxY, c[1]);
        }
        return new double[]{minX, minY, maxX, maxY};
    }
    private void drawTracer(GuiGraphics graphics, double[] b, int col, int thickness) {
        double centerX = (b[0] + b[2]) / 2.0;
        double centerY = (b[1] + b[3]) / 2.0;
        if (mc.getWindow() == null) return;
        double screenCenterX = mc.getWindow().getGuiScaledWidth() / 2.0;
        double screenCenterY = mc.getWindow().getGuiScaledHeight() / 2.0;
        drawLine(graphics, screenCenterX, screenCenterY, centerX, centerY, thickness, col);
    }
    private void drawLine(GuiGraphics graphics, double x1, double y1, double x2, double y2, int thickness, int col) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 0.01) return;
        int lo = -(thickness / 2);
        int hi = lo + thickness;
        int xEnd = (int) Math.ceil(length) - lo;
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate((float) x1, (float) y1);
        pose.rotate((float) Math.atan2(dy, dx));
        graphics.fill(lo, lo, xEnd, hi, col);
        pose.popMatrix();
    }
    private double[][] getScreenCorners(Entity entity, float partialTick) {
        if (mc.gameRenderer == null || mc.getWindow() == null) return null;
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.position();
        Vector3fc forward = camera.forwardVector();
        Vector3fc up = camera.upVector();
        Vector3fc left = camera.leftVector();
        double lerpX = entity.xo + (entity.getX() - entity.xo) * partialTick;
        double lerpY = entity.yo + (entity.getY() - entity.yo) * partialTick;
        double lerpZ = entity.zo + (entity.getZ() - entity.zo) * partialTick;
        double hw = entity.getBbWidth() / 2.0;
        double height = entity.getBbHeight();
        double minX = lerpX - hw, maxX = lerpX + hw;
        double minY = lerpY, maxY = lerpY + height;
        double minZ = lerpZ - hw, maxZ = lerpZ + hw;
        double[][] world = {
                {minX, minY, minZ}, {maxX, minY, minZ}, {minX, minY, maxZ}, {maxX, minY, maxZ},
                {minX, maxY, minZ}, {maxX, maxY, minZ}, {minX, maxY, maxZ}, {maxX, maxY, maxZ}
        };
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        double fov = Math.toRadians(mc.options.fov().get());
        double focal = (screenH / 2.0) / Math.tan(fov / 2.0);
        double[][] result = new double[8][2];
        for (int i = 0; i < 8; i++) {
            double dx = world[i][0] - camPos.x;
            double dy = world[i][1] - camPos.y;
            double dz = world[i][2] - camPos.z;
            double vx = -(dx * left.x() + dy * left.y() + dz * left.z());
            double vy = dx * up.x() + dy * up.y() + dz * up.z();
            double vz = dx * forward.x() + dy * forward.y() + dz * forward.z();
            if (vz <= 0.05) return null;
            result[i][0] = screenW / 2.0 + (vx / vz) * focal;
            result[i][1] = screenH / 2.0 - (vy / vz) * focal;
        }
        return result;
    }
    private boolean isSameTeam(Player player) {
        if (mc.player == null) return false;
        return mc.player.getTeam() != null && mc.player.getTeam().equals(player.getTeam());
    }
}
