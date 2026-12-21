package org.superclient.superClient.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.movement.GUIMove;
import org.superclient.superClient.client.modules.Module;

@Mixin(value = Screen.class, priority = 500)
public abstract class ScreenMixin {
    @Unique
    private static boolean superclient$isArrow(int key) {
        return key == InputConstants.KEY_LEFT || key == InputConstants.KEY_RIGHT
                || key == InputConstants.KEY_UP || key == InputConstants.KEY_DOWN;
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void superclient$guiMoveKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ChatScreen) return;
        Module module = ModuleManager.get("GUIMove");
        if (!(module instanceof GUIMove guiMove) || !guiMove.isEnabled()) return;

        if ((guiMove.disableArrows() && superclient$isArrow(event.key()))
                || (guiMove.disableSpace() && event.key() == InputConstants.KEY_SPACE)) {
            cir.setReturnValue(true);
        }
    }
}
