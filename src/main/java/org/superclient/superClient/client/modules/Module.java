package org.superclient.superClient.client.modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.superclient.superClient.client.modules.settings.KeySetting;
import org.superclient.superClient.client.modules.settings.ModuleSetting;
import org.superclient.superClient.client.util.Debug;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
public abstract class Module {
    protected final Minecraft mc = Minecraft.getInstance();
    private final String name;
    private final String description;
    private final Category category;
    private boolean enabled = false;
    private int keyCode = GLFW.GLFW_KEY_UNKNOWN;
    private final List<ModuleSetting <?>> settings = new ArrayList<>();
    private final KeySetting keybind;
    public static final class Category {
        private static final List<Category> REGISTRY = new ArrayList<>();
        private static int modificationCount = 0;
        public static final Category MOVEMENT = register("movement", "Movement", "\u26A1");
        public static final Category COMBAT = register("combat", "Combat", "\u2694");
        public static final Category VISUAL = register("visual", "Visual", "\uD83D\uDEE1");
        public static final Category UTILITY = register("utility", "Utility", "\u2B50");
        private final String name;
        private final String displayName;
        private final String icon;
        private final int ordinal;
        private Category(String name, String displayName, String icon, int ordinal) {
            this.name = name;
            this.displayName = displayName;
            this.icon = icon;
            this.ordinal = ordinal;
        }
        public static Category register(String name, String icon) {
            return register(name, toDisplayName(name), icon);
        }
        public static Category register(String name, String displayName, String icon) {
            String id = name.toLowerCase(Locale.ROOT);
            for (Category existing : REGISTRY) {
                if (existing.name.equals(id)) {
                    throw new IllegalArgumentException("Category already registered: " + id);
                }
            }
            Category category = new Category(id, displayName, icon == null ? "" : icon, REGISTRY.size());
            REGISTRY.add(category);
            modificationCount++;
            return category;
        }
        private static String toDisplayName(String name) {
            if (name == null || name.isEmpty()) return "";
            String lower = name.toLowerCase(Locale.ROOT);
            return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
        }
        public static List<Category> values() {
            return Collections.unmodifiableList(REGISTRY);
        }
        public static Category get(String name) {
            if (name == null) return null;
            String id = name.toLowerCase(Locale.ROOT);
            for (Category category : REGISTRY) {
                if (category.name.equals(id)) return category;
            }
            return null;
        }
        public static int getModificationCount() {
            return modificationCount;
        }
        public String getName() { return name; }
        public String getDisplayName() { return displayName; }
        public String getIcon() { return icon; }
        public int ordinal() { return ordinal; }
        @Override
        public String toString() {
            return displayName;
        }
    }
    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.keybind = register(new KeySetting("Keybind", "Toggle key"));
        this.keybind.onChange(this::setKeyCode);
    }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public boolean isEnabled() { return enabled; }
    public int getKeyCode() { return keyCode; }
    public void setKeyCode(int keyCode) { this.keyCode = keyCode; }
    public List<ModuleSetting<?>> getSettings() { return settings; }
    public void setEnabled(boolean value) {
        if (this.enabled == value) return;
        this.enabled = value;
        Debug.log("Module '{}' {}", name, value ? "enabled" : "disabled");
        if (value) onEnable(); else onDisable();
        org.superclient.superClient.client.managers.NotificationManager.onModuleToggled(name, value);
    }
    public void toggle() { setEnabled(!enabled); }
    public void onKeyPress(int key) {
        if (keybind.isListening()) {
            keybind.onKeyInput(key);
            setKeyCode(keybind.getValue());
            Debug.log("Module '{}' keybind set to {}", name, key);
            return;
        }
        if (keyCode != GLFW.GLFW_KEY_UNKNOWN && key == keyCode) toggle();
    }
    public void onMousePress(int button) {
        int code = KeySetting.mouseCode(button);
        if (keybind.isListening()) {
            keybind.onKeyInput(code);
            setKeyCode(keybind.getValue());
            Debug.log("Module '{}' keybind set to {}", name, code);
            return;
        }
        if (keyCode == code) toggle();
    }
    protected <T extends ModuleSetting<?>> T register(T setting) {
        settings.add(setting);
        return setting;
    }
    protected void onEnable() {}
    protected void onDisable() {}
    public void onTick() {}
    /** Called for raw key presses while no screen is open (enabled modules only). */
    public void onRawKeyPress(KeyEvent input) {}
    public void onHudRender(GuiGraphics graphics, float partialTick) {}
}
