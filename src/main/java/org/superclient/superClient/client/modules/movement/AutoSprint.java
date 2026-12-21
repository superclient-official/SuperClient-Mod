package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Abilities;
import org.superclient.superClient.client.modules.settings.BooleanSetting;

public class AutoSprint extends Module {

    private final BooleanSetting sprintInWater = register(
            new BooleanSetting("Sprint In Water", "Also sprint while in water", false)
    );
    private final BooleanSetting requireFood = register(
            new BooleanSetting("Require Food", "Only sprint when hunger is above 6", true)
    );

    public AutoSprint() {
        super("AutoSprint", "Automatically sprints while moving forward", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null) return;
        LocalPlayer player = mc.player;
        if (player.isSpectator() || player.isPassenger() || player.isFallFlying() || player.isUsingItem()) return;
        if (player.isShiftKeyDown() || player.input == null) return;
        if (!player.input.hasForwardImpulse()) return;

        Abilities abilities = player.getAbilities();
        if (abilities.flying) return;
        if (!abilities.mayfly && requireFood.getValue() && player.getFoodData().getFoodLevel() <= 6) return;
        if (!sprintInWater.getValue() && player.isInWater()) return;

        if (!player.isSprinting()) {
            player.setSprinting(true);
        }
    }

    @Override
    protected void onDisable() {
        if (mc.player != null) {
            mc.player.setSprinting(false);
        }
    }
}
