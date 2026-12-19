package org.superclient.superClient.client.gui;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.superclient.superClient.client.gui.utils.GuiUtils;
import org.superclient.superClient.client.modules.settings.MultiSelectSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
public class MultiSelectWindow extends BaseWindow {
    private MultiSelectSetting<?> setting = null;
    private static final int PADDING = 8;
    private static final int ROW_H = 20;
    private static final int SEARCH_H = 20;
    private static final int SCROLLBAR_W = 4;
    private static final int COLOR_LABEL = 0xFFCCCCCC;
    private static final int COLOR_VALUE = 0xFF4fc3f7;
    private static final int COLOR_ROW_HOVER = 0x221a1aff;
    private static final int COLOR_ROW_SELECTED = 0x334fc3f7;
    private static final int COLOR_ROW_SELECTED_HOVER = 0x554fc3f7;
    private static final int COLOR_SEARCH_BG = 0xFF0B0B1C;
    private static final int COLOR_SEARCH_BORDER = 0xFF2E2E6E;
    private static final int COLOR_SCROLL_TRACK = 0x44FFFFFF;
    private float scrollOffset = 0f;
    private float scrollOffsetTarget = 0f;
    private boolean scrollBarDragging = false;
    private int scrollBarDragStartY;
    private float scrollBarDragStartOffset;
    private String searchQuery = "";
    private boolean searchFocused = false;
    private float[] rowHover = new float[0];
    public MultiSelectWindow() {
        super("multi_select", 260, 300, 200, 160, true, false);
    }
    public void openFor(MultiSelectSetting<?> setting) {
        this.setting = setting;
        this.searchQuery = "";
        this.searchFocused = false;
        this.scrollOffset = 0f;
        this.scrollOffsetTarget = 0f;
        this.scrollBarDragging = false;
        open();
    }
    public boolean isOpenFor(MultiSelectSetting<?> candidate) {
        return isOpen() && setting == candidate;
    }
    @Override
    public String getTitle() {
        return setting != null ? setting.getName() : "Select";
    }
    private int searchTop(int wy) { return wy + topBarHeight + 4; }
    private int listTop(int wy) { return searchTop(wy) + SEARCH_H + 4; }
    private int listBottom(int wy, int wh) { return wy + wh - PADDING; }
    private int searchX1(int wx) { return wx + PADDING; }
    private int searchX2(int wx, int ww) { return wx + ww - PADDING; }
    private <T> List<T> orderedVisible(MultiSelectSetting<T> ms) {
        String query = searchQuery.trim().toLowerCase(Locale.ROOT);
        List<T> selected = new ArrayList<>();
        List<T> unselected = new ArrayList<>();
        for (T option : ms.getOptions()) {
            if (!query.isEmpty() && !matches(ms, option, query)) continue;
            if (ms.isSelected(option)) selected.add(option);
            else unselected.add(option);
        }
        selected.addAll(unselected);
        return selected;
    }
    private static <T> boolean matches(MultiSelectSetting<T> ms, T option, String query) {
        String label = ms.getLabel(option);
        if (label != null && label.toLowerCase(Locale.ROOT).contains(query)) return true;
        return String.valueOf(option).toLowerCase(Locale.ROOT).contains(query);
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
            shown = fitHead(font, "Search " + getTitle().toLowerCase(Locale.ROOT) + "...", maxWidth);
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
        List<?> options = orderedVisible(setting);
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
            int rY1 = drawY + i * ROW_H;
            int rY2 = rY1 + ROW_H;
            if (rY2 < lY1 || rY1 > lY2) continue;
            boolean selected = isSelectedOption(setting, options.get(i));
            boolean hov = mouseX >= lX1 && mouseX <= drawX2 && mouseY >= rY1 && mouseY <= rY2;
            rowHover[i] += ((hov ? 1f : 0f) - rowHover[i]) * 0.2f;
            if (selected || rowHover[i] > 0.01f) {
                int base = selected
                        ? GuiUtils.blendColors(COLOR_ROW_SELECTED, COLOR_ROW_SELECTED_HOVER, rowHover[i])
                        : GuiUtils.blendColors(0x00000000, COLOR_ROW_HOVER, rowHover[i]);
                GuiUtils.drawRoundedRect(graphics, lX1, rY1 + 1, drawX2, rY2 - 1, 3, GuiUtils.applyAlpha(base, alpha));
            }
            String label = fitHead(font, labelOf(setting, options.get(i)), Math.max(1, drawX2 - lX1 - 34));
            int labelColor = selected ? 0xFFE8F4FF : COLOR_LABEL;
            graphics.drawString(font, label, lX1 + 5, rY1 + (ROW_H - font.lineHeight) / 2,
                    GuiUtils.applyAlpha(labelColor, alpha), false);
            if (selected) {
                String check = "\u2713";
                graphics.drawString(font, check, drawX2 - 5 - font.width(check), rY1 + (ROW_H - font.lineHeight) / 2,
                        GuiUtils.applyAlpha(COLOR_VALUE, alpha), false);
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
    @SuppressWarnings("unchecked")
    private static <T> boolean isSelectedOption(MultiSelectSetting<?> setting, Object option) {
        return ((MultiSelectSetting<T>) setting).isSelected((T) option);
    }
    @SuppressWarnings("unchecked")
    private static <T> String labelOf(MultiSelectSetting<?> setting, Object option) {
        return ((MultiSelectSetting<T>) setting).getLabel((T) option);
    }
    private int[] listBounds(int wx, int wy, int ww, int wh) {
        int lX1 = wx + PADDING;
        int lY1 = listTop(wy);
        int lX2 = wx + ww - PADDING;
        int lY2 = listBottom(wy, wh);
        int lH = lY2 - lY1;
        int totalContent = orderedVisible(setting).size() * ROW_H;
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
        int totalContent = orderedVisible(setting).size() * ROW_H;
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
        toggleOptionAt(index);
        return true;
    }
    @SuppressWarnings("unchecked")
    private <T> void toggleOptionAt(int index) {
        MultiSelectSetting<T> ms = (MultiSelectSetting<T>) setting;
        List<T> options = orderedVisible(ms);
        if (index >= 0 && index < options.size()) {
            ms.toggle(options.get(index));
        }
    }
    @Override
    protected boolean onContentMouseDragged(int mouseX, int mouseY, int screenWidth, int screenHeight) {
        if (setting == null || !scrollBarDragging) return false;
        int wx = getWinX(), wy = getWinY(), ww = getWinWidth(), wh = getWinHeight();
        int lH = listBottom(wy, wh) - listTop(wy);
        int totalContent = orderedVisible(setting).size() * ROW_H;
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
        int totalContent = orderedVisible(setting).size() * ROW_H;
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
