package org.superclient.superClient.client.api;

@FunctionalInterface
public interface CommandExecutor {
    void execute(CommandContext context) throws Exception;
}
