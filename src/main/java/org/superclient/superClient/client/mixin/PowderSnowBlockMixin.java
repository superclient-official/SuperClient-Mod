package org.superclient.superClient.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.PowderSnowBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.movement.Jesus;
import org.superclient.superClient.client.modules.Module;

@Mixin(PowderSnowBlock.class)
public abstract class PowderSnowBlockMixin {
    @ModifyReturnValue(method = "canEntityWalkOnPowderSnow", at = @At("RETURN"))
    private static boolean superclient$canWalkOnPowderSnow(boolean original, Entity entity) {
        if (entity != Minecraft.getInstance().player) return original;
        Module module = ModuleManager.get("Jesus");
        if (module instanceof Jesus jesus && jesus.canWalkOnPowderSnow()) return true;
        return original;
    }
}
