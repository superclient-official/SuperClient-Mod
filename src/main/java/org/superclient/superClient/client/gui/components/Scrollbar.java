package org.superclient.superClient.client.gui.components;
import net.minecraft.client.gui.GuiGraphics;
import org.superclient.superClient.client.gui.utils.GuiUtils;
public class Scrollbar extends Component {
    private float scrollOffset = 0f;
    private float maxScroll = 100f;
    private float scrollRatio = 0.5f;
    private int trackColor = 0xFF1a1a2e;
    private int thumbColor = 0xFF3a3a5a;
    private int thumbHoverColor = 0xFF4a4a7a;
    private boolean dragging = false;
    private float dragStartY = 0f;
    private float dragStartOffset = 0f;
    private float hoverProgress = 0f;
    private boolean hovered = false;
    public Scrollbar(int x, int y, int width, int height) {
        super(x, y, width, height);
    }
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (!visible) return;
        hovered = isHovering(mouseX, mouseY);
        hoverProgress += ((hovered || dragging ? 1f : 0f) - hoverProgress) * 0.2f;
        graphics.fill(x, y, x + width, y + height, applyAlpha(trackColor, alpha));
        int thumbHeight = Math.max(16, (int) (height * scrollRatio));
        float fraction = maxScroll > 0 ? scrollOffset / maxScroll : 0;
        int thumbY1 = y + (int) ((height - thumbHeight) * fraction);
        int thumbY2 = thumbY1 + thumbHeight;
        int currentThumbColor = GuiUtils.blendColors(thumbColor, thumbHoverColor, hoverProgress);
        graphics.fill(x, thumbY1, x + width, thumbY2, applyAlpha(currentThumbColor, alpha));
    }
    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (isHovering(mouseX, mouseY) && enabled) {
            dragging = true;
            dragStartY = mouseY;
            dragStartOffset = scrollOffset;
            return true;
        }
        return false;
    }
    @Override
    public boolean mouseDragged(int mouseX, int mouseY, int button) {
        if (dragging && enabled) {
            float delta = mouseY - dragStartY;
            float movable = height - (int) (height * scrollRatio);
            if (movable > 0) {
                scrollOffset = Math.max(0, Math.min(dragStartOffset + delta * (maxScroll / movable), maxScroll));
            }
            return true;
        }
        return false;
    }
    @Override
    public void mouseReleased(int mouseX, int mouseY, int button) {
        dragging = false;
    }
    public float getScrollOffset() { return scrollOffset; }
    public void setScrollOffset(float offset) { this.scrollOffset = Math.max(0, Math.min(offset, maxScroll)); }
    public void setMaxScroll(float maxScroll) { this.maxScroll = maxScroll; }
    public void setScrollRatio(float ratio) { this.scrollRatio = Math.max(0.1f, Math.min(1f, ratio)); }
    public void setTrackColor(int color) { this.trackColor = color; }
    public void setThumbColor(int color) { this.thumbColor = color; }
    public void setThumbHoverColor(int color) { this.thumbHoverColor = color; }
}
