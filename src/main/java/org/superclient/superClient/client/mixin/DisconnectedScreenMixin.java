package org.superclient.superClient.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.utility.AutoReconnect;
import org.superclient.superClient.client.modules.Module;

@Mixin(DisconnectedScreen.class)
public abstract class DisconnectedScreenMixin extends Screen {
    @Shadow
    @Final
    private LinearLayout layout;

    @Unique
    private Button superclient$reconnectButton;
    @Unique
    private int superclient$time = -1;

    protected DisconnectedScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/layouts/LinearLayout;arrangeElements()V",
                    shift = At.Shift.BEFORE))
    private void superclient$addButtons(CallbackInfo ci) {
        AutoReconnect autoReconnect = superclient$module();
        if (autoReconnect == null || AutoReconnect.lastServerAddress == null || autoReconnect.isHidingButtons()) {
            superclient$reconnectButton = null;
            return;
        }
        if (superclient$time < 0) {
            superclient$time = autoReconnect.getDelayTicks();
        }

        superclient$reconnectButton = new Button.Builder(Component.literal(superclient$text(autoReconnect)),
                button -> superclient$tryConnect()).build();
        layout.addChild(superclient$reconnectButton);

        layout.addChild(new Button.Builder(Component.literal("Toggle Auto Reconnect"), button -> {
            autoReconnect.toggle();
            superclient$time = autoReconnect.getDelayTicks();
            if (superclient$reconnectButton != null) {
                superclient$reconnectButton.setMessage(Component.literal(superclient$text(autoReconnect)));
            }
        }).build());
    }

    @Override
    public void tick() {
        super.tick();

        AutoReconnect autoReconnect = superclient$module();
        if (autoReconnect == null) return;

        if (autoReconnect.isEnabled() && AutoReconnect.lastServerAddress != null) {
            if (superclient$time < 0) {
                superclient$time = autoReconnect.getDelayTicks();
            }
            if (superclient$time <= 0) {
                superclient$time = autoReconnect.getDelayTicks();
                superclient$tryConnect();
            } else {
                superclient$time--;
            }
        }

        if (superclient$reconnectButton != null) {
            superclient$reconnectButton.setMessage(Component.literal(superclient$text(autoReconnect)));
        }
    }

    @Unique
    private AutoReconnect superclient$module() {
        Module module = ModuleManager.get("AutoReconnect");
        return module instanceof AutoReconnect autoReconnect ? autoReconnect : null;
    }

    @Unique
    private String superclient$text(AutoReconnect autoReconnect) {
        String text = "Reconnect";
        if (autoReconnect.isEnabled() && superclient$time > 0) {
            text += " " + String.format(java.util.Locale.ROOT, "(%.1f)", superclient$time / 20.0);
        }
        return text;
    }

    @Unique
    private void superclient$tryConnect() {
        ServerAddress address = AutoReconnect.lastServerAddress;
        if (address == null) return;

        ServerData data = AutoReconnect.lastServerData;
        if (data == null) {
            data = new ServerData(address.getHost(), address.getHost(), ServerData.Type.OTHER);
        }
        ConnectScreen.startConnecting(new TitleScreen(), Minecraft.getInstance(), address, data, false, null);
    }
}
