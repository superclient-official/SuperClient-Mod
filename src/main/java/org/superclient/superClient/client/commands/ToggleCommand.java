package org.superclient.superClient.client.commands;

import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.Module;

import java.util.Locale;

public final class ToggleCommand {
    private ToggleCommand() {}

    public static SuperClientCommand create() {
        return SuperClientCommand.builder("toggle")
                .description("Enable, disable or flip a module. Use \"all\" to target every module.")
                .usage("/superclient toggle <module|all> [on|off|toggle]")
                .aliases("t", "toggles")
                .executor(ToggleCommand::execute)
                .build();
    }

    private static void execute(CommandContext ctx) {
        String query = ctx.arg(0);
        if (query == null || query.isBlank()) {
            ctx.sendUsage();
            return;
        }

        String action = ctx.arg(1, "toggle").toLowerCase(Locale.ROOT);
        Boolean requested;
        switch (action) {
            case "toggle", "flip" -> requested = null;
            case "on", "enable", "true" -> requested = Boolean.TRUE;
            case "off", "disable", "false" -> requested = Boolean.FALSE;
            default -> {
                ctx.reply("Unknown action \"" + ctx.arg(1) + "\". Use on, off or toggle.");
                return;
            }
        }

        if (query.equalsIgnoreCase("all") || query.equals("*")) {
            int changed = 0;
            int enabled = 0;
            for (Module module : ModuleManager.getModules()) {
                boolean target = requested != null ? requested : !module.isEnabled();
                if (module.isEnabled() != target) {
                    module.setEnabled(target);
                    changed++;
                }
                if (module.isEnabled()) enabled++;
            }
            ctx.reply("Updated all modules: " + changed + " changed, " + enabled + " enabled.");
            return;
        }

        Module module = CommandSupport.moduleArg(ctx, 0);
        if (module == null) return;

        boolean target = requested != null ? requested : !module.isEnabled();
        if (module.isEnabled() == target) {
            ctx.reply(module.getName() + " is already " + (target ? "enabled" : "disabled") + ".");
            return;
        }
        module.setEnabled(target);
        ctx.reply(module.getName() + " " + (module.isEnabled() ? "enabled" : "disabled") + ".");
    }
}
