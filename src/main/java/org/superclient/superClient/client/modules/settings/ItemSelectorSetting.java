package org.superclient.superClient.client.modules.settings;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import java.util.List;

public class ItemSelectorSetting extends MultiSelectSetting<Item> {
    private static final List<Item> ALL_ITEMS = BuiltInRegistries.ITEM.stream().toList();

    @SafeVarargs
    public ItemSelectorSetting(String name, String description, Item... defaults) {
        super(name, description, ALL_ITEMS, item -> item.getName().getString(), List.of(defaults));
    }

    public static String keyOf(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }
}
