package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.client.input.KeyEvent;
import org.superclient.superClient.client.modules.settings.BooleanSetting;

public class AirJump extends Module {

    private final BooleanSetting maintainLevel = register(
            new BooleanSetting("Maintain Level", "Keeps your current Y level while holding the jump key", false)
    );

    private int level;

    public AirJump() {
        super("AirJump", "Lets you jump in mid-air", Category.MOVEMENT);
    }

    @Override
    protected void onEnable() {
        if (mc.player != null) {
            level = mc.player.blockPosition().getY();
        }
    }

    @Override
    public void onRawKeyPress(KeyEvent input) {
        if (mc.player == null || mc.level == null || mc.options == null || mc.screen != null) return;
        if (mc.player.onGround() || mc.player.isSpectator() || mc.player.isDeadOrDying()) return;

        if (mc.options.keyJump.matches(input)) {
            level = mc.player.blockPosition().getY();
            mc.player.jumpFromGround();
        } else if (mc.options.keyShift.matches(input)) {
            level--;
        }
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.options == null) return;
        if (mc.player.isSpectator() || mc.player.isDeadOrDying()) return;
        if (!maintainLevel.getValue() || mc.player.onGround()) return;

        if (mc.player.blockPosition().getY() == level && mc.options.keyJump.isDown()) {
            mc.player.jumpFromGround();
        }
    }
}
