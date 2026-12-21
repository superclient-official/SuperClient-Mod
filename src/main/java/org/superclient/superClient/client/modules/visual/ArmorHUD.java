package org.superclient.superClient.client.modules.visual;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.superclient.superClient.client.gui.utils.GuiUtils;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.ColorSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

import java.util.ArrayList;
import java.util.List;

public class ArmorHUD extends Module {

    public enum Anchor {
        TOP_LEFT,
        TOP_RIGHT,
        BOTTOM_LEFT,
        BOTTOM_RIGHT
    }

    public enum Layout {
        VERTICAL,
        HORIZONTAL
    }

    public enum DurabilityDisplay {
        NONE,
        PERCENT,
        REMAINING
    }

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final int ITEM_SIZE = 16;
    private static final int COLOR_RED = 0xFFFF5555;
    private static final int COLOR_YELLOW = 0xFFFFFF55;
    private static final int COLOR_GREEN = 0xFF55FF55;

    private final EnumSetting<Anchor> anchor = register(
            new EnumSetting<>("Anchor", "Screen corner to place the HUD in", Anchor.TOP_RIGHT)
    );
    private final EnumSetting<Layout> layout = register(
            new EnumSetting<>("Layout", "Arrange armor pieces vertically or horizontally", Layout.VERTICAL)
    );
    private final EnumSetting<DurabilityDisplay> durability = register(
            new EnumSetting<>("Durability", "How to display armor durability", DurabilityDisplay.PERCENT)
    );
    private final BooleanSetting colorByDurability = register(
            new BooleanSetting("Color By Durability", "Tint durability text from red to green", true)
    );
    private final BooleanSetting showArmorPoints = register(
            new BooleanSetting("Show Armor Points", "Display your total armor points", true)
    );
    private final BooleanSetting showHands = register(
            new BooleanSetting("Show Hands", "Also display main hand and off hand items", false)
    );
    private final BooleanSetting background = register(
            new BooleanSetting("Background", "Draw a background box behind the HUD", true)
    );
    private final BooleanSetting textShadow = register(
            new BooleanSetting("Text Shadow", "Draw a shadow behind text", true)
    );
    private final SliderSetting margin = register(
            new SliderSetting("Margin", "Distance from the screen edge in pixels", 4.0f, 0.0f, 40.0f, 1.0f)
    );
    private final SliderSetting padding = register(
            new SliderSetting("Padding", "Space between the content and the background edge", 2.0f, 1.0f, 8.0f, 1.0f)
    );
    private final SliderSetting spacing = register(
            new SliderSetting("Spacing", "Gap in pixels between items", 2.0f, 0.0f, 12.0f, 1.0f)
    );
    private final SliderSetting scale = register(
            new SliderSetting("Scale", "Scale of the whole HUD", 1.0f, 0.5f, 2.0f, 0.05f)
    );
    private final ColorSetting textColor = register(
            new ColorSetting("Text Color", "Color of armor points and durability text", 0xFFFFFFFF)
    );
    private final ColorSetting backgroundColor = register(
            new ColorSetting("Background Color", "Color of the HUD background", 0x90000000)
    );

    public ArmorHUD() {
        super("ArmorHUD", "Shows your armor pieces and their durability on the HUD", Category.VISUAL);
    }

    @Override
    public void onHudRender(GuiGraphics graphics, float partialTick) {
        if (mc.level == null || mc.player == null || mc.getWindow() == null) return;
        Font font = mc.font;

        List<ItemStack> stacks = collectItems();
        DurabilityDisplay display = durability.getValue();
        boolean showDurability = display != DurabilityDisplay.NONE;
        String armorText = showArmorPoints.getValue() ? "Armor: " + mc.player.getArmorValue() : null;

        if (stacks.isEmpty() && armorText == null) return;

        boolean shadow = textShadow.getValue();
        int baseColor = textColor.getValue();
        int count = stacks.size();

        // Compute the text and width needed for each item so horizontal entries never overlap.
        List<String> durabilityTexts = new ArrayList<>(count);
        int cellWidth = ITEM_SIZE;
        for (ItemStack stack : stacks) {
            String text = showDurability ? durabilityText(stack, display) : null;
            durabilityTexts.add(text);
            if (text != null) {
                cellWidth = Math.max(cellWidth, font.width(text) + 2);
            }
        }
        int cellHeight = ITEM_SIZE + (showDurability ? font.lineHeight : 0);
        int spacingPx = Math.round(spacing.getValue());

        Layout layoutMode = layout.getValue();
        int itemsWidth;
        int itemsHeight;
        if (count == 0) {
            itemsWidth = 0;
            itemsHeight = 0;
        } else if (layoutMode == Layout.VERTICAL) {
            itemsWidth = cellWidth;
            itemsHeight = count * cellHeight + (count - 1) * spacingPx;
        } else {
            itemsWidth = count * cellWidth + (count - 1) * spacingPx;
            itemsHeight = cellHeight;
        }

        int armorWidth = armorText != null ? font.width(armorText) : 0;
        int armorHeight = armorText != null ? font.lineHeight : 0;
        int armorGap = count > 0 && armorText != null ? 2 : 0;
        int contentWidth = Math.max(itemsWidth, armorWidth);
        int contentHeight = itemsHeight + armorGap + armorHeight;

        int pad = Math.round(padding.getValue());
        int boxWidth = contentWidth + pad * 2;
        int boxHeight = contentHeight + pad * 2;
        float hudScale = scale.getValue();
        int scaledWidth = (int) Math.ceil(boxWidth * hudScale);
        int scaledHeight = (int) Math.ceil(boxHeight * hudScale);
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        int edge = Math.round(margin.getValue());

        Anchor pos = anchor.getValue();
        boolean left = pos == Anchor.TOP_LEFT || pos == Anchor.BOTTOM_LEFT;
        boolean top = pos == Anchor.TOP_LEFT || pos == Anchor.TOP_RIGHT;
        int anchorX = left ? edge : screenW - edge - scaledWidth;
        int anchorY = top ? edge : screenH - edge - scaledHeight;

        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate((float) anchorX, (float) anchorY);
        pose.scale(hudScale, hudScale);

        if (background.getValue()) {
            GuiUtils.drawRoundedRect(graphics, 0, 0, boxWidth, boxHeight, 3, backgroundColor.getValue());
        }

        for (int i = 0; i < count; i++) {
            ItemStack stack = stacks.get(i);
            int cellX;
            int cellY;
            if (layoutMode == Layout.VERTICAL) {
                cellX = pad;
                cellY = pad + i * (cellHeight + spacingPx);
            } else {
                cellX = pad + i * (cellWidth + spacingPx);
                cellY = pad;
            }
            int itemX = cellX + (cellWidth - ITEM_SIZE) / 2;
            graphics.renderItem(stack, itemX, cellY);

            String text = durabilityTexts.get(i);
            if (text != null) {
                int textX = cellX + (cellWidth - font.width(text)) / 2;
                int textY = cellY + ITEM_SIZE;
                int color = textColor(stack, baseColor);
                graphics.drawString(font, text, textX, textY, color, shadow);
            }
        }

        if (armorText != null) {
            int textX = pad + (contentWidth - armorWidth) / 2;
            int textY = pad + itemsHeight + armorGap;
            graphics.drawString(font, armorText, textX, textY, baseColor, shadow);
        }

        pose.popMatrix();
    }

    private List<ItemStack> collectItems() {
        List<ItemStack> items = new ArrayList<>();
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = mc.player.getItemBySlot(slot);
            if (!stack.isEmpty()) items.add(stack);
        }
        if (showHands.getValue()) {
            ItemStack mainHand = mc.player.getMainHandItem();
            if (!mainHand.isEmpty()) items.add(mainHand);
            ItemStack offHand = mc.player.getOffhandItem();
            if (!offHand.isEmpty()) items.add(offHand);
        }
        return items;
    }

    private String durabilityText(ItemStack stack, DurabilityDisplay display) {
        if (!stack.isDamageableItem()) return null;
        int maxDamage = stack.getMaxDamage();
        if (maxDamage <= 0) return null;
        int remaining = Math.max(0, maxDamage - stack.getDamageValue());
        if (display == DurabilityDisplay.REMAINING) {
            return String.valueOf(remaining);
        }
        return Math.round(remaining * 100.0f / maxDamage) + "%";
    }

    private int textColor(ItemStack stack, int baseColor) {
        if (!colorByDurability.getValue() || !stack.isDamageableItem()) return baseColor;
        int maxDamage = stack.getMaxDamage();
        if (maxDamage <= 0) return baseColor;
        int remaining = Math.max(0, maxDamage - stack.getDamageValue());
        float fraction = Math.max(0f, Math.min(1f, (float) remaining / maxDamage));
        int rgb = fraction >= 0.5f
                ? GuiUtils.blendColors(COLOR_YELLOW, COLOR_GREEN, (fraction - 0.5f) * 2f)
                : GuiUtils.blendColors(COLOR_RED, COLOR_YELLOW, fraction * 2f);
        return (baseColor & 0xFF000000) | (rgb & 0x00FFFFFF);
    }
}
