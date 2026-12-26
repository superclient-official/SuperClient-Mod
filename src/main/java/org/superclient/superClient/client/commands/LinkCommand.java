package org.superclient.superClient.client.commands;

import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.managers.TrustedManager;

public final class LinkCommand {
    private LinkCommand() {}

    public static SuperClientCommand create() {
        return SuperClientCommand.builder("link")
                .description("Link the Minecraft account you are playing on to your Discord account.")
                .usage("/superclient link <code>")
                .executor(LinkCommand::execute)
                .build();
    }

    private static void execute(CommandContext ctx) {
        String code = ctx.arg(0);
        if (code == null || code.isBlank()) {
            ctx.sendUsage();
            return;
        }
        TrustedManager.linkAccount(code, ctx.minecraft());
    }
}
