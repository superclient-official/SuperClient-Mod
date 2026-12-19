package org.superclient.superClient.client.mixin;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.superclient.superClient.client.SuperClientClient;
import org.superclient.superClient.client.gui.SuperClientScreen;
import org.superclient.superClient.client.managers.ModuleManager;
@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"))
    private void keyPress(long window, int action, KeyEvent input, CallbackInfo ci) {
        if (action == GLFW.GLFW_PRESS) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen == null) {
                ModuleManager.onKeyPress(input.key());
                if (input.key() == SuperClientClient.getOpenGuiKey() && mc.player != null) {
                    mc.setScreen(new SuperClientScreen());
                }
            }
        }
    }
}
