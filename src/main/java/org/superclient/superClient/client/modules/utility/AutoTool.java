package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class AutoTool extends Module {

    public enum Prefer {
        NONE,
        FORTUNE,
        SILK_TOUCH
    }

    private final EnumSetting<Prefer> prefer = register(
            new EnumSetting<>("Prefer", "Enchantment to prefer when tools are equally fast", Prefer.FORTUNE)
    );
    private final BooleanSetting switchBack = register(
            new BooleanSetting("Switch Back", "Switch back to your original slot when you stop mining", false)
    );
    private final BooleanSetting antiBreak = register(
            new BooleanSetting("Anti Break", "Avoid using tools that are almost broken", false)
    );
    private final SliderSetting breakDurability = register(
            new SliderSetting("Break Durability", "Durability percentage at which tools are considered too damaged",
                    10.0f, 1.0f, 100.0f, 1.0f)
    );

    private int previousSlot = -1;
    private int autoSlot = -1;

    public AutoTool() {
        super("AutoTool", "Automatically switches to the best tool while mining", Category.UTILITY);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.screen != null || !mc.gameMode.isDestroying() || !(mc.hitResult instanceof BlockHitResult hit)) {
            finishMining();
            return;
        }
        if (mc.player.isSpectator()) return;

        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        int selected = mc.player.getInventory().getSelectedSlot();

        if (autoSlot != -1 && selected != autoSlot) {
            resetTracking();
        }

        int bestSlot = -1;
        double bestScore = 0.0;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.player.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            if (antiBreak.getValue() && isTooDamaged(stack)) continue;
            double speed = effectiveSpeed(stack, state);
            if (speed <= 1.0) continue;
            double score = speed + preferenceBonus(stack);
            if (score > bestScore) {
                bestScore = score;
                bestSlot = slot;
            }
        }
        if (bestSlot == -1 || bestSlot == selected) return;

        double currentScore = 0.0;
        ItemStack current = mc.player.getInventory().getItem(selected);
        if (!current.isEmpty() && !(antiBreak.getValue() && isTooDamaged(current))) {
            double currentSpeed = effectiveSpeed(current, state);
            if (currentSpeed > 1.0) {
                currentScore = currentSpeed + preferenceBonus(current);
            }
        }
        if (bestScore <= currentScore + 1.0E-4) return;

        if (autoSlot == -1) {
            previousSlot = selected;
        }
        switchTo(bestSlot);
        autoSlot = bestSlot;
    }

    @Override
    protected void onDisable() {
        finishMining();
    }

    private void finishMining() {
        if (autoSlot == -1) return;
        if (switchBack.getValue() && previousSlot != -1 && mc.player != null
                && mc.player.getInventory().getSelectedSlot() == autoSlot) {
            switchTo(previousSlot);
        }
        resetTracking();
    }

    private void resetTracking() {
        previousSlot = -1;
        autoSlot = -1;
    }

    private void switchTo(int slot) {
        mc.player.getInventory().setSelectedSlot(slot);
        if (mc.getConnection() != null) {
            mc.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
        }
    }

    private boolean isTooDamaged(ItemStack stack) {
        if (!stack.isDamageableItem()) return false;
        int maxDamage = stack.getMaxDamage();
        if (maxDamage <= 0) return false;
        int remaining = Math.max(0, maxDamage - stack.getDamageValue());
        float percent = remaining * 100.0f / maxDamage;
        return percent <= breakDurability.getValue();
    }

    private double effectiveSpeed(ItemStack stack, BlockState state) {
        float speed = stack.getDestroySpeed(state);
        if (speed > 1.0f) {
            int efficiency = enchantLevel(stack, Enchantments.EFFICIENCY);
            if (efficiency > 0) {
                speed += efficiency * efficiency + 1;
            }
        }
        return speed;
    }

    private double preferenceBonus(ItemStack stack) {
        Prefer mode = prefer.getValue();
        if (mode == Prefer.FORTUNE) {
            return enchantLevel(stack, Enchantments.FORTUNE) * 0.01;
        }
        if (mode == Prefer.SILK_TOUCH) {
            return enchantLevel(stack, Enchantments.SILK_TOUCH) * 0.01;
        }
        return 0.0;
    }

    private int enchantLevel(ItemStack stack, ResourceKey<Enchantment> key) {
        var enchantments = stack.getEnchantments();
        if (enchantments.isEmpty()) return 0;
        for (var holder : enchantments.keySet()) {
            if (holder.is(key)) {
                return enchantments.getLevel(holder);
            }
        }
        return 0;
    }
}
