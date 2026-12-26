package org.superclient.superClient.client.mixin;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.utility.SoundBlocker;

@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void superclient$soundBlocker(SoundInstance soundInstance,
                                          CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        Module module = ModuleManager.get("SoundBlocker");
        if (module instanceof SoundBlocker blocker && blocker.shouldBlock(soundInstance)) {
            cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
        }
    }
}
