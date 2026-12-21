package org.superclient.superClient.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Map;

@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {
    @Accessor("ALL")
    static Map<String, KeyMapping> superclient$getKeysById() {
        return null;
    }

    @Accessor("key")
    InputConstants.Key superclient$getKey();

    @Invoker("release")
    void superclient$invokeRelease();
}
