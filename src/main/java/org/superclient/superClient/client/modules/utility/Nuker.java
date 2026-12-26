package org.superclient.superClient.client.modules.utility;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BlockSelectorSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.ListMode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Nuker extends Module {
    public enum Shape {
        Sphere,
        Cube
    }

    private final SliderSetting range = register(
            new SliderSetting("Range", "Radius around you in which blocks are broken", 5.0f, 1.0f, 6.0f, 0.5f)
    );
    private final EnumSetting<Shape> shape = register(
            new EnumSetting<>("Shape", "Shape of the area to break blocks in", Shape.Sphere)
    );
    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Ticks between breaking blocks", 0.0f, 0.0f, 10.0f, 1.0f)
    );
    private final SliderSetting blocksPerTick = register(
            new SliderSetting("Blocks Per Tick", "Maximum blocks to break per tick", 1.0f, 1.0f, 10.0f, 1.0f)
    );
    private final EnumSetting<ListMode> listMode = register(
            new EnumSetting<>("List Mode", "Whether the filter is a whitelist or a blacklist",
                    ListMode.BLACKLIST)
    );
    private final BlockSelectorSetting filter = register(
            new BlockSelectorSetting("Filter", "Blocks to include or exclude", Blocks.BEDROCK)
    );

    private int cooldown;

    public Nuker() {
        super("Nuker", "Automatically breaks blocks around you", Category.UTILITY);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.player.isSpectator() || mc.player.isDeadOrDying()) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }

        double r = range.getValue();
        int radius = (int) Math.ceil(r);
        BlockPos origin = mc.player.blockPosition();
        Vec3 eye = mc.player.getEyePosition();
        List<BlockPos> targets = new ArrayList<>();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (!mc.level.isLoaded(pos)) continue;

                    BlockState state = mc.level.getBlockState(pos);
                    if (state.isAir()) continue;
                    if (state.getDestroySpeed(mc.level, pos) < 0.0f) continue;

                    boolean inList = filter.isSelected(state.getBlock());
                    if (!listMode.getValue().allows(inList)) continue;

                    Vec3 center = Vec3.atCenterOf(pos);
                    if (shape.getValue() == Shape.Sphere) {
                        if (eye.distanceTo(center) > r) continue;
                    } else {
                        if (Math.abs(center.x - eye.x) > r || Math.abs(center.y - eye.y) > r
                                || Math.abs(center.z - eye.z) > r) continue;
                    }

                    targets.add(pos.immutable());
                }
            }
        }

        if (targets.isEmpty()) return;

        targets.sort(Comparator.comparingDouble(pos -> eye.distanceToSqr(Vec3.atCenterOf(pos))));

        int limit = Math.max(1, Math.round(blocksPerTick.getValue()));
        int broken = 0;
        for (BlockPos pos : targets) {
            if (broken >= limit) break;
            if (mc.gameMode.destroyBlock(pos)) {
                broken++;
            }
        }

        if (broken > 0) {
            cooldown = Math.round(delay.getValue());
        }
    }

    @Override
    protected void onDisable() {
        cooldown = 0;
    }
}
