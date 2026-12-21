package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;

import org.superclient.superClient.client.mixin.OptionInstanceAccessor;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class Fullbright extends Module {

    private final SliderSetting gamma = register(
            new SliderSetting("Gamma", "Brightness override value", 16.0f, 1.0f, 16.0f, 0.5f)
    );
    private final BooleanSetting onlyWhenDark = register(
            new BooleanSetting("Only When Dark", "Only boost brightness in dark areas", true)
    );
    private double savedGamma = -1.0;

    public Fullbright() {
        super("Fullbright", "Increases client-side light level so caves and night are bright", Category.UTILITY);
    }

    @Override
    protected void onEnable() {
        if (mc.options != null) {
            savedGamma = mc.options.gamma().get();
        }
    }

    @Override
    public void onTick() {
        if (mc.options == null || mc.player == null || mc.level == null) return;
        if (savedGamma < 0.0) {
            savedGamma = mc.options.gamma().get();
        }

        boolean shouldBoost = !onlyWhenDark.getValue() || isDark();
        double target = shouldBoost ? (double) gamma.getValue() : savedGamma;
        if (Math.abs(mc.options.gamma().get() - target) > 0.001) {
            setGamma(target);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void setGamma(double value) {
        // OptionInstance.set() rejects values outside 0..1, so write the field directly.
        ((OptionInstanceAccessor) (Object) mc.options.gamma()).superclient$setValue(value);
    }

    private boolean isDark() {
        int light = mc.level.getMaxLocalRawBrightness(mc.player.blockPosition());
        return light <= 7;
    }

    @Override
    protected void onDisable() {
        if (mc.options != null && savedGamma >= 0.0) {
            setGamma(savedGamma);
        }
        savedGamma = -1.0;
    }
}
