package org.superclient.superClient.client.gui.components;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.superclient.superClient.client.gui.utils.GuiUtils;
public abstract class Component {
    protected int x, y, width, height;
    protected float alpha = 1f;
    protected boolean visible = true;
    protected boolean enabled = true;
    public Component(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }
    public abstract void render(GuiGraphics graphics, int mouseX, int mouseY, float delta);
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        return isHovering(mouseX, mouseY) && enabled;
    }
    public boolean mouseDragged(int mouseX, int mouseY, int button) {
        return false;
    }
    public void mouseReleased(int mouseX, int mouseY, int button) {}
    public boolean isHovering(int mouseX, int mouseY) {
        return visible && enabled &&
               mouseX >= x && mouseX <= x + width &&
               mouseY >= y && mouseY <= y + height;
    }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public float getAlpha() { return alpha; }
    public boolean isVisible() { return visible; }
    public boolean isEnabled() { return enabled; }
    public void setX(int x) { this.x = x; }
    public void setY(int y) { this.y = y; }
    public void setWidth(int width) { this.width = width; }
    public void setHeight(int height) { this.height = height; }
    public void setAlpha(float alpha) { this.alpha = Math.max(0f, Math.min(1f, alpha)); }
    public void setVisible(boolean visible) { this.visible = visible; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    protected int applyAlpha(int color, float alpha) {
        return GuiUtils.applyAlpha(color, alpha);
    }
}
