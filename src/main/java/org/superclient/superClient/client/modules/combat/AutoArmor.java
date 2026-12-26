package org.superclient.superClient.client.modules.combat;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.CombatUtil;

public class AutoArmor extends Module {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Ticks to wait between equipping armor pieces", 1.0f, 0.0f, 10.0f, 1.0f)
    );
    private final BooleanSetting antiBreak = register(
            new BooleanSetting("Anti Break", "Takes off armor that is about to break", false)
    );
    private final BooleanSetting ignoreElytra = register(
            new BooleanSetting("Ignore Elytra", "Do not replace an equipped elytra", true)
    );

    private int cooldown;

    public AutoArmor() {
        super("AutoArmor", "Automatically equips the best armor from your inventory", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.screen != null) return;
        if (mc.player.isSpectator() || mc.player.isDeadOrDying()) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!(mc.player.containerMenu instanceof InventoryMenu menu)) return;
        if (!menu.getCarried().isEmpty()) return;

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack current = mc.player.getItemBySlot(slot);
            if (slot == EquipmentSlot.CHEST && ignoreElytra.getValue() && current.has(DataComponents.GLIDER)) {
                continue;
            }

            int armorSlot = CombatUtil.armorMenuSlot(slot);
            if (armorSlot < 0) continue;

            boolean currentBroken = antiBreak.getValue() && isAlmostBroken(current);
            if (currentBroken) {
                int emptyIndex = findEmptyInventoryIndex();
                if (emptyIndex != -1) {
                    int emptySlot = CombatUtil.inventoryToMenuSlot(emptyIndex);
                    mc.gameMode.handleInventoryMouseClick(menu.containerId, armorSlot, 0, ClickType.PICKUP, mc.player);
                    mc.gameMode.handleInventoryMouseClick(menu.containerId, emptySlot, 0, ClickType.PICKUP, mc.player);
                    cooldown = Math.round(delay.getValue());
                    return;
                }
            }

            boolean currentValid = false;
            var currentEquippable = current.get(DataComponents.EQUIPPABLE);
            if (currentEquippable != null && currentEquippable.slot() == slot) {
                currentValid = true;
            }
            double bestScore = currentValid && !currentBroken ? CombatUtil.getArmorScore(current) : 0.0;
            int bestSource = -1;

            for (int inventoryIndex = 0; inventoryIndex < 36; inventoryIndex++) {
                ItemStack stack = mc.player.getInventory().getItem(inventoryIndex);
                if (stack.isEmpty()) continue;
                if (antiBreak.getValue() && isAlmostBroken(stack)) continue;

                var equippable = stack.get(DataComponents.EQUIPPABLE);
                if (equippable == null || equippable.slot() != slot) continue;

                double score = CombatUtil.getArmorScore(stack);
                if (score > bestScore + 0.05) {
                    bestScore = score;
                    bestSource = inventoryIndex;
                }
            }

            if (bestSource != -1) {
                int sourceSlot = CombatUtil.inventoryToMenuSlot(bestSource);
                int containerId = menu.containerId;
                mc.gameMode.handleInventoryMouseClick(containerId, sourceSlot, 0, ClickType.PICKUP, mc.player);
                mc.gameMode.handleInventoryMouseClick(containerId, armorSlot, 0, ClickType.PICKUP, mc.player);
                mc.gameMode.handleInventoryMouseClick(containerId, sourceSlot, 0, ClickType.PICKUP, mc.player);
                cooldown = Math.round(delay.getValue());
                return;
            }
        }
    }

    private boolean isAlmostBroken(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem()) return false;
        int maxDamage = stack.getMaxDamage();
        if (maxDamage <= 0) return false;
        return maxDamage - stack.getDamageValue() <= 10;
    }

    private int findEmptyInventoryIndex() {
        for (int i = 0; i < 36; i++) {
            if (mc.player.getInventory().getItem(i).isEmpty()) return i;
        }
        return -1;
    }

    @Override
    protected void onDisable() {
        cooldown = 0;
    }
}
