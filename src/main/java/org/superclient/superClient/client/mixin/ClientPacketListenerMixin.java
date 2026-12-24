package org.superclient.superClient.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.superclient.superClient.client.managers.CommandManager;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.managers.TrustedManager;
import org.superclient.superClient.client.modules.movement.Flight;
import org.superclient.superClient.client.modules.Module;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void superclient$onJoined(ClientboundLoginPacket packet, CallbackInfo ci) {
        TrustedManager.onJoined(Minecraft.getInstance());
    }

    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void superclient$handleCommand(String command, CallbackInfo ci) {
        if (CommandManager.handle(command, Minecraft.getInstance())) {
            ci.cancel();
        }
    }

    @Inject(method = "handlePlayerAbilities", at = @At("HEAD"), cancellable = true)
    private void superclient$flightAbilities(ClientboundPlayerAbilitiesPacket packet, CallbackInfo ci) {
        Module module = ModuleManager.get("Flight");
        if (module instanceof Flight flight && flight.isEnabled() && flight.handlePlayerAbilities(packet)) {
            ci.cancel();
        }
    }
}
