package org.superclient.superClient.client.modules.utility;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ServerboundClientInformationPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.MultiSelectSetting;

import java.util.List;
import java.util.Set;

public class PacketCanceller extends Module {
    private static final List<Class<? extends Packet<?>>> PACKET_CLASSES = List.of(
            // Client to server
            ServerboundMovePlayerPacket.class,
            ServerboundPlayerActionPacket.class,
            ServerboundInteractPacket.class,
            ServerboundUseItemPacket.class,
            ServerboundUseItemOnPacket.class,
            ServerboundSwingPacket.class,
            ServerboundChatPacket.class,
            ServerboundChatCommandPacket.class,
            ServerboundSetCarriedItemPacket.class,
            ServerboundContainerClickPacket.class,
            ServerboundContainerClosePacket.class,
            ServerboundCustomPayloadPacket.class,
            ServerboundKeepAlivePacket.class,
            ServerboundPongPacket.class,
            ServerboundClientInformationPacket.class,
            ServerboundAcceptTeleportationPacket.class,
            ServerboundPlayerCommandPacket.class,
            ServerboundEditBookPacket.class,
            // Server to client
            ClientboundCustomPayloadPacket.class,
            ClientboundKeepAlivePacket.class,
            ClientboundPingPacket.class,
            ClientboundResourcePackPushPacket.class,
            ClientboundPlayerPositionPacket.class,
            ClientboundSetEntityDataPacket.class,
            ClientboundExplodePacket.class,
            ClientboundEntityEventPacket.class,
            ClientboundAddEntityPacket.class,
            ClientboundRemoveEntitiesPacket.class,
            ClientboundMoveEntityPacket.class,
            ClientboundHurtAnimationPacket.class,
            ClientboundDamageEventPacket.class,
            ClientboundSoundPacket.class,
            ClientboundBlockUpdatePacket.class,
            ClientboundLevelChunkWithLightPacket.class,
            ClientboundSystemChatPacket.class,
            ClientboundPlayerChatPacket.class,
            ClientboundContainerSetContentPacket.class,
            ClientboundContainerSetSlotPacket.class,
            ClientboundOpenScreenPacket.class,
            ClientboundContainerClosePacket.class,
            ClientboundSetHealthPacket.class,
            ClientboundSetExperiencePacket.class,
            ClientboundCooldownPacket.class
    );

    private final MultiSelectSetting<Class<? extends Packet<?>>> packets = register(
            new MultiSelectSetting<>("Packets", "Packets to cancel in both directions",
                    PACKET_CLASSES, clazz -> clazz.getSimpleName(),
                    List.<Class<? extends Packet<?>>>of())
    );

    public PacketCanceller() {
        super("PacketCanceller", "Cancels selected incoming and outgoing packets", Category.UTILITY);
    }

    public boolean shouldCancel(Packet<?> packet) {
        if (!isEnabled() || packet == null) return false;
        Set<Class<? extends Packet<?>>> selected = packets.getValue();
        if (selected == null || selected.isEmpty()) return false;
        for (Class<? extends Packet<?>> clazz : selected) {
            if (clazz.isInstance(packet)) return true;
        }
        return false;
    }
}
