package org.superclient.superClient.client.modules.visual;

import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.RenderUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.ColorSetting;
import org.superclient.superClient.client.modules.settings.EntityColorSetting;
import org.superclient.superClient.client.modules.settings.EntitySelectorSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
public class ESP extends Module {
    public enum Mode {
        OUTLINE,
        BOX,
        FILLED,
        CORNERS
    }
    private final EnumSetting<Mode> mode = register(
            new EnumSetting<>("Mode", "ESP render mode", Mode.OUTLINE)
    );
    private final ColorSetting color = register(
            new ColorSetting("Color", "ESP box color", 0xFF00FFFF)
    );
    private final EntityColorSetting entityColors = register(
            new EntityColorSetting("Entity Colors", "Per-entity color overrides")
    );
    private final SliderSetting lineWidth = register(
            new SliderSetting("Line Width", "Thickness of the ESP lines", 1.0f, 0.5f, 3.0f, 0.5f)
    );
    private final SliderSetting range = register(
            new SliderSetting("Range", "Maximum target distance", 64.0f, 8.0f, 256.0f, 1.0f)
    );
    private final EntitySelectorSetting targets = register(
            new EntitySelectorSetting("Targets", "Entities to draw ESP for", EntityType.PLAYER)
    );
    private final BooleanSetting teamCheck = register(
            new BooleanSetting("Team Check", "Skip players on your team", true)
    );
    public ESP() {
        super("ESP", "Draws boxes around entities", Category.VISUAL);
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
        if (mc.getWindow() == null) return;
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        int col = entityColors.getColor(entity.getType(), color.getValue());
        int thickness = Math.max(1, Math.round(lineWidth.getValue()));

        // When the camera is inside the entity, draw the box along the screen border
        // so it stays visible instead of projecting to infinity.
        if (isCameraInside(entity)) {
            double x1 = 0, y1 = 0, x2 = screenW, y2 = screenH;
            switch (mode.getValue()) {
                case OUTLINE, BOX -> draw2DBox(graphics, x1, y1, x2, y2, col, thickness, screenW, screenH);
                case FILLED -> {
                    int alpha = Math.min(255, Math.max(0, (col >>> 24) & 0xFF) / 3);
                    int fill = (alpha << 24) | (col & 0x00FFFFFF);
                    graphics.fill(0, 0, screenW, screenH, fill);
                    draw2DBox(graphics, x1, y1, x2, y2, col, thickness, screenW, screenH);
                }
                case CORNERS -> drawCorners(graphics, x1, y1, x2, y2, col, thickness, screenW, screenH);
            }
            return;
        }

        RenderUtils.Projection p = RenderUtils.projectEntity(entity, partialTick, false);
        if (p == null) return;
        switch (mode.getValue()) {
            case OUTLINE -> {
                for (double[] seg : p.segments) {
                    RenderUtils.drawClippedLine(graphics, seg[0], seg[1], seg[2], seg[3],
                            thickness, col, screenW, screenH);
                }
            }
            case BOX -> draw2DBox(graphics, p.minX, p.minY, p.maxX, p.maxY, col, thickness, screenW, screenH);
            case FILLED -> {
                int alpha = Math.min(255, Math.max(0, (col >>> 24) & 0xFF) / 3);
                int fill = (alpha << 24) | (col & 0x00FFFFFF);
                int fx1 = (int) Math.floor(Math.max(0, p.minX));
                int fy1 = (int) Math.floor(Math.max(0, p.minY));
                int fx2 = (int) Math.ceil(Math.min(screenW, p.maxX));
                int fy2 = (int) Math.ceil(Math.min(screenH, p.maxY));
                if (fx2 > fx1 && fy2 > fy1) {
                    graphics.fill(fx1, fy1, fx2, fy2, fill);
                }
                draw2DBox(graphics, p.minX, p.minY, p.maxX, p.maxY, col, thickness, screenW, screenH);
            }
            case CORNERS -> drawCorners(graphics, p.minX, p.minY, p.maxX, p.maxY, col, thickness, screenW, screenH);
        }
    }
    private boolean isCameraInside(Entity entity) {
        if (mc.gameRenderer == null) return false;
        Vec3 camPos = mc.gameRenderer.getMainCamera().position();
        return entity.getBoundingBox().inflate(0.05).contains(camPos);
    }
    private void draw2DBox(GuiGraphics graphics, double x1, double y1, double x2, double y2,
                           int col, int thickness, int screenW, int screenH) {
        double[] clipped = clipRectToScreen(x1, y1, x2, y2, screenW, screenH);
        if (clipped == null) return;
        RenderUtils.drawRectOutline(graphics, clipped[0], clipped[1], clipped[2], clipped[3], thickness, col);
    }
    private void drawCorners(GuiGraphics graphics, double x1, double y1, double x2, double y2,
                             int col, int thickness, int screenW, int screenH) {
        double[] c = clipRectToScreen(x1, y1, x2, y2, screenW, screenH);
        if (c == null) return;
        double cx1 = c[0], cy1 = c[1], cx2 = c[2], cy2 = c[3];
        double w = cx2 - cx1, h = cy2 - cy1;
        double len = Math.max(3.0, Math.min(24.0, Math.min(w, h) * 0.25));
        RenderUtils.drawCorner(graphics, cx1, cy1, 1, 1, len, thickness, col);
        RenderUtils.drawCorner(graphics, cx2, cy1, -1, 1, len, thickness, col);
        RenderUtils.drawCorner(graphics, cx1, cy2, 1, -1, len, thickness, col);
        RenderUtils.drawCorner(graphics, cx2, cy2, -1, -1, len, thickness, col);
    }
    private double[] clipRectToScreen(double x1, double y1, double x2, double y2, int screenW, int screenH) {
        double cx1 = Math.max(0, x1);
        double cy1 = Math.max(0, y1);
        double cx2 = Math.min(screenW, x2);
        double cy2 = Math.min(screenH, y2);
        if (cx2 - cx1 < 1.0 || cy2 - cy1 < 1.0) return null;
        return new double[]{cx1, cy1, cx2, cy2};
    }
    private boolean isSameTeam(Player player) {
        if (mc.player == null) return false;
        return mc.player.getTeam() != null && mc.player.getTeam().equals(player.getTeam());
    }
}
