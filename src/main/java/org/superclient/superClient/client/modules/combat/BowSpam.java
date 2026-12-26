package org.superclient.superClient.client.modules.combat;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.BlockUtils;
import org.superclient.superClient.client.util.CombatUtil;

public class BowSpam extends Module {
    private final SliderSetting charge = register(
            new SliderSetting("Charge", "How many ticks to draw the bow before releasing", 5.0f, 3.0f, 20.0f, 1.0f)
    );
    private final BooleanSetting onlyWhenHoldingUse = register(
            new BooleanSetting("Only When Holding Use", "Only works while you are holding the use key", false)
    );
    private final BooleanSetting spamCrossbows = register(
            new BooleanSetting("Spam Crossbows", "Shoot loaded crossbows from your hotbar", true)
    );
    private final SliderSetting crossbowDelay = register(
            new SliderSetting("Crossbow Delay", "Ticks between shooting crossbows", 10.0f, 0.0f, 20.0f, 1.0f)
    );

    private int crossbowCooldown;
    private int bowCooldown;

    public BowSpam() {
        super("BowSpam", "Automatically spams bows and loaded crossbows", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.screen != null || mc.player.isSpectator() || mc.player.isDeadOrDying()) return;

        if (crossbowCooldown > 0) crossbowCooldown--;
        if (bowCooldown > 0) bowCooldown--;

        if (spamCrossbows.getValue() && crossbowCooldown <= 0) {
            int crossbowSlot = CombatUtil.findHotbarSlot(
                    stack -> stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack));
            if (crossbowSlot != -1) {
                int previous = mc.player.getInventory().getSelectedSlot();
                BlockUtils.setHotbarSlot(crossbowSlot);
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                BlockUtils.setHotbarSlot(previous);
                crossbowCooldown = Math.round(crossbowDelay.getValue());
                return;
            }
        }

        if (onlyWhenHoldingUse.getValue() && !mc.options.keyUse.isDown()) {
            if (mc.player.isUsingItem()) {
                mc.gameMode.releaseUsingItem(mc.player);
            }
            bowCooldown = 0;
            return;
        }

        if (bowCooldown > 0) return;

        int bowSlot = CombatUtil.findHotbarItem(Items.BOW);
        if (bowSlot == -1) return;

        BlockUtils.setHotbarSlot(bowSlot);

        if (mc.player.isUsingItem()) {
            if (mc.player.getTicksUsingItem() >= Math.round(charge.getValue())) {
                mc.gameMode.releaseUsingItem(mc.player);
                bowCooldown = 2;
            }
        } else {
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        }
    }

    @Override
    protected void onDisable() {
        crossbowCooldown = 0;
        bowCooldown = 0;
    }
}
