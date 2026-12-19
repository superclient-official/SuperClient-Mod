package org.superclient.superClient.client.gui.components;
import net.minecraft.client.gui.GuiGraphics;
import org.superclient.superClient.client.gui.utils.GuiUtils;
public class Panel extends Component {
    private int backgroundColor = 0xFF1a1a2e;
    private int borderColor = 0xFF2a2a4a;
    private int cornerRadius = 6;
    private boolean drawBorder = true;
    public Panel(int x, int y, int width, int height) {
        super(x, y, width, height);
    }
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (!visible) return;
        int bgColor = applyAlpha(backgroundColor, alpha);
        int borderCol = applyAlpha(borderColor, alpha);
        GuiUtils.drawRoundedRect(graphics, x, y, x + width, y + height, cornerRadius, bgColor);
        if (drawBorder) {
            drawBorder(graphics, x, y, x + width, y + height, cornerRadius, borderCol);
        }
    }
    private void drawBorder(GuiGraphics graphics, int x1, int y1, int x2, int y2, int radius, int color) {
        int borderWidth = 1;
        graphics.fill(x1 + radius, y1, x2 - radius, y1 + borderWidth, color);
        graphics.fill(x1 + radius, y2 - borderWidth, x2 - radius, y2, color);
        graphics.fill(x1, y1 + radius, x1 + borderWidth, y2 - radius, color);
        graphics.fill(x2 - borderWidth, y1 + radius, x2, y2 - radius, color);
        for (int i = 0; i < radius; i++) {
            int offset = radius - i;
            graphics.fill(x1 + i, y1 + i, x1 + offset, y1 + offset, color);
            graphics.fill(x2 - offset, y1 + i, x2 - i, y1 + offset, color);
            graphics.fill(x1 + i, y2 - offset, x1 + offset, y2 - i, color);
            graphics.fill(x2 - offset, y2 - offset, x2 - i, y2 - i, color);
        }
    }
    public void setBackgroundColor(int color) { this.backgroundColor = color; }
    public void setBorderColor(int color) { this.borderColor = color; }
    public void setCornerRadius(int radius) { this.cornerRadius = radius; }
    public void setDrawBorder(boolean drawBorder) { this.drawBorder = drawBorder; }
}
