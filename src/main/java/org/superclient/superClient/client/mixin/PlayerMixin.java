package org.superclient.superClient.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.movement.Flight;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.movement.NoSlow;
import org.superclient.superClient.client.modules.utility.Reach;
import org.superclient.superClient.client.modules.movement.SafeWalk;
import org.superclient.superClient.client.modules.utility.SpeedMine;

@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "isStayingOnGroundSurface", at = @At("HEAD"), cancellable = true)
    protected void superclient$clipAtLedge(CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        if (!self.level().isClientSide()) return;
        if (self != net.minecraft.client.Minecraft.getInstance().player) return;

        Module module = ModuleManager.get("SafeWalk");
        if (!(module instanceof SafeWalk safeWalk) || !safeWalk.isEnabled()) return;

        Boolean clip = safeWalk.clipAtLedge();
        if (clip != null) cir.setReturnValue(clip);
    }

    @ModifyReturnValue(method = "getDestroySpeed", at = @At("RETURN"))
    private float superclient$speedMine(float original, BlockState state) {
        Player self = (Player) (Object) this;
        if (!self.level().isClientSide()) return original;

        Module module = ModuleManager.get("SpeedMine");
        if (!(module instanceof SpeedMine speedMine) || !speedMine.isEnabled()) return original;
        if (speedMine.mode.getValue() != SpeedMine.Mode.NORMAL) return original;
        if (!speedMine.filter(state.getBlock())) return original;

        return (float) (original * speedMine.modifier.getValue());
    }

    @ModifyReturnValue(method = "getSpeed", at = @At("RETURN"))
    private float superclient$noSlowSpeed(float original) {
        Player self = (Player) (Object) this;
        if (!self.level().isClientSide()) return original;

        Module module = ModuleManager.get("NoSlow");
        if (!(module instanceof NoSlow noSlow) || !noSlow.slowness()) return original;

        float walkSpeed = self.getAbilities().getWalkingSpeed();
        if (original < walkSpeed) {
            if (self.isSprinting()) return (float) (walkSpeed * 1.30000001192092896);
            return walkSpeed;
        }
        return original;
    }

    @Inject(method = "getFlyingSpeed", at = @At("HEAD"), cancellable = true)
    private void superclient$flightFlyingSpeed(CallbackInfoReturnable<Float> cir) {
        Player self = (Player) (Object) this;
        if (!self.level().isClientSide()) return;

        Module module = ModuleManager.get("Flight");
        if (!(module instanceof Flight flight) || !flight.isEnabled()) return;

        float speed = flight.getFlyingSpeed();
        if (speed != -1) cir.setReturnValue(speed);
    }

    @ModifyReturnValue(method = "blockInteractionRange", at = @At("RETURN"))
    private double superclient$reachBlock(double original) {
        Module module = ModuleManager.get("Reach");
        if (module instanceof Reach reach) {
            return Math.max(0, original + reach.blockReach());
        }
        return original;
    }

    @ModifyReturnValue(method = "entityInteractionRange", at = @At("RETURN"))
    private double superclient$reachEntity(double original) {
        Module module = ModuleManager.get("Reach");
        if (module instanceof Reach reach) {
            return Math.max(0, original + reach.entityReach());
        }
        return original;
    }
}
