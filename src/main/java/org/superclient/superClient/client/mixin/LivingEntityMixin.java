package org.superclient.superClient.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.movement.Jesus;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.movement.Scaffold;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "canStandOnFluid", at = @At("RETURN"), cancellable = true)
    private void superclient$jesusCanStandOnFluid(FluidState fluid, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this != Minecraft.getInstance().player) return;
        Module module = ModuleManager.get("Jesus");
        if (module instanceof Jesus jesus && jesus.isEnabled() && jesus.shouldWalkOnFluid(fluid)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void superclient$scaffoldCancelJump(CallbackInfo ci) {
        if ((Object) this != Minecraft.getInstance().player) return;
        Module module = ModuleManager.get("Scaffold");
        if (module instanceof Scaffold scaffold && scaffold.isEnabled() && scaffold.towering()) {
            ci.cancel();
        }
    }
}
