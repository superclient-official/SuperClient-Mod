package org.superclient.superClient.client.gui.utils;
import net.minecraft.client.gui.GuiGraphics;
public class GuiUtils {
    public static int applyAlpha(int color, float alpha) {
        int origA = (color >>> 24) & 0xFF;
        int newA = Math.max(0, Math.min(255, Math.round(origA * alpha)));
        return (newA << 24) | (color & 0x00FFFFFF);
    }
    public static int applyAlpha(int color, int alpha) {
        return applyAlpha(color, alpha / 255f);
    }
    public static int blendColors(int color1, int color2, float progress) {
        int a1 = (color1 >>> 24) & 0xFF, r1 = (color1 >> 16) & 0xFF, g1 = (color1 >> 8) & 0xFF, b1 = color1 & 0xFF;
        int a2 = (color2 >>> 24) & 0xFF, r2 = (color2 >> 16) & 0xFF, g2 = (color2 >> 8) & 0xFF, b2 = color2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * progress);
        int r = (int) (r1 + (r2 - r1) * progress);
        int g = (int) (g1 + (g2 - g1) * progress);
        int b = (int) (b1 + (b2 - b1) * progress);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
    public static void drawRoundedRect(GuiGraphics graphics, int x1, int y1, int x2, int y2, int radius, int color) {
        if (x2 <= x1 || y2 <= y1) return;
        if (radius <= 0) {
            graphics.fill(x1, y1, x2, y2, color);
            return;
        }
        int r = Math.min(radius, Math.min((x2 - x1) / 2, (y2 - y1) / 2));
        graphics.fill(x1 + r, y1, x2 - r, y2, color);
        graphics.fill(x1, y1 + r, x1 + r, y2 - r, color);
        graphics.fill(x2 - r, y1 + r, x2, y2 - r, color);
        for (int i = 0; i < r; i++) {
            int topD = r - 1 - i;
            int topCount = (int) Math.sqrt((double) (r * r - topD * topD)) + 1;
            if (topCount > r) topCount = r;
            int topLeftX = x1 + r - topCount;
            int topRightX = x2 - r + topCount;
            graphics.fill(topLeftX, y1 + i, x1 + r, y1 + i + 1, color);
            graphics.fill(x2 - r, y1 + i, topRightX, y1 + i + 1, color);
            int botCount = (int) Math.sqrt((double) (r * r - i * i)) + 1;
            if (botCount > r) botCount = r;
            int botLeftX = x1 + r - botCount;
            int botRightX = x2 - r + botCount;
            graphics.fill(botLeftX, y2 - r + i, x1 + r, y2 - r + i + 1, color);
            graphics.fill(x2 - r, y2 - r + i, botRightX, y2 - r + i + 1, color);
        }
    }
    public static void drawGradientLine(GuiGraphics graphics, int x, int y, int width, int alpha) {
        drawGradientLine(graphics, x, y, width, 1, alpha);
    }
    public static void drawGradientLine(GuiGraphics graphics, int x, int y, int width, int height, int alpha) {
        if (width <= 0) return;
        int globalAlpha = Math.max(0, Math.min(255, alpha));
        for (int i = 0; i < width; i++) {
            float progress = (float) i / width;
            int color = blendColors(0xFFFF1744, 0xFF4fc3f7, progress);
            color = (globalAlpha << 24) | (color & 0x00FFFFFF);
            graphics.fill(x + i, y, x + i + 1, y + height, color);
        }
    }
    public static boolean isPointInRect(int px, int py, int x, int y, int width, int height) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }
    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
    public static float lerp(float start, float end, float progress) {
        return start + (end - start) * progress;
    }
}
