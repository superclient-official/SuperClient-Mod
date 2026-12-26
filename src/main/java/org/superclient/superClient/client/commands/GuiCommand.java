package org.superclient.superClient.client.commands;

import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.managers.ScreenManager;

public final class GuiCommand {
    private GuiCommand() {}

    public static SuperClientCommand create() {
        return SuperClientCommand.builder("gui")
                .description("Open the SuperClient main menu.")
                .usage("/superclient gui")
                .aliases("menu", "screen")
                .executor(GuiCommand::execute)
                .build();
    }

    private static void execute(CommandContext ctx) {
        if (ctx.minecraft().player == null) {
            ctx.reply("Join a world before opening the menu.");
            return;
        }
        if (ScreenManager.open(ScreenManager.MAIN)) {
            ctx.reply("Opening the SuperClient menu.");
        } else {
            ctx.reply("The main menu screen is not registered.");
        }
    }
}
