package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.world.phys.AABB;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class Parkour extends Module {
    private final SliderSetting edgeDistance = register(
            new SliderSetting("Edge Distance", "How far from the edge should you jump", 0.001f, 0.001f, 0.1f, 0.001f)
    );

    public Parkour() {
        super("Parkour", "Automatically jumps at the edges of blocks", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.options == null) return;
        if (!mc.player.onGround() || mc.options.keyJump.isDown()) return;
        if (mc.player.isShiftKeyDown() || mc.options.keyShift.isDown()) return;

        AABB box = mc.player.getBoundingBox();
        AABB adjustedBox = box.move(0, -0.5, 0).inflate(-edgeDistance.getValue(), 0, -edgeDistance.getValue());

        if (mc.level.getBlockCollisions(mc.player, adjustedBox).iterator().hasNext()) return;

        mc.player.jumpFromGround();
    }
}
