package org.superclient.superClient.client.commands;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.superclient.superClient.client.api.CommandContext;
import org.superclient.superClient.client.managers.CommandManager;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.KeySetting;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Shared parsing and formatting helpers for the built-in commands. */
public final class CommandSupport {
    private static final Map<String, Integer> NAMED_KEYS = new HashMap<>();

    static {
        NAMED_KEYS.put("space", GLFW.GLFW_KEY_SPACE);
        NAMED_KEYS.put("escape", GLFW.GLFW_KEY_ESCAPE);
        NAMED_KEYS.put("esc", GLFW.GLFW_KEY_ESCAPE);
        NAMED_KEYS.put("enter", GLFW.GLFW_KEY_ENTER);
        NAMED_KEYS.put("return", GLFW.GLFW_KEY_ENTER);
        NAMED_KEYS.put("tab", GLFW.GLFW_KEY_TAB);
        NAMED_KEYS.put("backspace", GLFW.GLFW_KEY_BACKSPACE);
        NAMED_KEYS.put("insert", GLFW.GLFW_KEY_INSERT);
        NAMED_KEYS.put("ins", GLFW.GLFW_KEY_INSERT);
        NAMED_KEYS.put("delete", GLFW.GLFW_KEY_DELETE);
        NAMED_KEYS.put("del", GLFW.GLFW_KEY_DELETE);
        NAMED_KEYS.put("right", GLFW.GLFW_KEY_RIGHT);
        NAMED_KEYS.put("arrowright", GLFW.GLFW_KEY_RIGHT);
        NAMED_KEYS.put("left", GLFW.GLFW_KEY_LEFT);
        NAMED_KEYS.put("arrowleft", GLFW.GLFW_KEY_LEFT);
        NAMED_KEYS.put("down", GLFW.GLFW_KEY_DOWN);
        NAMED_KEYS.put("arrowdown", GLFW.GLFW_KEY_DOWN);
        NAMED_KEYS.put("up", GLFW.GLFW_KEY_UP);
        NAMED_KEYS.put("arrowup", GLFW.GLFW_KEY_UP);
        NAMED_KEYS.put("pageup", GLFW.GLFW_KEY_PAGE_UP);
        NAMED_KEYS.put("pgup", GLFW.GLFW_KEY_PAGE_UP);
        NAMED_KEYS.put("pagedown", GLFW.GLFW_KEY_PAGE_DOWN);
        NAMED_KEYS.put("pgdn", GLFW.GLFW_KEY_PAGE_DOWN);
        NAMED_KEYS.put("home", GLFW.GLFW_KEY_HOME);
        NAMED_KEYS.put("end", GLFW.GLFW_KEY_END);
        NAMED_KEYS.put("capslock", GLFW.GLFW_KEY_CAPS_LOCK);
        NAMED_KEYS.put("scrolllock", GLFW.GLFW_KEY_SCROLL_LOCK);
        NAMED_KEYS.put("numlock", GLFW.GLFW_KEY_NUM_LOCK);
        NAMED_KEYS.put("printscreen", GLFW.GLFW_KEY_PRINT_SCREEN);
        NAMED_KEYS.put("prtsc", GLFW.GLFW_KEY_PRINT_SCREEN);
        NAMED_KEYS.put("pause", GLFW.GLFW_KEY_PAUSE);
        NAMED_KEYS.put("minus", GLFW.GLFW_KEY_MINUS);
        NAMED_KEYS.put("equal", GLFW.GLFW_KEY_EQUAL);
        NAMED_KEYS.put("equals", GLFW.GLFW_KEY_EQUAL);
        NAMED_KEYS.put("leftbracket", GLFW.GLFW_KEY_LEFT_BRACKET);
        NAMED_KEYS.put("lbracket", GLFW.GLFW_KEY_LEFT_BRACKET);
        NAMED_KEYS.put("bracketleft", GLFW.GLFW_KEY_LEFT_BRACKET);
        NAMED_KEYS.put("rightbracket", GLFW.GLFW_KEY_RIGHT_BRACKET);
        NAMED_KEYS.put("rbracket", GLFW.GLFW_KEY_RIGHT_BRACKET);
        NAMED_KEYS.put("bracketright", GLFW.GLFW_KEY_RIGHT_BRACKET);
        NAMED_KEYS.put("backslash", GLFW.GLFW_KEY_BACKSLASH);
        NAMED_KEYS.put("semicolon", GLFW.GLFW_KEY_SEMICOLON);
        NAMED_KEYS.put("apostrophe", GLFW.GLFW_KEY_APOSTROPHE);
        NAMED_KEYS.put("quote", GLFW.GLFW_KEY_APOSTROPHE);
        NAMED_KEYS.put("grave", GLFW.GLFW_KEY_GRAVE_ACCENT);
        NAMED_KEYS.put("graveaccent", GLFW.GLFW_KEY_GRAVE_ACCENT);
        NAMED_KEYS.put("backtick", GLFW.GLFW_KEY_GRAVE_ACCENT);
        NAMED_KEYS.put("comma", GLFW.GLFW_KEY_COMMA);
        NAMED_KEYS.put("period", GLFW.GLFW_KEY_PERIOD);
        NAMED_KEYS.put("dot", GLFW.GLFW_KEY_PERIOD);
        NAMED_KEYS.put("slash", GLFW.GLFW_KEY_SLASH);
        NAMED_KEYS.put("leftshift", GLFW.GLFW_KEY_LEFT_SHIFT);
        NAMED_KEYS.put("lshift", GLFW.GLFW_KEY_LEFT_SHIFT);
        NAMED_KEYS.put("shift", GLFW.GLFW_KEY_LEFT_SHIFT);
        NAMED_KEYS.put("rightshift", GLFW.GLFW_KEY_RIGHT_SHIFT);
        NAMED_KEYS.put("rshift", GLFW.GLFW_KEY_RIGHT_SHIFT);
        NAMED_KEYS.put("leftctrl", GLFW.GLFW_KEY_LEFT_CONTROL);
        NAMED_KEYS.put("lctrl", GLFW.GLFW_KEY_LEFT_CONTROL);
        NAMED_KEYS.put("ctrl", GLFW.GLFW_KEY_LEFT_CONTROL);
        NAMED_KEYS.put("control", GLFW.GLFW_KEY_LEFT_CONTROL);
        NAMED_KEYS.put("rightctrl", GLFW.GLFW_KEY_RIGHT_CONTROL);
        NAMED_KEYS.put("rctrl", GLFW.GLFW_KEY_RIGHT_CONTROL);
        NAMED_KEYS.put("leftalt", GLFW.GLFW_KEY_LEFT_ALT);
        NAMED_KEYS.put("lalt", GLFW.GLFW_KEY_LEFT_ALT);
        NAMED_KEYS.put("alt", GLFW.GLFW_KEY_LEFT_ALT);
        NAMED_KEYS.put("rightalt", GLFW.GLFW_KEY_RIGHT_ALT);
        NAMED_KEYS.put("ralt", GLFW.GLFW_KEY_RIGHT_ALT);
        NAMED_KEYS.put("kpdecimal", GLFW.GLFW_KEY_KP_DECIMAL);
        NAMED_KEYS.put("kpdivide", GLFW.GLFW_KEY_KP_DIVIDE);
        NAMED_KEYS.put("kpmultiply", GLFW.GLFW_KEY_KP_MULTIPLY);
        NAMED_KEYS.put("kpsubtract", GLFW.GLFW_KEY_KP_SUBTRACT);
        NAMED_KEYS.put("kpadd", GLFW.GLFW_KEY_KP_ADD);
        NAMED_KEYS.put("kpenter", GLFW.GLFW_KEY_KP_ENTER);
        NAMED_KEYS.put("kpequal", GLFW.GLFW_KEY_KP_EQUAL);
    }

    private CommandSupport() {}

    public record ModuleLookup(Module module, String error) {}

    public static Module moduleArg(CommandContext ctx, int index) {
        String query = ctx.arg(index);
        if (query == null || query.isBlank()) {
            ctx.sendUsage();
            return null;
        }
        ModuleLookup result = lookupModule(query);
        if (result.error() != null) {
            ctx.reply(result.error());
        }
        return result.module();
    }

    public static ModuleLookup lookupModule(String query) {
        List<Module> modules = ModuleManager.getModules();
        String compact = compact(query);
        if (compact.isEmpty()) {
            return new ModuleLookup(null, "Please provide a module name.");
        }

        for (Module module : modules) {
            if (module.getName().equalsIgnoreCase(query.trim())) {
                return new ModuleLookup(module, null);
            }
        }

        List<Module> prefix = new ArrayList<>();
        List<Module> contains = new ArrayList<>();
        for (Module module : modules) {
            String name = compact(module.getName());
            if (name.startsWith(compact)) {
                prefix.add(module);
            } else if (name.contains(compact)) {
                contains.add(module);
            }
        }
        if (prefix.size() == 1) return new ModuleLookup(prefix.get(0), null);
        if (prefix.size() > 1) return new ModuleLookup(null, ambiguous("module", query, prefix));
        if (contains.size() == 1) return new ModuleLookup(contains.get(0), null);
        if (contains.size() > 1) return new ModuleLookup(null, ambiguous("module", query, contains));

        List<String> names = modules.stream().map(Module::getName).toList();
        List<String> suggestions = closest(query, names, 3, 4);
        String message = "Unknown module \"" + query + "\".";
        if (!suggestions.isEmpty()) {
            message += " Did you mean: " + String.join(", ", suggestions) + "?";
        }
        return new ModuleLookup(null, message);
    }

    public static String compact(String value) {
        if (value == null) return "";
        return value.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s_\\-]+", "");
    }

    private static String ambiguous(String kind, String query, List<Module> matches) {
        List<String> names = matches.stream().map(Module::getName).limit(6).toList();
        String suffix = matches.size() > names.size() ? ", ..." : "";
        return "Ambiguous " + kind + " \"" + query + "\": " + String.join(", ", names) + suffix;
    }

    public static Boolean parseBoolean(String value) {
        if (value == null) return null;
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "on", "true", "yes", "1", "enable", "enabled" -> Boolean.TRUE;
            case "off", "false", "no", "0", "disable", "disabled" -> Boolean.FALSE;
            default -> null;
        };
    }

    public static int parsePage(String value) {
        if (value == null) return 1;
        try {
            return Math.max(1, Integer.parseInt(value.trim()));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    public static boolean isInteger(String value) {
        if (value == null || value.isBlank()) return false;
        try {
            Integer.parseInt(value.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** Parses a key name such as "r", "f6", "mouse4", "space" or "none". */
    public static Integer parseKey(String raw) {
        if (raw == null) return null;
        String compact = compact(raw);
        if (compact.isEmpty()) return null;

        switch (compact) {
            case "none", "unbind", "clear", "null", "unknown" -> {
                return GLFW.GLFW_KEY_UNKNOWN;
            }
            case "mouseleft", "lmb", "mouse1" -> {
                return KeySetting.mouseCode(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            }
            case "mouseright", "rmb", "mouse2" -> {
                return KeySetting.mouseCode(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            }
            case "mousemiddle", "mmb", "mouse3" -> {
                return KeySetting.mouseCode(GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
            }
            default -> {
            }
        }

        if (compact.startsWith("mouse") && compact.length() > 5) {
            try {
                int button = Integer.parseInt(compact.substring(5)) - 1;
                if (button >= 0 && button <= 7) {
                    return KeySetting.mouseCode(button);
                }
            } catch (NumberFormatException ignored) {
            }
            return null;
        }

        Integer named = NAMED_KEYS.get(compact);
        if (named != null) return named;

        if (compact.matches("kp[0-9]")) {
            return GLFW.GLFW_KEY_KP_0 + (compact.charAt(2) - '0');
        }

        if (compact.length() == 1) {
            char c = Character.toUpperCase(compact.charAt(0));
            if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) {
                return (int) c;
            }
        }

        if (compact.matches("f([1-9]|1[0-9]|2[0-5])")) {
            return GLFW.GLFW_KEY_F1 + Integer.parseInt(compact.substring(1)) - 1;
        }

        try {
            return Integer.parseInt(compact);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public static String keyDisplay(int keyCode) {
        return KeySetting.keyName(keyCode);
    }

    public static void sendPage(CommandContext ctx, String header, List<String> lines,
                                int page, int pageSize, String pageHint) {
        int totalPages = Math.max(1, (lines.size() + pageSize - 1) / pageSize);
        int current = Math.max(1, Math.min(page, totalPages));
        ctx.reply(header + (totalPages > 1 ? " (page " + current + "/" + totalPages + ")" : ""));
        int start = (current - 1) * pageSize;
        int end = Math.min(lines.size(), start + pageSize);
        for (int i = start; i < end; i++) {
            ctx.reply(lines.get(i));
        }
        if (current < totalPages && pageHint != null && !pageHint.isBlank()) {
            ctx.reply("Next page: " + pageHint + " " + (current + 1));
        }
    }

    public static void sendPage(Minecraft minecraft, String header, List<String> lines,
                                int page, int pageSize, String pageHint) {
        int totalPages = Math.max(1, (lines.size() + pageSize - 1) / pageSize);
        int current = Math.max(1, Math.min(page, totalPages));
        CommandManager.reply(minecraft, header + (totalPages > 1 ? " (page " + current + "/" + totalPages + ")" : ""));
        int start = (current - 1) * pageSize;
        int end = Math.min(lines.size(), start + pageSize);
        for (int i = start; i < end; i++) {
            CommandManager.reply(minecraft, lines.get(i));
        }
        if (current < totalPages && pageHint != null && !pageHint.isBlank()) {
            CommandManager.reply(minecraft, "Next page: " + pageHint + " " + (current + 1));
        }
    }

    /** Returns the candidates within maxDistance of query, closest first. */
    public static List<String> closest(String query, Collection<String> candidates, int limit, int maxDistance) {
        String target = query == null ? "" : query.toLowerCase(Locale.ROOT);
        record Scored(String value, int distance) {}
        List<Scored> scored = new ArrayList<>();
        for (String candidate : candidates) {
            int distance = levenshtein(target, candidate.toLowerCase(Locale.ROOT));
            if (distance <= maxDistance) {
                scored.add(new Scored(candidate, distance));
            }
        }
        scored.sort(Comparator.comparingInt(Scored::distance).thenComparing(Scored::value, String.CASE_INSENSITIVE_ORDER));
        List<String> result = new ArrayList<>();
        for (Scored entry : scored) {
            if (result.size() >= limit) break;
            result.add(entry.value());
        }
        return result;
    }

    public static int levenshtein(String a, String b) {
        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[b.length()];
    }

    public static String truncate(String value, int maxLength) {
        if (value == null) return "";
        if (value.length() <= maxLength) return value;
        if (maxLength <= 3) return value.substring(0, Math.max(0, maxLength));
        return value.substring(0, maxLength - 3) + "...";
    }
}
