package org.superclient.superClient.client.commands;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BlockSelectorSetting;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.ColorSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.ItemSelectorSetting;
import org.superclient.superClient.client.modules.settings.KeySetting;
import org.superclient.superClient.client.modules.settings.ModuleSetting;
import org.superclient.superClient.client.modules.settings.MultiSelectSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.modules.settings.StringSetting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class SettingCommand {
    private static final int PAGE_SIZE = 12;

    private SettingCommand() {}

    public static SuperClientCommand create() {
        return SuperClientCommand.builder("setting")
                .description("View or change a module setting.")
                .usage("/superclient setting <module> [setting] [value]")
                .aliases("settings", "set")
                .executor(SettingCommand::execute)
                .build();
    }

    private static void execute(CommandContext ctx) {
        Module module = CommandSupport.moduleArg(ctx, 0);
        if (module == null) return;

        String settingName = ctx.arg(1);
        if (settingName == null || settingName.isBlank()) {
            listSettings(ctx, module);
            return;
        }

        ModuleSetting<?> setting = findSetting(module, settingName);
        if (setting == null) {
            List<String> names = module.getSettings().stream().map(ModuleSetting::getName).toList();
            List<String> suggestions = CommandSupport.closest(settingName, names, 3, 4);
            String message = "Unknown setting \"" + settingName + "\" on " + module.getName() + ".";
            if (!suggestions.isEmpty()) {
                message += " Did you mean: " + String.join(", ", suggestions) + "?";
            }
            ctx.reply(message);
            return;
        }

        if (ctx.argCount() <= 2) {
            showSetting(ctx, module, setting);
            return;
        }

        applySetting(ctx, module, setting, ctx.joinedArgs(2));
    }

    private static void listSettings(CommandContext ctx, Module module) {
        List<? extends ModuleSetting<?>> settings = module.getSettings();
        if (settings.isEmpty()) {
            ctx.reply(module.getName() + " has no settings.");
            return;
        }
        List<String> lines = new ArrayList<>();
        for (ModuleSetting<?> setting : settings) {
            lines.add("  " + setting.getName() + ": " + CommandSupport.truncate(setting.getDisplayValue(), 80));
        }
        CommandSupport.sendPage(ctx, module.getName() + " settings (" + settings.size() + ")",
                lines, 1, 15, null);
        ctx.reply("Use /superclient setting " + module.getName().toLowerCase(Locale.ROOT)
                + " <setting> for details.");
    }

    private static ModuleSetting<?> findSetting(Module module, String query) {
        String trimmed = query.trim();
        String compact = CommandSupport.compact(trimmed);
        for (ModuleSetting<?> setting : module.getSettings()) {
            if (setting.getName().equalsIgnoreCase(trimmed)) return setting;
        }
        for (ModuleSetting<?> setting : module.getSettings()) {
            if (CommandSupport.compact(setting.getName()).equals(compact)) return setting;
        }
        List<ModuleSetting<?>> matches = new ArrayList<>();
        for (ModuleSetting<?> setting : module.getSettings()) {
            if (CommandSupport.compact(setting.getName()).startsWith(compact)) {
                matches.add(setting);
            }
        }
        return matches.size() == 1 ? matches.get(0) : null;
    }

    private static void showSetting(CommandContext ctx, Module module, ModuleSetting<?> setting) {
        ctx.reply(module.getName() + "." + setting.getName() + " [" + typeName(setting) + "]");
        if (setting.getDescription() != null && !setting.getDescription().isBlank()) {
            ctx.reply("  " + setting.getDescription());
        }
        ctx.reply("  Current: " + CommandSupport.truncate(setting.getDisplayValue(), 140));
        ctx.reply("  Options: " + describeOptions(setting));
        ctx.reply("  Change: /superclient setting " + module.getName().toLowerCase(Locale.ROOT)
                + " " + CommandSupport.compact(setting.getName()) + " <value>");
    }

    private static String typeName(ModuleSetting<?> setting) {
        if (setting instanceof BooleanSetting) return "toggle";
        if (setting instanceof SliderSetting) return "number";
        if (setting instanceof EnumSetting<?>) return "choice";
        if (setting instanceof KeySetting) return "keybind";
        if (setting instanceof StringSetting) return "text";
        if (setting instanceof ColorSetting) return "color";
        if (setting instanceof MultiSelectSetting<?>) return "list";
        return "setting";
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String describeOptions(ModuleSetting<?> setting) {
        if (setting instanceof BooleanSetting) {
            return "on, off, toggle";
        }
        if (setting instanceof SliderSetting slider) {
            return slider.getMin() + " to " + slider.getMax() + " (step " + slider.getStep() + ")";
        }
        if (setting instanceof EnumSetting<?> enumSetting) {
            return optionNames(enumSetting.getValues());
        }
        if (setting instanceof KeySetting) {
            return "a key such as r, f6, mouse4, space, shift, ctrl, alt or none";
        }
        if (setting instanceof StringSetting) {
            return "any text";
        }
        if (setting instanceof ColorSetting) {
            return "#RRGGBB or #AARRGGBB";
        }
        if (setting instanceof MultiSelectSetting<?> multiSelect) {
            return "add|remove|toggle <option>, clear, list, options [filter] ("
                    + multiSelect.getOptions().size() + " available)";
        }
        return "not supported from chat";
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void applySetting(CommandContext ctx, Module module, ModuleSetting<?> setting, String value) {
        String before = setting.getDisplayValue();
        if (setting instanceof BooleanSetting booleanSetting) {
            Boolean parsed = CommandSupport.parseBoolean(value);
            if (parsed == null && value.trim().equalsIgnoreCase("toggle")) {
                parsed = !booleanSetting.getValue();
            }
            if (parsed == null) {
                ctx.reply("Expected on, off or toggle.");
                return;
            }
            booleanSetting.setValue(parsed);
        } else if (setting instanceof SliderSetting sliderSetting) {
            float parsed;
            try {
                parsed = Float.parseFloat(value.trim());
            } catch (NumberFormatException e) {
                ctx.reply("Expected a number between " + sliderSetting.getMin() + " and " + sliderSetting.getMax() + ".");
                return;
            }
            if (Float.isNaN(parsed) || Float.isInfinite(parsed)) {
                ctx.reply("Expected a valid number.");
                return;
            }
            sliderSetting.setValue(parsed);
        } else if (setting instanceof EnumSetting<?> rawEnum) {
            if (!applyEnum(ctx, (EnumSetting) rawEnum, value.trim())) return;
        } else if (setting instanceof KeySetting keySetting) {
            Integer keyCode = CommandSupport.parseKey(value);
            if (keyCode == null) {
                ctx.reply("Unknown key \"" + value.trim() + "\". Try a letter, number, f1-f25, mouse1-8, space, shift, ctrl, alt or none.");
                return;
            }
            keySetting.setValue(keyCode);
        } else if (setting instanceof StringSetting stringSetting) {
            stringSetting.setValue(value);
        } else if (setting instanceof ColorSetting colorSetting) {
            Integer color = parseColor(value);
            if (color == null) {
                ctx.reply("Expected a hex color like #RRGGBB or #AARRGGBB.");
                return;
            }
            colorSetting.setValue(color);
        } else if (setting instanceof MultiSelectSetting<?> rawMulti) {
            applyMultiSelect(ctx, (MultiSelectSetting) rawMulti, value);
            return;
        } else {
            ctx.reply("This setting type cannot be changed from chat.");
            return;
        }

        ctx.reply("Set " + module.getName() + "." + setting.getName() + " to "
                + CommandSupport.truncate(setting.getDisplayValue(), 90)
                + " (was " + CommandSupport.truncate(before, 60) + ").");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean applyEnum(CommandContext ctx, EnumSetting setting, String value) {
        Object[] constants = setting.getValues();
        Object match = null;
        for (Object constant : constants) {
            if (((Enum<?>) constant).name().equalsIgnoreCase(value)) {
                match = constant;
                break;
            }
        }
        if (match == null) {
            String lower = value.toLowerCase(Locale.ROOT);
            List<Object> prefix = new ArrayList<>();
            for (Object constant : constants) {
                if (((Enum<?>) constant).name().toLowerCase(Locale.ROOT).startsWith(lower)) {
                    prefix.add(constant);
                }
            }
            if (prefix.size() == 1) {
                match = prefix.get(0);
            } else if (prefix.size() > 1) {
                ctx.reply("Ambiguous choice \"" + value + "\". Options: " + optionNames(constants));
                return false;
            }
        }
        if (match == null) {
            try {
                int index = Integer.parseInt(value);
                if (index >= 1 && index <= constants.length) {
                    match = constants[index - 1];
                }
            } catch (NumberFormatException ignored) {
            }
        }
        if (match == null) {
            ctx.reply("Invalid choice \"" + value + "\". Options: " + optionNames(constants));
            return false;
        }
        setting.setValue((Enum) match);
        return true;
    }

    private static String optionNames(Object[] constants) {
        StringBuilder names = new StringBuilder();
        for (Object constant : constants) {
            if (names.length() > 0) names.append(", ");
            names.append(((Enum<?>) constant).name());
        }
        return names.toString();
    }

    private static Integer parseColor(String value) {
        String text = value == null ? "" : value.trim();
        if (text.startsWith("#")) {
            text = text.substring(1);
        } else if (text.startsWith("0x") || text.startsWith("0X")) {
            text = text.substring(2);
        }
        if (text.length() == 6) {
            text = "FF" + text;
        }
        if (text.length() != 8) return null;
        try {
            long parsed = Long.parseLong(text, 16);
            return (int) parsed;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void applyMultiSelect(CommandContext ctx, MultiSelectSetting setting, String value) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            ctx.reply("Use add|remove|toggle <option>, clear, list or options [filter].");
            return;
        }
        String[] parts = trimmed.split("\\s+", 2);
        String action = parts[0].toLowerCase(Locale.ROOT);
        String rest = parts.length > 1 ? parts[1].trim() : "";

        switch (action) {
            case "list", "selected", "show" -> {
                Set<?> selected = (Set<?>) setting.getValue();
                List<String> lines = new ArrayList<>();
                for (Object option : setting.getOptions()) {
                    if (selected != null && selected.contains(option)) {
                        lines.add("  " + labelsOf(setting, option).get(0));
                    }
                }
                if (lines.isEmpty()) {
                    ctx.reply(setting.getName() + " has no selected options.");
                    return;
                }
                int page = CommandSupport.isInteger(rest) ? CommandSupport.parsePage(rest) : 1;
                CommandSupport.sendPage(ctx, "Selected " + setting.getName() + " (" + lines.size() + ")",
                        lines, page, PAGE_SIZE, null);
                return;
            }
            case "options", "available", "search" -> {
                String filter = rest;
                int page = 1;
                if (!rest.isEmpty()) {
                    String[] restParts = rest.split("\\s+");
                    if (restParts.length > 1 && CommandSupport.isInteger(restParts[restParts.length - 1])) {
                        page = CommandSupport.parsePage(restParts[restParts.length - 1]);
                        filter = String.join(" ", Arrays.copyOf(restParts, restParts.length - 1));
                    }
                }
                List<String> lines = new ArrayList<>();
                Set<?> selected = (Set<?>) setting.getValue();
                String compactFilter = CommandSupport.compact(filter);
                for (Object option : setting.getOptions()) {
                    List<String> labels = labelsOf(setting, option);
                    if (!compactFilter.isEmpty()) {
                        boolean matches = false;
                        for (String label : labels) {
                            if (CommandSupport.compact(label).contains(compactFilter)) {
                                matches = true;
                                break;
                            }
                        }
                        if (!matches) continue;
                    }
                    boolean isSelected = selected != null && selected.contains(option);
                    lines.add("  " + (isSelected ? "[x] " : "[ ] ") + labels.get(0));
                }
                if (lines.isEmpty()) {
                    ctx.reply("No options match \"" + filter + "\".");
                    return;
                }
                CommandSupport.sendPage(ctx, setting.getName() + " options"
                                + (filter.isEmpty() ? "" : " matching \"" + filter + "\"")
                                + " (" + lines.size() + ")",
                        lines, page, PAGE_SIZE, null);
                return;
            }
            case "clear", "none", "reset" -> {
                setting.setValue(new LinkedHashSet<>());
                ctx.reply("Cleared all selected options for " + setting.getName() + ".");
                return;
            }
            case "add", "remove", "toggle", "set" -> {
            }
            default -> {
                rest = trimmed;
                action = "add";
            }
        }

        if (rest.isEmpty()) {
            ctx.reply("Specify an option to " + action + ".");
            return;
        }
        Object option = findOption(ctx, setting, rest);
        if (option == null) return;

        Set<Object> next = new LinkedHashSet<>();
        Set<?> current = (Set<?>) setting.getValue();
        if (current != null) next.addAll((Set<Object>) current);
        String outcome;
        switch (action) {
            case "add" -> {
                next.add(option);
                outcome = "added";
            }
            case "remove" -> {
                next.remove(option);
                outcome = "removed";
            }
            case "set" -> {
                next.clear();
                next.add(option);
                outcome = "set to";
            }
            default -> {
                if (next.remove(option)) {
                    outcome = "removed";
                } else {
                    next.add(option);
                    outcome = "added";
                }
            }
        }
        setting.setValue(next);
        ctx.reply(setting.getName() + ": " + outcome + " " + labelsOf(setting, option).get(0)
                + " (" + next.size() + " selected).");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static List<String> labelsOf(MultiSelectSetting setting, Object option) {
        List<String> labels = new ArrayList<>();
        labels.add(setting.getLabel(option));
        if (option instanceof Block block) {
            labels.add(BlockSelectorSetting.keyOf(block));
        } else if (option instanceof Item item) {
            labels.add(ItemSelectorSetting.keyOf(item));
        } else if (option instanceof EntityType<?> type) {
            labels.add(EntityType.getKey(type).toString());
        } else if (option instanceof Class<?> clazz) {
            labels.add(clazz.getSimpleName());
        } else if (option instanceof String string) {
            labels.add(string);
        }
        return labels;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object findOption(CommandContext ctx, MultiSelectSetting setting, String query) {
        String raw = query.trim();
        String compactQuery = CommandSupport.compact(raw);
        String lower = raw.toLowerCase(Locale.ROOT);
        String path = lower.contains(":") ? lower.substring(lower.indexOf(':') + 1) : lower;
        String compactPath = CommandSupport.compact(path);

        for (Object option : setting.getOptions()) {
            for (String label : labelsOf(setting, option)) {
                if (label.equalsIgnoreCase(raw)) return option;
                String labelPath = label.contains(":") ? label.substring(label.indexOf(':') + 1) : label;
                if (CommandSupport.compact(label).equals(compactQuery)
                        || CommandSupport.compact(labelPath).equals(compactPath)) {
                    return option;
                }
            }
        }

        List<Object> matches = new ArrayList<>();
        for (Object option : setting.getOptions()) {
            for (String label : labelsOf(setting, option)) {
                if (CommandSupport.compact(label).contains(compactQuery)) {
                    matches.add(option);
                    break;
                }
            }
        }
        if (matches.size() == 1) return matches.get(0);
        if (matches.size() > 1) {
            List<String> labels = new ArrayList<>();
            for (Object match : matches) {
                if (labels.size() >= 6) break;
                labels.add(labelsOf(setting, match).get(0));
            }
            ctx.reply("Ambiguous option \"" + raw + "\": " + String.join(", ", labels)
                    + (matches.size() > labels.size() ? ", ..." : "")
                    + ". Be more specific or use the full registry name.");
            return null;
        }
        ctx.reply("Unknown option \"" + raw + "\" for " + setting.getName()
                + ". Use /superclient setting <module> " + CommandSupport.compact(setting.getName())
                + " options [filter] to see available options.");
        return null;
    }
}
