package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import org.superclient.superClient.client.gui.utils.GuiUtils;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.ColorSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Coordinates extends Module {

    public enum Anchor {
        TOP_LEFT,
        TOP_RIGHT,
        BOTTOM_LEFT,
        BOTTOM_RIGHT
    }

    private final EnumSetting<Anchor> anchor = register(
            new EnumSetting<>("Anchor", "Screen corner to place the HUD in", Anchor.TOP_LEFT)
    );
    private final SliderSetting margin = register(
            new SliderSetting("Margin", "Distance from the screen edge in pixels", 4.0f, 0.0f, 40.0f, 1.0f)
    );
    private final SliderSetting padding = register(
            new SliderSetting("Padding", "Space between the text and the background edge", 3.0f, 1.0f, 8.0f, 1.0f)
    );
    private final BooleanSetting showDirection = register(
            new BooleanSetting("Show Direction", "Display the direction you are facing", true)
    );
    private final BooleanSetting showBiome = register(
            new BooleanSetting("Show Biome", "Display the biome you are standing in", true)
    );
    private final BooleanSetting showDimension = register(
            new BooleanSetting("Show Dimension", "Display the current dimension", false)
    );
    private final BooleanSetting showNetherCoords = register(
            new BooleanSetting("Show Nether Coords", "Display the equivalent coordinates in the other dimension", false)
    );
    private final BooleanSetting background = register(
            new BooleanSetting("Background", "Draw a background box behind the text", true)
    );
    private final BooleanSetting textShadow = register(
            new BooleanSetting("Text Shadow", "Draw a shadow behind text", true)
    );
    private final ColorSetting textColor = register(
            new ColorSetting("Text Color", "Color of the coordinates text", 0xFFFFFFFF)
    );
    private final ColorSetting backgroundColor = register(
            new ColorSetting("Background Color", "Color of the HUD background", 0x90000000)
    );

    public Coordinates() {
        super("Coordinates", "Shows your coordinates, direction and biome on the HUD", Category.UTILITY);
    }

    @Override
    public void onHudRender(GuiGraphics graphics, float partialTick) {
        if (mc.level == null || mc.player == null || mc.getWindow() == null) return;
        Font font = mc.font;
        double x = mc.player.getX();
        double y = mc.player.getY();
        double z = mc.player.getZ();
        List<String> lines = new ArrayList<>();

        lines.add(String.format(Locale.ROOT, "XYZ: %.1f, %.1f, %.1f", x, y, z));

        if (showDirection.getValue()) {
            Direction dir = Direction.fromYRot(mc.player.getYRot());
            double yaw = ((mc.player.getYRot() % 360.0) + 360.0) % 360.0;
            lines.add(String.format(Locale.ROOT, "Facing: %s (%.1f\u00B0)",
                    capitalize(dir.getSerializedName()), yaw));
        }

        if (showBiome.getValue()) {
            BlockPos pos = mc.player.blockPosition();
            String biome = mc.level.getBiome(pos).unwrapKey()
                    .map(key -> {
                        Identifier id = key.identifier();
                        return capitalizeWords(id.getPath().replace('_', ' '));
                    })
                    .orElse("Unknown");
            lines.add("Biome: " + biome);
        }

        if (showDimension.getValue()) {
            Identifier id = mc.level.dimension().identifier();
            lines.add("Dimension: " + dimensionName(id));
        }

        if (showNetherCoords.getValue()) {
            if (mc.level.dimension().equals(Level.NETHER)) {
                lines.add(String.format(Locale.ROOT, "Overworld: %.1f, %.1f", x * 8.0, z * 8.0));
            } else if (mc.level.dimension().equals(Level.OVERWORLD)) {
                lines.add(String.format(Locale.ROOT, "Nether: %.1f, %.1f", x / 8.0, z / 8.0));
            }
        }

        if (lines.isEmpty()) return;
        int maxWidth = 0;
        for (String line : lines) {
            maxWidth = Math.max(maxWidth, font.width(line));
        }
        int pad = Math.round(padding.getValue());
        int boxWidth = maxWidth + pad * 2;
        int boxHeight = lines.size() * font.lineHeight + pad * 2;
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        int edge = Math.round(margin.getValue());

        Anchor pos = anchor.getValue();
        boolean left = pos == Anchor.TOP_LEFT || pos == Anchor.BOTTOM_LEFT;
        boolean top = pos == Anchor.TOP_LEFT || pos == Anchor.TOP_RIGHT;
        int boxX = left ? edge : screenW - edge - boxWidth;
        int boxY = top ? edge : screenH - edge - boxHeight;

        if (background.getValue()) {
            GuiUtils.drawRoundedRect(graphics, boxX, boxY, boxX + boxWidth, boxY + boxHeight,
                    3, backgroundColor.getValue());
        }
        int color = textColor.getValue();
        boolean shadow = textShadow.getValue();
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), boxX + pad, boxY + pad + i * font.lineHeight, color, shadow);
        }
    }

    private static String capitalize(String value) {
        if (value == null || value.isEmpty()) return "";
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private static String capitalizeWords(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (String word : value.split(" ")) {
            if (word.isEmpty()) continue;
            if (result.length() > 0) result.append(' ');
            result.append(capitalize(word));
        }
        return result.toString();
    }

    private static String dimensionName(Identifier id) {
        return switch (id.getPath()) {
            case "overworld" -> "Overworld";
            case "the_nether" -> "Nether";
            case "the_end" -> "End";
            default -> capitalizeWords(id.getPath().replace('_', ' '));
        };
    }
}
