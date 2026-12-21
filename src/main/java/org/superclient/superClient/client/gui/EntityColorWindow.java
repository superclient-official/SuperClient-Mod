package org.superclient.superClient.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.entity.EntityType;
import org.lwjgl.glfw.GLFW;
import org.superclient.superClient.client.gui.utils.GuiUtils;
import org.superclient.superClient.client.managers.WindowManager;
import org.superclient.superClient.client.modules.settings.ColorSetting;
import org.superclient.superClient.client.modules.settings.EntityColorSetting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EntityColorWindow extends BaseWindow {
    private EntityColorSetting setting = null;
    private static final int PADDING = 8;
    private static final int ROW_H = 22;
    private static final int SEARCH_H = 20;
    private static final int SCROLLBAR_W = 4;
    private static final int COLOR_LABEL = 0xFFCCCCCC;
    private static final int COLOR_VALUE = 0xFF4fc3f7;
    private static final int COLOR_ROW_HOVER = 0x221a1aff;
    private static final int COLOR_ROW_CUSTOM = 0x334fc3f7;
    private static final int COLOR_SEARCH_BG = 0xFF0B0B1C;
    private static final int COLOR_SEARCH_BORDER = 0xFF2E2E6E;
    private static final int COLOR_SCROLL_TRACK = 0x44FFFFFF;
    private static final int DEFAULT_OVERRIDE_COLOR = 0xFF00FFFF;

    private float scrollOffset = 0f;
    private float scrollOffsetTarget = 0f;
    private boolean scrollBarDragging = false;
    private int scrollBarDragStartY;
    private float scrollBarDragStartOffset;
    private String searchQuery = "";
    private boolean searchFocused = false;
    private float[] rowHover = new float[0];
    private ColorSetting pendingColor = null;
    private EntityType<?> pendingType = null;

    public EntityColorWindow() {
        super("entity_colors", 280, 320, 220, 170, true, false);
    }

    public void openFor(EntityColorSetting setting) {
        this.setting = setting;
        this.searchQuery = "";
        this.searchFocused = false;
        this.scrollOffset = 0f;
        this.scrollOffsetTarget = 0f;
        this.scrollBarDragging = false;
        open();
    }

    public boolean isOpenFor(EntityColorSetting candidate) {
        return isOpen() && setting == candidate;
    }

    @Override
    public String getTitle() {
        return setting != null ? setting.getName() : "Entity Colors";
    }

    private int searchTop(int wy) { return wy + topBarHeight + 4; }
    private int listTop(int wy) { return searchTop(wy) + SEARCH_H + 4; }
    private int listBottom(int wy, int wh) { return wy + wh - PADDING; }
    private int searchX1(int wx) { return wx + PADDING; }
    private int searchX2(int wx, int ww) { return wx + ww - PADDING; }

    private List<EntityType<?>> visibleOptions() {
        String query = searchQuery.trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) return setting.getOptions();
        List<EntityType<?>> result = new ArrayList<>();
        for (EntityType<?> type : setting.getOptions()) {
            String label = setting.getLabel(type);
            if (label != null && label.toLowerCase(Locale.ROOT).contains(query)) {
                result.add(type);
            } else if (EntityColorSetting.keyOf(type).toLowerCase(Locale.ROOT).contains(query)) {
                result.add(type);
            }
        }
        return result;
    }

    @Override
    protected void renderContent(GuiGraphics graphics, Font font, int mouseX, int mouseY, int wx, int wy, int ww, int wh, int alpha) {
        if (setting == null) return;
        renderSearchBar(graphics, font, mouseX, mouseY, wx, wy, ww, alpha);
        renderList(graphics, font, mouseX, mouseY, wx, wy, ww, wh, alpha);
    }

    private void renderSearchBar(GuiGraphics graphics, Font font, int mouseX, int mouseY, int wx, int wy, int ww, int alpha) {
        int sx1 = searchX1(wx);
        int sx2 = searchX2(wx, ww);
        int sy1 = searchTop(wy);
        int sy2 = sy1 + SEARCH_H;
        int borderColor = searchFocused ? 0xFF4fc3f7 : COLOR_SEARCH_BORDER;
        GuiUtils.drawRoundedRect(graphics, sx1, sy1, sx2, sy2, 5, GuiUtils.applyAlpha(borderColor, alpha));
        GuiUtils.drawRoundedRect(graphics, sx1 + 1, sy1 + 1, sx2 - 1, sy2 - 1, 4, GuiUtils.applyAlpha(COLOR_SEARCH_BG, alpha));
        boolean hasQuery = !searchQuery.isEmpty();
        int textX = sx1 + 6;
        int textY = sy1 + (SEARCH_H - font.lineHeight) / 2;
        int maxWidth = Math.max(1, (sx2 - textX - 6) - (hasQuery ? 14 : 0));
        String shown;
        int textColor;
        if (hasQuery) {
            shown = fitTail(font, searchQuery, maxWidth);
            textColor = 0xFFE8F4FF;
        } else {
            shown = fitHead(font, "Search entities...", maxWidth);
            textColor = 0xFF666688;
        }
        graphics.drawString(font, shown, textX, textY, GuiUtils.applyAlpha(textColor, alpha), false);
        if (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0) {
            int caretX = textX + (hasQuery ? font.width(shown) + 1 : 0);
            graphics.fill(caretX, sy1 + 4, caretX + 1, sy2 - 4, GuiUtils.applyAlpha(0xFFE8F4FF, alpha));
        }
        if (hasQuery) {
            int clearX1 = sx2 - 16, clearX2 = sx2 - 2;
            boolean clearHover = mouseX >= clearX1 && mouseX <= clearX2 && mouseY >= sy1 && mouseY <= sy2;
            int clearColor = clearHover ? 0xFFFFFFFF : 0xFF8A93AD;
            graphics.drawString(font, "\u00D7", clearX1 + 3, textY, GuiUtils.applyAlpha(clearColor, alpha), false);
        }
    }

    private void renderList(GuiGraphics graphics, Font font, int mouseX, int mouseY, int wx, int wy, int ww, int wh, int alpha) {
        int lX1 = wx + PADDING;
        int lY1 = listTop(wy);
        int lX2 = wx + ww - PADDING;
        int lY2 = listBottom(wy, wh);
        int lH = lY2 - lY1;
        List<EntityType<?>> options = visibleOptions();
        if (rowHover.length < options.size()) rowHover = new float[Math.max(options.size(), rowHover.length)];
        int totalContent = options.size() * ROW_H;
        float maxScroll = Math.max(0, totalContent - lH);
        scrollOffsetTarget = Math.max(0, Math.min(scrollOffsetTarget, maxScroll));
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        scrollOffset += (scrollOffsetTarget - scrollOffset) * 0.2f;
        boolean hasScrollbar = totalContent > lH;
        int drawX2 = hasScrollbar ? lX2 - SCROLLBAR_W - 3 : lX2;
        graphics.enableScissor(lX1, lY1, lX2, lY2);
        if (options.isEmpty()) {
            String msg = "No results";
            graphics.drawString(font, msg, lX1 + (lX2 - lX1 - font.width(msg)) / 2, lY1 + 8,
                    GuiUtils.applyAlpha(0xFF666688, alpha), false);
        }
        int drawY = lY1 - (int) scrollOffset;
        for (int i = 0; i < options.size(); i++) {
            EntityType<?> type = options.get(i);
            int rY1 = drawY + i * ROW_H;
            int rY2 = rY1 + ROW_H;
            if (rY2 < lY1 || rY1 > lY2) continue;
            boolean custom = setting.hasOverride(type);
            boolean hov = mouseX >= lX1 && mouseX <= drawX2 && mouseY >= rY1 && mouseY <= rY2;
            rowHover[i] += ((hov ? 1f : 0f) - rowHover[i]) * 0.2f;
            if (custom || rowHover[i] > 0.01f) {
                int base = custom
                        ? GuiUtils.blendColors(COLOR_ROW_CUSTOM, COLOR_ROW_HOVER, rowHover[i])
                        : GuiUtils.blendColors(0x00000000, COLOR_ROW_HOVER, rowHover[i]);
                GuiUtils.drawRoundedRect(graphics, lX1, rY1 + 1, drawX2, rY2 - 1, 3, GuiUtils.applyAlpha(base, alpha));
            }
            String label = fitHead(font, setting.getLabel(type), Math.max(1, drawX2 - lX1 - 46));
            int labelColor = custom ? 0xFFE8F4FF : COLOR_LABEL;
            int labelY = rY1 + (ROW_H - font.lineHeight) / 2;
            graphics.drawString(font, label, lX1 + 5, labelY, GuiUtils.applyAlpha(labelColor, alpha), false);
            if (custom) {
                int swatchX1 = drawX2 - 30;
                int swatchX2 = drawX2 - 6;
                int swatchY1 = rY1 + 4;
                int swatchY2 = rY2 - 4;
                graphics.fill(swatchX1, swatchY1, swatchX2, swatchY2, GuiUtils.applyAlpha(0xFF888888, alpha));
                graphics.fill(swatchX1, swatchY1, swatchX2, swatchY2, GuiUtils.applyAlpha(setting.getColor(type, DEFAULT_OVERRIDE_COLOR), alpha));
                String reset = "\u00D7";
                graphics.drawString(font, reset, swatchX1 - 12, labelY, GuiUtils.applyAlpha(0xFF8A93AD, alpha), false);
            } else {
                String hint = "+";
                graphics.drawString(font, hint, drawX2 - 6 - font.width(hint), labelY,
                        GuiUtils.applyAlpha(0xFF666688, alpha), false);
            }
        }
        graphics.disableScissor();
        if (hasScrollbar) {
            float ratio = (float) lH / totalContent;
            int barH = Math.max(16, (int) (lH * ratio));
            float fraction = maxScroll > 0 ? scrollOffset / maxScroll : 0;
            int barY1 = lY1 + (int) ((lH - barH) * fraction);
            int barY2 = barY1 + barH;
            int barX1 = lX2 - SCROLLBAR_W - 1;
            int barX2 = lX2 - 1;
            graphics.fill(barX1, lY1, barX2, lY2, GuiUtils.applyAlpha(COLOR_SCROLL_TRACK, alpha));
            int sbA = scrollBarDragging ? 255 : 160;
            int sbCol = (sbA << 24) | (COLOR_VALUE & 0x00FFFFFF);
            GuiUtils.drawRoundedRect(graphics, barX1, barY1, barX2, barY2, 2, sbCol);
        }
    }

    private int[] listBounds(int wx, int wy, int ww, int wh) {
        int lX1 = wx + PADDING;
        int lY1 = listTop(wy);
        int lX2 = wx + ww - PADDING;
        int lY2 = listBottom(wy, wh);
        int lH = lY2 - lY1;
        int totalContent = visibleOptions().size() * ROW_H;
        int drawX2 = totalContent > lH ? lX2 - SCROLLBAR_W - 3 : lX2;
        return new int[]{lX1, lY1, lX2, lY2, drawX2};
    }

    @Override
    protected boolean onContentMouseClicked(int mouseX, int mouseY, int button, int wx, int wy, int ww, int wh) {
        if (setting == null) return false;
        int sx1 = searchX1(wx), sx2 = searchX2(wx, ww);
        int sy1 = searchTop(wy), sy2 = sy1 + SEARCH_H;
        if (mouseX >= sx1 && mouseX <= sx2 && mouseY >= sy1 && mouseY <= sy2) {
            searchFocused = true;
            if (!searchQuery.isEmpty() && mouseX >= sx2 - 16 && mouseX <= sx2 - 2) {
                searchQuery = "";
                scrollOffsetTarget = 0f;
            }
            return true;
        }
        searchFocused = false;
        int[] b = listBounds(wx, wy, ww, wh);
        int lX1 = b[0], lY1 = b[1], lX2 = b[2], lY2 = b[3], drawX2 = b[4];
        if (mouseX < lX1 || mouseX > lX2 || mouseY < lY1 || mouseY > lY2) return false;
        int lH = lY2 - lY1;
        int totalContent = visibleOptions().size() * ROW_H;
        if (totalContent > lH && mouseX >= drawX2 + 1) {
            scrollBarDragging = true;
            scrollBarDragStartY = mouseY;
            scrollBarDragStartOffset = scrollOffsetTarget;
            return true;
        }
        if (mouseX > drawX2) return true;
        int relY = mouseY - lY1 + (int) scrollOffset;
        if (relY < 0) return true;
        int index = relY / ROW_H;
        List<EntityType<?>> options = visibleOptions();
        if (index < 0 || index >= options.size()) return true;
        EntityType<?> type = options.get(index);
        if (button == 1) {
            setting.removeColor(type);
            return true;
        }
        boolean onReset = setting.hasOverride(type) && mouseX >= drawX2 - 30 && mouseX <= drawX2 - 6;
        if (onReset) {
            setting.removeColor(type);
            return true;
        }
        openColorPicker(type);
        return true;
    }

    private void openColorPicker(EntityType<?> type) {
        int existing = setting.getColor(type, DEFAULT_OVERRIDE_COLOR);
        pendingType = type;
        ColorSetting colorSetting = new ColorSetting(setting.getLabel(type), "Color for " + setting.getLabel(type), existing);
        colorSetting.onChange(color -> setting.setColor(type, color));
        pendingColor = colorSetting;
        BaseWindow picker = WindowManager.get("color_picker");
        if (picker instanceof ColorPickerWindow colorPicker) {
            colorPicker.openFor(pendingColor);
        }
    }

    @Override
    protected boolean onContentMouseDragged(int mouseX, int mouseY, int screenWidth, int screenHeight) {
        if (setting == null || !scrollBarDragging) return false;
        int wx = getWinX(), wy = getWinY(), ww = getWinWidth(), wh = getWinHeight();
        int lH = listBottom(wy, wh) - listTop(wy);
        int totalContent = visibleOptions().size() * ROW_H;
        float maxScroll = Math.max(0, totalContent - lH);
        float ratio = totalContent > 0 ? (float) lH / totalContent : 1f;
        int barH = Math.max(16, (int) (lH * ratio));
        float movable = lH - barH;
        if (movable > 0) {
            float d = mouseY - scrollBarDragStartY;
            scrollOffsetTarget = Math.max(0, Math.min(scrollBarDragStartOffset + d * (maxScroll / movable), maxScroll));
        }
        return true;
    }

    @Override
    protected void onContentMouseReleased() {
        scrollBarDragging = false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (setting == null || !isVisible()) return false;
        int wx = getWinX(), wy = getWinY(), ww = getWinWidth(), wh = getWinHeight();
        int lX1 = wx + PADDING, lY1 = listTop(wy);
        int lX2 = wx + ww - PADDING, lY2 = listBottom(wy, wh);
        if (mouseX < lX1 || mouseX > lX2 || mouseY < wy || mouseY > wy + wh) return false;
        int lH = lY2 - lY1;
        int totalContent = visibleOptions().size() * ROW_H;
        float maxScroll = Math.max(0, totalContent - lH);
        scrollOffsetTarget = (float) Math.max(0, Math.min(scrollOffsetTarget - scrollY * ROW_H, maxScroll));
        return true;
    }

    @Override
    public void cancelInputCapture() {
        searchFocused = false;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (!searchFocused) return false;
        int key = input.key();
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            if (!searchQuery.isEmpty()) {
                int cp = searchQuery.codePointBefore(searchQuery.length());
                searchQuery = searchQuery.substring(0, searchQuery.length() - Character.charCount(cp));
                scrollOffsetTarget = 0f;
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (!searchQuery.isEmpty()) {
                searchQuery = "";
                scrollOffsetTarget = 0f;
            } else {
                searchFocused = false;
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            searchFocused = false;
            return true;
        }
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        if (searchFocused && input.isAllowedChatCharacter()) {
            searchQuery += input.codepointAsString();
            scrollOffsetTarget = 0f;
            return true;
        }
        return false;
    }

    private static String fitTail(Font font, String text, int maxWidth) {
        String result = text;
        while (result.length() > 0 && font.width(result) > maxWidth) {
            int cp = result.codePointAt(0);
            result = result.substring(Character.charCount(cp));
        }
        return result;
    }

    private static String fitHead(Font font, String text, int maxWidth) {
        String result = text;
        while (result.length() > 0 && font.width(result) > maxWidth) {
            int cp = result.codePointBefore(result.length());
            result = result.substring(0, result.length() - Character.charCount(cp));
        }
        return result;
    }
}
