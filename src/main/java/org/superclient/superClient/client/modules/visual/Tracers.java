package org.superclient.superClient.client.modules.visual;

import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.RenderUtils;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.ColorSetting;
import org.superclient.superClient.client.modules.settings.EntityColorSetting;
import org.superclient.superClient.client.modules.settings.EntitySelectorSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class Tracers extends Module {
    private final ColorSetting color = register(
            new ColorSetting("Color", "Tracer line color", 0xFF00FFFF)
    );
    private final EntityColorSetting entityColors = register(
            new EntityColorSetting("Entity Colors", "Per-entity color overrides")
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
        if (!isEnabled() || mc.getWindow() == null) return;
        double[] target = RenderUtils.tracerTarget(entity, partialTick);
        if (target == null) return;
        int col = entityColors.getColor(entity.getType(), color.getValue());
        int thickness = Math.max(1, Math.round(lineWidth.getValue()));
        double screenCenterX = mc.getWindow().getGuiScaledWidth() / 2.0;
        double screenCenterY = mc.getWindow().getGuiScaledHeight() / 2.0;
        RenderUtils.drawLine(graphics, screenCenterX, screenCenterY, target[0], target[1], thickness, col);
    }

    private boolean isSameTeam(Player player) {
        if (mc.player == null) return false;
        return mc.player.getTeam() != null && mc.player.getTeam().equals(player.getTeam());
    }
}
