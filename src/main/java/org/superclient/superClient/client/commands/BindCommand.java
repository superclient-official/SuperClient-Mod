package org.superclient.superClient.client.commands;

import org.lwjgl.glfw.GLFW;
import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.KeySetting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class BindCommand {
    private BindCommand() {}

    public static SuperClientCommand create() {
        return SuperClientCommand.builder("bind")
                .description("View or change a module's keybind.")
                .usage("/superclient bind <module> <key|none>")
                .aliases("binds", "keybind")
                .executor(BindCommand::execute)
                .build();
    }

    private static void execute(CommandContext ctx) {
        String query = ctx.arg(0);
        if (query == null || query.isBlank()) {
            listBindings(ctx);
            return;
        }

        Module module = CommandSupport.moduleArg(ctx, 0);
        if (module == null) return;

        String keyArg = ctx.arg(1);
        if (keyArg == null) {
            ctx.reply(module.getName() + " keybind: " + CommandSupport.keyDisplay(module.getKeyCode()));
            ctx.reply("Change it with /superclient bind " + module.getName().toLowerCase() + " <key|none>");
            return;
        }

        Integer keyCode = CommandSupport.parseKey(keyArg);
        if (keyCode == null) {
            ctx.reply("Unknown key \"" + keyArg + "\". Try a letter, number, f1-f25, mouse1-8, space, shift, ctrl, alt or none.");
            return;
        }

        KeySetting keybind = findKeybindSetting(module);
        if (keybind != null) {
            keybind.setValue(keyCode);
            module.setKeyCode(keyCode);
        } else {
            module.setKeyCode(keyCode);
        }
        ctx.reply("Set " + module.getName() + " keybind to " + CommandSupport.keyDisplay(keyCode) + ".");
    }

    private static void listBindings(CommandContext ctx) {
        List<Module> bound = new ArrayList<>();
        for (Module module : ModuleManager.getModules()) {
            if (module.getKeyCode() != GLFW.GLFW_KEY_UNKNOWN) {
                bound.add(module);
            }
        }
        if (bound.isEmpty()) {
            ctx.reply("No modules have a keybind. Use /superclient bind <module> <key> to add one.");
            return;
        }
        bound.sort(Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER));
        List<String> lines = new ArrayList<>();
        for (Module module : bound) {
            lines.add("  " + module.getName() + " -> " + CommandSupport.keyDisplay(module.getKeyCode()));
        }
        CommandSupport.sendPage(ctx, "Bound modules (" + bound.size() + ")", lines, 1, 12, null);
    }

    private static KeySetting findKeybindSetting(Module module) {
        for (var setting : module.getSettings()) {
            if (setting instanceof KeySetting keySetting) {
                return keySetting;
            }
        }
        return null;
    }
}
