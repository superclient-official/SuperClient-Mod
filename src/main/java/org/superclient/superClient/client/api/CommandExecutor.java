package org.superclient.superClient.client.api;

/**
 * Runs a SuperClient chat command. Called on the Minecraft client thread when
 * the player submits {@code /superclient <name> [args...]} (or {@code /sc ...}).
 *
 * <p>The command is handled entirely on the client and never sent to the
 * server. Use {@link CommandContext#reply(String)} to send output to the
 * player's chat; it is safe to call from other threads.</p>
 */
@FunctionalInterface
public interface CommandExecutor {
    void execute(CommandContext context) throws Exception;
}
