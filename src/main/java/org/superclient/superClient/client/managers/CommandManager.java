package org.superclient.superClient.client.managers;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.CommandParser;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.commands.CommandSupport;
import org.superclient.superClient.client.commands.DefaultCommands;
import org.superclient.superClient.client.commands.HelpCommand;
import org.superclient.superClient.client.util.Debug;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class CommandManager {
    public static final String ROOT = "superclient";
    private static final int HELP_PAGE_SIZE = 8;

    private static final Map<String, SuperClientCommand> COMMANDS = new LinkedHashMap<>();
    private static final Map<String, SuperClientCommand> LOOKUP = new LinkedHashMap<>();
    private static boolean defaultsRegistered = false;
    private static volatile boolean commandsVisible = true;

    private CommandManager() {}

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        DefaultCommands.registerAll();
    }

    /** Whether SuperClient commands are shown in chat autocomplete and highlighted as known commands. */
    public static boolean areCommandsVisible() {
        return commandsVisible;
    }

    public static void setCommandsVisible(boolean visible) {
        if (commandsVisible == visible) return;
        commandsVisible = visible;
        try {
            if (Minecraft.getInstance().getConnection() != null) {
                ClientCommandManager.refreshCommandCompletions();
            }
        } catch (RuntimeException | LinkageError ignored) {
            // Not connected yet (or no command packet received); the setting applies on next join.
        }
    }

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

    public static synchronized SuperClientCommand find(String nameOrAlias) {
        return LOOKUP.get(SuperClientCommand.normalizeName(nameOrAlias));
    }

    public static synchronized List<SuperClientCommand> getCommands() {
        return List.copyOf(COMMANDS.values());
    }

    public static boolean handle(String rawCommand, Minecraft minecraft) {
        String trimmed = rawCommand == null ? "" : rawCommand.trim();
        while (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1).trim();
        }
        if (trimmed.isEmpty()) return false;

        List<String> tokens = CommandParser.tokenize(trimmed);
        if (tokens.isEmpty()) return false;
        String root = tokens.get(0).toLowerCase(Locale.ROOT);
        if (!root.equals(ROOT)) return false;

        if (tokens.size() < 2) {
            CommandSupport.sendPage(minecraft, "SuperClient commands (" + getCommands().size() + ")",
                    HelpCommand.overviewLines(), 1, HELP_PAGE_SIZE, "/superclient help");
            return true;
        }

        String label = tokens.get(1);
        SuperClientCommand command = find(label);
        if (command == null) {
            reply(minecraft, unknownCommand(label));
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

    private static String unknownCommand(String label) {
        List<String> names = new ArrayList<>();
        for (SuperClientCommand command : getCommands()) {
            names.add(command.name());
        }
        List<String> suggestions = CommandSupport.closest(label, names, 3, 3);
        String message = "Unknown command \"" + label + "\".";
        if (!suggestions.isEmpty()) {
            message += " Did you mean: " + String.join(", ", suggestions) + "?";
        } else {
            message += " Type /superclient help for a list of commands.";
        }
        return message;
    }

    public static void reply(Minecraft minecraft, String message) {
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
