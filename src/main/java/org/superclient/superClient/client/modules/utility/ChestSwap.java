package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;

public class ChestSwap extends Module {

    public enum Chestplate {
        Diamond,
        Netherite,
        PreferDiamond,
        PreferNetherite
    }

    private final EnumSetting<Chestplate> chestplate = register(
            new EnumSetting<>("Chestplate", "Which type of chestplate to swap to", Chestplate.PreferNetherite)
    );
    private final BooleanSetting stayOn = register(
            new BooleanSetting("Stay On", "Stay enabled and swap back when turned off", false)
    );
    private final BooleanSetting closeInventory = register(
            new BooleanSetting("Close Inventory", "Send an inventory close packet after swapping", true)
    );

    public ChestSwap() {
        super("ChestSwap", "Automatically swaps between a chestplate and an elytra", Category.UTILITY);
    }

    @Override
    protected void onEnable() {
        swap();
        if (!stayOn.getValue()) {
            setEnabled(false);
        }
    }

    @Override
    protected void onDisable() {
        if (stayOn.getValue()) {
            swap();
        }
    }

    private void swap() {
        if (mc.player == null || mc.gameMode == null || mc.level == null) return;
        if (mc.player.isSpectator() || mc.player.isDeadOrDying()) return;
        if (!mc.player.containerMenu.getCarried().isEmpty()) return;

        ItemStack currentItem = mc.player.getItemBySlot(EquipmentSlot.CHEST);
        if (currentItem.has(DataComponents.GLIDER)) {
            equipChestplate();
        } else if (currentItem.has(DataComponents.EQUIPPABLE)
                && currentItem.get(DataComponents.EQUIPPABLE).slot() == EquipmentSlot.CHEST) {
            equipElytra();
        } else {
            if (!equipChestplate()) equipElytra();
        }
    }

    private boolean equipChestplate() {
        int bestSlot = -1;
        boolean breakLoop = false;
        var items = mc.player.getInventory().getNonEquipmentItems();

        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i).getItem();
            switch (chestplate.getValue()) {
                case Diamond -> {
                    if (item == Items.DIAMOND_CHESTPLATE) {
                        bestSlot = i;
                        breakLoop = true;
                    }
                }
                case Netherite -> {
                    if (item == Items.NETHERITE_CHESTPLATE) {
                        bestSlot = i;
                        breakLoop = true;
                    }
                }
                case PreferDiamond -> {
                    if (item == Items.DIAMOND_CHESTPLATE) {
                        bestSlot = i;
                        breakLoop = true;
                    } else if (item == Items.NETHERITE_CHESTPLATE) {
                        bestSlot = i;
                    }
                }
                case PreferNetherite -> {
                    if (item == Items.DIAMOND_CHESTPLATE) {
                        bestSlot = i;
                    } else if (item == Items.NETHERITE_CHESTPLATE) {
                        bestSlot = i;
                        breakLoop = true;
                    }
                }
            }
            if (breakLoop) break;
        }

        if (bestSlot != -1) equip(bestSlot);
        return bestSlot != -1;
    }

    private void equipElytra() {
        var items = mc.player.getInventory().getNonEquipmentItems();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).has(DataComponents.GLIDER)) {
                equip(i);
                break;
            }
        }
    }

    private void equip(int inventoryIndex) {
        if (mc.player == null || mc.gameMode == null) return;
        if (!(mc.player.containerMenu instanceof InventoryMenu menu)) return;

        int sourceSlot = inventoryIndex < 9
                ? InventoryMenu.USE_ROW_SLOT_START + inventoryIndex
                : inventoryIndex;
        int chestSlot = InventoryMenu.ARMOR_SLOT_START + 2; // helmet, chestplate, leggings, boots
        int containerId = menu.containerId;

        mc.gameMode.handleInventoryMouseClick(containerId, sourceSlot, 0, ClickType.PICKUP, mc.player);
        mc.gameMode.handleInventoryMouseClick(containerId, chestSlot, 0, ClickType.PICKUP, mc.player);
        mc.gameMode.handleInventoryMouseClick(containerId, sourceSlot, 0, ClickType.PICKUP, mc.player);

        if (closeInventory.getValue() && mc.getConnection() != null) {
            mc.getConnection().send(new ServerboundContainerClosePacket(containerId));
        }
    }
}
