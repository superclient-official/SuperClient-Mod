package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.settings.BlockSelectorSetting;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.ColorSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.BlockUtils;
import org.superclient.superClient.client.util.ListMode;
import org.superclient.superClient.client.util.WorldRender;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public class Scaffold extends Module {
    private static final class PlacedBlock {
        final BlockPos pos;
        final long expiresAt;

        PlacedBlock(BlockPos pos, long expiresAt) {
            this.pos = pos;
            this.expiresAt = expiresAt;
        }
    }

    private final BlockSelectorSetting blocks = register(
            new BlockSelectorSetting("Blocks", "Selected blocks")
    );
    private final EnumSetting<ListMode> blocksFilter = register(
            new EnumSetting<>("Blocks Filter", "How to use the block list setting", ListMode.BLACKLIST)
    );
    private final BooleanSetting fastTower = register(
            new BooleanSetting("Fast Tower", "Whether or not to scaffold upwards faster", false)
    );
    private final SliderSetting towerSpeed = register(
            new SliderSetting("Tower Speed", "The speed at which to tower", 0.5f, 0.0f, 1.0f, 0.01f)
    );
    private final BooleanSetting whileMoving = register(
            new BooleanSetting("While Moving", "Allows you to tower while moving", false)
    );
    private final BooleanSetting onlyOnClick = register(
            new BooleanSetting("Only On Click", "Only places blocks when holding right click", false)
    );
    private final BooleanSetting renderSwing = register(
            new BooleanSetting("Swing", "Renders your client-side swing", false)
    );
    private final BooleanSetting autoSwitch = register(
            new BooleanSetting("Auto Switch", "Automatically swaps to a block before placing", true)
    );
    private final BooleanSetting airPlace = register(
            new BooleanSetting("Air Place", "Allow air place. This also allows you to modify scaffold radius", false)
    );
    private final SliderSetting aheadDistance = register(
            new SliderSetting("Ahead Distance", "How far ahead to place blocks", 0.0f, 0.0f, 1.0f, 0.01f)
    );
    private final SliderSetting placeRange = register(
            new SliderSetting("Closest Block Range", "How far can scaffold place blocks when you are in air", 4.0f, 0.0f, 8.0f, 0.1f)
    );
    private final SliderSetting radius = register(
            new SliderSetting("Radius", "Scaffold radius", 0.0f, 0.0f, 6.0f, 0.5f)
    );
    private final SliderSetting blocksPerTick = register(
            new SliderSetting("Blocks Per Tick", "How many blocks to place in one tick", 3.0f, 1.0f, 10.0f, 1.0f)
    );
    private final BooleanSetting render = register(
            new BooleanSetting("Render", "Whether to render blocks that have been placed", true)
    );
    private final ColorSetting lineColor = register(
            new ColorSetting("Line Color", "Color of the rendered placed blocks", 0xFFC589E8)
    );

    private final BlockPos.MutableBlockPos bp = new BlockPos.MutableBlockPos();
    private final List<PlacedBlock> placedBlocks = new ArrayList<>();

    public Scaffold() {
        super("Scaffold", "Automatically places blocks under you", Category.MOVEMENT);
    }

    @Override
    protected void onDisable() {
        placedBlocks.clear();
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.options == null || mc.gameMode == null) return;
        if (mc.player.isSpectator()) return;
        if (onlyOnClick.getValue() && !mc.options.keyUse.isDown()) return;

        Vec3 vec = mc.player.position().add(mc.player.getDeltaMovement()).add(0, -0.75, 0);
        if (airPlace.getValue()) {
            bp.set(vec.x(), vec.y(), vec.z());
        } else {
            Vec3 pos = mc.player.position();
            BlockPos below = mc.player.blockPosition().below();
            if (aheadDistance.getValue() != 0 && !towering()
                    && !mc.level.getBlockState(below).getCollisionShape(mc.level, below).isEmpty()) {
                Vec3 dir = Vec3.directionFromRotation(0, mc.player.getYRot())
                        .multiply(aheadDistance.getValue(), 0, aheadDistance.getValue());
                if (mc.options.keyUp.isDown()) pos = pos.add(dir.x, 0, dir.z);
                if (mc.options.keyDown.isDown()) pos = pos.add(-dir.x, 0, -dir.z);
                if (mc.options.keyLeft.isDown()) pos = pos.add(dir.z, 0, -dir.x);
                if (mc.options.keyRight.isDown()) pos = pos.add(-dir.z, 0, dir.x);
            }
            bp.set(pos.x, vec.y, pos.z);
        }
        if (mc.options.keyShift.isDown() && !mc.options.keyJump.isDown() && mc.player.getY() + vec.y > -1) {
            bp.setY(bp.getY() - 1);
        }
        if (bp.getY() >= mc.player.blockPosition().getY()) {
            bp.setY(mc.player.blockPosition().getY() - 1);
        }
        BlockPos targetBlock = bp.immutable();

        if (!airPlace.getValue() && BlockUtils.getPlaceSide(bp) == null) {
            double range = placeRange.getValue();
            List<BlockPos> blockPosArray = new ArrayList<>();
            for (int x = (int) (mc.player.getX() - range); x < mc.player.getX() + range; x++) {
                for (int z = (int) (mc.player.getZ() - range); z < mc.player.getZ() + range; z++) {
                    for (int y = (int) Math.max(mc.level.getMinY(), mc.player.getY() - range);
                         y < Math.min(mc.level.getHeight(), mc.player.getY() + range); y++) {
                        bp.set(x, y, z);
                        if (BlockUtils.getPlaceSide(bp) == null) continue;
                        if (!BlockUtils.canPlace(bp)) continue;
                        if (mc.player.getEyePosition().distanceToSqr(
                                Vec3.atCenterOf(bp.relative(BlockUtils.getClosestPlaceSide(bp)))) > 36) continue;
                        blockPosArray.add(bp.immutable());
                    }
                }
            }
            if (blockPosArray.isEmpty()) return;

            blockPosArray.sort(Comparator.comparingDouble(pos -> pos.distSqr(targetBlock)));
            bp.set(blockPosArray.getFirst());
        }

        if (airPlace.getValue()) {
            List<BlockPos> positions = new ArrayList<>();
            double r = radius.getValue();
            for (int x = (int) (bp.getX() - r); x <= bp.getX() + r; x++) {
                for (int z = (int) (bp.getZ() - r); z <= bp.getZ() + r; z++) {
                    BlockPos blockPos = BlockPos.containing(x, bp.getY(), z);
                    if (mc.player.position().distanceTo(Vec3.atCenterOf(blockPos)) <= r
                            || (x == bp.getX() && z == bp.getZ())) {
                        positions.add(blockPos);
                    }
                }
            }

            if (!positions.isEmpty()) {
                positions.sort(Comparator.comparingDouble(pos -> mc.player.position().distanceToSqr(Vec3.atCenterOf(pos))));
                int counter = 0;
                int limit = Math.round(blocksPerTick.getValue());
                for (BlockPos block : positions) {
                    if (place(block)) counter++;
                    if (counter >= limit) break;
                }
            }
        } else {
            place(bp);
        }

        int foundSlot = findItemSlot(bp);
        if (fastTower.getValue() && mc.options.keyJump.isDown() && !mc.options.keyShift.isDown()
                && foundSlot != -1 && (autoSwitch.getValue() || foundSlot == mc.player.getInventory().getSelectedSlot())) {
            Vec3 velocity = mc.player.getDeltaMovement();
            AABB playerBox = mc.player.getBoundingBox();
            if (!mc.level.getBlockCollisions(mc.player, playerBox.move(0, 1, 0)).iterator().hasNext()) {
                if (whileMoving.getValue() || !isMoving()) {
                    velocity = new Vec3(velocity.x, towerSpeed.getValue(), velocity.z);
                }
                mc.player.setDeltaMovement(velocity);
            } else {
                mc.player.setDeltaMovement(velocity.x, Math.ceil(mc.player.getY()) - mc.player.getY(), velocity.z);
                mc.player.setOnGround(true);
            }
        }

        long gameTime = mc.level.getGameTime();
        placedBlocks.removeIf(placed -> placed.expiresAt <= gameTime);
    }

    private boolean isMoving() {
        return mc.options != null && (mc.options.keyUp.isDown() || mc.options.keyDown.isDown()
                || mc.options.keyLeft.isDown() || mc.options.keyRight.isDown());
    }

    public boolean scaffolding() {
        return isEnabled() && (!onlyOnClick.getValue() || (mc.options != null && mc.options.keyUse.isDown()));
    }

    public boolean towering() {
        if (mc.player == null || mc.level == null || mc.options == null) return false;
        int slot = findItemSlot(bp);
        return scaffolding() && fastTower.getValue() && mc.options.keyJump.isDown() && !mc.options.keyShift.isDown()
                && (whileMoving.getValue() || !isMoving()) && slot != -1
                && (autoSwitch.getValue() || slot == mc.player.getInventory().getSelectedSlot());
    }

    private int findItemSlot(BlockPos pos) {
        if (mc.player == null || mc.level == null) return -1;
        boolean auto = autoSwitch.getValue();
        int selected = mc.player.getInventory().getSelectedSlot();
        if (!auto) {
            ItemStack held = mc.player.getInventory().getItem(selected);
            return !held.isEmpty() && validItem(held, pos) ? selected : -1;
        }
        return BlockUtils.findHotbarSlot(stack -> validItem(stack, pos));
    }

    private boolean validItem(ItemStack itemStack, BlockPos pos) {
        if (!(itemStack.getItem() instanceof BlockItem blockItem)) return false;
        Block block = blockItem.getBlock();

        if (!blocksFilter.getValue().allows(blocks.getValue().contains(block))) return false;
        if (!Block.isShapeFullBlock(block.defaultBlockState().getCollisionShape(mc.level, pos))) return false;
        return !(block instanceof FallingBlock) || !FallingBlock.isFree(mc.level.getBlockState(pos));
    }

    private boolean place(BlockPos pos) {
        int slot = findItemSlot(pos);
        if (slot == -1) return false;

        if (BlockUtils.place(pos, slot, renderSwing.getValue(), true, true)) {
            if (render.getValue() && mc.level != null) {
                placedBlocks.add(new PlacedBlock(pos.immutable(), mc.level.getGameTime() + 8));
            }
            return true;
        }
        return false;
    }

    @Override
    public void onHudRender(GuiGraphics graphics, float partialTick) {
        if (!render.getValue() || mc.level == null || mc.player == null) return;

        long gameTime = mc.level.getGameTime();
        Iterator<PlacedBlock> iterator = placedBlocks.iterator();
        int color = lineColor.getValue();
        while (iterator.hasNext()) {
            PlacedBlock placed = iterator.next();
            if (placed.expiresAt <= gameTime) {
                iterator.remove();
                continue;
            }
            WorldRender.drawBox(graphics, new AABB(placed.pos), color, 1);
        }
    }
}
