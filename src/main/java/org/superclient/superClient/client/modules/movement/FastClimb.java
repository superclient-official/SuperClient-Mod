package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.TimerManager;

public class FastClimb extends Module {
    private final BooleanSetting timerMode = register(
            new BooleanSetting("Timer Mode", "Use a game timer instead of directly modifying climb velocity", false)
    );
    private final SliderSetting speed = register(
            new SliderSetting("Climb Speed", "Your climb speed", 0.2872f, 0.0f, 1.0f, 0.0001f)
    );
    private final SliderSetting timer = register(
            new SliderSetting("Timer", "The timer value for Timer Mode", 1.436f, 1.0f, 10.0f, 0.001f)
    );

    private boolean hasTimerOverride;

    public FastClimb() {
        super("FastClimb", "Allows you to climb faster", Category.MOVEMENT);
    }

    @Override
    protected void onEnable() {
        hasTimerOverride = false;
    }

    @Override
    protected void onDisable() {
        resetTimer();
    }

    private void resetTimer() {
        if (!hasTimerOverride) return;
        TimerManager.reset();
        hasTimerOverride = false;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null) return;

        if (timerMode.getValue()) {
            if (climbing()) {
                hasTimerOverride = true;
                TimerManager.setOverride(timer.getValue());
            } else {
                resetTimer();
            }
        } else if (climbing()) {
            Vec3 velocity = mc.player.getDeltaMovement();
            mc.player.setDeltaMovement(velocity.x, speed.getValue(), velocity.z);
        }
    }

    private boolean climbing() {
        return (mc.player.horizontalCollision || mc.player.isJumping())
                && (mc.player.onClimbable()
                || (mc.player.getInBlockState().is(Blocks.POWDER_SNOW) && PowderSnowBlock.canEntityWalkOnPowderSnow(mc.player)));
    }
}
