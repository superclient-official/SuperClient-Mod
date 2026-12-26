package org.superclient.superClient.client.modules.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.BlockUtils;
import org.superclient.superClient.client.util.CombatUtil;

import java.util.Comparator;
import java.util.List;

public class CrystalAura extends Module {
    private final SliderSetting targetRange = register(
            new SliderSetting("Target Range", "Maximum distance to look for a target", 10.0f, 1.0f, 16.0f, 0.5f)
    );
    private final SliderSetting placeRange = register(
            new SliderSetting("Place Range", "Maximum distance at which crystals can be placed", 4.5f, 0.0f, 6.0f, 0.1f)
    );
    private final SliderSetting breakRange = register(
            new SliderSetting("Break Range", "Maximum distance at which crystals can be attacked", 4.5f, 0.0f, 6.0f, 0.1f)
    );
    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Ticks between crystal actions", 1.0f, 0.0f, 10.0f, 1.0f)
    );
    private final BooleanSetting place = register(
            new BooleanSetting("Place", "Automatically place End Crystals near the target", true)
    );
    private final BooleanSetting breakCrystals = register(
            new BooleanSetting("Break", "Automatically attack crystals near the target", true)
    );
    private final BooleanSetting selfSafety = register(
            new BooleanSetting("Self Safety", "Avoid placing or attacking crystals too close to yourself", true)
    );
    private final BooleanSetting swing = register(
            new BooleanSetting("Swing", "Swing your hand when placing crystals", true)
    );

    private int cooldown;

    public CrystalAura() {
        super("CrystalAura", "Automatically places and breaks End Crystals to damage your target", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.screen != null || mc.player.isSpectator() || mc.player.isDeadOrDying()) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }

        LivingEntity target = CombatUtil.findTarget(targetRange.getValue(), true, true);
        if (target == null) return;

        Vec3 eye = mc.player.getEyePosition();
        Vec3 selfPos = mc.player.position();

        if (breakCrystals.getValue()) {
            List<EndCrystal> crystals = mc.level.getEntitiesOfClass(EndCrystal.class,
                    mc.player.getBoundingBox().inflate(breakRange.getValue() + 2.0),
                    crystal -> crystal.isAlive() && !crystal.isRemoved());
            EndCrystal best = null;
            double bestScore = Double.MAX_VALUE;
            for (EndCrystal crystal : crystals) {
                Vec3 crystalPos = crystal.position();
                if (eye.distanceTo(crystalPos) > breakRange.getValue()) continue;
                double targetDistance = target.position().distanceTo(crystalPos);
                if (targetDistance > 8.0) continue;
                if (selfSafety.getValue() && selfPos.distanceTo(crystalPos) < 3.0) continue;
                if (targetDistance < bestScore) {
                    bestScore = targetDistance;
                    best = crystal;
                }
            }

            if (best != null) {
                CombatUtil.rotateTo(best.position().add(0.0, best.getBbHeight() * 0.5, 0.0));
                mc.gameMode.attack(mc.player, best);
                mc.player.swing(InteractionHand.MAIN_HAND);
                cooldown = Math.round(delay.getValue());
                return;
            }
        }

        if (!place.getValue()) return;
        int crystalSlot = CombatUtil.findHotbarItem(Items.END_CRYSTAL);
        if (crystalSlot == -1) return;

        int radius = (int) Math.ceil(placeRange.getValue());
        BlockPos origin = mc.player.blockPosition();
        BlockPos bestBase = null;
        double bestDistance = Double.MAX_VALUE;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos base = origin.offset(dx, dy, dz);
                    if (!mc.level.isLoaded(base)) continue;

                    BlockState state = mc.level.getBlockState(base);
                    if (state.getBlock() != Blocks.OBSIDIAN && state.getBlock() != Blocks.BEDROCK) continue;

                    BlockPos crystalPos = base.above();
                    if (!mc.level.getBlockState(crystalPos).isAir()) continue;
                    if (!mc.level.getBlockState(crystalPos.above()).isAir()) continue;

                    Vec3 center = Vec3.atCenterOf(crystalPos);
                    if (eye.distanceTo(center) > placeRange.getValue()) continue;

                    double targetDistance = target.position().distanceTo(center);
                    if (targetDistance > 8.0) continue;
                    if (selfSafety.getValue() && selfPos.distanceTo(center) < 3.0) continue;

                    if (targetDistance < bestDistance) {
                        bestDistance = targetDistance;
                        bestBase = base.immutable();
                    }
                }
            }
        }

        if (bestBase == null) return;

        Vec3 hitVec = Vec3.atCenterOf(bestBase).add(0.0, 0.5, 0.0);
        CombatUtil.rotateTo(Vec3.atCenterOf(bestBase.above()));
        int previous = mc.player.getInventory().getSelectedSlot();
        BlockUtils.setHotbarSlot(crystalSlot);
        BlockUtils.interact(new BlockHitResult(hitVec, Direction.UP, bestBase, false),
                InteractionHand.MAIN_HAND, swing.getValue());
        BlockUtils.setHotbarSlot(previous);
        cooldown = Math.round(delay.getValue());
    }

    @Override
    protected void onDisable() {
        cooldown = 0;
    }
}
