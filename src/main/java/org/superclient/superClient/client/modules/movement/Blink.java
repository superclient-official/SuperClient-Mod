package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

import java.util.ArrayList;
import java.util.List;

public class Blink extends Module {

    private final SliderSetting pulseDelay = register(
            new SliderSetting("Pulse Delay", "After this many ticks send all packets and start blinking again (0 = off)",
                    0.0f, 0.0f, 60.0f, 1.0f)
    );
    private final BooleanSetting cancelOnDisable = register(
            new BooleanSetting("Cancel On Disable", "Discard held packets and return to where you started when disabled", false)
    );

    private final List<ServerboundMovePlayerPacket> packets = new ArrayList<>();
    private Vec3 start = Vec3.ZERO;
    private boolean cancelled = false;
    private boolean sending = false;
    private int timer = 0;

    public Blink() {
        super("Blink", "Suspends your movement packets and sends them all at once on disable", Category.MOVEMENT);
    }

    @Override
    protected void onEnable() {
        packets.clear();
        cancelled = false;
        sending = false;
        timer = 0;
        start = mc.player != null ? mc.player.position() : Vec3.ZERO;
    }

    @Override
    protected void onDisable() {
        if (mc.player != null && mc.level != null) {
            if (cancelled) {
                synchronized (packets) {
                    packets.clear();
                }
                mc.player.setPos(start.x, start.y, start.z);
                mc.player.setDeltaMovement(Vec3.ZERO);
            } else {
                dumpPackets();
            }
        } else {
            synchronized (packets) {
                packets.clear();
            }
        }
        cancelled = false;
        sending = false;
        timer = 0;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null) {
            synchronized (packets) {
                packets.clear();
            }
            timer = 0;
            return;
        }

        timer++;
        int delay = Math.round(pulseDelay.getValue());
        if (delay > 0 && timer >= delay) {
            dumpPackets();
            start = mc.player.position();
            timer = 0;
        }
    }

    /** Called from the Connection mixin. Returns true when the packet should be cancelled. */
    public boolean capture(Packet<?> packet) {
        if (sending) return false;
        if (mc.player == null || mc.level == null) return false;
        if (!(packet instanceof ServerboundMovePlayerPacket move)) return false;

        synchronized (packets) {
            ServerboundMovePlayerPacket prev = packets.isEmpty() ? null : packets.get(packets.size() - 1);
            if (prev != null
                    && move.isOnGround() == prev.isOnGround()
                    && move.getYRot(-1) == prev.getYRot(-1)
                    && move.getXRot(-1) == prev.getXRot(-1)
                    && move.getX(-1) == prev.getX(-1)
                    && move.getY(-1) == prev.getY(-1)
                    && move.getZ(-1) == prev.getZ(-1)) {
                return true;
            }
            packets.add(move);
        }
        return true;
    }

    private void dumpPackets() {
        sending = true;
        try {
            synchronized (packets) {
                if (mc.getConnection() != null) {
                    for (ServerboundMovePlayerPacket packet : packets) {
                        mc.getConnection().send(packet);
                    }
                }
                packets.clear();
            }
        } finally {
            sending = false;
        }
    }
}
