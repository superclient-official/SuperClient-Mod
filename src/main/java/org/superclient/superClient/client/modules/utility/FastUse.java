package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.ItemSelectorSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class FastUse extends Module {
    public enum Mode {
        ALL,
        SOME
    }

    private final EnumSetting<Mode> mode = register(
            new EnumSetting<>("Mode", "Which items to fast use", Mode.ALL)
    );
    private final ItemSelectorSetting items = register(
            new ItemSelectorSetting("Items", "Which items fast use should work on in Some mode")
    );
    private final BooleanSetting blocks = register(
            new BooleanSetting("Blocks", "Fast-place blocks in Some mode", false)
    );
    private final SliderSetting cooldown = register(
            new SliderSetting("Cooldown", "Fast-use cooldown in ticks", 0.0f, 0.0f, 4.0f, 1.0f)
    );

    public FastUse() {
        super("FastUse", "Allows you to use items at very high speeds", Category.UTILITY);
    }

    public int getItemUseCooldown(ItemStack stack) {
        if (mode.getValue() == Mode.ALL || shouldWorkSome(stack)) {
            return Math.round(cooldown.getValue());
        }
        return 4;
    }

    private boolean shouldWorkSome(ItemStack stack) {
        return (blocks.getValue() && stack.getItem() instanceof BlockItem)
                || items.isSelected(stack.getItem());
    }
}
