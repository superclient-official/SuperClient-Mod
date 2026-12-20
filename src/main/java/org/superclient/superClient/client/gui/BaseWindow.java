package org.superclient.superClient.client.gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.superclient.superClient.client.gui.utils.GuiUtils;
import org.superclient.superClient.client.managers.WindowManager;
public abstract class BaseWindow {
    private final String id;
    private int winX;
    private int winY;
    private int winWidth;
    private int winHeight;
    private float renderX;
    private float renderY;
    private float renderWidth;
    private float renderHeight;
    private final int minWidth;
    private final int minHeight;
    private final boolean resizable;
    private final boolean showLogo;
    protected final int topBarHeight = 24;
    private boolean open = false;
    private float animation = 0f;
    private boolean dragging = false;
    private int dragOffsetX, dragOffsetY;
    private boolean resizing = false;
    private int resizeStartMouseX, resizeStartMouseY;
    private int resizeStartWidth, resizeStartHeight;
    private float resizeHandleHover = 0f;
    private float closeButtonHover = 0f;
    private float logoHover = 0f;
    private float glowPhase = 0f;
    private float logoFloatPhase = 0f;
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("super-client", "textures/gui/logo.png");
    private static final int LOGO_SIZE = 16;
    private static final int COLOR_BACKGROUND = 0xD9050510;
    private static final int COLOR_TOPBAR = 0xFF0D0D2E;
    private static final int COLOR_TOPBAR_BORDER = 0xFF1a1aff;
    private static final int COLOR_TITLE = 0xFF4fc3f7;
    private static final int COLOR_CLOSE_NORMAL = 0xFFcc0000;
    private static final int COLOR_CLOSE_HOVER = 0xFFff1744;
    private static final int COLOR_BORDER_OUTER = 0xFF1a1aff;
    private static final int COLOR_RESIZE_HANDLE = 0xFF4fc3f7;
    protected BaseWindow(String id, int startWidth, int startHeight, int minWidth, int minHeight, boolean resizable, boolean showLogo) {
        this.id = id;
        this.winWidth = startWidth;
        this.winHeight = startHeight;
        this.minWidth = minWidth;
        this.minHeight = minHeight;
        this.resizable = resizable;
        this.showLogo = showLogo;
    }
    public void init(int screenWidth, int screenHeight) {
        winX = (screenWidth - winWidth) / 2;
        winY = (screenHeight - winHeight) / 2;
        renderX = winX;
        renderY = winY;
        renderWidth = winWidth;
        renderHeight = winHeight;
        onInit(screenWidth, screenHeight);
    }
    protected void onInit(int screenWidth, int screenHeight) {}
    public void open() { open = true; }
    public void close() { open = false; }
    public void toggle() { open = !open; }
    public boolean isOpen() { return open; }
    public boolean isVisible() { return animation > 0.01f; }
    public void reset() {
        open = false;
        animation = 0f;
        dragging = false;
        resizing = false;
    }
    public String getId() { return id; }
    public abstract String getTitle();
    public void render(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        glowPhase += 0.045f;
        logoFloatPhase += 0.025f;
        animation += ((open ? 1f : 0f) - animation) * 0.25f;
        renderX += (winX - renderX) * 0.18f;
        renderY += (winY - renderY) * 0.18f;
        renderWidth += (winWidth - renderWidth) * 0.18f;
        renderHeight += (winHeight - renderHeight) * 0.18f;
        if (animation < 0.01f) return;
        float scale = dragging ? 1f : 0.85f + animation * 0.15f;
        int alpha = (int) (animation * 245);
        int wx = (int) renderX;
        int wy = (int) renderY;
        int ww = (int) renderWidth;
        int wh = (int) renderHeight;
        float pivX = wx + ww / 2f;
        float pivY = wy + wh / 2f;
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(pivX, pivY);
        pose.scale(scale, scale);
        pose.translate(-pivX, -pivY);
        float gi = (float) (Math.sin(glowPhase) * 0.5 + 0.5);
        int glowA = (int) (50 + gi * 90);
        int glowCol = (glowA << 24) | 0x001a1aff;
        GuiUtils.drawRoundedRect(graphics, wx - 2, wy - 2, wx + ww + 2, wy + wh + 2, 9, glowCol);
        GuiUtils.drawRoundedRect(graphics, wx - 1, wy - 1, wx + ww + 1, wy + wh + 1, 9, GuiUtils.applyAlpha(COLOR_BORDER_OUTER, alpha));
        GuiUtils.drawRoundedRect(graphics, wx, wy, wx + ww, wy + wh, 8, GuiUtils.applyAlpha(COLOR_BACKGROUND, alpha));
        GuiUtils.drawRoundedRect(graphics, wx, wy, wx + ww, wy + topBarHeight, 8, GuiUtils.applyAlpha(COLOR_TOPBAR, alpha));
        graphics.fill(wx, wy + topBarHeight - 4, wx + ww, wy + topBarHeight, GuiUtils.applyAlpha(COLOR_TOPBAR, alpha));
        graphics.fill(wx, wy + topBarHeight, wx + ww, wy + topBarHeight + 1, GuiUtils.applyAlpha(COLOR_TOPBAR_BORDER, alpha));
        int titleX = wx + 6;
        if (showLogo) {
            boolean hoveringLogo = mouseX >= wx + 3 && mouseX <= wx + 3 + LOGO_SIZE + 2
                    && mouseY >= wy + 3 && mouseY <= wy + 3 + LOGO_SIZE;
            logoHover += ((hoveringLogo ? 1f : 0f) - logoHover) * 0.15f;
            float floatOff = (float) (Math.sin(logoFloatPhase) * 1.2f);
            float logoScale = 1f + logoHover * 0.12f;
            float logoX = wx + 5;
            float logoY = wy + 4 + floatOff;
            float logoCX = logoX + LOGO_SIZE / 2f;
            float logoCY = logoY + LOGO_SIZE / 2f;
            pose.pushMatrix();
            pose.translate(logoCX, logoCY);
            pose.scale(logoScale, logoScale);
            pose.translate(-logoCX, -logoCY);
            graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO, (int) logoX, (int) logoY, 0, 0, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE);
            pose.popMatrix();
            titleX = wx + 6 + LOGO_SIZE + 4;
        }
        graphics.drawString(font, getTitle(), titleX, wy + 8, GuiUtils.applyAlpha(COLOR_TITLE, alpha), false);
        boolean hoveringClose = isHoveringClose(mouseX, mouseY, wx, wy, ww);
        closeButtonHover += ((hoveringClose ? 1f : 0f) - closeButtonHover) * 0.15f;
        int closeBg = GuiUtils.blendColors(COLOR_CLOSE_NORMAL, COLOR_CLOSE_HOVER, closeButtonHover);
        int cX1 = wx + ww - 22;
        int cX2 = wx + ww - 3;
        int cY1 = wy + 3;
        int cY2 = wy + topBarHeight - 3;
        GuiUtils.drawRoundedRect(graphics, cX1, cY1, cX2, cY2, 4, GuiUtils.applyAlpha(closeBg, alpha));
        graphics.drawString(font, "×", (cX1 + cX2) / 2 - 2, (cY1 + cY2) / 2 - 4, 0xFFFFFFFF, false);
        renderContent(graphics, font, mouseX, mouseY, wx, wy, ww, wh, alpha);
        if (resizable) {
            boolean hoveringResize = isHoveringResizeHandle(mouseX, mouseY, wx, wy, ww, wh);
            resizeHandleHover += ((hoveringResize || resizing ? 1f : 0f) - resizeHandleHover) * 0.15f;
            drawResizeHandle(graphics, wx + ww - 14, wy + wh - 14, resizeHandleHover, alpha);
        }
        pose.popMatrix();
    }
    protected abstract void renderContent(GuiGraphics graphics, Font font, int mouseX, int mouseY, int wx, int wy, int ww, int wh, int alpha);
    public boolean mouseClicked(MouseButtonEvent event, int screenWidth, int screenHeight) {
        if (!open || !isVisible()) return false;
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        int wx = (int) renderX, wy = (int) renderY, ww = (int) renderWidth, wh = (int) renderHeight;
        if (isHoveringClose(mouseX, mouseY, wx, wy, ww)) {
            close();
            return true;
        }
        if (resizable && isHoveringResizeHandle(mouseX, mouseY, wx, wy, ww, wh)) {
            resizing = true;
            resizeStartMouseX = mouseX;
            resizeStartMouseY = mouseY;
            resizeStartWidth = winWidth;
            resizeStartHeight = winHeight;
            return true;
        }
        if (mouseX >= wx && mouseX <= wx + ww - 20 && mouseY >= wy && mouseY <= wy + topBarHeight) {
            dragging = true;
            dragOffsetX = mouseX - winX;
            dragOffsetY = mouseY - winY;
            return true;
        }
        if (onContentMouseClicked(mouseX, mouseY, event.button(), wx, wy, ww, wh)) return true;
        if (mouseX >= wx && mouseX <= wx + ww && mouseY >= wy && mouseY <= wy + wh) return true;
        return false;
    }
    protected boolean onContentMouseClicked(int mouseX, int mouseY, int button, int wx, int wy, int ww, int wh) {
        return false;
    }
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return false;
    }
    public boolean keyPressed(KeyEvent input) {
        return false;
    }
    public boolean charTyped(CharacterEvent input) {
        return false;
    }
    public void cancelInputCapture() {
    }
    public boolean mouseDragged(MouseButtonEvent event, int screenWidth, int screenHeight) {
        if (!open) return false;
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        if (resizing) {
            int nW = Math.max(minWidth, resizeStartWidth + (mouseX - resizeStartMouseX));
            int nH = Math.max(minHeight, resizeStartHeight + (mouseY - resizeStartMouseY));
            winWidth = Math.min(nW, screenWidth - winX);
            winHeight = Math.min(nH, screenHeight - winY);
            return true;
        }
        if (dragging) {
            winX = Math.max(0, Math.min(mouseX - dragOffsetX, screenWidth - winWidth));
            winY = Math.max(0, Math.min(mouseY - dragOffsetY, screenHeight - winHeight));
            return true;
        }
        return onContentMouseDragged(mouseX, mouseY, screenWidth, screenHeight);
    }
    protected boolean onContentMouseDragged(int mouseX, int mouseY, int screenWidth, int screenHeight) {
        return false;
    }
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        resizing = false;
        onContentMouseReleased();
        return false;
    }
    protected void onContentMouseReleased() {}
    private boolean isHoveringClose(int mx, int my, int wx, int wy, int ww) {
        return mx >= wx + ww - 22 && mx <= wx + ww - 3 && my >= wy + 3 && my <= wy + topBarHeight - 3;
    }
    private boolean isHoveringResizeHandle(int mx, int my, int wx, int wy, int ww, int wh) {
        return mx >= wx + ww - 14 && mx <= wx + ww && my >= wy + wh - 14 && my <= wy + wh;
    }
    protected boolean isHovered(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
    private void drawResizeHandle(GuiGraphics graphics, int x, int y, float hover, int alpha) {
        int bA = (int) ((80 + hover * 175) * (alpha / 255f));
        int color = (bA << 24) | (COLOR_RESIZE_HANDLE & 0x00FFFFFF);
        for (int i = 0; i < 3; i++) {
            int d = i * 4;
            graphics.fill(x + d, y + 10, x + d + 2, y + 12, color);
            graphics.fill(x + 10, y + d, x + 12, y + d + 2, color);
        }
        for (int i = 0; i < 3; i++) {
            graphics.fill(x + 10 - i * 4, y + 10, x + 12 - i * 4, y + 12, color);
        }
    }
    protected int getWinX() { return winX; }
    protected int getWinY() { return winY; }
    protected int getWinWidth() { return winWidth; }
    protected int getWinHeight() { return winHeight; }
    protected float getGlowPhase() { return glowPhase; }
}
