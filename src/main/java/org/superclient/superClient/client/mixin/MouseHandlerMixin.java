package org.superclient.superClient.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.superclient.superClient.client.SuperClientClient;
import org.superclient.superClient.client.gui.SuperClientScreen;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.settings.KeySetting;
import org.superclient.superClient.client.util.Debug;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Inject(method = "onButton", at = @At("HEAD"))
    private void onButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        if (action != GLFW.GLFW_PRESS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null) return;
        int button = info.button();
        ModuleManager.onMousePress(button);
        if (KeySetting.mouseCode(button) == SuperClientClient.getOpenGuiKey()) {
            Debug.log("Opening SuperClient GUI");
            mc.setScreen(new SuperClientScreen());
        }
    }
}
