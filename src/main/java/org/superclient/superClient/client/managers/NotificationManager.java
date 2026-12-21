package org.superclient.superClient.client.managers;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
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

    public enum MessageDestination {
        CHAT("Chat"), SUBTITLE("Subtitle"), ACTION_BAR("Action bar"), SCREEN("Screen overlay");

        private final String label;

        MessageDestination(String label) { this.label = label; }
        public String label() { return label; }
        public MessageDestination next() { return values()[(ordinal() + 1) % values().length]; }
    }

    private static boolean chatMessages = true;
    private static MessageDestination destination = MessageDestination.CHAT;
    private static Component overlayMessage;
    private static long overlayUntil;
    private static boolean soundEnabled = true;

    private NotificationManager() {}

    public static void registerSounds() {
        Registry.register(BuiltInRegistries.SOUND_EVENT, MODULE_ENABLE_SOUND.location(), MODULE_ENABLE_SOUND);
        Registry.register(BuiltInRegistries.SOUND_EVENT, MODULE_DISABLE_SOUND.location(), MODULE_DISABLE_SOUND);
    }

    public static boolean isChatMessagesEnabled() { return chatMessages; }
    public static void setChatMessagesEnabled(boolean enabled) { chatMessages = enabled; }
    public static MessageDestination getMessageDestination() { return destination; }
    public static void setMessageDestination(MessageDestination value) { destination = value; }

    public static void renderOverlay(GuiGraphics graphics) {
        if (overlayMessage == null || System.currentTimeMillis() >= overlayUntil) {
            overlayMessage = null;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int width = mc.font.width(overlayMessage);
        graphics.fill(6, 6, 16 + width, 22, 0xA0000000);
        graphics.drawString(mc.font, overlayMessage, 11, 10, 0xFFFFFFFF, false);
    }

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
            switch (destination) {
                case CHAT -> mc.player.displayClientMessage(message, false);
                case ACTION_BAR -> mc.player.displayClientMessage(message, true);
                case SUBTITLE -> {
                    mc.gui.setSubtitle(message);
                    mc.gui.setTitle(Component.empty());
                }
                case SCREEN -> {
                    overlayMessage = message;
                    overlayUntil = System.currentTimeMillis() + 2500;
                }
            }
        }

        if (soundEnabled && mc.getSoundManager() != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(
                    enabled ? MODULE_ENABLE_SOUND : MODULE_DISABLE_SOUND, 1.0f, 1.0f));
        }
    }
}
