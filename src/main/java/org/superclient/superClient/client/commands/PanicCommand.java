package org.superclient.superClient.client.commands;

import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.Module;

public final class PanicCommand {
    private PanicCommand() {}

    public static SuperClientCommand create() {
        return SuperClientCommand.builder("panic")
                .description("Immediately disable every enabled module.")
                .usage("/superclient panic")
                .aliases("off")
                .executor(PanicCommand::execute)
                .build();
    }

    private static void execute(CommandContext ctx) {
        int disabled = 0;
        for (Module module : ModuleManager.getModules()) {
            if (module.isEnabled()) {
                module.setEnabled(false);
                disabled++;
            }
        }
        if (disabled == 0) {
            ctx.reply("No modules were enabled.");
        } else {
            ctx.reply("Disabled " + disabled + " module" + (disabled == 1 ? "" : "s") + ".");
        }
    }
}
