package org.superclient.superClient.client.managers;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import org.superclient.superClient.client.modules.Module;
import java.util.ArrayList;
import java.util.List;
public class ModuleManager {
    private static final List<Module> modules = new ArrayList<>();
    private static int modificationCount = 0;
    public static Module register(Module module) {
        if (module == null) return null;
        if (!modules.contains(module)) {
            modules.add(module);
            modificationCount++;
        }
        return module;
    }
    public static void unregister(Module module) {
        if (modules.remove(module)) modificationCount++;
    }
    public static int getModificationCount() {
        return modificationCount;
    }
    public static List<Module> getModules() {
        return modules;
    }
    public static List<Module> getByCategory(Module.Category category) {
        return modules.stream().filter(m -> m.getCategory() == category).toList();
    }
    public static Module get(String name) {
        return modules.stream().filter(m -> m.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }
    public static void onTick() {
        for (Module m : modules) {
            if (m.isEnabled()) m.onTick();
        }
    }
    public static void onRawKeyPress(KeyEvent input) {
        for (Module m : modules) {
            if (m.isEnabled()) m.onRawKeyPress(input);
        }
    }
    public static void onKeyPress(int key) {
        for (Module m : modules) {
            m.onKeyPress(key);
        }
    }
    public static void onMousePress(int button) {
        for (Module m : modules) {
            m.onMousePress(button);
        }
    }
    public static void onHudRender(GuiGraphics graphics, float partialTick) {
        for (Module m : modules) {
            if (m.isEnabled()) m.onHudRender(graphics, partialTick);
        }
    }
}
