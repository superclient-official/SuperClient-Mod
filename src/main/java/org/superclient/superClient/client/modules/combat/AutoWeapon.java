package org.superclient.superClient.client.modules.combat;

import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.BlockUtils;
import org.superclient.superClient.client.util.CombatUtil;

public class AutoWeapon extends Module {
    private final BooleanSetting antiBreak = register(
            new BooleanSetting("Anti Break", "Do not switch to weapons that are almost broken", false)
    );
    private final SliderSetting breakDurability = register(
            new SliderSetting("Break Durability", "Durability percentage at which a weapon is considered too damaged",
                    5.0f, 1.0f, 100.0f, 1.0f)
    );

    public AutoWeapon() {
        super("AutoWeapon", "Switches to the best weapon for the target before attacking", Category.COMBAT);
    }

    public void beforeAttack(Entity target) {
        if (mc.player == null || mc.level == null || mc.screen != null) return;

        int current = mc.player.getInventory().getSelectedSlot();
        ItemStack currentStack = mc.player.getInventory().getItem(current);
        double bestScore = currentStack.isEmpty() ? -1.0 : score(currentStack, target);
        int bestSlot = -1;

        for (int slot = 0; slot < 9; slot++) {
            if (slot == current) continue;
            ItemStack stack = mc.player.getInventory().getItem(slot);
            if (!CombatUtil.isWeapon(stack)) continue;
            if (antiBreak.getValue() && isTooDamaged(stack)) continue;
            double score = score(stack, target);
            if (score > bestScore + 0.05) {
                bestScore = score;
                bestSlot = slot;
            }
        }

        if (bestSlot != -1) BlockUtils.setHotbarSlot(bestSlot);
    }

    private double score(ItemStack stack, Entity target) {
        double damage = CombatUtil.getAttackDamage(stack);
        damage += CombatUtil.getEnchantLevel(stack, Enchantments.SHARPNESS) * 0.5;
        if (target != null) {
            if (target.getType().is(EntityTypeTags.UNDEAD)) {
                damage += CombatUtil.getEnchantLevel(stack, Enchantments.SMITE) * 2.5;
            }
            if (target.getType().is(EntityTypeTags.ARTHROPOD)) {
                damage += CombatUtil.getEnchantLevel(stack, Enchantments.BANE_OF_ARTHROPODS) * 2.5;
            }
        }
        damage += CombatUtil.getEnchantLevel(stack, Enchantments.FIRE_ASPECT) * 0.3;
        damage += CombatUtil.getEnchantLevel(stack, Enchantments.KNOCKBACK) * 0.05;
        damage += CombatUtil.getEnchantLevel(stack, Enchantments.SWEEPING_EDGE) * 0.1;
        damage += CombatUtil.getEnchantLevel(stack, Enchantments.LOOTING) * 0.05;
        return damage;
    }

    private boolean isTooDamaged(ItemStack stack) {
        if (!stack.isDamageableItem()) return false;
        int maxDamage = stack.getMaxDamage();
        if (maxDamage <= 0) return false;
        int remaining = Math.max(0, maxDamage - stack.getDamageValue());
        return remaining * 100.0f / maxDamage <= breakDurability.getValue();
    }
}
