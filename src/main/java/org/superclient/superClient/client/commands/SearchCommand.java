package org.superclient.superClient.client.commands;

import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.ModuleSetting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class SearchCommand {
    private static final int PAGE_SIZE = 10;

    private SearchCommand() {}

    public static SuperClientCommand create() {
        return SuperClientCommand.builder("search")
                .description("Search modules by name, description or setting name.")
                .usage("/superclient search <query> [page]")
                .aliases("find")
                .executor(SearchCommand::execute)
                .build();
    }

    private static void execute(CommandContext ctx) {
        String query = ctx.arg(0);
        if (query == null || query.isBlank()) {
            ctx.sendUsage();
            return;
        }
        int page = CommandSupport.parsePage(ctx.arg(1));
        String needle = query.toLowerCase(Locale.ROOT);
        String compactNeedle = CommandSupport.compact(query);

        List<Match> matches = new ArrayList<>();
        for (Module module : ModuleManager.getModules()) {
            int score = score(module, needle, compactNeedle);
            if (score >= 0) {
                matches.add(new Match(module, score));
            }
        }
        matches.sort(Comparator.comparingInt(Match::score)
                .thenComparing(match -> match.module().getName(), String.CASE_INSENSITIVE_ORDER));

        if (matches.isEmpty()) {
            ctx.reply("No modules matched \"" + query + "\".");
            return;
        }

        List<String> lines = new ArrayList<>();
        for (Match match : matches) {
            Module module = match.module();
            String category = module.getCategory() == null ? "?" : module.getCategory().getDisplayName();
            lines.add("  " + module.getName() + " (" + category + (module.isEnabled() ? ", on" : "") + ") - "
                    + CommandSupport.truncate(module.getDescription(), 70));
        }
        CommandSupport.sendPage(ctx, "Search results for \"" + query + "\" (" + matches.size() + ")",
                lines, page, PAGE_SIZE, "/superclient search " + query);
    }

    private static int score(Module module, String needle, String compactNeedle) {
        String name = module.getName().toLowerCase(Locale.ROOT);
        if (name.equals(needle) || name.equals(compactNeedle)) return 0;
        if (name.startsWith(needle)) return 1;
        if (name.contains(needle) || CommandSupport.compact(name).contains(compactNeedle)) return 2;

        if (module.getDescription() != null && module.getDescription().toLowerCase(Locale.ROOT).contains(needle)) {
            return 3;
        }
        if (module.getCategory() != null && module.getCategory().getName().contains(needle)) {
            return 4;
        }
        for (ModuleSetting<?> setting : module.getSettings()) {
            if (setting.getName().toLowerCase(Locale.ROOT).contains(needle)
                    || CommandSupport.compact(setting.getName()).contains(compactNeedle)) {
                return 5;
            }
        }
        return -1;
    }

    private record Match(Module module, int score) {}
}
