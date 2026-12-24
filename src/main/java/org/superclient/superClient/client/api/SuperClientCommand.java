package org.superclient.superClient.client.api;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A client-side chat command invoked as {@code /superclient <name> [args...]}
 * (or with the short root {@code /sc}). Register instances with
 * {@link SuperClientAPI#registerCommand(SuperClientCommand)}.
 *
 * <pre>{@code
 * api.registerCommand(SuperClientCommand.builder("hello")
 *         .description("Say hello")
 *         .alias("hi")
 *         .executor(ctx -> ctx.reply("Hello, " + ctx.arg(0, "world") + "!"))
 *         .build());
 * }</pre>
 */
public final class SuperClientCommand {
    private static final Pattern NAME_PATTERN = Pattern.compile("[a-z0-9][a-z0-9_-]{0,31}");

    private final String name;
    private final String description;
    private final String usage;
    private final List<String> aliases;
    private final CommandExecutor executor;

    private SuperClientCommand(Builder builder) {
        this.name = builder.name;
        this.description = builder.description == null ? "" : builder.description.trim();
        this.usage = builder.usage == null || builder.usage.isBlank()
                ? "/superclient " + builder.name
                : builder.usage.trim();
        this.aliases = List.copyOf(builder.aliases);
        this.executor = builder.executor;
    }

    public static Builder builder(String name) {
        return new Builder(name);
    }

    /** Shorthand for a command with a description and no aliases or custom usage. */
    public static SuperClientCommand of(String name, String description, CommandExecutor executor) {
        return builder(name).description(description).executor(executor).build();
    }

    /** Lowercase command name (the part after {@code /superclient}). */
    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    /** How the command is shown in help, e.g. {@code /superclient link <code>}. */
    public String usage() {
        return usage;
    }

    /** Alternate names for this command, lowercase, without duplicates. */
    public List<String> aliases() {
        return aliases;
    }

    public CommandExecutor executor() {
        return executor;
    }

    /** True when {@code value} is a valid command name or alias: 1–32 chars of a–z, 0–9, _ or -. */
    public static boolean isValidName(String value) {
        return value != null && NAME_PATTERN.matcher(normalizeName(value)).matches();
    }

    public static String normalizeName(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    public static final class Builder {
        private final String name;
        private String description = "";
        private String usage;
        private final Set<String> aliases = new LinkedHashSet<>();
        private CommandExecutor executor;

        private Builder(String rawName) {
            String normalized = normalizeName(rawName);
            if (!NAME_PATTERN.matcher(normalized).matches()) {
                throw new IllegalArgumentException(
                        "Invalid command name '" + rawName + "': use 1-32 characters a-z, 0-9, '_' or '-'.");
            }
            this.name = normalized;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder usage(String usage) {
            this.usage = usage;
            return this;
        }

        public Builder alias(String alias) {
            String normalized = normalizeName(alias);
            if (!NAME_PATTERN.matcher(normalized).matches()) {
                throw new IllegalArgumentException(
                        "Invalid command alias '" + alias + "': use 1-32 characters a-z, 0-9, '_' or '-'.");
            }
            if (!normalized.equals(name)) {
                aliases.add(normalized);
            }
            return this;
        }

        public Builder aliases(String... aliases) {
            if (aliases != null) {
                for (String alias : aliases) {
                    if (alias != null) alias(alias);
                }
            }
            return this;
        }

        public Builder executor(CommandExecutor executor) {
            this.executor = executor;
            return this;
        }

        public SuperClientCommand build() {
            Objects.requireNonNull(executor, "executor");
            return new SuperClientCommand(this);
        }
    }
}
