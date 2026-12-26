package org.superclient.superClient.client.mixin;

import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.movement.Blink;
import org.superclient.superClient.client.modules.movement.Flight;
import org.superclient.superClient.client.modules.movement.Jesus;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.utility.PacketCanceller;
import org.superclient.superClient.client.modules.utility.PacketLogger;
import org.superclient.superClient.client.modules.utility.ServerSpoof;
import org.superclient.superClient.client.modules.utility.SpeedMine;

@Mixin(Connection.class)
public class ConnectionMixin {
    @ModifyVariable(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V",
            at = @At("HEAD"), argsOnly = true)
    private Packet<?> superclient$spoofBrand(Packet<?> packet) {
        Module module = ModuleManager.get("ServerSpoof");
        if (module instanceof ServerSpoof spoof && spoof.isEnabled()) {
            return spoof.modifySend(packet);
        }
        return packet;
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V",
            at = @At("HEAD"), cancellable = true)
    private void superclient$blink(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
        Module module = ModuleManager.get("Blink");
        if (module instanceof Blink blink && blink.isEnabled() && blink.capture(packet)) {
            ci.cancel();
            return;
        }

        Module flightModule = ModuleManager.get("Flight");
        if (flightModule instanceof Flight flight && flight.isEnabled() && flight.handleSendPacket(packet)) {
            ci.cancel();
            return;
        }

        Module jesusModule = ModuleManager.get("Jesus");
        if (jesusModule instanceof Jesus jesus && jesus.isEnabled() && packet instanceof ServerboundMovePlayerPacket move) {
            jesus.onSendPacket(move);
        }

        Module loggerModule = ModuleManager.get("PacketLogger");
        if (loggerModule instanceof PacketLogger logger) {
            logger.onSend(packet);
        }

        Module cancellerModule = ModuleManager.get("PacketCanceller");
        if (cancellerModule instanceof PacketCanceller canceller && canceller.shouldCancel(packet)) {
            ci.cancel();
            return;
        }

        Module spoofModule = ModuleManager.get("ServerSpoof");
        if (spoofModule instanceof ServerSpoof spoof && spoof.shouldCancelSend(packet)) {
            ci.cancel();
        }
    }

    @Inject(method = "channelRead0", at = @At("HEAD"), cancellable = true)
    private void superclient$onChannelRead(ChannelHandlerContext ctx, Packet<?> packet, CallbackInfo ci) {
        Module cancellerModule = ModuleManager.get("PacketCanceller");
        if (cancellerModule instanceof PacketCanceller canceller && canceller.shouldCancel(packet)) {
            ci.cancel();
            return;
        }

        Module spoofModule = ModuleManager.get("ServerSpoof");
        if (spoofModule instanceof ServerSpoof spoof && spoof.shouldCancelReceive(packet)) {
            ci.cancel();
            return;
        }

        Module loggerModule = ModuleManager.get("PacketLogger");
        if (loggerModule instanceof PacketLogger logger) {
            logger.onReceive(packet);
        }
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V",
            at = @At("TAIL"))
    private void superclient$speedMineGrimBypass(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
        if (!(packet instanceof ServerboundPlayerActionPacket actionPacket)) return;
        if (actionPacket.getAction() != ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK) return;

        Module module = ModuleManager.get("SpeedMine");
        if (module instanceof SpeedMine speedMine && speedMine.shouldGrimBypass()) {
            ((Connection) (Object) this).send(new ServerboundPlayerActionPacket(
                    ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK,
                    actionPacket.getPos().above(),
                    actionPacket.getDirection()));
        }
    }
}
