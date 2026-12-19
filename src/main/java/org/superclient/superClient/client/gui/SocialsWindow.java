package org.superclient.superClient.client.gui;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Util;
import org.superclient.superClient.client.gui.components.Button;
import org.superclient.superClient.client.gui.components.UIManager;
public class SocialsWindow extends BaseWindow {
    private static final String[] LABELS = {
            "Discord",
            "GitHub",
            "Website",
            "Docs"
    };
    private static final String[] URLS = {
            "https://discord.gg/superclient",
            "https://github.com/superclient-official",
            "https://superclient.org",
            "https://superclient.org/docs"
    };
    private static final int PADDING_X = 10;
    private static final int PADDING_TOP = 8;
    private static final int PADDING_BOTTOM = 8;
    private static final int BUTTON_GAP = 6;
    private static final int MIN_BUTTON_HEIGHT = 14;
    private static final int MAX_BUTTON_HEIGHT = 36;
    private UIManager uiManager;
    private int uiWidth, uiHeight;
    private int buttonStartY;
    private int buttonHeight;
    private int buttonWidth;
    public SocialsWindow() {
        super(
                "socials",
                220,
                160,
                180,
                120,
                true,
                false
        );
    }
    @Override
    public String getTitle() {
        return "Socials";
    }
    private void rebuildUi(int ww, int wh) {
        if (uiManager == null) {
            uiManager = new UIManager(ww, wh);
            for (String label : LABELS) {
                uiManager.addComponent(new Button(0, 0, 1, 1, label));
            }
        } else {
            uiManager.updateScreenSize(ww, wh);
        }
        int areaH = wh - topBarHeight - PADDING_TOP - PADDING_BOTTOM;
        int count = LABELS.length;
        buttonHeight = (areaH - BUTTON_GAP * (count - 1)) / count;
        buttonHeight = Math.max(MIN_BUTTON_HEIGHT, Math.min(MAX_BUTTON_HEIGHT, buttonHeight));
        buttonWidth = Math.max(1, ww - PADDING_X * 2);
        int totalH = count * buttonHeight + (count - 1) * BUTTON_GAP;
        buttonStartY = topBarHeight + PADDING_TOP + Math.max(0, (areaH - totalH) / 2);
        var components = uiManager.getComponents();
        for (int i = 0; i < count && i < components.size(); i++) {
            var button = components.get(i);
            button.setX(PADDING_X);
            button.setY(buttonStartY + i * (buttonHeight + BUTTON_GAP));
            button.setWidth(buttonWidth);
            button.setHeight(buttonHeight);
        }
        uiWidth = ww;
        uiHeight = wh;
    }
    @Override
    protected void renderContent(
            GuiGraphics graphics,
            Font font,
            int mouseX,
            int mouseY,
            int wx,
            int wy,
            int ww,
            int wh,
            int alpha
    ) {
        if (uiManager == null || uiWidth != ww || uiHeight != wh) {
            rebuildUi(ww, wh);
        }
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(wx, wy);
        uiManager.render(graphics, mouseX - wx, mouseY - wy, 0f);
        pose.popMatrix();
    }
    @Override
    protected boolean onContentMouseClicked(int mouseX, int mouseY, int button, int wx, int wy, int ww, int wh) {
        if (uiManager == null) return false;
        int relativeX = mouseX - wx;
        int relativeY = mouseY - wy;
        if (uiManager.mouseClicked(relativeX, relativeY, 0)) {
            if (relativeX >= PADDING_X && relativeX <= PADDING_X + buttonWidth) {
                for (int i = 0; i < LABELS.length; i++) {
                    int btnY = buttonStartY + i * (buttonHeight + BUTTON_GAP);
                    if (relativeY >= btnY && relativeY <= btnY + buttonHeight) {
                        Util.getPlatform().openUri(URLS[i]);
                        break;
                    }
                }
            }
            return true;
        }
        return false;
    }
}
