package org.superclient.superClient.client.commands;

import org.superclient.superClient.client.managers.CommandManager;

/** Registers every built-in command. */
public final class DefaultCommands {
    private DefaultCommands() {}

    public static void registerAll() {
        CommandManager.register(HelpCommand.create());
        CommandManager.register(LinkCommand.create());
        CommandManager.register(ToggleCommand.create());
        CommandManager.register(BindCommand.create());
        CommandManager.register(ListCommand.create());
        CommandManager.register(SearchCommand.create());
        CommandManager.register(SettingCommand.create());
        CommandManager.register(InfoCommand.create());
        CommandManager.register(ConfigCommand.create());
        CommandManager.register(PanicCommand.create());
        CommandManager.register(GuiCommand.create());
        CommandManager.register(DebugCommand.create());
    }
}
