package org.superclient.superClient.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.movement.Jesus;
import org.superclient.superClient.client.modules.Module;

@Mixin(BlockCollisions.class)
public abstract class BlockCollisionsMixin {
    @WrapOperation(method = "computeNext",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/phys/shapes/CollisionContext;getCollisionShape(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/CollisionGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private VoxelShape superclient$jesusShape(CollisionContext instance, BlockState state, CollisionGetter collisionView,
                                              BlockPos pos, Operation<VoxelShape> original) {
        VoxelShape shape = original.call(instance, state, collisionView, pos);
        if (collisionView != Minecraft.getInstance().level) return shape;

        Module module = ModuleManager.get("Jesus");
        if (module instanceof Jesus jesus && jesus.isEnabled()) {
            return jesus.modifyCollisionShape(state, pos, shape);
        }
        return shape;
    }
}
