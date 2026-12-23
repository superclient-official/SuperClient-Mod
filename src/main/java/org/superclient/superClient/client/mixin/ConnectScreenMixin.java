package org.superclient.superClient.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.superclient.superClient.client.managers.TrustedManager;
import org.superclient.superClient.client.modules.utility.AutoReconnect;

@Mixin(ConnectScreen.class)
public abstract class ConnectScreenMixin {
    @Shadow
    @Final
    private Screen parent;

    @Inject(method = "connect(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/multiplayer/resolver/ServerAddress;Lnet/minecraft/client/multiplayer/ServerData;Lnet/minecraft/client/multiplayer/TransferState;)V",
            at = @At("HEAD"), cancellable = true)
    private void superclient$recordConnection(Minecraft minecraft, ServerAddress address, ServerData server,
                                             TransferState transferState, CallbackInfo ci) {
        AutoReconnect.onServerConnect(address, server);

        if (address == null) return;
        TrustedManager.Action action = TrustedManager.check(address.getHost(), address.getPort());
        if (action == TrustedManager.Action.CANCEL) {
            ci.cancel();
            TrustedManager.showCancelled(minecraft, parent); // shadowed parent screen
        }
    }
}
