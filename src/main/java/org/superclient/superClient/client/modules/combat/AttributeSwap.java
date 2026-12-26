package org.superclient.superClient.client.modules.combat;

import net.minecraft.world.item.ItemStack;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.BlockUtils;
import org.superclient.superClient.client.util.CombatUtil;

public class AttributeSwap extends Module {
    private final SliderSetting minAttackDamage = register(
            new SliderSetting("Min Attack Damage", "Only swap to items with at least this much attack damage",
                    4.0f, 0.0f, 20.0f, 0.5f)
    );
    private final BooleanSetting swapBack = register(
            new BooleanSetting("Swap Back", "Swap back to your previous slot after attacking", true)
    );

    private int previousSlot = -1;
    private int swappedSlot = -1;

    public AttributeSwap() {
        super("AttributeSwap", "Swaps to the item with the highest attack damage before attacking", Category.COMBAT);
    }

    public void beforeAttack() {
        if (mc.player == null || mc.level == null) return;
        if (swappedSlot != -1) return;
        previousSlot = -1;

        int current = mc.player.getInventory().getSelectedSlot();
        ItemStack currentStack = mc.player.getInventory().getItem(current);
        double bestScore = currentStack.isEmpty() ? 0.0 : CombatUtil.getAttackDamage(currentStack);
        int bestSlot = -1;

        for (int slot = 0; slot < 9; slot++) {
            if (slot == current) continue;
            ItemStack stack = mc.player.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            double damage = CombatUtil.getAttackDamage(stack);
            if (damage >= minAttackDamage.getValue() && damage > bestScore + 1.0E-4) {
                bestScore = damage;
                bestSlot = slot;
            }
        }

        if (bestSlot != -1) {
            previousSlot = current;
            swappedSlot = bestSlot;
            BlockUtils.setHotbarSlot(bestSlot);
        }
    }

    public void afterAttack() {
        if (swappedSlot == -1) return;
        if (swapBack.getValue() && previousSlot != -1 && mc.player != null
                && mc.player.getInventory().getSelectedSlot() == swappedSlot) {
            BlockUtils.setHotbarSlot(previousSlot);
        }
        previousSlot = -1;
        swappedSlot = -1;
    }

    @Override
    protected void onDisable() {
        if (swappedSlot != -1 && previousSlot != -1 && mc.player != null
                && mc.player.getInventory().getSelectedSlot() == swappedSlot) {
            BlockUtils.setHotbarSlot(previousSlot);
        }
        previousSlot = -1;
        swappedSlot = -1;
    }
}
