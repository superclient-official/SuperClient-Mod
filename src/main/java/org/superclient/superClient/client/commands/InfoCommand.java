package org.superclient.superClient.client.commands;

import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.ModuleSetting;

import java.util.List;
import java.util.Locale;

public final class InfoCommand {
    private InfoCommand() {}

    public static SuperClientCommand create() {
        return SuperClientCommand.builder("info")
                .description("Show details about a module and its settings.")
                .usage("/superclient info <module>")
                .aliases("describe")
                .executor(InfoCommand::execute)
                .build();
    }

    private static void execute(CommandContext ctx) {
        Module module = CommandSupport.moduleArg(ctx, 0);
        if (module == null) return;

        ctx.reply("Module: " + module.getName());
        ctx.reply("Category: " + (module.getCategory() == null ? "None" : module.getCategory().getDisplayName()));
        ctx.reply("Status: " + (module.isEnabled() ? "enabled" : "disabled"));
        ctx.reply("Keybind: " + CommandSupport.keyDisplay(module.getKeyCode()));
        ctx.reply("Description: " + (module.getDescription().isBlank() ? "-" : module.getDescription()));

        List<? extends ModuleSetting<?>> settings = module.getSettings();
        if (settings.isEmpty()) {
            ctx.reply("Settings: none");
        } else {
            StringBuilder names = new StringBuilder();
            int shown = 0;
            for (ModuleSetting<?> setting : settings) {
                if (shown > 0) names.append(", ");
                names.append(setting.getName());
                shown++;
            }
            ctx.reply("Settings (" + settings.size() + "): " + CommandSupport.truncate(names.toString(), 220));
            ctx.reply("Use /superclient setting " + module.getName().toLowerCase(Locale.ROOT)
                    + " <setting> [value] to view or change a setting.");
        }
    }
}
