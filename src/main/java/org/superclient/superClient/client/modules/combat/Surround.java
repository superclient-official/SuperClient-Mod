package org.superclient.superClient.client.modules.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BlockSelectorSetting;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.BlockUtils;
import org.superclient.superClient.client.util.CombatUtil;

import java.util.ArrayList;
import java.util.List;

public class Surround extends Module {
    private static final int[][] CARDINAL = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int[][] DIAGONAL = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private final BlockSelectorSetting blocks = register(
            new BlockSelectorSetting("Blocks", "Blocks to use for surround",
                    Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN, Blocks.NETHERITE_BLOCK)
    );
    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Ticks between placement rounds", 0.0f, 0.0f, 5.0f, 1.0f)
    );
    private final SliderSetting blocksPerTick = register(
            new SliderSetting("Blocks Per Tick", "Maximum blocks placed per placement round", 1.0f, 1.0f, 4.0f, 1.0f)
    );
    private final BooleanSetting corners = register(
            new BooleanSetting("Corners", "Also place blocks on the diagonal corners", false)
    );
    private final BooleanSetting doubleHeight = register(
            new BooleanSetting("Double Height", "Also place blocks above the surround positions", false)
    );
    private final BooleanSetting onlyOnGround = register(
            new BooleanSetting("Only On Ground", "Only place while standing on the ground", true)
    );
    private final BooleanSetting toggleOnYChange = register(
            new BooleanSetting("Toggle On Y Change", "Disable when your Y level changes", true)
    );
    private final BooleanSetting rotate = register(
            new BooleanSetting("Rotate", "Look at the blocks while placing them", true)
    );
    private final BooleanSetting swing = register(
            new BooleanSetting("Swing", "Swing your hand while placing blocks", true)
    );

    private int timer;
    private double startY;
    private boolean hasStartY;

    public Surround() {
        super("Surround", "Surrounds you with obsidian to protect against crystal damage", Category.COMBAT);
    }

    @Override
    protected void onEnable() {
        timer = 0;
        if (mc.player != null) {
            startY = mc.player.getY();
            hasStartY = true;
        }
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.screen != null || mc.player.isSpectator() || mc.player.isDeadOrDying()) return;

        if (toggleOnYChange.getValue() && hasStartY && Math.abs(mc.player.getY() - startY) > 0.05) {
            setEnabled(false);
            return;
        }

        if (onlyOnGround.getValue() && !mc.player.onGround()) return;

        int delayTicks = Math.round(delay.getValue());
        if (timer < delayTicks) {
            timer++;
            return;
        }
        timer = 0;

        int blockSlot = BlockUtils.findHotbarSlot(stack ->
                stack.getItem() instanceof BlockItem blockItem && blocks.isSelected(blockItem.getBlock()));
        if (blockSlot == -1) return;

        BlockPos playerPos = BlockPos.containing(mc.player.position());
        List<BlockPos> positions = new ArrayList<>();
        addOffsets(positions, playerPos, CARDINAL);
        if (corners.getValue()) addOffsets(positions, playerPos, DIAGONAL);
        if (doubleHeight.getValue()) {
            List<BlockPos> tops = new ArrayList<>();
            for (BlockPos pos : positions) {
                tops.add(pos.above());
            }
            positions.addAll(tops);
        }

        int perRound = Math.max(1, Math.round(blocksPerTick.getValue()));
        int placed = 0;
        for (BlockPos pos : positions) {
            if (placed >= perRound) break;
            if (!mc.level.isLoaded(pos)) continue;
            if (!mc.level.getBlockState(pos).canBeReplaced()) continue;
            if (rotate.getValue()) {
                CombatUtil.rotateTo(Vec3.atCenterOf(pos));
            }
            if (BlockUtils.place(pos, blockSlot, swing.getValue(), true, true)) {
                placed++;
            }
        }
    }

    private void addOffsets(List<BlockPos> positions, BlockPos origin, int[][] offsets) {
        for (int[] offset : offsets) {
            positions.add(origin.offset(offset[0], 0, offset[1]));
        }
    }

    @Override
    protected void onDisable() {
        timer = 0;
        hasStartY = false;
    }
}
