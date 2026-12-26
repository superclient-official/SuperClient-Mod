package org.superclient.superClient.client.modules.utility;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.CombatUtil;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class Notifier extends Module {
    private static final int EVENT_DEATH = 3;
    private static final int EVENT_TOTEM_POP = 35;

    private final BooleanSetting players = register(
            new BooleanSetting("Players", "Notify when players enter or leave your range", true)
    );
    private final BooleanSetting enter = register(
            new BooleanSetting("Enter", "Notify when a player enters your range", true)
    );
    private final BooleanSetting leave = register(
            new BooleanSetting("Leave", "Notify when a player leaves your range", true)
    );
    private final SliderSetting range = register(
            new SliderSetting("Range", "Distance used for player enter and leave notifications",
                    64.0f, 1.0f, 256.0f, 1.0f)
    );
    private final BooleanSetting totemPops = register(
            new BooleanSetting("Totem Pops", "Notify when an entity pops a totem", true)
    );
    private final BooleanSetting deaths = register(
            new BooleanSetting("Deaths", "Notify when an entity dies", true)
    );

    private final Map<UUID, String> tracked = new HashMap<>();
    private boolean seeded;

    public Notifier() {
        super("Notifier", "Notifies you about nearby players, totem pops and deaths", Category.UTILITY);
    }

    @Override
    protected void onEnable() {
        tracked.clear();
        seeded = false;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null) return;
        if (mc.player.isSpectator() || mc.player.isDeadOrDying()) return;

        double rangeSq = range.getValue() * range.getValue();
        Map<UUID, String> nearby = new HashMap<>();
        for (Player player : mc.level.players()) {
            if (player == mc.player) continue;
            if (mc.player.distanceToSqr(player) > rangeSq) continue;
            nearby.put(player.getUUID(), player.getName().getString());
        }

        if (!seeded) {
            tracked.putAll(nearby);
            seeded = true;
            return;
        }

        for (Map.Entry<UUID, String> entry : nearby.entrySet()) {
            if (!tracked.containsKey(entry.getKey())) {
                if (players.getValue() && enter.getValue()) {
                    CombatUtil.notifyChat("[Notifier] " + entry.getValue() + " entered your range");
                }
            }
        }

        Iterator<Map.Entry<UUID, String>> iterator = tracked.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, String> entry = iterator.next();
            if (!nearby.containsKey(entry.getKey())) {
                if (players.getValue() && leave.getValue()) {
                    CombatUtil.notifyChat("[Notifier] " + entry.getValue() + " left your range");
                }
                iterator.remove();
            }
        }

        tracked.putAll(nearby);
    }

    /** Called from the client packet listener for ClientboundEntityEventPacket. */
    public void onEntityEvent(int eventId, Entity entity) {
        if (!isEnabled() || entity == null || mc.player == null) return;
        if (eventId != EVENT_TOTEM_POP && eventId != EVENT_DEATH) return;
        if (!(entity instanceof LivingEntity)) return;

        String name = entity == mc.player ? "You" : entity.getName().getString();
        if (eventId == EVENT_TOTEM_POP) {
            if (!totemPops.getValue()) return;
            CombatUtil.notifyChat("[Notifier] " + name + (entity == mc.player ? " popped a totem" : " popped a totem"));
        } else {
            if (!deaths.getValue()) return;
            CombatUtil.notifyChat("[Notifier] " + name + (entity == mc.player ? " died" : " died"));
        }
    }

    @Override
    protected void onDisable() {
        tracked.clear();
        seeded = false;
    }
}
