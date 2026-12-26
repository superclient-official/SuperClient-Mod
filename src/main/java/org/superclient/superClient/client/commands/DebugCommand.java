package org.superclient.superClient.client.commands;

import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.util.Debug;

public final class DebugCommand {
    private DebugCommand() {}

    public static SuperClientCommand create() {
        return SuperClientCommand.builder("debug")
                .description("Show or change debug logging.")
                .usage("/superclient debug [on|off]")
                .aliases("logs")
                .executor(DebugCommand::execute)
                .build();
    }

    private static void execute(CommandContext ctx) {
        String value = ctx.arg(0);
        boolean target;
        if (value == null || value.isBlank()) {
            target = !Debug.isEnabled();
        } else {
            Boolean parsed = CommandSupport.parseBoolean(value);
            if (parsed == null) {
                ctx.reply("Expected on or off.");
                return;
            }
            target = parsed;
        }
        Debug.setEnabled(target);
        ctx.reply("Debug logging " + (Debug.isEnabled() ? "enabled" : "disabled") + ".");
    }
}
