package org.superclient.superClient.client.commands;

import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.Module;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class ListCommand {
    private static final int PAGE_SIZE = 10;

    private ListCommand() {}

    public static SuperClientCommand create() {
        return SuperClientCommand.builder("list")
                .description("List modules by category, all modules, or only enabled/disabled ones.")
                .usage("/superclient list [all|enabled|disabled|<category>] [page]")
                .aliases("modules", "mods")
                .executor(ListCommand::execute)
                .build();
    }

    private static void execute(CommandContext ctx) {
        String target = ctx.arg(0);
        if (target == null || target.isBlank()) {
            sendCategorySummary(ctx);
            return;
        }

        int page;
        if (CommandSupport.isInteger(target)) {
            page = CommandSupport.parsePage(target);
            target = "all";
        } else {
            page = CommandSupport.parsePage(ctx.arg(1));
        }

        String lower = target.toLowerCase(Locale.ROOT);
        List<Module> modules;
        String header;
        String hintTarget;

        if (lower.equals("all") || lower.equals("*")) {
            modules = new ArrayList<>(ModuleManager.getModules());
            header = "All modules";
            hintTarget = "all";
        } else if (lower.equals("enabled") || lower.equals("on") || lower.equals("active")) {
            modules = new ArrayList<>(ModuleManager.getModules());
            modules.removeIf(module -> !module.isEnabled());
            header = "Enabled modules";
            hintTarget = "enabled";
        } else if (lower.equals("disabled") || lower.equals("off") || lower.equals("inactive")) {
            modules = new ArrayList<>(ModuleManager.getModules());
            modules.removeIf(Module::isEnabled);
            header = "Disabled modules";
            hintTarget = "disabled";
        } else {
            Module.Category category = Module.Category.get(lower);
            if (category == null) {
                List<String> categories = new ArrayList<>();
                categories.add("all");
                categories.add("enabled");
                categories.add("disabled");
                for (Module.Category value : Module.Category.values()) {
                    categories.add(value.getName());
                }
                ctx.reply("Unknown category \"" + target + "\". Use one of: " + String.join(", ", categories) + ".");
                return;
            }
            modules = new ArrayList<>(ModuleManager.getByCategory(category));
            header = category.getDisplayName() + " modules";
            hintTarget = category.getName();
        }

        modules.sort(Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER));
        int enabled = 0;
        List<String> lines = new ArrayList<>();
        for (Module module : modules) {
            if (module.isEnabled()) enabled++;
            StringBuilder line = new StringBuilder("  ");
            line.append(module.isEnabled() ? "[ON] " : "[off] ").append(module.getName());
            if (module.getKeyCode() != org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN) {
                line.append(" (").append(CommandSupport.keyDisplay(module.getKeyCode())).append(')');
            }
            if (!module.getDescription().isBlank()) {
                line.append(" - ").append(CommandSupport.truncate(module.getDescription(), 60));
            }
            lines.add(line.toString());
        }

        if (modules.isEmpty()) {
            ctx.reply(header + ": none.");
            return;
       }

        CommandSupport.sendPage(ctx, header + " (" + enabled + "/" + modules.size() + " enabled)",
                lines, page, PAGE_SIZE, "/superclient list " + hintTarget);
    }

    private static void sendCategorySummary(CommandContext ctx) {
        List<String> lines = new ArrayList<>();
        lines.add("  All: " + ModuleManager.getModules().size() + " modules, "
                + ModuleManager.getModules().stream().filter(Module::isEnabled).count() + " enabled");
        for (Module.Category category : Module.Category.values()) {
            List<Module> modules = ModuleManager.getByCategory(category);
            long enabled = modules.stream().filter(Module::isEnabled).count();
            lines.add("  " + category.getDisplayName() + ": " + modules.size() + " modules, " + enabled + " enabled");
        }
        CommandSupport.sendPage(ctx, "SuperClient modules", lines, 1, PAGE_SIZE, null);
        ctx.reply("Use /superclient list <all|enabled|disabled|category> [page] to see module names.");
    }
}
