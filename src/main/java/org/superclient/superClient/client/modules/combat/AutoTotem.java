package org.superclient.superClient.client.modules.combat;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class AutoTotem extends Module {

    private final SliderSetting healthThreshold = register(
            new SliderSetting("Health Threshold", "Equip a totem when health is at or below this value",
                    20.0f, 1.0f, 20.0f, 1.0f)
    );
    private final SliderSetting delayTicks = register(
            new SliderSetting("Delay", "Ticks to wait between totem swaps", 2.0f, 0.0f, 20.0f, 1.0f)
    );

    private int cooldown = 0;

    public AutoTotem() {
        super("AutoTotem", "Automatically keeps a Totem of Undying in your offhand", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.screen != null) return;
        if (mc.player.isSpectator() || mc.player.isDeadOrDying()) return;
        if (mc.player.getHealth() > healthThreshold.getValue()) return;
        if (!(mc.player.containerMenu instanceof InventoryMenu menu)) return;
        if (!menu.getCarried().isEmpty()) return;
        if (mc.player.getOffhandItem().getItem() == Items.TOTEM_OF_UNDYING) return;

        int totemSlot = -1;
        for (int slot = InventoryMenu.INV_SLOT_START; slot < InventoryMenu.SHIELD_SLOT; slot++) {
            ItemStack stack = menu.getSlot(slot).getItem();
            if (stack.getItem() == Items.TOTEM_OF_UNDYING) {
                totemSlot = slot;
                break;
            }
        }
        if (totemSlot == -1) return;

        int containerId = menu.containerId;
        mc.gameMode.handleInventoryMouseClick(containerId, totemSlot, 0, ClickType.PICKUP, mc.player);
        mc.gameMode.handleInventoryMouseClick(containerId, InventoryMenu.SHIELD_SLOT, 0, ClickType.PICKUP, mc.player);
        mc.gameMode.handleInventoryMouseClick(containerId, totemSlot, 0, ClickType.PICKUP, mc.player);
        cooldown = Math.round(delayTicks.getValue());
    }

    @Override
    protected void onDisable() {
        cooldown = 0;
    }
}
