package org.superclient.superClient.client.modules.visual;

import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.RenderUtils;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.superclient.superClient.client.gui.utils.GuiUtils;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.ColorSetting;
import org.superclient.superClient.client.modules.settings.EntitySelectorSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class Nametags extends Module {
    public enum Position {
        ABOVE,
        BELOW,
        RIGHT,
        LEFT
    }

    public enum HealthDisplay {
        NONE,
        NUMBERS,
        BAR,
        BOTH
    }

    public enum ItemDisplay {
        ICONS,
        NAMES,
        BOTH
    }

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final int ROW_GAP = 2;
    private static final int ITEM_SIZE = 16;
    private static final int ITEM_SPACING = 2;
    private static final int HEALTH_BAR_HEIGHT = 3;
    private static final double SCREEN_MARGIN = 2.0;

    private final EnumSetting<Position> position = register(
            new EnumSetting<>("Position", "Where to place the nametag relative to the entity", Position.ABOVE)
    );
    private final SliderSetting offset = register(
            new SliderSetting("Offset", "Gap in pixels between the entity and the nametag", 4.0f, 0.0f, 40.0f, 1.0f)
    );
    private final BooleanSetting rotateSides = register(
            new BooleanSetting("Rotate Sides", "Rotate left/right nametags 90 degrees to sit vertically beside the entity", true)
    );
    private final SliderSetting range = register(
            new SliderSetting("Range", "Maximum target distance", 64.0f, 8.0f, 256.0f, 1.0f)
    );
    private final EntitySelectorSetting targets = register(
            new EntitySelectorSetting("Targets", "Entities to draw nametags for", EntityType.PLAYER)
    );
    private final BooleanSetting teamCheck = register(
            new BooleanSetting("Team Check", "Skip players on your team", true)
    );
    private final BooleanSetting showOffscreen = register(
            new BooleanSetting("Show Offscreen", "Also draw nametags pinned to the screen edge for off-screen entities", false)
    );

    private final BooleanSetting showName = register(
            new BooleanSetting("Show Name", "Display the entity's name", true)
    );
    private final BooleanSetting showDistance = register(
            new BooleanSetting("Show Distance", "Append the distance to the entity to its name", false)
    );
    private final EnumSetting<HealthDisplay> healthDisplay = register(
            new EnumSetting<>("Health Display", "How to display entity health", HealthDisplay.BOTH)
    );
    private final BooleanSetting showArmorPoints = register(
            new BooleanSetting("Show Armor Points", "Append the entity's armor points to the health text", false)
    );
    private final SliderSetting healthBarWidth = register(
            new SliderSetting("Health Bar Width", "Width of the health bar in pixels", 50.0f, 20.0f, 120.0f, 1.0f)
    );

    private final BooleanSetting showArmor = register(
            new BooleanSetting("Show Armor", "Show the entity's armor pieces", true)
    );
    private final BooleanSetting showMainHand = register(
            new BooleanSetting("Show Main Hand", "Show the entity's main hand item", true)
    );
    private final BooleanSetting showOffHand = register(
            new BooleanSetting("Show Off Hand", "Show the entity's off hand item", true)
    );
    private final EnumSetting<ItemDisplay> itemDisplay = register(
            new EnumSetting<>("Item Display", "How to display equipment", ItemDisplay.ICONS)
    );
    private final BooleanSetting itemDetails = register(
            new BooleanSetting("Item Details", "Show item counts and durability bars on icons", true)
    );

    private final BooleanSetting background = register(
            new BooleanSetting("Background", "Draw a background box behind the nametag", true)
    );
    private final BooleanSetting textShadow = register(
            new BooleanSetting("Text Shadow", "Draw a shadow behind text", true)
    );
    private final SliderSetting padding = register(
            new SliderSetting("Padding", "Space between the content and the background edge", 3.0f, 1.0f, 8.0f, 1.0f)
    );
    private final SliderSetting scale = register(
            new SliderSetting("Scale", "Scale of the whole nametag", 1.0f, 0.5f, 2.0f, 0.05f)
    );

    private final ColorSetting textColor = register(
            new ColorSetting("Text Color", "Color of the entity name", 0xFFFFFFFF)
    );
    private final ColorSetting healthColor = register(
            new ColorSetting("Health Color", "Color of the health numbers", 0xFF55FF55)
    );
    private final ColorSetting healthBarColor = register(
            new ColorSetting("Health Bar Color", "Color of the health bar fill", 0xFF00E676)
    );
    private final ColorSetting itemNameColor = register(
            new ColorSetting("Item Name Color", "Color of equipment names", 0xFFCCCCCC)
    );
    private final ColorSetting backgroundColor = register(
            new ColorSetting("Background Color", "Color of the nametag background", 0x90000000)
    );

    public Nametags() {
        super("Nametags", "Shows customizable nametags with health and equipment", Category.VISUAL);
    }

    @Override
    public void onHudRender(GuiGraphics graphics, float partialTick) {
        if (mc.level == null || mc.player == null) return;
        double maxDistSq = range.getValue() * range.getValue();
        List<Entity> visible = new ArrayList<>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == mc.player || !entity.isAlive()) continue;
            if (entity.isInvisibleTo(mc.player)) continue;
            if (entity instanceof Player player) {
                if (player.isSpectator()) continue;
                if (teamCheck.getValue() && isSameTeam(player)) continue;
            }
            if (!targets.isSelected(entity.getType())) continue;
            if (mc.player.distanceToSqr(entity) > maxDistSq) continue;
            visible.add(entity);
        }
        // Draw farther entities first so closer nametags end up on top.
        visible.sort(Comparator.comparingDouble(e -> -mc.player.distanceToSqr(e)));
        for (Entity entity : visible) {
            renderNametag(graphics, entity, partialTick);
        }
    }

    private void renderNametag(GuiGraphics graphics, Entity entity, float partialTick) {
        RenderUtils.Projection p = RenderUtils.projectEntity(entity, partialTick);
        if (p == null) return;
        if (p.offscreen && !showOffscreen.getValue()) return;

        Font font = mc.font;
        LivingEntity living = entity instanceof LivingEntity le ? le : null;
        List<TagRow> rows = new ArrayList<>();

        if (showName.getValue()) {
            String name = entity.getDisplayName().getString();
            if (name.isEmpty()) name = entity.getName().getString();
            if (showDistance.getValue()) {
                int distance = (int) Math.round(Math.sqrt(mc.player.distanceToSqr(entity)));
                name += " " + distance + "m";
            }
            rows.add(new TextRow(name, textColor.getValue(), font.width(name), font.lineHeight, textShadow.getValue()));
        }

        if (living != null) {
            HealthDisplay display = healthDisplay.getValue();
            float health = living.getHealth();
            float maxHealth = Math.max(0.0001f, living.getMaxHealth());
            if (display == HealthDisplay.NUMBERS || display == HealthDisplay.BOTH) {
                String healthText = String.format(Locale.ROOT, "%.1f/%.1f", health, maxHealth);
                if (showArmorPoints.getValue()) {
                    healthText += " | Armor " + living.getArmorValue();
                }
                rows.add(new TextRow(healthText, healthColor.getValue(), font.width(healthText),
                        font.lineHeight, textShadow.getValue()));
            }
            if (display == HealthDisplay.BAR || display == HealthDisplay.BOTH) {
                float fraction = Math.max(0f, Math.min(1f, health / maxHealth));
                rows.add(new BarRow(fraction, healthBarColor.getValue(), Math.round(healthBarWidth.getValue())));
            }

            List<ItemStack> items = collectItems(living);
            if (!items.isEmpty()) {
                ItemDisplay itemMode = itemDisplay.getValue();
                if (itemMode == ItemDisplay.ICONS || itemMode == ItemDisplay.BOTH) {
                    int width = items.size() * ITEM_SIZE + (items.size() - 1) * ITEM_SPACING;
                    rows.add(new ItemRow(items, itemDetails.getValue(), width));
                }
                if (itemMode == ItemDisplay.NAMES || itemMode == ItemDisplay.BOTH) {
                    String names = items.stream()
                            .map(stack -> stack.getHoverName().getString()
                                    + (stack.getCount() > 1 ? " x" + stack.getCount() : ""))
                            .collect(Collectors.joining(" "));
                    rows.add(new TextRow(names, itemNameColor.getValue(), font.width(names),
                            font.lineHeight, textShadow.getValue()));
                }
            }
        }

        if (rows.isEmpty()) return;

        int contentWidth = 0;
        int contentHeight = 0;
        for (int i = 0; i < rows.size(); i++) {
            TagRow row = rows.get(i);
            contentWidth = Math.max(contentWidth, row.width());
            contentHeight += row.height();
            if (i > 0) contentHeight += ROW_GAP;
        }

        int pad = Math.round(padding.getValue());
        int totalWidth = contentWidth + pad * 2;
        int totalHeight = contentHeight + pad * 2;
        float tagScale = scale.getValue();
        double gap = offset.getValue();

        Position pos = position.getValue();
        boolean verticalSide = rotateSides.getValue()
                && (pos == Position.LEFT || pos == Position.RIGHT);
        double anchorX;
        double anchorY;
        double boxX1, boxX2, boxY1, boxY2;
        float rotation = 0.0f;
        if (verticalSide) {
            // Keep the box centered on the anchor so rotating around it stays in place.
            boxX1 = -totalWidth / 2.0;
            boxX2 = totalWidth / 2.0;
            boxY1 = -totalHeight / 2.0;
            boxY2 = totalHeight / 2.0;
            double halfThickness = totalHeight * tagScale / 2.0;
            if (pos == Position.RIGHT) {
                anchorX = p.maxX + gap + halfThickness;
                rotation = 90.0f;
            } else {
                anchorX = p.minX - gap - halfThickness;
                rotation = -90.0f;
            }
            anchorY = p.centerY();
        } else {
            switch (pos) {
                case ABOVE -> {
                    anchorX = p.centerX();
                    anchorY = p.minY - gap;
                    boxX1 = -totalWidth / 2.0;
                    boxX2 = totalWidth / 2.0;
                    boxY1 = -totalHeight;
                    boxY2 = 0;
                }
                case BELOW -> {
                    anchorX = p.centerX();
                    anchorY = p.maxY + gap;
                    boxX1 = -totalWidth / 2.0;
                    boxX2 = totalWidth / 2.0;
                    boxY1 = 0;
                    boxY2 = totalHeight;
                }
                case RIGHT -> {
                    anchorX = p.maxX + gap;
                    anchorY = p.centerY();
                    boxX1 = 0;
                    boxX2 = totalWidth;
                    boxY1 = -totalHeight / 2.0;
                    boxY2 = totalHeight / 2.0;
                }
                default -> {
                    anchorX = p.minX - gap;
                    anchorY = p.centerY();
                    boxX1 = -totalWidth;
                    boxX2 = 0;
                    boxY1 = -totalHeight / 2.0;
                    boxY2 = totalHeight / 2.0;
                }
            }
        }

        double screenW = mc.getWindow().getGuiScaledWidth();
        double screenH = mc.getWindow().getGuiScaledHeight();
        if (verticalSide) {
            // The box is rotated 90 degrees, so its screen extents are swapped.
            double halfW = totalHeight * tagScale / 2.0;
            double halfH = totalWidth * tagScale / 2.0;
            anchorX = Math.max(SCREEN_MARGIN + halfW, Math.min(screenW - SCREEN_MARGIN - halfW, anchorX));
            anchorY = Math.max(SCREEN_MARGIN + halfH, Math.min(screenH - SCREEN_MARGIN - halfH, anchorY));
        } else {
            if (anchorX + boxX1 * tagScale < SCREEN_MARGIN) {
                anchorX = SCREEN_MARGIN - boxX1 * tagScale;
            }
            if (anchorX + boxX2 * tagScale > screenW - SCREEN_MARGIN) {
                anchorX = screenW - SCREEN_MARGIN - boxX2 * tagScale;
            }
            if (anchorY + boxY1 * tagScale < SCREEN_MARGIN) {
                anchorY = SCREEN_MARGIN - boxY1 * tagScale;
            }
            if (anchorY + boxY2 * tagScale > screenH - SCREEN_MARGIN) {
                anchorY = screenH - SCREEN_MARGIN - boxY2 * tagScale;
            }
        }

        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate((float) anchorX, (float) anchorY);
        if (rotation != 0.0f) {
            pose.rotate((float) Math.toRadians(rotation));
        }
        pose.scale(tagScale, tagScale);

        if (background.getValue()) {
            GuiUtils.drawRoundedRect(graphics,
                    (int) Math.floor(boxX1), (int) Math.floor(boxY1),
                    (int) Math.ceil(boxX2), (int) Math.ceil(boxY2),
                    3, backgroundColor.getValue());
        }

        double contentX = boxX1 + pad;
        int rowY = (int) Math.round(boxY1 + pad);
        for (TagRow row : rows) {
            int rowX = (int) Math.round(contentX + (contentWidth - row.width()) / 2.0);
            if (row instanceof TextRow textRow) {
                graphics.drawString(font, textRow.text(), rowX, rowY, textRow.color(), textRow.shadow());
            } else if (row instanceof BarRow barRow) {
                int barW = barRow.width();
                graphics.fill(rowX, rowY, rowX + barW, rowY + HEALTH_BAR_HEIGHT, 0xAA000000);
                int fillW = Math.round(barW * barRow.fraction());
                if (fillW > 0) {
                    graphics.fill(rowX, rowY, rowX + fillW, rowY + HEALTH_BAR_HEIGHT, barRow.color());
                }
            } else if (row instanceof ItemRow itemRow) {
                int itemX = rowX;
                for (ItemStack stack : itemRow.stacks()) {
                    graphics.renderItem(stack, itemX, rowY);
                    if (itemRow.decorations()) {
                        graphics.renderItemDecorations(font, stack, itemX, rowY);
                    }
                    itemX += ITEM_SIZE + ITEM_SPACING;
                }
            }
            rowY += row.height() + ROW_GAP;
        }
        pose.popMatrix();
    }

    private List<ItemStack> collectItems(LivingEntity living) {
        List<ItemStack> items = new ArrayList<>();
        if (showArmor.getValue()) {
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack stack = living.getItemBySlot(slot);
                if (!stack.isEmpty()) items.add(stack);
            }
        }
        if (showMainHand.getValue()) {
            ItemStack stack = living.getMainHandItem();
            if (!stack.isEmpty()) items.add(stack);
        }
        if (showOffHand.getValue()) {
            ItemStack stack = living.getOffhandItem();
            if (!stack.isEmpty()) items.add(stack);
        }
        return items;
    }

    private boolean isSameTeam(Player player) {
        if (mc.player == null) return false;
        return mc.player.getTeam() != null && mc.player.getTeam().equals(player.getTeam());
    }

    private interface TagRow {
        int width();
        int height();
    }

    private record TextRow(String text, int color, int width, int height, boolean shadow) implements TagRow {}

    private record BarRow(float fraction, int color, int width) implements TagRow {
        @Override
        public int height() {
            return HEALTH_BAR_HEIGHT;
        }
    }

    private record ItemRow(List<ItemStack> stacks, boolean decorations, int width) implements TagRow {
        @Override
        public int height() {
            return ITEM_SIZE;
        }
    }
}
