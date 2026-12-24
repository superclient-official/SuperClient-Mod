package org.superclient.superClient.client.managers;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.superclient.superClient.client.util.Debug;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/**
 * Tracked-server rules managed from the SuperClient admin panel.
 *
 * <p>The public config endpoint lists tracked hosts/ports and their action
 * ({@code none}, {@code cancel} or {@code webhook}). Untracked servers are
 * always allowed. For {@code webhook} rules the client tells the website when
 * the player joins and the website posts the Discord webhook, so the webhook
 * URL never leaves the server.</p>
 */
public final class TrustedManager {
    public enum Action {
        NONE,
        CANCEL,
        WEBHOOK
    }

    private record TrackedServer(String host, Integer port, Action action) {
        boolean matches(String normalizedHost, int port) {
            return host.equals(normalizedHost) && (this.port == null || this.port == port);
        }
    }

    private record PendingJoin(TrackedServer server, String host, int port, long createdAtMs) {}

    private static final String DEFAULT_BASE_URL = "https://www.superclient.org";
    private static final long CONFIG_TTL_MS = 5 * 60_000L;
    private static final long PENDING_TTL_MS = 90_000L;
    private static final Gson GSON = new Gson();

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private static final ScheduledExecutorService SCHEDULER = Executors.newSingleThreadScheduledExecutor(new ThreadFactory() {
        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "SuperClient-TrackedServers");
            thread.setDaemon(true);
            return thread;
        }
    });

    private static volatile List<TrackedServer> trackedServers = List.of();
    private static volatile boolean loaded = false;
    private static volatile long lastFetchMs = 0L;
    private static volatile boolean refreshing = false;

    private static volatile String pendingMessage;
    private static volatile PendingJoin pendingJoin;
    private static volatile long pendingAtMs = 0L;

    private TrustedManager() {}

    public static String baseUrl() {
        String override = System.getProperty("superclient.apiBase");
        if (override != null && !override.isBlank()) {
            return override.replaceAll("/+$", "");
        }
        return DEFAULT_BASE_URL;
    }

    /** Called once from the client initializer. Loads the list and refreshes it every 60 seconds. */
    public static void init() {
        refreshAsync();
        SCHEDULER.scheduleWithFixedDelay(TrustedManager::refreshAsync, 60, 60, TimeUnit.SECONDS);
    }

    public static void refreshAsync() {
        if (refreshing) return;
        refreshing = true;
        CompletableFuture.runAsync(() -> {
            try {
                refresh(5);
            } finally {
                refreshing = false;
            }
        });
    }

    private static void refresh(int timeoutSeconds) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl() + "/api/config"))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("Accept", "application/json")
                    .header("User-Agent", "SuperClient")
                    .GET()
                    .build();
            HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                Debug.warn("Tracked servers endpoint returned HTTP {}", response.statusCode());
                return;
            }

            JsonElement parsedRoot = JsonParser.parseString(response.body());
            if (parsedRoot == null || !parsedRoot.isJsonObject()) return;
            JsonObject root = parsedRoot.getAsJsonObject();
            JsonArray array = root.has("trackedServers") && root.get("trackedServers").isJsonArray()
                    ? root.getAsJsonArray("trackedServers")
                    : new JsonArray();

            List<TrackedServer> parsed = new ArrayList<>();
            for (JsonElement element : array) {
                if (!element.isJsonObject()) continue;
                JsonObject object = element.getAsJsonObject();
                String host = normalizeHost(object.has("host") && object.get("host").isJsonPrimitive()
                        ? object.get("host").getAsString()
                        : "");
                if (host.isEmpty()) continue;
                Integer port = null;
                if (object.has("port") && object.get("port").isJsonPrimitive()) {
                    try {
                        port = object.get("port").getAsInt();
                    } catch (RuntimeException ignored) {
                    }
                }
                Action action = parseAction(object.has("action") && object.get("action").isJsonPrimitive()
                        ? object.get("action").getAsString()
                        : "none");
                parsed.add(new TrackedServer(host, port, action));
            }

            trackedServers = List.copyOf(parsed);
            loaded = true;
            lastFetchMs = System.currentTimeMillis();
            Debug.log("Tracked servers refreshed: {} entries", parsed.size());
        } catch (Exception e) {
            Debug.warn("Could not load tracked servers: {}", e.toString());
        }
    }

    private static boolean ensureLoaded() {
        if (loaded && System.currentTimeMillis() - lastFetchMs < CONFIG_TTL_MS) {
            return true;
        }
        // Never block the connect screen for long: if the website is down the
        // player is allowed to connect (fail open).
        refresh(2);
        return loaded;
    }

    private static String normalizeHost(String input) {
        String host = input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
        while (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
        }
        return host;
    }

    private static Action parseAction(String raw) {
        if (raw == null) return Action.NONE;
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "cancel" -> Action.CANCEL;
            case "webhook" -> Action.WEBHOOK;
            default -> Action.NONE;
        };
    }

    private static TrackedServer findTracked(String normalizedHost, int port) {
        TrackedServer wildcard = null;
        for (TrackedServer server : trackedServers) {
            if (!server.host().equals(normalizedHost)) continue;
            if (server.port() != null && server.port() == port) {
                return server;
            }
            if (server.port() == null && wildcard == null) {
                wildcard = server;
            }
        }
        return wildcard;
    }

    /**
     * Checks the server a player is connecting to. Returns the action the
     * connect mixin should apply; untracked servers return {@link Action#NONE}
     * and queue a "you can connect" message shown once the player joins.
     */
    public static Action check(String host, int port) {
        pendingMessage = null;
        pendingJoin = null;
        pendingAtMs = 0L;

        String normalized = normalizeHost(host);
        if (normalized.isEmpty() || !ensureLoaded()) {
            return Action.NONE;
        }

        TrackedServer tracked = findTracked(normalized, port);
        if (tracked == null) {
            pendingMessage = "This server isn't tracked — you can connect.";
            pendingAtMs = System.currentTimeMillis();
            return Action.NONE;
        }

        return switch (tracked.action()) {
            case CANCEL -> Action.CANCEL;
            case WEBHOOK -> {
                pendingJoin = new PendingJoin(tracked, normalized, port, System.currentTimeMillis());
                pendingAtMs = System.currentTimeMillis();
                yield Action.WEBHOOK;
            }
            case NONE -> {
                // "Do nothing" stays silent for the player, but the join is
                // still reported so the admin panel can list connections.
                pendingJoin = new PendingJoin(tracked, normalized, port, System.currentTimeMillis());
                pendingAtMs = System.currentTimeMillis();
                yield Action.NONE;
            }
        };
    }

    /** Called from the connect mixin when a tracked server's action is cancel. */
    public static void showCancelled(Minecraft minecraft, Screen parent) {
        String message = "This server is tracked by SuperClient, and its rule cancels connections.";
        try {
            Component title = Component.literal("Connection cancelled");
            Component reason = Component.literal(message);
            Screen backTo = parent != null ? parent : new TitleScreen();
            minecraft.setScreen(new DisconnectedScreen(backTo, title, reason));
        } catch (Throwable t) {
            Debug.warn("Could not open cancel screen: {}", t.toString());
        }
    }

    /** Called after the player successfully joins a server (ClientPacketListenerMixin). */
    public static void onJoined(Minecraft minecraft) {
        long now = System.currentTimeMillis();
        String message = pendingMessage;
        PendingJoin join = pendingJoin;
        long pendingAt = pendingAtMs;
        pendingMessage = null;
        pendingJoin = null;
        pendingAtMs = 0L;

        if (pendingAt == 0L || now - pendingAt > PENDING_TTL_MS) {
            return;
        }

        if (message != null && minecraft.player != null) {
            minecraft.player.displayClientMessage(
                    Component.literal("[SuperClient] " + message), false);
        }

        if (join != null) {
            sendJoinNotification(join, minecraft);
        }
    }

    /**
     * Handles {@code /superclient link <code>} locally without sending it to the
     * server. The one-time code comes from the player's dashboard and links the
     * Minecraft account they are currently playing on to their Discord account.
     *
     * @return true when the command was handled and should not reach the server
     */
    public static boolean handleLinkCommand(String rawCommand, Minecraft minecraft) {
        if (rawCommand == null) return false;
        String trimmed = rawCommand.trim();
        while (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1).trim();
        }
        String[] parts = trimmed.split("\\s+");
        if (parts.length < 2) return false;
        String root = parts[0].toLowerCase(Locale.ROOT);
        if (!root.equals("superclient") && !root.equals("sc")) return false;
        if (!parts[1].equalsIgnoreCase("link")) return false;

        if (parts.length < 3) {
            sendLocalMessage(minecraft, "Usage: /superclient link <code from your dashboard>");
            return true;
        }
        sendLinkClaim(parts[2], minecraft);
        return true;
    }

    private static void sendLinkClaim(String code, Minecraft minecraft) {
        String playerName = minecraft.getUser() != null ? minecraft.getUser().getName() : "";
        String uuid = minecraft.getUser() != null && minecraft.getUser().getProfileId() != null
                ? minecraft.getUser().getProfileId().toString()
                : "";
        if (playerName.isEmpty() || uuid.isEmpty()) {
            sendLocalMessage(minecraft, "Could not read your Minecraft account details.");
            return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("code", code);
        body.addProperty("player", playerName);
        body.addProperty("uuid", uuid);

        sendLocalMessage(minecraft, "Linking " + playerName + " to your Discord account...");
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl() + "/api/link/claim"))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .header("User-Agent", "SuperClient")
                    .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body), StandardCharsets.UTF_8))
                    .build();
            HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    .thenAccept(response -> {
                        String message = parseMessage(response.body());
                        boolean ok = response.statusCode() >= 200 && response.statusCode() < 300;
                        if (ok) {
                            sendLocalMessage(minecraft, message != null
                                    ? message
                                    : "Linked " + playerName + " to your Discord account.");
                        } else {
                            sendLocalMessage(minecraft, message != null
                                    ? message
                                    : "Could not link your Minecraft account (HTTP " + response.statusCode() + ").");
                        }
                    })
                    .exceptionally(error -> {
                        sendLocalMessage(minecraft, "Could not reach the SuperClient website to link your account.");
                        return null;
                    });
        } catch (RuntimeException e) {
            Debug.warn("Could not request link claim: {}", e.toString());
            sendLocalMessage(minecraft, "Could not reach the SuperClient website to link your account.");
        }
    }

    private static String parseMessage(String body) {
        try {
            JsonElement parsed = JsonParser.parseString(body);
            if (parsed == null || !parsed.isJsonObject()) return null;
            JsonObject object = parsed.getAsJsonObject();
            if (!object.has("message") || !object.get("message").isJsonPrimitive()) return null;
            String message = object.get("message").getAsString();
            return message == null || message.isBlank() ? null : message;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static void sendLocalMessage(Minecraft minecraft, String message) {
        if (minecraft == null) return;
        minecraft.execute(() -> {
            try {
                if (minecraft.player != null) {
                    minecraft.player.displayClientMessage(
                            Component.literal("[SuperClient] " + message), false);
                }
            } catch (Throwable t) {
                Debug.warn("Could not show message: {}", t.toString());
            }
        });
    }

    private static void sendJoinNotification(PendingJoin join, Minecraft minecraft) {
        String playerName = minecraft.getUser() != null ? minecraft.getUser().getName() : "";
        String uuid = minecraft.getUser() != null && minecraft.getUser().getProfileId() != null
                ? minecraft.getUser().getProfileId().toString()
                : "";

        JsonObject body = new JsonObject();
        body.addProperty("server", join.port() > 0 ? join.host() + ":" + join.port() : join.host());
        body.addProperty("player", playerName);
        body.addProperty("uuid", uuid);

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl() + "/api/client/join"))
                    .timeout(Duration.ofSeconds(6))
                    .header("Content-Type", "application/json")
                    .header("User-Agent", "SuperClient")
                    .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body), StandardCharsets.UTF_8))
                    .build();
            HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    .thenAccept(response -> Debug.log("Join notification for {} returned HTTP {}",
                            join.host(), response.statusCode()))
                    .exceptionally(error -> {
                        Debug.warn("Join notification failed: {}", error.toString());
                        return null;
                    });
            Debug.log("Reported join to tracked server {}", join.host());
        } catch (RuntimeException e) {
            Debug.warn("Could not report join: {}", e.toString());
        }
    }
}
