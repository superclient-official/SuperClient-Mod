package org.superclient.superClient.client.commands;

import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.managers.CommandManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Built-in /superclient help command. */
public final class HelpCommand {
    private static final int PAGE_SIZE = 8;

    private HelpCommand() {}

    public static SuperClientCommand create() {
        return SuperClientCommand.builder("help")
                .description("List commands or show details for one command.")
                .usage("/superclient help [command|page]")
                .aliases("commands", "h")
                .executor(HelpCommand::execute)
                .build();
    }

    private static void execute(CommandContext ctx) {
        String target = ctx.arg(0);
        if (target == null) {
            sendOverview(ctx, 1);
            return;
        }
        if (CommandSupport.isInteger(target)) {
            sendOverview(ctx, CommandSupport.parsePage(target));
            return;
        }
        SuperClientCommand command = CommandManager.find(target);
        if (command == null) {
            List<String> names = CommandManager.getCommands().stream().map(SuperClientCommand::name).toList();
            List<String> suggestions = CommandSupport.closest(target, names, 3, 3);
            String message = "Unknown command \"" + target + "\".";
            if (!suggestions.isEmpty()) {
                message += " Did you mean: " + String.join(", ", suggestions) + "?";
            }
            ctx.reply(message);
            return;
        }
        ctx.reply("Usage: " + command.usage());
        if (!command.description().isBlank()) {
            ctx.reply("Description: " + command.description());
        }
        if (!command.aliases().isEmpty()) {
            ctx.reply("Aliases: " + String.join(", ", command.aliases()));
        }
    }

    private static void sendOverview(CommandContext ctx, int page) {
        CommandSupport.sendPage(ctx, "SuperClient commands (" + CommandManager.getCommands().size() + ")",
                overviewLines(), page, PAGE_SIZE, "/superclient help");
    }

    public static List<String> overviewLines() {
        List<SuperClientCommand> commands = new ArrayList<>(CommandManager.getCommands());
        commands.sort(Comparator.comparing(SuperClientCommand::name));
        List<String> lines = new ArrayList<>();
        for (SuperClientCommand command : commands) {
            StringBuilder line = new StringBuilder("  ").append(command.usage());
            if (!command.description().isBlank()) {
                line.append(" - ").append(command.description());
            }
            lines.add(line.toString());
        }
        return lines;
    }
}
