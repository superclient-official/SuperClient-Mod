package org.superclient.superClient.client.managers;

import net.fabricmc.loader.api.FabricLoader;
import org.superclient.superClient.client.SuperClientClient;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.*;

import org.superclient.superClient.client.util.Debug;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

public final class ConfigManager {
    private static final String MULTI_SELECT_SEPARATOR = "\u001F";
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("superclient.properties");

    private ConfigManager() {}

    public static Path getPath() {
        return CONFIG_PATH;
    }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            Debug.log("No config file found at {}, using defaults", CONFIG_PATH);
            return;
        }
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException e) {
            Debug.warn("Failed to read config {}: {}", CONFIG_PATH, e.toString());
            return;
        }

        Debug.setEnabled(Boolean.parseBoolean(props.getProperty("debugMode", "false")));
        Debug.log("Loading config from {}", CONFIG_PATH);

        String openKey = props.getProperty("openGuiKey");
        if (openKey != null) {
            try {
                SuperClientClient.setOpenGuiKey(Integer.parseInt(openKey));
            } catch (NumberFormatException ignored) {
            }
        }
        String toggleMessages = props.getProperty("moduleToggleMessages");
        if (toggleMessages != null) {
            NotificationManager.setChatMessagesEnabled(Boolean.parseBoolean(toggleMessages));
        }
        String destination = props.getProperty("moduleToggleDestination");
        if (destination != null) {
            try {
                NotificationManager.setMessageDestination(NotificationManager.MessageDestination.valueOf(destination));
            } catch (IllegalArgumentException ignored) {
            }
        }
        String commandSuggestions = props.getProperty("commandSuggestions");
        if (commandSuggestions != null) {
            CommandManager.setCommandsVisible(Boolean.parseBoolean(commandSuggestions));
        }
        String toggleSound = props.getProperty("moduleToggleSound");
        if (toggleSound != null) {
            NotificationManager.setSoundEnabled(Boolean.parseBoolean(toggleSound));
        }

        for (Module module : ModuleManager.getModules()) {
            String prefix = modulePrefix(module);
            String enabled = props.getProperty(prefix + "enabled");
            if (enabled != null) {
                module.setEnabled(Boolean.parseBoolean(enabled));
            }
            for (ModuleSetting<?> setting : module.getSettings()) {
                String raw = props.getProperty(settingKey(prefix, setting));
                if (raw == null) continue;
                try {
                    applySetting(setting, raw);
                } catch (RuntimeException ignored) {
                }
            }
        }
        Debug.log("Config loaded (openGuiKey={}, debugMode={})", SuperClientClient.getOpenGuiKey(), Debug.isEnabled());
    }

    public static void save() {
        Properties props = new Properties();
        props.setProperty("debugMode", Boolean.toString(Debug.isEnabled()));
        props.setProperty("openGuiKey", Integer.toString(SuperClientClient.getOpenGuiKey()));
        props.setProperty("moduleToggleMessages", Boolean.toString(NotificationManager.isChatMessagesEnabled()));
        props.setProperty("moduleToggleDestination", NotificationManager.getMessageDestination().name());
        props.setProperty("moduleToggleSound", Boolean.toString(NotificationManager.isSoundEnabled()));
        props.setProperty("commandSuggestions", Boolean.toString(CommandManager.areCommandsVisible()));
        for (Module module : ModuleManager.getModules()) {
            String prefix = modulePrefix(module);
            props.setProperty(prefix + "enabled", Boolean.toString(module.isEnabled()));
            for (ModuleSetting<?> setting : module.getSettings()) {
                props.setProperty(settingKey(prefix, setting), serialize(setting));
            }
        }
        try {
            Path parent = CONFIG_PATH.getParent();
            if (parent != null) Files.createDirectories(parent);
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8)) {
                props.store(writer, "SuperClient configuration");
            }
            Debug.log("Config saved to {}", CONFIG_PATH);
        } catch (IOException e) {
            Debug.warn("Failed to save config {}: {}", CONFIG_PATH, e.toString());
        }
    }

    private static String modulePrefix(Module module) {
        return "module." + normalize(module.getName()) + ".";
    }

    private static String settingKey(String prefix, ModuleSetting<?> setting) {
        return prefix + "setting." + normalize(setting.getName());
    }

    private static String normalize(String name) {
        return name.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    private static String serialize(ModuleSetting<?> setting) {
        if (setting instanceof BlockSelectorSetting blockSelect) {
            Object value = blockSelect.getValue();
            if (value == null) return "";
            return blockSelect.getValue().stream()
                    .map(BlockSelectorSetting::keyOf)
                    .collect(Collectors.joining(MULTI_SELECT_SEPARATOR));
        }
        if (setting instanceof ItemSelectorSetting itemSelect) {
            Object value = itemSelect.getValue();
            if (value == null) return "";
            return itemSelect.getValue().stream()
                    .map(ItemSelectorSetting::keyOf)
                    .collect(Collectors.joining(MULTI_SELECT_SEPARATOR));
        }
        if (setting instanceof EntityColorSetting entityColors) {
            Object value = entityColors.getValue();
            if (value == null || entityColors.getValue().isEmpty()) return "";
            StringBuilder sb = new StringBuilder();
            for (var entry : entityColors.getValue().entrySet()) {
                if (sb.length() > 0) sb.append(MULTI_SELECT_SEPARATOR);
                sb.append(EntityColorSetting.keyOf(entry.getKey())).append('=').append(entry.getValue());
            }
            return sb.toString();
        }
        if (setting instanceof MultiSelectSetting<?> multiSelect) {
            Object value = multiSelect.getValue();
            if (value == null) return "";
            return multiSelect.getValue().stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(MULTI_SELECT_SEPARATOR));
        }
        Object value = setting.getValue();
        return value == null ? "" : String.valueOf(value);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void applySetting(ModuleSetting setting, String raw) {
        if (setting instanceof BooleanSetting booleanSetting) {
            booleanSetting.setValue(Boolean.parseBoolean(raw));
        } else if (setting instanceof SliderSetting sliderSetting) {
            sliderSetting.setValue(Float.parseFloat(raw));
        } else if (setting instanceof ColorSetting colorSetting) {
            colorSetting.setValue(Integer.parseInt(raw));
        } else if (setting instanceof KeySetting keySetting) {
            keySetting.setValue(Integer.parseInt(raw));
        } else if (setting instanceof StringSetting stringSetting) {
            stringSetting.setValue(raw);
        } else if (setting instanceof EnumSetting enumSetting) {
            for (Object constant : enumSetting.getValues()) {
                if (((Enum<?>) constant).name().equalsIgnoreCase(raw)) {
                    enumSetting.setValue((Enum) constant);
                    break;
                }
            }
        } else if (setting instanceof BlockSelectorSetting blockSelect) {
            Set<String> tokens = splitTokens(raw);
            Set<net.minecraft.world.level.block.Block> selected = new LinkedHashSet<>();
            for (net.minecraft.world.level.block.Block option : blockSelect.getOptions()) {
                if (tokens.contains(BlockSelectorSetting.keyOf(option))) selected.add(option);
            }
            blockSelect.setValue(selected);
        } else if (setting instanceof ItemSelectorSetting itemSelect) {
            Set<String> tokens = splitTokens(raw);
            Set<net.minecraft.world.item.Item> selected = new LinkedHashSet<>();
            for (net.minecraft.world.item.Item option : itemSelect.getOptions()) {
                if (tokens.contains(ItemSelectorSetting.keyOf(option))) selected.add(option);
            }
            itemSelect.setValue(selected);
        } else if (setting instanceof EntityColorSetting entityColors) {
            java.util.Map<String, Integer> parsed = new java.util.HashMap<>();
            if (raw != null && !raw.isEmpty()) {
                for (String token : raw.split(MULTI_SELECT_SEPARATOR)) {
                    int eq = token.lastIndexOf('=');
                    if (eq <= 0) continue;
                    try {
                        parsed.put(token.substring(0, eq), Integer.parseInt(token.substring(eq + 1)));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            java.util.Map<net.minecraft.world.entity.EntityType<?>, Integer> selected = new java.util.LinkedHashMap<>();
            for (net.minecraft.world.entity.EntityType<?> option : entityColors.getOptions()) {
                Integer color = parsed.get(EntityColorSetting.keyOf(option));
                if (color != null) selected.put(option, color);
            }
            entityColors.setValue(selected);
        } else if (setting instanceof MultiSelectSetting multiSelect) {
            Set<String> tokens = new HashSet<>();
            if (!raw.isEmpty()) {
                for (String token : raw.split(MULTI_SELECT_SEPARATOR)) {
                    tokens.add(token);
                }
            }
            Set<Object> selected = new LinkedHashSet<>();
            for (Object option : multiSelect.getOptions()) {
                if (tokens.contains(String.valueOf(option))) {
                    selected.add(option);
                }
            }
            multiSelect.setValue(selected);
        }
    }

    private static Set<String> splitTokens(String raw) {
        Set<String> tokens = new HashSet<>();
        if (raw != null && !raw.isEmpty()) {
            for (String token : raw.split(MULTI_SELECT_SEPARATOR)) {
                tokens.add(token);
            }
        }
        return tokens;
    }
}
