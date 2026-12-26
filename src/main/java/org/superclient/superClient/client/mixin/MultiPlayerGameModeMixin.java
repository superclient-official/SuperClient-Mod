package org.superclient.superClient.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.combat.AttributeSwap;
import org.superclient.superClient.client.modules.combat.AutoWeapon;
import org.superclient.superClient.client.modules.combat.Criticals;
import org.superclient.superClient.client.modules.utility.AirPlace;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.utility.SpeedMine;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Shadow
    public abstract boolean destroyBlock(BlockPos pos);

    @Shadow
    public abstract void startPrediction(ClientLevel level, PredictiveAction predictiveAction);

    @Inject(method = "attack", at = @At("HEAD"))
    private void superclient$beforeAttack(Player player, Entity target, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (player != mc.player) return;

        Module criticals = ModuleManager.get("Criticals");
        if (criticals instanceof Criticals module && module.isEnabled()) {
            module.beforeAttack(target);
        }
        Module autoWeapon = ModuleManager.get("AutoWeapon");
        if (autoWeapon instanceof AutoWeapon module && module.isEnabled()) {
            module.beforeAttack(target);
        }
        Module attributeSwap = ModuleManager.get("AttributeSwap");
        if (attributeSwap instanceof AttributeSwap module && module.isEnabled()) {
            module.beforeAttack();
        }
    }

    @Inject(method = "attack", at = @At("TAIL"))
    private void superclient$afterAttack(Player player, Entity target, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (player != mc.player) return;

        Module criticals = ModuleManager.get("Criticals");
        if (criticals instanceof Criticals module && module.isEnabled()) {
            module.afterAttack();
        }
        Module attributeSwap = ModuleManager.get("AttributeSwap");
        if (attributeSwap instanceof AttributeSwap module && module.isEnabled()) {
            module.afterAttack();
        }
    }

    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void superclient$airPlace(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Module module = ModuleManager.get("AirPlace");
        if (!(module instanceof AirPlace airPlace) || !airPlace.isEnabled()) return;

        InteractionResult result = airPlace.tryAirPlace(player, hand);
        if (result != null) {
            cir.setReturnValue(result);
        }
    }

    @Inject(method = "startDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void superclient$speedMineInstamine(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        Module module = ModuleManager.get("SpeedMine");
        if (!(module instanceof SpeedMine speedMine) || !speedMine.instamine()) return;

        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        BlockState state = mc.level.getBlockState(pos);
        if (!speedMine.filter(state.getBlock())) return;

        if (state.getDestroyProgress(mc.player, mc.level, pos) > 0.5f) {
            destroyBlock(pos);
            startPrediction(mc.level, sequence -> new ServerboundPlayerActionPacket(
                    ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, pos, direction, sequence));
            startPrediction(mc.level, sequence -> new ServerboundPlayerActionPacket(
                    ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, pos, direction, sequence));
            cir.setReturnValue(true);
        }
    }
}
