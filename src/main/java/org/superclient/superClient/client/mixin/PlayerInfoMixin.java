package org.superclient.superClient.client.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.utility.NameProtect;

@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {
    @Shadow
    public abstract GameProfile getProfile();

    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void superclient$onGetSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        if (!getProfile().name().equals(Minecraft.getInstance().getUser().getName())) return;
        Module module = ModuleManager.get("NameProtect");
        if (module instanceof NameProtect nameProtect && nameProtect.skinProtect()) {
            cir.setReturnValue(DefaultPlayerSkin.get(getProfile()));
        }
    }
}
