package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.world.phys.Vec2;
import org.superclient.superClient.client.modules.settings.EnumSetting;

public class AutoJump extends Module {

    public enum JumpWhen {
        SPRINTING,
        WALKING,
        ALWAYS
    }

    private final EnumSetting<JumpWhen> jumpIf = register(
            new EnumSetting<>("Jump If", "When the module should jump", JumpWhen.WALKING)
    );

    public AutoJump() {
        super("AutoJump", "Automatically jumps", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null) return;
        if (!mc.player.onGround() || mc.player.isShiftKeyDown() || mc.player.isSpectator()) return;
        if (mc.player.input == null) return;

        Vec2 move = mc.player.input.getMoveVector();
        boolean moving = move.x != 0.0f || move.y != 0.0f;
        boolean shouldJump = switch (jumpIf.getValue()) {
            case SPRINTING -> mc.player.isSprinting() && moving;
            case WALKING -> moving;
            case ALWAYS -> true;
        };
        if (shouldJump) {
            mc.player.jumpFromGround();
        }
    }
}
