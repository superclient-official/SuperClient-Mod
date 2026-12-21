package org.superclient.superClient.client.util;

/**
 * Lightweight game-speed override used by timer-based module modes
 * (FastClimb timer mode, NoSlow web timer mode).
 */
public final class TimerManager {
    private static double override = 1.0;

    private TimerManager() {}

    public static void setOverride(double value) {
        override = value;
    }

    public static void reset() {
        override = 1.0;
    }

    public static double getMultiplier() {
        return override;
    }
}
