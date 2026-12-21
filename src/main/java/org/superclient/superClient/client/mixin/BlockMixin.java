package org.superclient.superClient.client.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.movement.NoSlow;

@Mixin(Block.class)
public abstract class BlockMixin {
    @Inject(method = "getFriction", at = @At("RETURN"), cancellable = true)
    private void superclient$getFriction(CallbackInfoReturnable<Float> cir) {
        if ((Object) this != Blocks.SLIME_BLOCK) return;
        Module module = ModuleManager.get("NoSlow");
        if (module instanceof NoSlow noSlow && noSlow.slimeBlock()) {
            cir.setReturnValue(0.6F);
        }
    }
}
