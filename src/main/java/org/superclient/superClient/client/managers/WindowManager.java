package org.superclient.superClient.client.managers;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.superclient.superClient.client.gui.BaseWindow;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
public class WindowManager {
    private static final Map<String, BaseWindow> windows = new LinkedHashMap<>();
    private static int screenWidth = 0;
    private static int screenHeight = 0;
    public static <T extends BaseWindow> T register(T window) {
        register(window.getId(), window);
        return window;
    }
    public static void register(String id, BaseWindow window) {
        windows.put(id, window);
        if (screenWidth > 0 && screenHeight > 0) {
            window.init(screenWidth, screenHeight);
        }
    }
    public static void unregister(String id) {
        windows.remove(id);
    }
    public static void unregister(BaseWindow window) {
        if (window != null) unregister(window.getId());
    }
    public static BaseWindow get(String id) {
        return windows.get(id);
    }
    public static List<BaseWindow> getWindows() {
        return List.copyOf(windows.values());
    }
    public static void open(String id) {
        BaseWindow w = windows.get(id);
        if (w != null) w.open();
    }
    public static void close(String id) {
        BaseWindow w = windows.get(id);
        if (w != null) w.close();
    }
    public static void toggle(String id) {
        BaseWindow w = windows.get(id);
        if (w != null) w.toggle();
    }
    public static boolean isOpen(String id) {
        BaseWindow w = windows.get(id);
        return w != null && w.isOpen();
    }
    public static void init(int width, int height) {
        screenWidth = width;
        screenHeight = height;
        for (BaseWindow w : windows.values()) {
            w.init(width, height);
        }
    }
    public static void renderAll(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        for (BaseWindow w : windows.values()) {
            if (w.isOpen() || w.isVisible()) {
                w.render(graphics, font, mouseX, mouseY);
            }
        }
    }
    public static boolean mouseClicked(MouseButtonEvent event) {
        List<BaseWindow> reversed = reversed();
        for (BaseWindow w : reversed) {
            if (w.mouseClicked(event, screenWidth, screenHeight)) return true;
        }
        return false;
    }
    public static boolean mouseDragged(MouseButtonEvent event) {
        List<BaseWindow> reversed = reversed();
        for (BaseWindow w : reversed) {
            if (w.mouseDragged(event, screenWidth, screenHeight)) return true;
        }
        return false;
    }
    public static void mouseReleased(MouseButtonEvent event) {
        for (BaseWindow w : windows.values()) {
            w.mouseReleased(event);
        }
    }

    public static boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        List<BaseWindow> reversed = reversed();
        for (BaseWindow w : reversed) {
            if (w.isOpen() && w.isVisible() && w.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) return true;
        }
        return false;
    }

    public static boolean keyPressed(KeyEvent input) {
        List<BaseWindow> reversed = reversed();
        for (BaseWindow w : reversed) {
            if (w.isOpen() && w.isVisible() && w.keyPressed(input)) return true;
        }
        return false;
    }

    public static boolean charTyped(CharacterEvent input) {
        List<BaseWindow> reversed = reversed();
        for (BaseWindow w : reversed) {
            if (w.isOpen() && w.isVisible() && w.charTyped(input)) return true;
        }
        return false;
    }

    public static void cancelInputCapture() {
        for (BaseWindow w : windows.values()) {
            w.cancelInputCapture();
        }
    }
    public static void closeAll() {
        for (BaseWindow w : windows.values()) w.reset();
    }
    private static List<BaseWindow> reversed() {
        List<BaseWindow> list = new ArrayList<>(windows.values());
        java.util.Collections.reverse(list);
        return list;
    }
}
