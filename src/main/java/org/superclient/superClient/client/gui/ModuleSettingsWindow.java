package org.superclient.superClient.client.gui;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.lwjgl.glfw.GLFW;
import org.superclient.superClient.client.gui.utils.GuiUtils;
import org.superclient.superClient.client.managers.WindowManager;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.*;
import java.util.List;
public class ModuleSettingsWindow extends BaseWindow {
    private Module module = null;
    private static final int ROW_H = 24;
    private static final int PADDING = 8;
    private float scrollOffset = 0f;
    private float scrollOffsetTarget = 0f;
    private float scrollBarHover = 0f;
    private boolean scrollBarDragging = false;
    private int scrollBarDragStartY;
    private float scrollBarDragStartOffset;
    private static final int SCROLLBAR_W = 4;
    private static final int COLOR_LABEL = 0xFFCCCCCC;
    private static final int COLOR_VALUE = 0xFF4fc3f7;
    private static final int COLOR_ROW_HOVER = 0x221a1aff;
    private static final int COLOR_ROW_ENABLED = 0x33004fc3;
    private static final int COLOR_SLIDER_BG = 0x44FFFFFF;
    private static final int COLOR_SLIDER_FG = 0xFF1a1aff;
    private static final int COLOR_SLIDER_FILL = 0xFF4fc3f7;
    private static final int COLOR_KEY_BG = 0xFF0D0D2E;
    private static final int COLOR_KEY_LISTENING = 0xFF1a1aff;
    private float[] rowHover = new float[64];
    private SliderSetting activeSlider = null;
    private int activeSliderX1;
    private int activeSliderX2;
    private StringSetting editingText = null;
    public ModuleSettingsWindow() {
        super("module_settings", 260, 300, 200, 150, true, false);
    }
    public void openFor(Module module) {
        cancelInteractions();
        closeChildWindows();
        this.module = module;
        scrollOffset = 0f;
        scrollOffsetTarget = 0f;
        open();
    }
    @Override
    public void close() {
        super.close();
        cancelInteractions();
        closeChildWindows();
    }
    private void closeChildWindows() {
        BaseWindow multiSelect = WindowManager.get("multi_select");
        if (multiSelect != null) multiSelect.close();
        BaseWindow colorPicker = WindowManager.get("color_picker");
        if (colorPicker != null) colorPicker.close();
        BaseWindow entityColors = WindowManager.get("entity_colors");
        if (entityColors != null) entityColors.close();
    }
    private void cancelInteractions() {
        if (module != null) {
            for (ModuleSetting<?> setting : module.getSettings()) {
                if (setting instanceof KeySetting ks) ks.stopListening();
            }
        }
        editingText = null;
        activeSlider = null;
        scrollBarDragging = false;
    }
    @Override
    public String getTitle() {
        return module != null ? module.getName() : "Settings";
    }
    @Override
    protected void renderContent(GuiGraphics graphics, Font font, int mouseX, int mouseY, int wx, int wy, int ww, int wh, int alpha) {
        if (module == null) return;
        var settings = module.getSettings();
        if (settings.isEmpty()) {
            String msg = "No settings available";
            graphics.drawString(font, msg, wx + (ww - font.width(msg)) / 2, wy + topBarHeight + 20, GuiUtils.applyAlpha(0xFF666688, alpha), false);
            return;
        }
        if (rowHover.length < settings.size()) rowHover = new float[settings.size()];
        int aX1 = wx + PADDING;
        int aY1 = wy + topBarHeight + 4;
        int aX2 = wx + ww - PADDING;
        int aY2 = wy + wh - PADDING;
        int aH = aY2 - aY1;
        int totalContent = settings.size() * ROW_H;
        float maxScroll = Math.max(0, totalContent - aH);
        scrollOffsetTarget = Math.max(0, Math.min(scrollOffsetTarget, maxScroll));
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        scrollOffset += (scrollOffsetTarget - scrollOffset) * 0.2f;
        boolean hasScrollbar = totalContent > aH;
        int drawX2 = hasScrollbar ? aX2 - SCROLLBAR_W - 3 : aX2;
        graphics.enableScissor(aX1, aY1, aX2, aY2);
        int drawY = aY1 - (int) scrollOffset;
        for (int i = 0; i < settings.size(); i++) {
            ModuleSetting<?> setting = settings.get(i);
            int rY1 = drawY + i * ROW_H;
            int rY2 = rY1 + ROW_H;
            if (rY2 < aY1 || rY1 > aY2) continue;
            boolean hov = mouseX >= aX1 && mouseX <= drawX2 && mouseY >= rY1 && mouseY <= rY2;
            rowHover[i] += ((hov ? 1f : 0f) - rowHover[i]) * 0.15f;
            boolean multiSelectOpen = setting instanceof MultiSelectSetting<?> ms
                    && WindowManager.get("multi_select") instanceof MultiSelectWindow msw
                    && msw.isOpenFor(ms);
            boolean entityColorsOpen = setting instanceof EntityColorSetting ecs
                    && WindowManager.get("entity_colors") instanceof EntityColorWindow ecw
                    && ecw.isOpenFor(ecs);
            boolean highlighted = setting instanceof BooleanSetting bs && bs.getValue()
                    || multiSelectOpen
                    || entityColorsOpen
                    || setting == editingText
                    || setting instanceof KeySetting ks && ks.isListening();
            if (highlighted) {
                GuiUtils.drawRoundedRect(graphics, aX1, rY1 + 1, drawX2, rY2 - 1, 3, GuiUtils.applyAlpha(COLOR_ROW_ENABLED, alpha));
            } else if (rowHover[i] > 0.01f) {
                GuiUtils.drawRoundedRect(graphics, aX1, rY1 + 1, drawX2, rY2 - 1, 3, GuiUtils.applyAlpha(GuiUtils.blendColors(0x00000000, COLOR_ROW_HOVER, rowHover[i]), alpha));
            }
            int labelY = rY1 + (ROW_H - font.lineHeight) / 2;
            graphics.drawString(font, setting.getName(), aX1 + 4, labelY, GuiUtils.applyAlpha(COLOR_LABEL, alpha), false);
            if (setting instanceof BooleanSetting bs) {
                renderBoolean(graphics, font, bs, drawX2, rY1, rY2, alpha);
            } else if (setting instanceof SliderSetting ss) {
                renderSlider(graphics, font, ss, drawX2, rY1, rY2, alpha);
            } else if (setting instanceof EnumSetting<?> es) {
                renderEnum(graphics, font, es, drawX2, rY1, rY2, alpha);
            } else if (setting instanceof ColorSetting cs) {
                renderColor(graphics, cs, drawX2, rY1, rY2, alpha);
            } else if (setting instanceof KeySetting ks) {
                renderKey(graphics, font, ks, drawX2, rY1, rY2, alpha);
            } else if (setting instanceof MultiSelectSetting<?> ms) {
                renderMultiSelect(graphics, font, ms, aX1 + 4 + font.width(setting.getName()) + 6, drawX2, rY1, rY2, alpha);
            } else if (setting instanceof EntityColorSetting ecs) {
                renderEntityColor(graphics, font, ecs, aX1 + 4 + font.width(setting.getName()) + 6, drawX2, rY1, rY2, alpha);
            } else if (setting instanceof StringSetting ss) {
                renderString(graphics, font, ss, aX1 + 4 + font.width(setting.getName()) + 6, drawX2, rY1, rY2, alpha);
            }
            if (i < settings.size() - 1) {
                graphics.fill(aX1 + 4, rY2 - 1, drawX2 - 4, rY2, GuiUtils.applyAlpha(0x221a1aff, alpha));
            }
        }
        graphics.disableScissor();
        if (hasScrollbar) {
            float ratio = (float) aH / totalContent;
            int barH = Math.max(16, (int) (aH * ratio));
            float fraction = maxScroll > 0 ? scrollOffset / maxScroll : 0;
            int barY1 = aY1 + (int) ((aH - barH) * fraction);
            int barY2 = barY1 + barH;
            int barX1 = aX2 - SCROLLBAR_W - 1;
            int barX2 = aX2 - 1;
            boolean hovBar = mouseX >= barX1 - 2 && mouseX <= barX2 + 2 && mouseY >= aY1 && mouseY <= aY2;
            scrollBarHover += ((hovBar || scrollBarDragging ? 1f : 0f) - scrollBarHover) * 0.15f;
            graphics.fill(barX1, aY1, barX2, aY2, GuiUtils.applyAlpha(COLOR_SLIDER_BG, alpha));
            int sbA = (int) (80 + scrollBarHover * 175);
            int sbCol = (sbA << 24) | (COLOR_SLIDER_FG & 0x00FFFFFF);
            GuiUtils.drawRoundedRect(graphics, barX1, barY1, barX2, barY2, 2, sbCol);
        }
    }
    private void renderBoolean(GuiGraphics graphics, Font font, BooleanSetting setting, int x2, int rY1, int rY2, int alpha) {
        String val = setting.getValue() ? "ON" : "OFF";
        int col = setting.getValue() ? GuiUtils.applyAlpha(COLOR_VALUE, alpha) : GuiUtils.applyAlpha(0xFF666688, alpha);
        graphics.drawString(font, val, x2 - font.width(val) - 4, rY1 + (ROW_H - font.lineHeight) / 2, col, false);
    }
    private void renderSlider(GuiGraphics graphics, Font font, SliderSetting setting, int x2, int rY1, int rY2, int alpha) {
        int sliderX1 = x2 - 70;
        int sliderX2 = x2 - 4;
        int sliderY1 = rY1 + ROW_H / 2 - 3;
        int sliderY2 = sliderY1 + 6;
        graphics.fill(sliderX1, sliderY1, sliderX2, sliderY2, GuiUtils.applyAlpha(COLOR_SLIDER_BG, alpha));
        float pct = Math.max(0f, Math.min(1f, setting.getPercent()));
        int fillX = sliderX1 + (int) ((sliderX2 - sliderX1) * pct);
        graphics.fill(sliderX1, sliderY1, fillX, sliderY2, GuiUtils.applyAlpha(COLOR_SLIDER_FILL, alpha));
        graphics.fill(fillX - 2, rY1 + ROW_H / 2 - 5, fillX + 2, rY1 + ROW_H / 2 + 5, GuiUtils.applyAlpha(0xFFFFFFFF, alpha));
        String val = String.format("%.1f", setting.getValue());
        graphics.drawString(font, val, sliderX1 - font.width(val) - 4, rY1 + (ROW_H - font.lineHeight) / 2, GuiUtils.applyAlpha(COLOR_VALUE, alpha), false);
    }
    private void renderEnum(GuiGraphics graphics, Font font, EnumSetting<?> setting, int x2, int rY1, int rY2, int alpha) {
        String val = "< " + setting.getDisplayValue() + " >";
        graphics.drawString(font, val, x2 - font.width(val) - 4, rY1 + (ROW_H - font.lineHeight) / 2, GuiUtils.applyAlpha(COLOR_VALUE, alpha), false);
    }
    private void renderColor(GuiGraphics graphics, ColorSetting setting, int x2, int rY1, int rY2, int alpha) {
        int swatchX1 = x2 - 20;
        int swatchX2 = x2 - 4;
        int swatchY1 = rY1 + 4;
        int swatchY2 = rY2 - 4;
        graphics.fill(swatchX1, swatchY1, swatchX2, swatchY2, GuiUtils.applyAlpha(0xFF888888, alpha));
        graphics.fill(swatchX1, swatchY1, (swatchX1 + swatchX2) / 2, (swatchY1 + swatchY2) / 2, GuiUtils.applyAlpha(0xFFFFFFFF, alpha));
        graphics.fill((swatchX1 + swatchX2) / 2, (swatchY1 + swatchY2) / 2, swatchX2, swatchY2, GuiUtils.applyAlpha(0xFFFFFFFF, alpha));
        graphics.fill(swatchX1, swatchY1, swatchX2, swatchY2, GuiUtils.applyAlpha(setting.getValue(), alpha));
    }
    private void renderKey(GuiGraphics graphics, Font font, KeySetting setting, int x2, int rY1, int rY2, int alpha) {
        String val = setting.getDisplayValue();
        int bg = setting.isListening() ? GuiUtils.applyAlpha(COLOR_KEY_LISTENING, alpha) : GuiUtils.applyAlpha(COLOR_KEY_BG, alpha);
        int textW = font.width(val);
        int kX1 = x2 - textW - 12;
        int kX2 = x2 - 4;
        int kY1 = rY1 + 4;
        int kY2 = rY2 - 4;
        GuiUtils.drawRoundedRect(graphics, kX1, kY1, kX2, kY2, 3, bg);
        graphics.drawString(font, val, kX1 + (kX2 - kX1 - textW) / 2, rY1 + (ROW_H - font.lineHeight) / 2, GuiUtils.applyAlpha(0xFFFFFFFF, alpha), false);
    }
    private void renderMultiSelect(GuiGraphics graphics, Font font, MultiSelectSetting<?> setting, int minX, int x2, int rY1, int rY2, int alpha) {
        int maxW = Math.max(1, x2 - minX - 4);
        String val = fitHead(font, setting.getDisplayValue(), maxW);
        boolean open = WindowManager.get("multi_select") instanceof MultiSelectWindow msw && msw.isOpenFor(setting);
        int col = open ? 0xFFE8F4FF : COLOR_VALUE;
        graphics.drawString(font, val, x2 - font.width(val) - 4, rY1 + (ROW_H - font.lineHeight) / 2, GuiUtils.applyAlpha(col, alpha), false);
    }
    private void renderEntityColor(GuiGraphics graphics, Font font, EntityColorSetting setting, int minX, int x2, int rY1, int rY2, int alpha) {
        int maxW = Math.max(1, x2 - minX - 4);
        String val = fitHead(font, setting.getDisplayValue(), maxW);
        boolean open = WindowManager.get("entity_colors") instanceof EntityColorWindow ecw && ecw.isOpenFor(setting);
        int col = open ? 0xFFE8F4FF : COLOR_VALUE;
        graphics.drawString(font, val, x2 - font.width(val) - 4, rY1 + (ROW_H - font.lineHeight) / 2, GuiUtils.applyAlpha(col, alpha), false);
    }
    private void renderString(GuiGraphics graphics, Font font, StringSetting setting, int minX, int x2, int rY1, int rY2, int alpha) {
        boolean editing = setting == editingText;
        String value = setting.getValue();
        String shown = value == null ? "" : value;
        if (editing) {
            shown = shown + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        }
        String display = shown.isEmpty() ? (editing ? "" : "...") : fitTail(font, shown, Math.max(1, x2 - minX - 12));
        if (editing) {
            int bgX1 = x2 - font.width(display) - 10;
            GuiUtils.drawRoundedRect(graphics, bgX1, rY1 + 3, x2 - 2, rY2 - 3, 3, GuiUtils.applyAlpha(COLOR_KEY_BG, alpha));
        }
        int textColor = editing ? 0xFFFFFFFF : COLOR_VALUE;
        graphics.drawString(font, display, x2 - font.width(display) - 6, rY1 + (ROW_H - font.lineHeight) / 2, GuiUtils.applyAlpha(textColor, alpha), false);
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
    private void stopKeyListening() {
        if (module == null) return;
        for (ModuleSetting<?> setting : module.getSettings()) {
            if (setting instanceof KeySetting ks) ks.stopListening();
        }
    }
    @Override
    protected boolean onContentMouseClicked(int mouseX, int mouseY, int button, int wx, int wy, int ww, int wh) {
        if (module == null) return false;
        var settings = module.getSettings();
        int aX1 = wx + PADDING;
        int aY1 = wy + topBarHeight + 4;
        int aX2 = wx + ww - PADDING;
        int aY2 = wy + wh - PADDING;
        int aH = aY2 - aY1;
        int totalContent = settings.size() * ROW_H;
        boolean hasScrollbar = totalContent > aH;
        int drawX2 = hasScrollbar ? aX2 - SCROLLBAR_W - 3 : aX2;
        int barX1 = aX2 - SCROLLBAR_W - 1;
        if (hasScrollbar && mouseX >= barX1 - 2 && mouseX <= aX2 && mouseY >= aY1 && mouseY <= aY2) {
            scrollBarDragging = true;
            scrollBarDragStartY = mouseY;
            scrollBarDragStartOffset = scrollOffsetTarget;
            return true;
        }
        int drawY = aY1 - (int) scrollOffset;
        for (int i = 0; i < settings.size(); i++) {
            ModuleSetting<?> setting = settings.get(i);
            int rY1 = drawY + i * ROW_H;
            int rY2 = rY1 + ROW_H;
            if (mouseY < rY1 || mouseY > rY2) continue;
            if (mouseX < aX1 || mouseX > drawX2) continue;
            if (setting instanceof KeySetting ks) {
                stopKeyListening();
                editingText = null;
                ks.startListening();
                return true;
            }
            stopKeyListening();
            editingText = null;
            if (setting instanceof BooleanSetting bs) {
                bs.toggle();
                return true;
            }
            if (setting instanceof EnumSetting<?> es) {
                if (button == 1) es.cyclePrevious(); else es.cycle();
                return true;
            }
            if (setting instanceof SliderSetting ss) {
                int sliderX1 = drawX2 - 70;
                int sliderX2 = drawX2 - 4;
                if (mouseX >= sliderX1 - 4 && mouseX <= sliderX2 + 4) {
                    activeSlider = ss;
                    activeSliderX1 = sliderX1;
                    activeSliderX2 = sliderX2;
                    float pct = Math.max(0f, Math.min(1f, (float) (mouseX - sliderX1) / (sliderX2 - sliderX1)));
                    ss.setValue(ss.getMin() + pct * (ss.getMax() - ss.getMin()));
                }
                return true;
            }
            if (setting instanceof ColorSetting cs) {
                BaseWindow picker = WindowManager.get("color_picker");
                if (picker instanceof ColorPickerWindow colorPicker) {
                    colorPicker.openFor(cs);
                }
                return true;
            }
            if (setting instanceof MultiSelectSetting<?> ms) {
                BaseWindow select = WindowManager.get("multi_select");
                if (select instanceof MultiSelectWindow multiSelect) {
                    multiSelect.openFor(ms);
                }
                return true;
            }
            if (setting instanceof EntityColorSetting ecs) {
                BaseWindow select = WindowManager.get("entity_colors");
                if (select instanceof EntityColorWindow entityColors) {
                    entityColors.openFor(ecs);
                }
                return true;
            }
            if (setting instanceof StringSetting ss) {
                editingText = ss;
                return true;
            }
        }
        return false;
    }
    @Override
    protected boolean onContentMouseDragged(int mouseX, int mouseY, int screenWidth, int screenHeight) {
        if (activeSlider != null) {
            float pct = Math.max(0f, Math.min(1f, (float) (mouseX - activeSliderX1) / (activeSliderX2 - activeSliderX1)));
            activeSlider.setValue(activeSlider.getMin() + pct * (activeSlider.getMax() - activeSlider.getMin()));
            return true;
        }
        if (scrollBarDragging && module != null) {
            int wy = getWinY();
            int wh = getWinHeight();
            int aY1 = wy + topBarHeight + 4;
            int aY2 = wy + wh - PADDING;
            int aH = aY2 - aY1;
            int totalContent = module.getSettings().size() * ROW_H;
            float maxScroll = Math.max(0, totalContent - aH);
            float ratio = (float) aH / totalContent;
            int barH = Math.max(16, (int) (aH * ratio));
            float movable = aH - barH;
            if (movable > 0) {
                float d = mouseY - scrollBarDragStartY;
                scrollOffsetTarget = Math.max(0, Math.min(scrollBarDragStartOffset + d * (maxScroll / movable), maxScroll));
            }
            return true;
        }
        return false;
    }
    @Override
    protected void onContentMouseReleased() {
        activeSlider = null;
        scrollBarDragging = false;
    }
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (module == null) return false;
        int wx = getWinX(), wy = getWinY(), ww = getWinWidth(), wh = getWinHeight();
        int aX1 = wx + PADDING, aY1 = wy + topBarHeight + 4;
        int aX2 = wx + ww - PADDING, aY2 = wy + wh - PADDING;
        if (mouseX < aX1 || mouseX > aX2 || mouseY < aY1 || mouseY > aY2) return false;
        int totalContent = module.getSettings().size() * ROW_H;
        float maxScroll = Math.max(0, totalContent - (aY2 - aY1));
        scrollOffsetTarget = (float) Math.max(0, Math.min(scrollOffsetTarget - scrollY * ROW_H, maxScroll));
        return true;
    }
    @Override
    public void cancelInputCapture() {
        stopKeyListening();
        editingText = null;
    }
    @Override
    public boolean keyPressed(KeyEvent input) {
        if (editingText != null) {
            int key = input.key();
            if (key == GLFW.GLFW_KEY_BACKSPACE) {
                String value = editingText.getValue();
                if (value != null && !value.isEmpty()) {
                    int cp = value.codePointBefore(value.length());
                    editingText.setValue(value.substring(0, value.length() - Character.charCount(cp)));
                }
            } else if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                editingText = null;
            }
            return true;
        }
        if (module == null) return false;
        for (ModuleSetting<?> setting : module.getSettings()) {
            if (setting instanceof KeySetting ks && ks.isListening()) {
                ks.onKeyInput(input.key());
                module.setKeyCode(ks.getValue());
                return true;
            }
        }
        return false;
    }
    @Override
    public boolean charTyped(CharacterEvent input) {
        if (editingText != null && input.isAllowedChatCharacter()) {
            editingText.setValue(editingText.getValue() + input.codepointAsString());
            return true;
        }
        return false;
    }
    private KeySetting listeningKey() {
        if (module == null) return null;
        for (ModuleSetting<?> setting : module.getSettings()) {
            if (setting instanceof KeySetting ks && ks.isListening()) return ks;
        }
        return null;
    }
    @Override
    public boolean mouseClicked(MouseButtonEvent event, int screenWidth, int screenHeight) {
        KeySetting listening = listeningKey();
        if (listening != null && isOpen() && isVisible()) {
            int mouseX = (int) event.x();
            int mouseY = (int) event.y();
            int wx = getWinX(), wy = getWinY(), ww = getWinWidth(), wh = getWinHeight();
            if (mouseX >= wx && mouseX <= wx + ww && mouseY >= wy && mouseY <= wy + wh) {
                listening.onKeyInput(KeySetting.mouseCode(event.button()));
                module.setKeyCode(listening.getValue());
                return true;
            }
        }
        return super.mouseClicked(event, screenWidth, screenHeight);
    }
    public void onKeyPress(int key) {
        if (module == null) return;
        for (ModuleSetting<?> setting : module.getSettings()) {
            if (setting instanceof KeySetting ks && ks.isListening()) {
                ks.onKeyInput(key);
                module.setKeyCode(ks.getValue());
                return;
            }
        }
    }
}
