package org.superclient.superClient.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.utility.AutoRespawn;
import org.superclient.superClient.client.modules.utility.FastUse;
import org.superclient.superClient.client.modules.movement.GUIMove;
import org.superclient.superClient.client.modules.Module;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Shadow
    private int rightClickDelay;

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void superclient$autoRespawn(Screen screen, CallbackInfo ci) {
        if (!(screen instanceof DeathScreen)) return;
        Module module = ModuleManager.get("AutoRespawn");
        if (module instanceof AutoRespawn autoRespawn && autoRespawn.isEnabled()) {
            autoRespawn.onDeathScreen();
            ci.cancel();
        }
    }

    @WrapOperation(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;releaseAll()V"))
    private void superclient$guiMoveKeepKeys(Operation<Void> original, @Local(argsOnly = true) Screen screen) {
        Module module = ModuleManager.get("GUIMove");
        Minecraft mc = (Minecraft) (Object) this;
        if (module instanceof GUIMove guiMove && guiMove.isEnabled() && screen != null && !guiMove.skip(screen) && mc.options != null) {
            Options options = mc.options;
            for (KeyMapping kb : KeyMappingAccessor.superclient$getKeysById().values()) {
                if (kb == options.keyUp || kb == options.keyLeft || kb == options.keyRight || kb == options.keyDown) continue;
                if (guiMove.sneak.getValue() && kb == options.keyShift) continue;
                if (guiMove.sprint.getValue() && kb == options.keySprint) continue;
                if (guiMove.jump.getValue() && kb == options.keyJump) continue;
                ((KeyMappingAccessor) kb).superclient$invokeRelease();
            }
            return;
        }
        original.call();
    }

    @Inject(method = "startUseItem",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;rightClickDelay:I",
                    opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void superclient$fastUse(CallbackInfo ci) {
        Module module = ModuleManager.get("FastUse");
        if (!(module instanceof FastUse fastUse) || !fastUse.isEnabled()) return;

        Minecraft mc = (Minecraft) (Object) this;
        if (mc.player == null || mc.level == null) return;

        boolean found = false;
        int cooldown = 4;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = mc.player.getItemInHand(hand);
            if (stack.isEmpty() || !stack.isItemEnabled(mc.level.enabledFeatures())) continue;
            cooldown = fastUse.getItemUseCooldown(stack);
            found = true;
        }
        if (found) {
            rightClickDelay = cooldown;
        }
    }
}
