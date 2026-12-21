package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;

import org.superclient.superClient.client.mixin.MinecraftAccessor;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class AutoClicker extends Module {

    public enum Mode {
        Disabled,
        Hold,
        Press
    }

    private final BooleanSetting inScreens = register(
            new BooleanSetting("While In Screens", "Whether to click while a screen is open", true)
    );
    private final EnumSetting<Mode> leftClickMode = register(
            new EnumSetting<>("Mode Left", "The method of clicking for left clicks", Mode.Press)
    );
    private final SliderSetting leftClickDelay = register(
            new SliderSetting("Delay Left", "Ticks between left clicks in Press mode", 2.0f, 0.0f, 60.0f, 1.0f)
    );
    private final EnumSetting<Mode> rightClickMode = register(
            new EnumSetting<>("Mode Right", "The method of clicking for right clicks", Mode.Press)
    );
    private final SliderSetting rightClickDelay = register(
            new SliderSetting("Delay Right", "Ticks between right clicks in Press mode", 2.0f, 0.0f, 60.0f, 1.0f)
    );

    private int leftClickTimer;
    private int rightClickTimer;

    public AutoClicker() {
        super("AutoClicker", "Automatically clicks", Category.UTILITY);
    }

    @Override
    protected void onEnable() {
        leftClickTimer = 0;
        rightClickTimer = 0;
        if (mc.options != null) {
            mc.options.keyAttack.setDown(false);
            mc.options.keyUse.setDown(false);
        }
    }

    @Override
    protected void onDisable() {
        if (mc.options != null) {
            mc.options.keyAttack.setDown(false);
            mc.options.keyUse.setDown(false);
        }
    }

    @Override
    public void onTick() {
        if (mc.options == null || mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (!inScreens.getValue() && mc.screen != null) return;

        MinecraftAccessor accessor = (MinecraftAccessor) (Object) mc;

        switch (leftClickMode.getValue()) {
            case Disabled -> {
            }
            case Hold -> mc.options.keyAttack.setDown(true);
            case Press -> {
                leftClickTimer++;
                if (leftClickTimer > Math.round(leftClickDelay.getValue())) {
                    accessor.superclient$startAttack();
                    leftClickTimer = 0;
                }
            }
        }

        switch (rightClickMode.getValue()) {
            case Disabled -> {
            }
            case Hold -> mc.options.keyUse.setDown(true);
            case Press -> {
                rightClickTimer++;
                if (rightClickTimer > Math.round(rightClickDelay.getValue())) {
                    accessor.superclient$startUseItem();
                    rightClickTimer = 0;
                }
            }
        }
    }
}
