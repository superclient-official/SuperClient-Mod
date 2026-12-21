package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class Spider extends Module {
    private final SliderSetting speed = register(
            new SliderSetting("Climb Speed", "The speed you go up blocks", 0.2f, 0.0f, 2.0f, 0.01f)
    );

    public Spider() {
        super("Spider", "Allows you to climb walls like a spider", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null) return;
        if (!mc.player.horizontalCollision) return;

        Vec3 velocity = mc.player.getDeltaMovement();
        if (velocity.y >= 0.2) return;

        mc.player.setDeltaMovement(velocity.x, speed.getValue(), velocity.z);
    }
}
