package org.superclient.superClient.client.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Central logger for SuperClient. Everything is silent unless debug mode is enabled
 * in the client settings.
 */
public final class Debug {
    private static final Logger LOG = LoggerFactory.getLogger("SuperClient");
    private static boolean enabled = false;

    private Debug() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static void log(String message) {
        if (!enabled) return;
        LOG.info("[SuperClient][DEBUG] {}", message);
    }

    public static void log(String message, Object... args) {
        if (!enabled) return;
        LOG.info("[SuperClient][DEBUG] " + message, args);
    }

    public static void warn(String message, Object... args) {
        if (!enabled) return;
        LOG.warn("[SuperClient][DEBUG] " + message, args);
    }

    public static void error(String message, Throwable t) {
        if (!enabled) return;
        LOG.error("[SuperClient][DEBUG] " + message, t);
    }
}
