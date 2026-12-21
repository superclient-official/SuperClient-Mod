package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.effect.MobEffects;
import org.superclient.superClient.client.modules.settings.BooleanSetting;

public class NoFall extends Module {

    private final BooleanSetting keepJumping = register(
            new BooleanSetting("Keep Jumping", "Automatically jump again whenever on the ground", false)
    );

    public NoFall() {
        super("NoFall", "Negates all fall damage", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null) return;

        if (keepJumping.getValue() && mc.player.onGround() && !mc.player.isSpectator()) {
            mc.player.jumpFromGround();
        }

        if (!wouldTakeFallDamage()) return;

        // Tell the server we are on the ground so it resets our fall distance,
        // and mirror that locally so the client does not accumulate it either.
        mc.player.fallDistance = 0.0f;
        if (mc.getConnection() != null) {
            mc.getConnection().send(new ServerboundMovePlayerPacket.StatusOnly(true, false));
        }
    }

    private boolean wouldTakeFallDamage() {
        return !mc.player.onGround()
                && mc.player.fallDistance > 3.0f
                && !mc.player.isInWater()
                && !mc.player.isFallFlying()
                && !mc.player.hasEffect(MobEffects.SLOW_FALLING)
                && !mc.player.isSpectator();
    }
}
