package org.superclient.superClient.client.modules.combat;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.EnumSetting;

public class Criticals extends Module {
    public enum Mode {
        Packet,
        UpdatedNCP,
        OldNCP
    }

    private final EnumSetting<Mode> mode = register(
            new EnumSetting<>("Mode", "Packet sequence used to spoof critical hits", Mode.Packet)
    );

    private boolean active;

    public Criticals() {
        super("Criticals", "Performs critical attacks when you hit your target", Category.COMBAT);
    }

    /** Called before the vanilla attack packet is sent. */
    public void beforeAttack(Entity target) {
        active = false;
        if (mc.player == null || mc.level == null || mc.getConnection() == null) return;
        if (!(target instanceof LivingEntity living) || !living.isAlive()) return;
        if (!mc.player.onGround() || mc.player.isInWater() || mc.player.isInLava()
                || mc.player.onClimbable() || mc.player.isFallFlying()) return;

        switch (mode.getValue()) {
            case Packet -> {
                sendOffset(0.0625);
                active = true;
            }
            case UpdatedNCP -> {
                sendOffset(0.0000008);
                active = true;
            }
            case OldNCP -> {
                sendOffset(0.11);
                sendOffset(0.1100013579);
                active = true;
            }
        }
    }

    /** Called after the vanilla attack packet has been sent. */
    public void afterAttack() {
        if (!active) return;
        active = false;
        if (mode.getValue() == Mode.OldNCP) {
            sendOffset(0.0000013579);
        } else {
            sendOffset(0.0);
        }
    }

    private void sendOffset(double offset) {
        if (mc.player == null || mc.getConnection() == null) return;
        mc.getConnection().send(new ServerboundMovePlayerPacket.Pos(
                mc.player.getX(), mc.player.getY() + offset, mc.player.getZ(), false, false));
    }

    @Override
    protected void onDisable() {
        active = false;
    }
}
