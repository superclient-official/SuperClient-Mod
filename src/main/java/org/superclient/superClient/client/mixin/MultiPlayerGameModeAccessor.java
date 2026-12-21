package org.superclient.superClient.client.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeAccessor {
    @Accessor("destroyProgress")
    float superclient$getBreakingProgress();

    @Accessor("destroyProgress")
    void superclient$setDestroyProgress(float progress);

    @Accessor("destroyBlockPos")
    BlockPos superclient$getCurrentBreakingBlockPos();
}
