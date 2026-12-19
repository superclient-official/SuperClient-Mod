package org.superclient.superClient.client.gui.components;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import java.util.ArrayList;
import java.util.List;
public class UIManager {
    private final List<Component> components = new ArrayList<>();
    private int screenWidth;
    private int screenHeight;
    public UIManager(int screenWidth, int screenHeight) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
    }
    public void addComponent(Component component) {
        components.add(component);
    }
    public void removeComponent(Component component) {
        components.remove(component);
    }
    public void clear() {
        components.clear();
    }
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        for (Component component : components) {
            component.render(graphics, mouseX, mouseY, delta);
        }
    }
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        for (int i = components.size() - 1; i >= 0; i--) {
            Component component = components.get(i);
            if (component.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        return false;
    }
    public boolean mouseDragged(int mouseX, int mouseY, int button) {
        for (Component component : components) {
            if (component.mouseDragged(mouseX, mouseY, button)) {
                return true;
            }
        }
        return false;
    }
    public void mouseReleased(int mouseX, int mouseY, int button) {
        for (Component component : components) {
            component.mouseReleased(mouseX, mouseY, button);
        }
    }
    public void updateScreenSize(int screenWidth, int screenHeight) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
    }
    public List<Component> getComponents() {
        return new ArrayList<>(components);
    }
    public int getScreenWidth() {
        return screenWidth;
    }
    public int getScreenHeight() {
        return screenHeight;
    }
}
