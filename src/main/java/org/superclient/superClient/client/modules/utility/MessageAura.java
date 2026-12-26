package org.superclient.superClient.client.modules.utility;

import net.minecraft.world.entity.player.Player;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.modules.settings.StringSetting;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class MessageAura extends Module {
    private final StringSetting message = register(
            new StringSetting("Message", "Message to send to players; separate multiple messages with ';'",
                    "Hello!")
    );
    private final SliderSetting range = register(
            new SliderSetting("Range", "Distance at which players are messaged", 64.0f, 1.0f, 256.0f, 1.0f)
    );
    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Ticks between sending messages", 10.0f, 0.0f, 100.0f, 1.0f)
    );

    private final Set<UUID> known = new HashSet<>();
    private final Deque<String> queue = new ArrayDeque<>();
    private int cooldown;
    private int messageIndex;

    public MessageAura() {
        super("MessageAura", "Sends a message to players that enter your range", Category.UTILITY);
    }

    @Override
    protected void onEnable() {
        known.clear();
        queue.clear();
        cooldown = 0;
        messageIndex = 0;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.getConnection() == null) return;
        if (mc.player.isSpectator() || mc.player.isDeadOrDying()) return;

        double rangeSq = range.getValue() * range.getValue();
        Set<UUID> nearby = new HashSet<>();
        List<Player> newPlayers = new ArrayList<>();

        for (Player player : mc.level.players()) {
            if (player == mc.player) continue;
            if (player.isSpectator()) continue;
            if (mc.player.distanceToSqr(player) > rangeSq) continue;
            UUID uuid = player.getUUID();
            nearby.add(uuid);
            if (known.add(uuid)) {
                newPlayers.add(player);
            }
        }
        known.retainAll(nearby);

        if (!newPlayers.isEmpty()) {
            List<String> messages = getMessages();
            for (Player player : newPlayers) {
                if (!messages.isEmpty()) {
                    queue.add(player.getScoreboardName());
                }
            }
        }

        if (cooldown > 0) {
            cooldown--;
            return;
        }

        if (queue.isEmpty()) return;

        List<String> messages = getMessages();
        if (messages.isEmpty()) {
            queue.clear();
            return;
        }

        String playerName = queue.poll();
        String text = messages.get(messageIndex % messages.size());
        messageIndex++;
        mc.getConnection().sendCommand("msg " + playerName + " " + text);
        cooldown = Math.round(delay.getValue());
    }

    private List<String> getMessages() {
        List<String> result = new ArrayList<>();
        String raw = message.getValue();
        if (raw == null) return result;
        for (String part : raw.split(";")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) result.add(trimmed);
        }
        return result;
    }

    @Override
    protected void onDisable() {
        known.clear();
        queue.clear();
        cooldown = 0;
        messageIndex = 0;
    }
}
