package org.superclient.superClient.client.modules.combat;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.CombatUtil;

public class KillAura extends Module {
    private final SliderSetting range = register(
            new SliderSetting("Range", "Maximum distance to attack targets", 3.5f, 1.0f, 6.0f, 0.1f)
    );
    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Ticks between attacks", 4.0f, 0.0f, 20.0f, 1.0f)
    );
    private final BooleanSetting playersOnly = register(
            new BooleanSetting("Players Only", "Only attack other players", true)
    );
    private final BooleanSetting ignoreInvisible = register(
            new BooleanSetting("Ignore Invisible", "Do not target invisible entities", true)
    );
    private final BooleanSetting rotate = register(
            new BooleanSetting("Rotate", "Look at the target before attacking", true)
    );
    private final BooleanSetting requireCooldown = register(
            new BooleanSetting("Require Cooldown", "Wait until the vanilla attack cooldown is ready", true)
    );
    private final BooleanSetting swing = register(
            new BooleanSetting("Swing", "Swing your hand when attacking", true)
    );

    private int cooldown;

    public KillAura() {
        super("KillAura", "Automatically attacks nearby entities", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.screen != null || mc.player.isSpectator() || mc.player.isDeadOrDying()) return;

        if (cooldown > 0) cooldown--;
        if (cooldown > 0) return;

        LivingEntity target = CombatUtil.findTarget(range.getValue(), playersOnly.getValue(), ignoreInvisible.getValue());
        if (target == null) return;

        if (requireCooldown.getValue() && mc.player.getAttackStrengthScale(0.5f) < 0.9f) return;

        if (rotate.getValue()) CombatUtil.rotateTo(target);
        mc.gameMode.attack(mc.player, target);
        if (swing.getValue()) mc.player.swing(InteractionHand.MAIN_HAND);
        cooldown = Math.round(delay.getValue());
    }

    @Override
    protected void onDisable() {
        cooldown = 0;
    }
}
