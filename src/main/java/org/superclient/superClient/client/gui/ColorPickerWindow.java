package org.superclient.superClient.client.gui;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.superclient.superClient.client.gui.utils.GuiUtils;
import org.superclient.superClient.client.modules.settings.ColorSetting;
public class ColorPickerWindow extends BaseWindow {
    private ColorSetting setting = null;
    private static final int PADDING = 10;
    private static final int CHANNEL_H = 20;
    private static final int PRESET_COLS = 8;
    private static final int PRESET_H = 16;
    private static final int[] PRESETS = {
            0xFFFFFFFF, 0xFF000000, 0xFFFF1744, 0xFFFF9100,
            0xFFFFEA00, 0xFF00E676, 0xFF00FFFF, 0xFF2979FF,
            0xFFAA00FF, 0xFFFF80AB, 0xFF8A93AD, 0xFF4fc3f7
    };
    private int activeChannel = -1;
    private static final int COLOR_TRACK_BG = 0x44FFFFFF;
    private static final int COLOR_TRACK_FG = 0xFF1a1aff;
    private static final int COLOR_TRACK_FILL = 0xFF4fc3f7;
    private static final int COLOR_VALUE = 0xFF4fc3f7;
    public ColorPickerWindow() {
        super("color_picker", 250, 240, 210, 200, false, false);
    }
    public void openFor(ColorSetting setting) {
        this.setting = setting;
        this.activeChannel = -1;
        open();
    }
    @Override
    public String getTitle() {
        return setting != null ? setting.getName() : "Color Picker";
    }
    private int previewTop(int wy) { return wy + topBarHeight + 8; }
    private int previewHeight() { return 34; }
    private int channelsTop(int wy) { return previewTop(wy) + previewHeight() + 8; }
    private int presetsTop(int wy) { return channelsTop(wy) + 4 * CHANNEL_H + 10; }
    private int trackX1(int wx) { return wx + PADDING + 18; }
    private int trackX2(int wx, int ww) { return wx + ww - PADDING - 36; }
    @Override
    protected void renderContent(GuiGraphics graphics, Font font, int mouseX, int mouseY, int wx, int wy, int ww, int wh, int alpha) {
        if (setting == null) return;
        int pX1 = wx + PADDING;
        int pX2 = wx + ww - PADDING;
        int pY1 = previewTop(wy);
        int pY2 = pY1 + previewHeight();
        GuiUtils.drawRoundedRect(graphics, pX1, pY1, pX2, pY2, 4, GuiUtils.applyAlpha(setting.getValue(), alpha));
        graphics.drawString(font, setting.getDisplayValue(), pX2 - font.width(setting.getDisplayValue()) - 4,
                pY2 - font.lineHeight - 3, 0xFFFFFFFF, true);
        String[] labels = {"R", "G", "B", "A"};
        int[] values = {setting.getRed(), setting.getGreen(), setting.getBlue(), setting.getAlpha()};
        int tx1 = trackX1(wx);
        int tx2 = trackX2(wx, ww);
        for (int i = 0; i < 4; i++) {
            int rY1 = channelsTop(wy) + i * CHANNEL_H;
            int midY = rY1 + CHANNEL_H / 2;
            int labelColor = i == 0 ? 0xFFFF5555 : i == 1 ? 0xFF55FF55 : i == 2 ? 0xFF5599FF : 0xFFCCCCCC;
            graphics.drawString(font, labels[i], pX1, rY1 + (CHANNEL_H - font.lineHeight) / 2,
                    GuiUtils.applyAlpha(labelColor, alpha), false);
            graphics.fill(tx1, midY - 3, tx2, midY + 3, GuiUtils.applyAlpha(COLOR_TRACK_BG, alpha));
            int fillX = tx1 + (int) ((tx2 - tx1) * (values[i] / 255f));
            graphics.fill(tx1, midY - 3, fillX, midY + 3, GuiUtils.applyAlpha(COLOR_TRACK_FILL, alpha));
            graphics.fill(fillX - 2, midY - 5, fillX + 2, midY + 5, GuiUtils.applyAlpha(0xFFFFFFFF, alpha));
            String val = String.valueOf(values[i]);
            graphics.drawString(font, val, wx + ww - PADDING - font.width(val), rY1 + (CHANNEL_H - font.lineHeight) / 2,
                    GuiUtils.applyAlpha(COLOR_VALUE, alpha), false);
        }
        int gridX = pX1;
        int gridW = pX2 - pX1;
        int cellW = Math.max(1, gridW / PRESET_COLS);
        int top = presetsTop(wy);
        for (int i = 0; i < PRESETS.length; i++) {
            int col = i % PRESET_COLS;
            int row = i / PRESET_COLS;
            int sx1 = gridX + col * cellW + 2;
            int sy1 = top + row * (PRESET_H + 4);
            int sx2 = gridX + (col + 1) * cellW - 2;
            int sy2 = sy1 + PRESET_H;
            GuiUtils.drawRoundedRect(graphics, sx1, sy1, sx2, sy2, 3, GuiUtils.applyAlpha(PRESETS[i], alpha));
            if (PRESETS[i] == setting.getValue()) {
                graphics.fill(sx1, sy1, sx2, sy1 + 1, GuiUtils.applyAlpha(0xFFFFFFFF, alpha));
                graphics.fill(sx1, sy2 - 1, sx2, sy2, GuiUtils.applyAlpha(0xFFFFFFFF, alpha));
                graphics.fill(sx1, sy1, sx1 + 1, sy2, GuiUtils.applyAlpha(0xFFFFFFFF, alpha));
                graphics.fill(sx2 - 1, sy1, sx2, sy2, GuiUtils.applyAlpha(0xFFFFFFFF, alpha));
            }
        }
    }
    @Override
    protected boolean onContentMouseClicked(int mouseX, int mouseY, int button, int wx, int wy, int ww, int wh) {
        if (setting == null) return false;
        int tx1 = trackX1(wx);
        int tx2 = trackX2(wx, ww);
        for (int i = 0; i < 4; i++) {
            int rY1 = channelsTop(wy) + i * CHANNEL_H;
            if (mouseY >= rY1 && mouseY <= rY1 + CHANNEL_H && mouseX >= wx + PADDING && mouseX <= wx + ww - PADDING) {
                activeChannel = i;
                applyChannelFromMouse(i, mouseX, tx1, tx2);
                return true;
            }
        }
        int pX1 = wx + PADDING;
        int pX2 = wx + ww - PADDING;
        int gridW = pX2 - pX1;
        int cellW = Math.max(1, gridW / PRESET_COLS);
        int top = presetsTop(wy);
        for (int i = 0; i < PRESETS.length; i++) {
            int col = i % PRESET_COLS;
            int row = i / PRESET_COLS;
            int sx1 = pX1 + col * cellW;
            int sy1 = top + row * (PRESET_H + 4);
            int sx2 = pX1 + (col + 1) * cellW;
            int sy2 = sy1 + PRESET_H;
            if (mouseX >= sx1 && mouseX <= sx2 && mouseY >= sy1 && mouseY <= sy2) {
                setting.setValue(PRESETS[i]);
                return true;
            }
        }
        return false;
    }
    @Override
    protected boolean onContentMouseDragged(int mouseX, int mouseY, int screenWidth, int screenHeight) {
        if (activeChannel >= 0 && setting != null) {
            int wx = getWinX();
            int ww = getWinWidth();
            applyChannelFromMouse(activeChannel, mouseX, trackX1(wx), trackX2(wx, ww));
            return true;
        }
        return false;
    }
    private void applyChannelFromMouse(int channel, int mouseX, int tx1, int tx2) {
        float pct = Math.max(0f, Math.min(1f, (float) (mouseX - tx1) / (tx2 - tx1)));
        int value = Math.round(pct * 255f);
        switch (channel) {
            case 0 -> setting.setRed(value);
            case 1 -> setting.setGreen(value);
            case 2 -> setting.setBlue(value);
            case 3 -> setting.setAlpha(value);
        }
    }
    @Override
    protected void onContentMouseReleased() {
        activeChannel = -1;
    }
}
