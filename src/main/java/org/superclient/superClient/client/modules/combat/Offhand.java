package org.superclient.superClient.client.modules.combat;

import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class Offhand extends Module {
    public enum OffhandItem {
        EGap(Items.ENCHANTED_GOLDEN_APPLE),
        Gap(Items.GOLDEN_APPLE),
        Crystal(Items.END_CRYSTAL),
        Totem(Items.TOTEM_OF_UNDYING),
        Shield(Items.SHIELD);

        final Item item;

        OffhandItem(Item item) {
            this.item = item;
        }
    }

    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Ticks to wait between offhand swaps", 2.0f, 0.0f, 20.0f, 1.0f)
    );
    private final EnumSetting<OffhandItem> item = register(
            new EnumSetting<>("Item", "Item to keep in your offhand", OffhandItem.Crystal)
    );
    private final SliderSetting minHealth = register(
            new SliderSetting("Min Health", "Only equip totems and gapples when health is at or below this value",
                    10.0f, 1.0f, 20.0f, 1.0f)
    );

    private int cooldown;

    public Offhand() {
        super("Offhand", "Automatically keeps a chosen item in your offhand", Category.COMBAT);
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

        OffhandItem desired = item.getValue();
        if (isHealthItem(desired) && mc.player.getHealth() > minHealth.getValue()) return;
        if (mc.player.getOffhandItem().is(desired.item)) return;

        if (!(mc.player.containerMenu instanceof InventoryMenu menu)) return;
        if (!menu.getCarried().isEmpty()) return;

        int sourceSlot = -1;
        for (int slot = InventoryMenu.INV_SLOT_START; slot < InventoryMenu.SHIELD_SLOT; slot++) {
            if (menu.getSlot(slot).getItem().is(desired.item)) {
                sourceSlot = slot;
                break;
            }
        }
        if (sourceSlot == -1) return;

        int containerId = menu.containerId;
        mc.gameMode.handleInventoryMouseClick(containerId, sourceSlot, 0, ClickType.PICKUP, mc.player);
        mc.gameMode.handleInventoryMouseClick(containerId, InventoryMenu.SHIELD_SLOT, 0, ClickType.PICKUP, mc.player);
        mc.gameMode.handleInventoryMouseClick(containerId, sourceSlot, 0, ClickType.PICKUP, mc.player);
        cooldown = Math.round(delay.getValue());
    }

    @Override
    protected void onDisable() {
        cooldown = 0;
    }

    private boolean isHealthItem(OffhandItem offhandItem) {
        return offhandItem == OffhandItem.Totem || offhandItem == OffhandItem.EGap || offhandItem == OffhandItem.Gap;
    }
}
