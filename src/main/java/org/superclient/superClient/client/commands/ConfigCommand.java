package org.superclient.superClient.client.commands;

import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.managers.ConfigManager;

import java.util.Locale;

public final class ConfigCommand {
    private ConfigCommand() {}

    public static SuperClientCommand create() {
        return SuperClientCommand.builder("config")
                .description("Save, load or locate your SuperClient configuration file.")
                .usage("/superclient config <save|load|path>")
                .aliases("cfg")
                .executor(ConfigCommand::execute)
                .build();
    }

    private static void execute(CommandContext ctx) {
        String sub = ctx.arg(0);
        if (sub == null || sub.isBlank()) {
            ctx.sendUsage();
            return;
        }

        switch (sub.toLowerCase(Locale.ROOT)) {
            case "save" -> {
                ConfigManager.save();
                ctx.reply("Saved configuration to " + ConfigManager.getPath());
            }
            case "load", "reload" -> {
                ConfigManager.load();
                ctx.reply("Loaded configuration from " + ConfigManager.getPath());
            }
            case "path", "file" -> ctx.reply("Config file: " + ConfigManager.getPath());
            default -> ctx.sendUsage();
        }
    }
}
