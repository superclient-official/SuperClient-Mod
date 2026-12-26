package org.superclient.superClient.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.combat.Hitboxes;
import org.superclient.superClient.client.modules.movement.Flight;
import org.superclient.superClient.client.modules.movement.Jesus;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.movement.NoSlow;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @ModifyReturnValue(method = "getBoundingBox", at = @At("RETURN"))
    private AABB superclient$hitboxes(AABB original) {
        Module module = ModuleManager.get("Hitboxes");
        if (!(module instanceof Hitboxes hitboxes) || !hitboxes.isEnabled()) return original;
        double expand = hitboxes.getEntityValue((Entity) (Object) this);
        return expand > 0.0 ? original.inflate(expand) : original;
    }
    @Inject(method = {"isInWater", "isInLava"}, at = @At("HEAD"), cancellable = true)
    private void superclient$onIsInFluid(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this != Minecraft.getInstance().player) return;
        Module flightModule = ModuleManager.get("Flight");
        Module noSlowModule = ModuleManager.get("NoSlow");
        boolean flight = flightModule instanceof Flight f && f.isEnabled();
        boolean fluidDrag = noSlowModule instanceof NoSlow ns && ns.fluidDrag();
        if (flight || fluidDrag) cir.setReturnValue(false);
    }

    @Inject(method = {"onAboveBubbleColumn", "onInsideBubbleColumn"}, at = @At("HEAD"))
    private void superclient$onBubbleColumn(CallbackInfo ci) {
        if ((Object) this != Minecraft.getInstance().player) return;
        Module module = ModuleManager.get("Jesus");
        if (module instanceof Jesus jesus && jesus.isEnabled()) {
            jesus.isInBubbleColumn = true;
        }
    }

    @Redirect(method = "updateSwimming", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isUnderWater()Z"))
    private boolean superclient$isSubmergedInWater(Entity instance) {
        if (instance == Minecraft.getInstance().player) {
            Module flightModule = ModuleManager.get("Flight");
            Module noSlowModule = ModuleManager.get("NoSlow");
            if (noSlowModule instanceof NoSlow ns && ns.fluidDrag()) return false;
            if (flightModule instanceof Flight f && f.isEnabled()) return false;
        }
        return instance.isUnderWater();
    }

    @Redirect(method = "getBlockSpeedFactor",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getBlock()Lnet/minecraft/world/level/block/Block;"))
    private Block superclient$modifyBlockSpeedFactor(BlockState state) {
        Block block = state.getBlock();
        if ((Object) this == Minecraft.getInstance().player) {
            Module module = ModuleManager.get("NoSlow");
            if (module instanceof NoSlow noSlow && noSlow.isEnabled()) {
                if (block == Blocks.SOUL_SAND && noSlow.soulSand()) return Blocks.STONE;
                if (block == Blocks.HONEY_BLOCK && noSlow.honeyBlock()) return Blocks.STONE;
            }
        }
        return block;
    }
}
