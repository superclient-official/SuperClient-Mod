package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class ClickTP extends Module {

    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Ticks to wait between teleports", 5.0f, 0.0f, 20.0f, 1.0f)
    );

    private int cooldown = 0;

    public ClickTP() {
        super("ClickTP", "Teleports you to the block you right-click on", Category.MOVEMENT);
    }

    @Override
    protected void onDisable() {
        cooldown = 0;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null || mc.options == null) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (mc.player.isSpectator() || mc.player.isDeadOrDying()) return;
        if (mc.player.getInventory().getSelectedItem().getUseAnimation() != ItemUseAnimation.NONE) return;
        if (!mc.options.keyUse.isDown()) return;
        if (mc.getConnection() == null) return;

        if (mc.hitResult != null) {
            if (mc.hitResult instanceof EntityHitResult entityHit
                    && mc.player.interactOn(entityHit.getEntity(), InteractionHand.MAIN_HAND) != InteractionResult.PASS) {
                return;
            }
            if (mc.hitResult.getType() == HitResult.Type.BLOCK
                    && mc.player.getMainHandItem().getItem() instanceof BlockItem) {
                return;
            }
        }

        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cameraPos = camera.position();
        Vec3 direction = Vec3.directionFromRotation(camera.xRot(), camera.yRot()).scale(210.0);
        Vec3 targetPos = cameraPos.add(direction);

        BlockHitResult hitResult = mc.level.clip(new ClipContext(
                cameraPos, targetPos, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        if (hitResult.getType() != HitResult.Type.BLOCK) return;

        BlockPos pos = hitResult.getBlockPos();
        Direction side = hitResult.getDirection();
        BlockState state = mc.level.getBlockState(pos);
        if (state.useWithoutItem(mc.level, mc.player, hitResult) != InteractionResult.PASS) return;

        VoxelShape shape = state.getCollisionShape(mc.level, pos);
        if (shape.isEmpty()) shape = state.getShape(mc.level, pos);
        double height = shape.isEmpty() ? 1.0 : shape.max(Direction.Axis.Y);

        Vec3 newPos = new Vec3(
                pos.getX() + 0.5 + side.getStepX(),
                pos.getY() + height,
                pos.getZ() + 0.5 + side.getStepZ());

        int packetsRequired = (int) Math.ceil(mc.player.position().distanceTo(newPos) / 10.0) - 1;
        if (packetsRequired > 19) packetsRequired = 0;

        for (int i = 0; i < packetsRequired; i++) {
            mc.getConnection().send(new ServerboundMovePlayerPacket.StatusOnly(true, true));
        }
        mc.getConnection().send(new ServerboundMovePlayerPacket.Pos(newPos.x, newPos.y, newPos.z, true, true));
        mc.player.setPos(newPos.x, newPos.y, newPos.z);
        cooldown = Math.round(delay.getValue());
    }
}
