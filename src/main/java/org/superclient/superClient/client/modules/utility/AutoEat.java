package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

import java.util.Set;

public class AutoEat extends Module {

    public enum Priority {
        NUTRITION,
        SATURATION
    }

    private static final Set<String> RISKY_FOODS = Set.of(
            "poisonous_potato", "pufferfish", "chicken", "rotten_flesh",
            "spider_eye", "suspicious_stew", "chorus_fruit"
    );

    private final EnumSetting<Priority> priority = register(
            new EnumSetting<>("Priority", "Which food stat to prioritize when choosing food", Priority.SATURATION)
    );
    private final SliderSetting hungerThreshold = register(
            new SliderSetting("Hunger Threshold", "Start eating when hunger is at or below this value",
                    14.0f, 0.0f, 20.0f, 1.0f)
    );
    private final SliderSetting healthThreshold = register(
            new SliderSetting("Health Threshold", "Start eating when health is at or below this value",
                    10.0f, 1.0f, 20.0f, 1.0f)
    );
    private final BooleanSetting allowGoldenApples = register(
            new BooleanSetting("Allow Golden Apples", "Allow eating golden apples when health is low", false)
    );
    private final BooleanSetting avoidRiskyFoods = register(
            new BooleanSetting("Avoid Risky Foods", "Skip foods that can poison or harm you", true)
    );
    private final BooleanSetting restoreSlot = register(
            new BooleanSetting("Restore Slot", "Switch back to your original hotbar slot after eating", true)
    );

    private boolean eating = false;
    private int previousSlot = -1;
    private int foodSlot = -1;

    public AutoEat() {
        super("AutoEat", "Automatically eats food when you are hungry or low on health", Category.UTILITY);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.player.isSpectator() || mc.player.isDeadOrDying()) {
            stopEating();
            return;
        }

        if (eating) {
            if (mc.player.isUsingItem()) return;
            eating = false;
            restoreSlot();
            return;
        }

        if (mc.screen != null || mc.player.isUsingItem()) return;
        if (!shouldEat()) return;

        int bestSlot = findBestFoodSlot();
        if (bestSlot == -1) return;

        int selected = mc.player.getInventory().getSelectedSlot();
        previousSlot = selected;
        foodSlot = bestSlot;
        if (bestSlot != selected) {
            mc.player.getInventory().setSelectedSlot(bestSlot);
        }
        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        if (mc.player.isUsingItem()) {
            eating = true;
        } else {
            restoreSlot();
        }
    }

    @Override
    protected void onDisable() {
        stopEating();
    }

    private boolean shouldEat() {
        return mc.player.getFoodData().getFoodLevel() <= hungerThreshold.getValue()
                || mc.player.getHealth() <= healthThreshold.getValue();
    }

    private int findBestFoodSlot() {
        int bestSlot = -1;
        double bestScore = Double.NEGATIVE_INFINITY;
        int hunger = mc.player.getFoodData().getFoodLevel();
        float health = mc.player.getHealth();
        Priority mode = priority.getValue();

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.player.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food == null) continue;

            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            boolean golden = path.contains("golden_apple");
            if (golden && !allowGoldenApples.getValue()) continue;
            if (avoidRiskyFoods.getValue() && RISKY_FOODS.contains(path)) continue;

            if (food.canAlwaysEat()) {
                if (health > healthThreshold.getValue()) continue;
            } else if (hunger >= 20) {
                continue;
            }

            double score = mode == Priority.NUTRITION
                    ? food.nutrition() * 100.0 + food.saturation()
                    : food.saturation() * 100.0 + food.nutrition();
            if (score > bestScore) {
                bestScore = score;
                bestSlot = slot;
            }
        }
        return bestSlot;
    }

    private void restoreSlot() {
        if (restoreSlot.getValue() && previousSlot != -1 && foodSlot != -1 && mc.player != null
                && mc.player.getInventory().getSelectedSlot() == foodSlot) {
            mc.player.getInventory().setSelectedSlot(previousSlot);
            if (mc.getConnection() != null) {
                mc.getConnection().send(new ServerboundSetCarriedItemPacket(previousSlot));
            }
        }
        previousSlot = -1;
        foodSlot = -1;
    }

    private void stopEating() {
        if (eating && mc.player != null && mc.gameMode != null && mc.player.isUsingItem()) {
            mc.gameMode.releaseUsingItem(mc.player);
        }
        eating = false;
        restoreSlot();
    }
}
