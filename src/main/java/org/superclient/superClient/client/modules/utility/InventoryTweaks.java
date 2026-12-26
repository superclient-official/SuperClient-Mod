package org.superclient.superClient.client.modules.utility;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.ItemSelectorSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class InventoryTweaks extends Module {
    private final BooleanSetting autoSteal = register(
            new BooleanSetting("Auto Steal", "Automatically moves items from open containers into your inventory",
                    false)
    );
    private final BooleanSetting autoDump = register(
            new BooleanSetting("Auto Dump", "Automatically moves selected items from your inventory into open containers",
                    false)
    );
    private final ItemSelectorSetting dumpItems = register(
            new ItemSelectorSetting("Dump Items", "Items to move into open containers when Auto Dump is enabled")
    );
    private final ItemSelectorSetting dropItems = register(
            new ItemSelectorSetting("Drop Items", "Items to drop from your inventory while no screen is open")
    );
    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Ticks between inventory actions", 2.0f, 0.0f, 20.0f, 1.0f)
    );

    private int cooldown;

    public InventoryTweaks() {
        super("InventoryTweaks", "Automatically steals from containers, dumps items and drops unwanted items",
                Category.UTILITY);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.player.isSpectator() || mc.player.isDeadOrDying()) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }

        AbstractContainerMenu menu = mc.player.containerMenu;
        if (menu == null) return;

        if (menu instanceof InventoryMenu) {
            if (mc.screen != null) return;
            if (!menu.getCarried().isEmpty()) return;

            for (int i = 0; i < menu.slots.size(); i++) {
                Slot slot = menu.getSlot(i);
                if (!(slot.container instanceof Inventory)) continue;
                ItemStack stack = slot.getItem();
                if (stack.isEmpty() || !dropItems.isSelected(stack.getItem())) continue;

                mc.gameMode.handleInventoryMouseClick(menu.containerId, i, 1, ClickType.THROW, mc.player);
                cooldown = Math.round(delay.getValue());
                return;
            }
            return;
        }

        if (mc.screen == null) return;
        if (!menu.getCarried().isEmpty()) return;

        if (autoSteal.getValue()) {
            for (int i = 0; i < menu.slots.size(); i++) {
                Slot slot = menu.getSlot(i);
                if (slot.container instanceof Inventory) continue;
                if (slot.getItem().isEmpty()) continue;
                if (!slot.mayPickup(mc.player)) continue;

                mc.gameMode.handleInventoryMouseClick(menu.containerId, i, 0, ClickType.QUICK_MOVE, mc.player);
                cooldown = Math.round(delay.getValue());
                return;
            }
        }

        if (autoDump.getValue()) {
            for (int i = 0; i < menu.slots.size(); i++) {
                Slot slot = menu.getSlot(i);
                if (!(slot.container instanceof Inventory)) continue;
                ItemStack stack = slot.getItem();
                if (stack.isEmpty() || !dumpItems.isSelected(stack.getItem())) continue;

                mc.gameMode.handleInventoryMouseClick(menu.containerId, i, 0, ClickType.QUICK_MOVE, mc.player);
                cooldown = Math.round(delay.getValue());
                return;
            }
        }
    }

    @Override
    protected void onDisable() {
        cooldown = 0;
    }
}
