package org.superclient.superClient.client.gui.components;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
public class Label extends Component {
    private String text;
    private int color = 0xFFFFFFFF;
    private boolean centered = false;
    private boolean shadow = false;
    public Label(int x, int y, String text) {
        super(x, y, 0, 0);
        this.text = text;
    }
    public Label(int x, int y, int width, int height, String text) {
        super(x, y, width, height);
        this.text = text;
    }
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (!visible) return;
        int textColor = applyAlpha(color, alpha);
        Font font = Minecraft.getInstance().font;
        int textX = x;
        int textY = y;
        if (centered && width > 0) {
            textX = x + (width - font.width(text)) / 2;
        }
        if (width > 0 && height > 0) {
            textY = y + (height - font.lineHeight) / 2;
        }
        graphics.drawString(font, text, textX, textY, textColor, shadow);
    }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public void setColor(int color) { this.color = color; }
    public void setCentered(boolean centered) { this.centered = centered; }
    public void setShadow(boolean shadow) { this.shadow = shadow; }
}
