package org.superclient.superClient.client.api;
import net.minecraft.client.gui.screens.Screen;
import org.superclient.superClient.client.SuperClientClient;
import org.superclient.superClient.client.gui.BaseWindow;
import org.superclient.superClient.client.managers.CommandManager;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.managers.ScreenManager;
import org.superclient.superClient.client.managers.WindowManager;
import org.superclient.superClient.client.modules.Module;
import java.util.List;
import java.util.function.Supplier;
public final class SuperClientAPI {
    private static final SuperClientAPI INSTANCE = new SuperClientAPI();
    private SuperClientAPI() {}
    public static SuperClientAPI get() {
        return INSTANCE;
    }
    public Module.Category registerCategory(String id, String icon) {
        return Module.Category.register(id, icon);
    }
    public Module.Category registerCategory(String id, String displayName, String icon) {
        return Module.Category.register(id, displayName, icon);
    }
    public Module.Category getCategory(String id) {
        return Module.Category.get(id);
    }
    public List<Module.Category> getCategories() {
        return Module.Category.values();
    }
    public Module registerModule(Module module) {
        return ModuleManager.register(module);
    }
    public void unregisterModule(Module module) {
        ModuleManager.unregister(module);
    }
    public List<Module> getModules() {
        return ModuleManager.getModules();
    }
    public List<Module> getModules(Module.Category category) {
        return ModuleManager.getByCategory(category);
    }
    public Module getModule(String name) {
        return ModuleManager.get(name);
    }
    public <T extends BaseWindow> T registerWindow(T window) {
        WindowManager.register(window.getId(), window);
        return window;
    }
    public void unregisterWindow(BaseWindow window) {
        WindowManager.unregister(window);
    }
    public void unregisterWindow(String id) {
        WindowManager.unregister(id);
    }
    public BaseWindow getWindow(String id) {
        return WindowManager.get(id);
    }
    public void openWindow(String id) {
        WindowManager.open(id);
    }
    public void closeWindow(String id) {
        WindowManager.close(id);
    }
    public void toggleWindow(String id) {
        WindowManager.toggle(id);
    }
    public boolean isWindowOpen(String id) {
        return WindowManager.isOpen(id);
    }
    public List<BaseWindow> getWindows() {
        return WindowManager.getWindows();
    }
    public void registerScreen(String id, Supplier<? extends Screen> factory) {
        ScreenManager.register(id, factory);
    }
    public void unregisterScreen(String id) {
        ScreenManager.unregister(id);
    }
    public Screen createScreen(String id) {
        return ScreenManager.create(id);
    }
    public boolean openScreen(String id) {
        return ScreenManager.open(id);
    }
    public void openMainScreen() {
        ScreenManager.open(ScreenManager.MAIN);
    }
    /**
     * Registers a client-side chat command for {@code /superclient <name> [args...]}.
     * Throws {@link IllegalArgumentException} when the name or an alias is already taken.
     */
    public SuperClientCommand registerCommand(SuperClientCommand command) {
        return CommandManager.register(command);
    }
    /** Shorthand for registering a command with just a name, description and executor. */
    public SuperClientCommand registerCommand(String name, String description, CommandExecutor executor) {
        return CommandManager.register(SuperClientCommand.of(name, description, executor));
    }
    /** Removes a command by name or alias. Returns true when a command was removed. */
    public boolean unregisterCommand(String nameOrAlias) {
        return CommandManager.unregister(nameOrAlias);
    }
    /** Finds a registered command by name or alias (case-insensitive), or null. */
    public SuperClientCommand getCommand(String nameOrAlias) {
        return CommandManager.find(nameOrAlias);
    }
    /** All registered commands, including built-ins, in registration order. */
    public List<SuperClientCommand> getCommands() {
        return CommandManager.getCommands();
    }
    public String getVersion() {
        return SuperClientClient.getVersion();
    }
    public int getOpenGuiKey() {
        return SuperClientClient.getOpenGuiKey();
    }
    public void setOpenGuiKey(int keyCode) {
        SuperClientClient.setOpenGuiKey(keyCode);
    }
}
