package org.superclient.superClient.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.movement.NoSlow;

@Mixin(FoodData.class)
public abstract class FoodDataMixin {
    @ModifyExpressionValue(method = "hasEnoughFood", at = @At(value = "CONSTANT", args = "floatValue=6.0f"))
    private float superclient$onHunger(float constant) {
        Module module = ModuleManager.get("NoSlow");
        if (module instanceof NoSlow noSlow && noSlow.hunger()) return -1;
        return constant;
    }
}
