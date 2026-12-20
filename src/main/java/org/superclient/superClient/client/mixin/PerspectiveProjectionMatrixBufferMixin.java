package org.superclient.superClient.client.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.PerspectiveProjectionMatrixBuffer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.superclient.superClient.client.modules.RenderUtils;

@Mixin(PerspectiveProjectionMatrixBuffer.class)
public class PerspectiveProjectionMatrixBufferMixin {
    @Inject(method = "getBuffer", at = @At("HEAD"))
    private void superclient$captureProjection(Matrix4f matrix, CallbackInfoReturnable<GpuBufferSlice> cir) {
        RenderUtils.captureProjection(matrix);
    }
}
