package org.superclient.superClient.client.modules.utility;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.common.custom.BrandPayload;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.StringSetting;

public class ServerSpoof extends Module {
    private final BooleanSetting spoofBrand = register(
            new BooleanSetting("Spoof Brand", "Replace the client brand sent to the server", true)
    );
    private final StringSetting brand = register(
            new StringSetting("Brand", "Client brand to send when Spoof Brand is enabled", "vanilla")
    );
    private final BooleanSetting resourcePack = register(
            new BooleanSetting("Resource Pack", "Block incoming server resource packs and their responses", false)
    );

    public ServerSpoof() {
        super("ServerSpoof", "Spoofs your client brand and blocks server resource packs", Category.UTILITY);
    }

    /** Called from ConnectionMixin before a packet is sent. Returns a replacement packet if needed. */
    public Packet<?> modifySend(Packet<?> packet) {
        if (!isEnabled() || !spoofBrand.getValue()) return packet;
        if (packet instanceof ServerboundCustomPayloadPacket custom && custom.payload() instanceof BrandPayload) {
            String value = brand.getValue();
            if (value == null || value.isEmpty()) return packet;
            return new ServerboundCustomPayloadPacket(new BrandPayload(value));
        }
        return packet;
    }

    /** Called from ConnectionMixin to decide whether an outgoing packet should be cancelled. */
    public boolean shouldCancelSend(Packet<?> packet) {
        return isEnabled() && resourcePack.getValue() && packet instanceof ServerboundResourcePackPacket;
    }

    /** Called from ConnectionMixin to decide whether an incoming packet should be cancelled. */
    public boolean shouldCancelReceive(Packet<?> packet) {
        return isEnabled() && resourcePack.getValue() && packet instanceof ClientboundResourcePackPushPacket;
    }
}
