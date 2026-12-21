package org.superclient.superClient.client.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.utility.AirPlace;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.utility.SpeedMine;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Shadow
    public abstract boolean destroyBlock(BlockPos pos);

    @Shadow
    public abstract void startPrediction(ClientLevel level, PredictiveAction predictiveAction);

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
