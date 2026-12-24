package org.superclient.superClient.client.api;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.superclient.superClient.client.util.Debug;

import java.util.List;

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

    public Minecraft minecraft() {
        return minecraft;
    }

    public SuperClientCommand command() {
        return command;
    }

    public String label() {
        return label;
    }

    public String rawArgs() {
        return rawArgs;
    }

    public List<String> args() {
        return args;
    }

    public int argCount() {
        return args.size();
    }

    public String arg(int index) {
        return index >= 0 && index < args.size() ? args.get(index) : null;
    }

    public String arg(int index, String fallback) {
        String value = arg(index);
        return value != null ? value : fallback;
    }

    public String joinedArgs(int fromIndex) {
        if (fromIndex < 0 || fromIndex >= args.size()) return "";
        return String.join(" ", args.subList(fromIndex, args.size()));
    }

    public void reply(String message) {
        if (message == null) return;
        send(Component.literal(PREFIX + message));
    }

    public void reply(Component message) {
        if (message == null) return;
        send(Component.literal(PREFIX).append(message));
    }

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
