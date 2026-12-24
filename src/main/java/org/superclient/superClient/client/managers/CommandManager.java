package org.superclient.superClient.client.managers;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.CommandParser;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.util.Debug;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Registry and dispatcher for client-side {@code /superclient <command>} chat
 * commands. Commands are handled locally and never reach the server.
 */
public final class CommandManager {
    public static final String ROOT = "superclient";
    public static final String SHORT_ROOT = "sc";

    private static final Map<String, SuperClientCommand> COMMANDS = new LinkedHashMap<>();
    private static final Map<String, SuperClientCommand> LOOKUP = new LinkedHashMap<>();
    private static boolean defaultsRegistered = false;

    private CommandManager() {}

    /** Registers the built-in commands ({@code help} and {@code link}). Safe to call more than once. */
    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;

        register(SuperClientCommand.builder("help")
                .description("List SuperClient commands or show help for one command.")
                .usage("/superclient help [command]")
                .alias("commands")
                .executor(ctx -> showHelp(ctx, ctx.arg(0)))
                .build());

        register(SuperClientCommand.builder("link")
                .description("Link the Minecraft account you are playing on to your Discord account.")
                .usage("/superclient link <code>")
                .executor(ctx -> {
                    String code = ctx.arg(0);
                    if (code == null || code.isBlank()) {
                        ctx.sendUsage();
                        return;
                    }
                    TrustedManager.linkAccount(code, ctx.minecraft());
                })
                .build());
    }

    /**
     * Registers a command. Its name and every alias must be unique among all
     * registered commands.
     *
     * @throws IllegalArgumentException when the name or an alias is already taken
     */
    public static synchronized SuperClientCommand register(SuperClientCommand command) {
        Objects.requireNonNull(command, "command");
        if (LOOKUP.containsKey(command.name())) {
            throw new IllegalArgumentException("Command or alias already registered: " + command.name());
        }
        for (String alias : command.aliases()) {
            if (LOOKUP.containsKey(alias)) {
                throw new IllegalArgumentException("Command or alias already registered: " + alias);
            }
        }
        COMMANDS.put(command.name(), command);
        LOOKUP.put(command.name(), command);
        for (String alias : command.aliases()) {
            LOOKUP.put(alias, command);
        }
        return command;
    }

    /** Removes a command by its primary name or any of its aliases. Returns true when something was removed. */
    public static synchronized boolean unregister(String nameOrAlias) {
        SuperClientCommand command = LOOKUP.get(SuperClientCommand.normalizeName(nameOrAlias));
        if (command == null) return false;
        COMMANDS.remove(command.name());
        LOOKUP.remove(command.name());
        for (String alias : command.aliases()) {
            LOOKUP.remove(alias);
        }
        return true;
    }

    /** Finds a command by name or alias (case-insensitive). */
    public static synchronized SuperClientCommand find(String nameOrAlias) {
        return LOOKUP.get(SuperClientCommand.normalizeName(nameOrAlias));
    }

    /** All registered commands, in registration order. */
    public static synchronized List<SuperClientCommand> getCommands() {
        return List.copyOf(COMMANDS.values());
    }

    /**
     * Handles a chat line typed by the player. Returns true when SuperClient
     * consumed the line (it started with {@code /superclient} or {@code /sc}),
     * in which case the caller must cancel sending it to the server.
     */
    public static boolean handle(String rawCommand, Minecraft minecraft) {
        String trimmed = rawCommand == null ? "" : rawCommand.trim();
        while (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1).trim();
        }
        if (trimmed.isEmpty()) return false;

        List<String> tokens = CommandParser.tokenize(trimmed);
        if (tokens.isEmpty()) return false;
        String root = tokens.get(0).toLowerCase(Locale.ROOT);
        if (!root.equals(ROOT) && !root.equals(SHORT_ROOT)) return false;

        if (tokens.size() < 2) {
            showHelp(minecraft, null);
            return true;
        }

        String label = tokens.get(1);
        SuperClientCommand command = find(label);
        if (command == null) {
            reply(minecraft, "Unknown command \"" + label + "\". Type /superclient help for a list of commands.");
            return true;
        }

        List<String> args = tokens.size() > 2 ? tokens.subList(2, tokens.size()) : List.of();
        String rawArgs = String.join(" ", args);
        CommandContext context = new CommandContext(
                minecraft, command, SuperClientCommand.normalizeName(label), rawArgs, args);
        try {
            command.executor().execute(context);
        } catch (Throwable t) {
            Debug.error("Command '/superclient " + command.name() + "' failed", t);
            String detail = t.getMessage() != null && !t.getMessage().isBlank()
                    ? t.getMessage()
                    : t.getClass().getSimpleName();
            context.reply("Command failed: " + detail);
        }
        return true;
    }

    private static void showHelp(CommandContext ctx, String target) {
        if (target == null) {
            showHelp(ctx.minecraft(), null);
            return;
        }
        SuperClientCommand command = find(target);
        if (command == null) {
            ctx.reply("Unknown command \"" + target + "\". Type /superclient help for a list of commands.");
            return;
        }
        ctx.reply(describe(command, true));
        if (!command.aliases().isEmpty()) {
            ctx.reply("Aliases: " + String.join(", ", command.aliases()));
        }
    }

    private static void showHelp(Minecraft minecraft, String target) {
        if (target != null) {
            SuperClientCommand command = find(target);
            if (command == null) {
                reply(minecraft, "Unknown command \"" + target + "\". Type /superclient help for a list of commands.");
                return;
            }
            reply(minecraft, describe(command, true));
            if (!command.aliases().isEmpty()) {
                reply(minecraft, "Aliases: " + String.join(", ", command.aliases()));
            }
            return;
        }

        List<SuperClientCommand> commands = getCommands();
        reply(minecraft, "SuperClient commands (" + commands.size() + "):");
        for (SuperClientCommand command : commands) {
            reply(minecraft, "  " + describe(command, false));
        }
        reply(minecraft, "Type /superclient help <command> for details.");
    }

    private static String describe(SuperClientCommand command, boolean detailed) {
        String line = command.usage();
        if (!command.description().isBlank()) {
            line += " - " + command.description();
        }
        if (detailed && !command.aliases().isEmpty()) {
            line += " (aliases: " + String.join(", ", command.aliases()) + ")";
        }
        return line;
    }

    private static void reply(Minecraft minecraft, String message) {
        if (minecraft == null) {
            Debug.log("Command reply: {}", message);
            return;
        }
        Runnable task = () -> {
            try {
                if (minecraft.player != null) {
                    minecraft.player.displayClientMessage(
                            Component.literal("[SuperClient] " + message), false);
                }
            } catch (Throwable t) {
                Debug.warn("Could not show command reply: {}", t.toString());
            }
        };
        try {
            if (minecraft.isSameThread()) {
                task.run();
            } else {
                minecraft.execute(task);
            }
        } catch (Throwable t) {
            Debug.warn("Could not queue command reply: {}", t.toString());
        }
    }
}
