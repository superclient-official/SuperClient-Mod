package org.superclient.superClient.client.modules.settings;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

public class BlockSelectorSetting extends MultiSelectSetting<Block> {
    private static final List<Block> ALL_BLOCKS = BuiltInRegistries.BLOCK.stream()
            .filter(block -> block != Blocks.AIR && block.defaultDestroyTime() > 0)
            .toList();

    @SafeVarargs
    public BlockSelectorSetting(String name, String description, Block... defaults) {
        super(name, description, ALL_BLOCKS, block -> block.getName().getString(), List.of(defaults));
    }

    public static String keyOf(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }
}
