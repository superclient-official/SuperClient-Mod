package org.superclient.superClient.client.api;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.superclient.superClient.client.util.Debug;

import java.util.List;

/**
 * Everything a SuperClient command needs while it runs: the client instance,
 * the command that matched, and the arguments the player typed after it.
 */
public final class CommandContext {
    private static final String PREFIX = "[SuperClient] ";

    private final Minecraft minecraft;
    private final SuperClientCommand command;
    private final String label;
    private final String rawArgs;
    private final List<String> args;

    public CommandContext(
            Minecraft minecraft,
            SuperClientCommand command,
            String label,
            String rawArgs,
            List<String> args) {
        this.minecraft = minecraft;
        this.command = command;
        this.label = label;
        this.rawArgs = rawArgs;
        this.args = List.copyOf(args);
    }

    /** The Minecraft client instance. May be {@code null} in headless/test contexts. */
    public Minecraft minecraft() {
        return minecraft;
    }

    /** The command that matched (its canonical name, not the alias). */
    public SuperClientCommand command() {
        return command;
    }

    /** The name or alias the player actually typed, lowercased, e.g. {@code link}. */
    public String label() {
        return label;
    }

    /** Everything after the command name, with quotes processed and tokens joined by spaces. */
    public String rawArgs() {
        return rawArgs;
    }

    /** Parsed arguments after the command name. Never null; may be empty. */
    public List<String> args() {
        return args;
    }

    public int argCount() {
        return args.size();
    }

    /** Returns the argument at {@code index}, or {@code null} when it was not supplied. */
    public String arg(int index) {
        return index >= 0 && index < args.size() ? args.get(index) : null;
    }

    /** Returns the argument at {@code index}, or {@code fallback} when it was not supplied. */
    public String arg(int index, String fallback) {
        String value = arg(index);
        return value != null ? value : fallback;
    }

    /** Joins every argument starting at {@code fromIndex} with single spaces. */
    public String joinedArgs(int fromIndex) {
        if (fromIndex < 0 || fromIndex >= args.size()) return "";
        return String.join(" ", args.subList(fromIndex, args.size()));
    }

    /** Sends a plain chat line to the player, prefixed with {@code [SuperClient] }. */
    public void reply(String message) {
        if (message == null) return;
        send(Component.literal(PREFIX + message));
    }

    /** Sends a formatted chat line to the player, prefixed with {@code [SuperClient] }. */
    public void reply(Component message) {
        if (message == null) return;
        send(Component.literal(PREFIX).append(message));
    }

    /** Tells the player how to use this command. */
    public void sendUsage() {
        reply("Usage: " + command.usage());
    }

    private void send(Component component) {
        if (minecraft == null) {
            Debug.log("Command reply: {}", component.getString());
            return;
        }
        Runnable task = () -> {
            try {
                if (minecraft.player != null) {
                    minecraft.player.displayClientMessage(component, false);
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
