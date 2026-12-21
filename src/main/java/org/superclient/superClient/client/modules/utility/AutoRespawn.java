package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;

import org.superclient.superClient.client.modules.settings.SliderSetting;

public class AutoRespawn extends Module {

    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Ticks to wait before respawning", 0.0f, 0.0f, 100.0f, 1.0f)
    );

    private boolean pending = false;
    private int ticksLeft = 0;

    public AutoRespawn() {
        super("AutoRespawn", "Automatically respawns after death", Category.UTILITY);
    }

    /** Called from the setScreen mixin when the death screen would open. */
    public void onDeathScreen() {
        pending = true;
        ticksLeft = Math.round(delay.getValue());
    }

    @Override
    public void onTick() {
        if (!pending) return;
        if (mc.player == null || mc.level == null) {
            pending = false;
            return;
        }
        if (ticksLeft > 0) {
            ticksLeft--;
            return;
        }
        pending = false;
        if (mc.player.isDeadOrDying()) {
            mc.player.respawn();
        }
    }

    @Override
    protected void onDisable() {
        pending = false;
        ticksLeft = 0;
    }
}
