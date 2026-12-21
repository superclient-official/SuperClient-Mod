package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.world.level.block.Blocks;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.TimerManager;

public class NoSlow extends Module {
    public enum WebMode {
        VANILLA,
        TIMER,
        NONE
    }

    private final BooleanSetting items = register(
            new BooleanSetting("Items", "Whether using items slows you down", true)
    );
    private final EnumSetting<WebMode> web = register(
            new EnumSetting<>("Web", "How cobwebs are handled", WebMode.VANILLA)
    );
    private final SliderSetting webTimer = register(
            new SliderSetting("Web Timer", "The timer value for Web Timer mode", 10.0f, 1.0f, 20.0f, 0.5f)
    );
    private final BooleanSetting honeyBlock = register(
            new BooleanSetting("Honey Block", "Whether honey blocks slow you down", true)
    );
    private final BooleanSetting soulSand = register(
            new BooleanSetting("Soul Sand", "Whether soul sand slows you down", true)
    );
    private final BooleanSetting slimeBlock = register(
            new BooleanSetting("Slime Block", "Whether slime blocks slow you down", true)
    );
    private final BooleanSetting berryBush = register(
            new BooleanSetting("Berry Bush", "Whether berry bushes slow you down", true)
    );
    private final BooleanSetting airStrict = register(
            new BooleanSetting("Air Strict", "Bypass anti-cheats like 2b2t's while in air", false)
    );
    private final BooleanSetting fluidDrag = register(
            new BooleanSetting("Fluid Drag", "Whether fluid drag slows you down", false)
    );
    private final BooleanSetting sneaking = register(
            new BooleanSetting("Sneaking", "Whether sneaking slows you down", false)
    );
    private final BooleanSetting hunger = register(
            new BooleanSetting("Hunger", "Whether hunger slows you down", false)
    );
    private final BooleanSetting slowness = register(
            new BooleanSetting("Slowness", "Whether slowness effects slow you down", false)
    );

    private boolean hasTimerOverride;

    public NoSlow() {
        super("NoSlow", "Allows you to move normally when using objects that slow you", Category.MOVEMENT);
    }

    @Override
    protected void onEnable() {
        hasTimerOverride = false;
    }

    @Override
    protected void onDisable() {
        resetTimer();
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null) return;

        if (web.getValue() == WebMode.TIMER
                && mc.level.getBlockState(mc.player.blockPosition()).getBlock() == Blocks.COBWEB
                && !mc.player.onGround()) {
            hasTimerOverride = true;
            TimerManager.setOverride(webTimer.getValue());
        } else {
            resetTimer();
        }
    }

    private void resetTimer() {
        if (!hasTimerOverride) return;
        TimerManager.reset();
        hasTimerOverride = false;
    }

    public boolean airStrict() {
        return isEnabled() && airStrict.getValue() && mc.player != null && mc.player.isUsingItem();
    }

    public boolean items() {
        return isEnabled() && items.getValue();
    }

    public boolean honeyBlock() {
        return isEnabled() && honeyBlock.getValue();
    }

    public boolean soulSand() {
        return isEnabled() && soulSand.getValue();
    }

    public boolean slimeBlock() {
        return isEnabled() && slimeBlock.getValue();
    }

    public boolean cobweb() {
        return isEnabled() && web.getValue() == WebMode.VANILLA;
    }

    public boolean berryBush() {
        return isEnabled() && berryBush.getValue();
    }

    public boolean fluidDrag() {
        return isEnabled() && fluidDrag.getValue();
    }

    public boolean sneaking() {
        return isEnabled() && sneaking.getValue();
    }

    public boolean hunger() {
        return isEnabled() && hunger.getValue();
    }

    public boolean slowness() {
        return isEnabled() && slowness.getValue();
    }
}
