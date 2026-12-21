package org.superclient.superClient.client.managers;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class NotificationManager {
    private static final String NAMESPACE = "super-client";

    public static final SoundEvent MODULE_ENABLE_SOUND = SoundEvent.createVariableRangeEvent(
            Identifier.fromNamespaceAndPath(NAMESPACE, "module_enable"));
    public static final SoundEvent MODULE_DISABLE_SOUND = SoundEvent.createVariableRangeEvent(
            Identifier.fromNamespaceAndPath(NAMESPACE, "module_disable"));

    private static boolean chatMessages = true;
    private static boolean soundEnabled = true;

    private NotificationManager() {}

    public static void registerSounds() {
        Registry.register(BuiltInRegistries.SOUND_EVENT, MODULE_ENABLE_SOUND.location(), MODULE_ENABLE_SOUND);
        Registry.register(BuiltInRegistries.SOUND_EVENT, MODULE_DISABLE_SOUND.location(), MODULE_DISABLE_SOUND);
    }

    public static boolean isChatMessagesEnabled() { return chatMessages; }
    public static void setChatMessagesEnabled(boolean enabled) { chatMessages = enabled; }

    public static boolean isSoundEnabled() { return soundEnabled; }
    public static void setSoundEnabled(boolean enabled) { soundEnabled = enabled; }

    public static void onModuleToggled(String moduleName, boolean enabled) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (chatMessages) {
            Component message = Component.literal("[SuperClient] ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(enabled ? "Enabled " : "Disabled ")
                            .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED))
                    .append(Component.literal(moduleName).withStyle(ChatFormatting.WHITE));
            mc.player.displayClientMessage(message, false);
        }

        if (soundEnabled && mc.getSoundManager() != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(
                    enabled ? MODULE_ENABLE_SOUND : MODULE_DISABLE_SOUND, 1.0f, 1.0f));
        }
    }
}
