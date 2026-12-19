package org.superclient.superClient.client.managers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
public class ScreenManager {
    public static final String MAIN = "main";
    private static final Map<String, Supplier<? extends Screen>> screens = new LinkedHashMap<>();
    public static void register(String id, Supplier<? extends Screen> factory) {
        if (id == null || factory == null) return;
        screens.put(normalize(id), factory);
    }
    public static void unregister(String id) {
        if (id == null) return;
        screens.remove(normalize(id));
    }
    public static boolean isRegistered(String id) {
        return id != null && screens.containsKey(normalize(id));
    }
    public static Screen create(String id) {
        if (id == null) return null;
        Supplier<? extends Screen> factory = screens.get(normalize(id));
        return factory == null ? null : factory.get();
    }
    public static boolean open(String id) {
        Screen screen = create(id);
        if (screen == null) return false;
        Minecraft.getInstance().setScreen(screen);
        return true;
    }
    private static String normalize(String id) {
        return id.trim().toLowerCase(Locale.ROOT);
    }
}
