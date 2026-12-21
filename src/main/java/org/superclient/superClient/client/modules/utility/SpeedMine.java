package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import org.superclient.superClient.client.mixin.MultiPlayerGameModeAccessor;
import org.superclient.superClient.client.modules.settings.BlockSelectorSetting;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.ListMode;

public class SpeedMine extends Module {
    public enum Mode {
        NORMAL,
        HASTE,
        DAMAGE
    }

    public final EnumSetting<Mode> mode = register(
            new EnumSetting<>("Mode", "How SpeedMine speeds up mining", Mode.DAMAGE)
    );
    private final BlockSelectorSetting blocks = register(
            new BlockSelectorSetting("Blocks", "Selected blocks")
    );
    private final EnumSetting<ListMode> blocksFilter = register(
            new EnumSetting<>("Blocks Filter", "How to use the block list setting", ListMode.BLACKLIST)
    );
    public final SliderSetting modifier = register(
            new SliderSetting("Modifier", "Mining speed modifier (1.2 is equivalent to Haste 1)", 1.4f, 0.0f, 10.0f, 0.1f)
    );
    private final SliderSetting hasteAmplifier = register(
            new SliderSetting("Haste Amplifier", "What level of Haste to give you", 2.0f, 1.0f, 5.0f, 1.0f)
    );
    private final BooleanSetting instamine = register(
            new BooleanSetting("Instamine", "Instantly mine blocks under certain conditions", true)
    );
    private final BooleanSetting grimBypass = register(
            new BooleanSetting("Grim Bypass", "Bypasses Grim's fastbreak check", false)
    );

    public SpeedMine() {
        super("SpeedMine", "Allows you to quickly mine blocks", Category.UTILITY);
        mode.onChange(m -> removeHaste());
        hasteAmplifier.onChange(v -> removeHaste());
    }

    @Override
    protected void onDisable() {
        removeHaste();
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.player.isSpectator()) return;

        if (mode.getValue() == Mode.HASTE) {
            MobEffectInstance haste = mc.player.getEffect(MobEffects.HASTE);
            int amplifier = Math.round(hasteAmplifier.getValue()) - 1;
            if (haste == null || haste.getAmplifier() <= amplifier) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.HASTE, -1, amplifier, false, false, false), null);
            }
        } else if (mode.getValue() == Mode.DAMAGE && mc.gameMode instanceof MultiPlayerGameModeAccessor accessor) {
            float progress = accessor.superclient$getBreakingProgress();
            BlockPos pos = accessor.superclient$getCurrentBreakingBlockPos();
            if (pos == null || progress <= 0) return;
            if (progress + mc.level.getBlockState(pos).getDestroyProgress(mc.player, mc.level, pos) >= 0.7f) {
                accessor.superclient$setDestroyProgress(1f);
            }
        }
    }

    private void removeHaste() {
        if (mc.player == null || mc.level == null) return;
        MobEffectInstance haste = mc.player.getEffect(MobEffects.HASTE);
        if (haste != null && !haste.showIcon()) {
            mc.player.removeEffect(MobEffects.HASTE);
        }
    }

    public boolean filter(Block block) {
        return blocksFilter.getValue().allows(blocks.getValue().contains(block));
    }

    public boolean instamine() {
        return isEnabled() && mode.getValue() == Mode.DAMAGE && instamine.getValue();
    }

    public boolean shouldGrimBypass() {
        return isEnabled() && mode.getValue() == Mode.DAMAGE && grimBypass.getValue();
    }
}
