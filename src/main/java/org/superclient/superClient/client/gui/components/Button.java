package org.superclient.superClient.client.gui.components;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.superclient.superClient.client.gui.utils.GuiUtils;
public class Button extends Component {
    private String text;
    private int normalColor = 0xFF141433;
    private int hoverColor = 0xFF212157;
    private int textColor = 0xFFE8F4FF;
    private int borderColor = 0xFF2E2E6E;
    private int hoverBorderColor = 0xFF4fc3f7;
    private int cornerRadius = 5;
    private float hoverProgress = 0f;
    private boolean hovered = false;
    public Button(int x, int y, int width, int height, String text) {
        super(x, y, width, height);
        this.text = text;
    }
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (!visible) return;
        hovered = isHovering(mouseX, mouseY);
        hoverProgress += ((hovered ? 1f : 0f) - hoverProgress) * 0.2f;
        int currentFill = GuiUtils.blendColors(normalColor, hoverColor, hoverProgress);
        int currentBorder = GuiUtils.blendColors(borderColor, hoverBorderColor, hoverProgress);
        currentFill = applyAlpha(currentFill, alpha);
        currentBorder = applyAlpha(currentBorder, alpha);
        GuiUtils.drawRoundedRect(graphics, x, y, x + width, y + height, cornerRadius, currentBorder);
        GuiUtils.drawRoundedRect(graphics, x + 1, y + 1, x + width - 1, y + height - 1, Math.max(0, cornerRadius - 1), currentFill);
        Font font = Minecraft.getInstance().font;
        int textWidth = font.width(text);
        int textX = x + (width - textWidth) / 2;
        int textY = y + (height - font.lineHeight) / 2;
        int currentText = GuiUtils.blendColors(0xFFB8C7E0, textColor, hoverProgress);
        graphics.drawString(font, text, textX, textY, applyAlpha(currentText, alpha), false);
    }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public void setNormalColor(int color) { this.normalColor = color; }
    public void setHoverColor(int color) { this.hoverColor = color; }
    public void setTextColor(int color) { this.textColor = color; }
    public void setBorderColor(int color) { this.borderColor = color; }
    public void setHoverBorderColor(int color) { this.hoverBorderColor = color; }
    public void setCornerRadius(int radius) { this.cornerRadius = radius; }
}
