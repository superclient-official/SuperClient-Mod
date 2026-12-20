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
}
