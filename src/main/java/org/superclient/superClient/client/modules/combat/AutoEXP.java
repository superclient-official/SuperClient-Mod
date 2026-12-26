package org.superclient.superClient.client.modules.combat;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.BlockUtils;
import org.superclient.superClient.client.util.CombatUtil;

public class AutoEXP extends Module {
    private static final EquipmentSlot[] REPAIR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };

    private final SliderSetting minDurability = register(
            new SliderSetting("Min Durability", "Repair items whose remaining durability percentage is at or below this",
                    30.0f, 1.0f, 100.0f, 1.0f)
    );
    private final SliderSetting maxDurability = register(
            new SliderSetting("Max Durability", "Stop repairing once the item's durability percentage reaches this",
                    80.0f, 1.0f, 100.0f, 1.0f)
    );
    private final BooleanSetting onlyOnGround = register(
            new BooleanSetting("Only On Ground", "Only throw experience bottles while standing on the ground", false)
    );
    private final BooleanSetting swapBack = register(
            new BooleanSetting("Swap Back", "Switch back to your previous hotbar slot after throwing", true)
    );

    private EquipmentSlot repairingSlot;

    public AutoEXP() {
        super("AutoEXP", "Automatically throws experience bottles to repair your damaged mending gear",
                Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.screen != null || mc.player.isSpectator() || mc.player.isDeadOrDying()) return;
        if (onlyOnGround.getValue() && !mc.player.onGround()) return;

        if (repairingSlot == null) {
            for (EquipmentSlot slot : REPAIR_SLOTS) {
                if (needsRepair(mc.player.getItemBySlot(slot), minDurability.getValue())) {
                    repairingSlot = slot;
                    break;
                }
            }
        }

        if (repairingSlot == null) return;

        ItemStack target = mc.player.getItemBySlot(repairingSlot);
        if (!needsRepair(target, maxDurability.getValue())) {
            repairingSlot = null;
            return;
        }

        int expSlot = CombatUtil.findHotbarItem(Items.EXPERIENCE_BOTTLE);
        if (expSlot == -1) return;

        int previous = mc.player.getInventory().getSelectedSlot();
        BlockUtils.setHotbarSlot(expSlot);
        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        if (swapBack.getValue()) {
            BlockUtils.setHotbarSlot(previous);
        }
    }

    private boolean needsRepair(ItemStack stack, float threshold) {
        if (stack.isEmpty() || !stack.isDamageableItem() || stack.getMaxDamage() <= 0) return false;
        if (!CombatUtil.hasEnchantment(stack, Enchantments.MENDING)) return false;
        int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
        float percent = remaining * 100.0f / stack.getMaxDamage();
        return percent <= threshold;
    }

    @Override
    protected void onDisable() {
        repairingSlot = null;
    }
}
