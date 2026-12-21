package org.superclient.superClient.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.movement.NoSlow;

@Mixin(SweetBerryBushBlock.class)
public abstract class SweetBerryBushBlockMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void superclient$onEntityInside(BlockState state, Level level, BlockPos pos, Entity entity,
                                            InsideBlockEffectApplier effectApplier, boolean isPrecise, CallbackInfo ci) {
        if (entity != Minecraft.getInstance().player) return;
        Module module = ModuleManager.get("NoSlow");
        if (module instanceof NoSlow noSlow && noSlow.berryBush()) ci.cancel();
    }
}
