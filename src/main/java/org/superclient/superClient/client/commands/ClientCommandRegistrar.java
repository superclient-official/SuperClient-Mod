package org.superclient.superClient.client.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.superclient.superClient.client.api.SuperClientCommand;
import org.superclient.superClient.client.managers.CommandManager;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BlockSelectorSetting;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.ItemSelectorSetting;
import org.superclient.superClient.client.modules.settings.KeySetting;
import org.superclient.superClient.client.modules.settings.ModuleSetting;
import org.superclient.superClient.client.modules.settings.MultiSelectSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.modules.settings.StringSetting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Registers SuperClient's commands as Fabric client-side chat commands so they appear in
 * chat autocomplete and are not rendered as unknown (red) commands.
 */
public final class ClientCommandRegistrar {
    private static final int MAX_SUGGESTIONS = 60;

    private ClientCommandRegistrar() {}

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommandManager.literal(CommandManager.ROOT)
                    .requires(source -> CommandManager.areCommandsVisible())
                    .executes(context -> {
                        CommandManager.handle(CommandManager.ROOT, Minecraft.getInstance());
                        return 1;
                    });

            for (SuperClientCommand command : CommandManager.getCommands()) {
                root.then(ClientCommandManager.literal(command.name())
                        .executes(context -> run(command.name(), ""))
                        .then(ClientCommandManager.argument("args", StringArgumentType.greedyString())
                                .suggests(suggestionsFor(command.name()))
                                .executes(context -> run(command.name(), StringArgumentType.getString(context, "args")))));
            }
            dispatcher.register(root);
        });
    }

    private static int run(String label, String args) {
        String raw = CommandManager.ROOT + " " + label + (args == null || args.isBlank() ? "" : " " + args);
        CommandManager.handle(raw, Minecraft.getInstance());
        return 1;
    }

    private static SuggestionProvider<FabricClientCommandSource> suggestionsFor(String commandName) {
        return (context, builder) -> {
            suggestFor(commandName, builder);
            return builder.buildFuture();
        };
    }

    private static void suggestFor(String commandName, SuggestionsBuilder builder) {
        String remaining = builder.getRemaining();
        int lastSpace = remaining.lastIndexOf(' ');
        String current = lastSpace >= 0 ? remaining.substring(lastSpace + 1) : remaining;
        String before = lastSpace >= 0 ? remaining.substring(0, lastSpace).trim() : "";
        int tokenIndex = before.isEmpty() ? 0 : before.split("\\s+").length;

        // SuggestionsBuilder filters by "remaining"; shift it so filtering uses only the current token.
        SuggestionsBuilder out = lastSpace >= 0
                ? builder.createOffset(builder.getStart() + lastSpace + 1)
                : builder;
        String lowerCurrent = current.toLowerCase(Locale.ROOT);

        switch (commandName) {
            case "toggle" -> {
                if (tokenIndex == 0) {
                    suggestWithPrefix(out, lowerCurrent, withPrefix("all", moduleNames()));
                } else if (tokenIndex == 1) {
                    suggestWithPrefix(out, lowerCurrent, List.of("on", "off", "toggle"));
                }
            }
            case "bind" -> {
                if (tokenIndex == 0) {
                    suggestWithPrefix(out, lowerCurrent, moduleNames());
                } else if (tokenIndex == 1) {
                    suggestWithPrefix(out, lowerCurrent, keyNames());
                }
            }
            case "info" -> {
                if (tokenIndex == 0) {
                    suggestWithPrefix(out, lowerCurrent, moduleNames());
                }
            }
            case "setting" -> suggestSetting(out, remaining, tokenIndex, lowerCurrent);
            case "list" -> {
                if (tokenIndex == 0) {
                    List<String> options = new ArrayList<>(List.of("all", "enabled", "disabled"));
                    for (Module.Category category : Module.Category.values()) {
                        options.add(category.getName());
                    }
                    suggestWithPrefix(out, lowerCurrent, options);
                } else if (tokenIndex == 1) {
                    suggestWithPrefix(out, lowerCurrent, List.of("1", "2", "3", "4", "5"));
                }
            }
            case "search" -> {
                if (tokenIndex >= 1) {
                    suggestWithPrefix(out, lowerCurrent, List.of("1", "2", "3", "4", "5"));
                }
            }
            case "help" -> {
                if (tokenIndex == 0) {
                    List<String> options = new ArrayList<>();
                    for (SuperClientCommand command : CommandManager.getCommands()) {
                        options.add(command.name());
                        options.addAll(command.aliases());
                    }
                    suggestWithPrefix(out, lowerCurrent, options);
                } else if (tokenIndex == 1) {
                    suggestWithPrefix(out, lowerCurrent, List.of("1", "2", "3", "4", "5"));
                }
            }
            case "config" -> {
                if (tokenIndex == 0) {
                    suggestWithPrefix(out, lowerCurrent, List.of("save", "load", "path"));
                }
            }
            case "debug" -> {
                if (tokenIndex == 0) {
                    suggestWithPrefix(out, lowerCurrent, List.of("on", "off"));
                }
            }
            default -> {
            }
        }
    }

    private static void suggestSetting(SuggestionsBuilder out, String remaining, int tokenIndex, String lowerCurrent) {
        if (tokenIndex == 0) {
            suggestWithPrefix(out, lowerCurrent, moduleNames());
            return;
        }
        String[] tokens = remaining.trim().split("\\s+", 3);
        if (tokens.length == 0) return;
        Module module = CommandSupport.lookupModule(tokens[0]).module();
        if (module == null) return;

        if (tokenIndex == 1) {
            List<String> names = new ArrayList<>();
            for (ModuleSetting<?> setting : module.getSettings()) {
                names.add(CommandSupport.compact(setting.getName()));
            }
            suggestWithPrefix(out, lowerCurrent, names);
            return;
        }

        if (tokens.length < 2) return;
        ModuleSetting<?> setting = findSetting(module, tokens[1]);
        if (setting == null) return;
        String valueSoFar = tokens.length > 2 ? tokens[2] : "";
        suggestSettingValue(out, setting, valueSoFar, tokenIndex - 2, lowerCurrent);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void suggestSettingValue(SuggestionsBuilder out, ModuleSetting<?> setting, String valueSoFar,
                                            int valueTokenIndex, String lowerCurrent) {
        if (valueTokenIndex == 0) {
            if (setting instanceof BooleanSetting) {
                suggestWithPrefix(out, lowerCurrent, List.of("on", "off", "toggle"));
            } else if (setting instanceof EnumSetting<?> enumSetting) {
                List<String> options = new ArrayList<>();
                for (Object constant : enumSetting.getValues()) {
                    options.add(((Enum<?>) constant).name());
                }
                suggestWithPrefix(out, lowerCurrent, options);
            } else if (setting instanceof MultiSelectSetting) {
                suggestWithPrefix(out, lowerCurrent, List.of("add", "remove", "toggle", "clear", "list", "options"));
            } else if (setting instanceof KeySetting) {
                suggestWithPrefix(out, lowerCurrent, keyNames());
            }
            return;
        }

        if (!(setting instanceof MultiSelectSetting<?> multiSelect)) return;
        if (valueTokenIndex != 1) return;

        String action = valueSoFar.split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        if (!action.equals("add") && !action.equals("remove") && !action.equals("toggle") && !action.equals("set")) {
            return;
        }

        List<String> suggestions = new ArrayList<>();
        for (Object option : multiSelect.getOptions()) {
            for (String label : labelsOf((MultiSelectSetting) multiSelect, option)) {
                if (label.toLowerCase(Locale.ROOT).startsWith(lowerCurrent)) {
                    suggestions.add(label);
                    break;
                }
            }
            if (suggestions.size() >= MAX_SUGGESTIONS) break;
        }
        for (String suggestion : suggestions) {
            out.suggest(suggestion);
        }
    }

    private static ModuleSetting<?> findSetting(Module module, String query) {
        String compact = CommandSupport.compact(query);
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

    private static List<String> moduleNames() {
        List<String> names = new ArrayList<>();
        for (Module module : org.superclient.superClient.client.managers.ModuleManager.getModules()) {
            names.add(module.getName().toLowerCase(Locale.ROOT));
        }
        names.sort(String::compareTo);
        return names;
    }

    private static List<String> keyNames() {
        List<String> keys = new ArrayList<>(List.of("none", "space", "shift", "ctrl", "alt",
                "mouse4", "mouse5", "tab", "enter", "escape"));
        for (char c = 'a'; c <= 'z'; c++) {
            keys.add(String.valueOf(c));
        }
        for (int i = 1; i <= 12; i++) {
            keys.add("f" + i);
        }
        return keys;
    }

    private static List<String> withPrefix(String first, List<String> rest) {
        List<String> result = new ArrayList<>();
        result.add(first);
        result.addAll(rest);
        return result;
    }

    private static void suggestWithPrefix(SuggestionsBuilder out, String lowerCurrent, List<String> candidates) {
        int added = 0;
        for (String candidate : candidates) {
            if (candidate.toLowerCase(Locale.ROOT).startsWith(lowerCurrent)) {
                out.suggest(candidate);
                if (++added >= MAX_SUGGESTIONS) break;
            }
        }
    }
}
