package org.superclient.superClient.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.movement.Flight;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.movement.NoSlow;
import org.superclient.superClient.client.modules.movement.Scaffold;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @ModifyExpressionValue(method = "modifyInput",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    private boolean superclient$noSlowUsingItem(boolean original) {
        Module module = ModuleManager.get("NoSlow");
        if (module instanceof NoSlow noSlow && noSlow.items()) return false;
        return original;
    }

    @Inject(method = "isShiftKeyDown", at = @At("HEAD"), cancellable = true)
    private void superclient$isShiftKeyDown(CallbackInfoReturnable<Boolean> cir) {
        Module scaffoldModule = ModuleManager.get("Scaffold");
        if (scaffoldModule instanceof Scaffold scaffold && scaffold.scaffolding()) {
            cir.setReturnValue(false);
            return;
        }
        Module flightModule = ModuleManager.get("Flight");
        if (flightModule instanceof Flight flight && flight.noSneak()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isMovingSlowly", at = @At("HEAD"), cancellable = true)
    private void superclient$isMovingSlowly(CallbackInfoReturnable<Boolean> cir) {
        Module module = ModuleManager.get("NoSlow");
        if (module instanceof NoSlow noSlow && noSlow.sneaking()) {
            cir.setReturnValue(((LocalPlayer) (Object) this).isVisuallyCrawling());
        }
    }

    @ModifyExpressionValue(method = "tick",
            at = @At(value = "FIELD",
                    target = "Lnet/minecraft/client/player/ClientInput;keyPresses:Lnet/minecraft/world/entity/player/Input;",
                    opcode = Opcodes.GETFIELD))
    private Input superclient$airStrict(Input original) {
        Module module = ModuleManager.get("NoSlow");
        if (module instanceof NoSlow noSlow && noSlow.airStrict()) {
            return new Input(
                    original.forward(),
                    original.backward(),
                    original.left(),
                    original.right(),
                    original.jump(),
                    true,
                    original.sprint()
            );
        }
        return original;
    }
}
