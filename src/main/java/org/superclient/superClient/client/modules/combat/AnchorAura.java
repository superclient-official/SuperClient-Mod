package org.superclient.superClient.client.modules.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.BlockUtils;
import org.superclient.superClient.client.util.CombatUtil;

public class AnchorAura extends Module {
    private final SliderSetting targetRange = register(
            new SliderSetting("Target Range", "Maximum distance to look for a target", 10.0f, 1.0f, 16.0f, 0.5f)
    );
    private final SliderSetting placeRange = register(
            new SliderSetting("Place Range", "Maximum distance at which anchors can be placed", 4.0f, 0.0f, 6.0f, 0.1f)
    );
    private final SliderSetting breakRange = register(
            new SliderSetting("Break Range", "Maximum distance at which anchors can be charged or detonated",
                    4.5f, 0.0f, 6.0f, 0.1f)
    );
    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Ticks between anchor actions", 2.0f, 0.0f, 10.0f, 1.0f)
    );
    private final BooleanSetting place = register(
            new BooleanSetting("Place", "Automatically place Respawn Anchors near the target", true)
    );
    private final BooleanSetting selfSafety = register(
            new BooleanSetting("Self Safety", "Avoid placing or detonating anchors too close to yourself", true)
    );
    private final BooleanSetting swapBack = register(
            new BooleanSetting("Swap Back", "Switch back to the previous hotbar slot after acting", true)
    );
    private final BooleanSetting swing = register(
            new BooleanSetting("Swing", "Swing your hand when interacting with anchors", true)
    );

    private int cooldown;

    public AnchorAura() {
        super("AnchorAura", "Automatically places, charges and detonates Respawn Anchors near your target",
                Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.screen != null || mc.player.isSpectator() || mc.player.isDeadOrDying()) return;

        if (mc.level.dimension() == Level.NETHER) {
            CombatUtil.notifyChat("[AnchorAura] Respawn anchors cannot be detonated in the Nether; disabling.");
            setEnabled(false);
            return;
        }

        if (cooldown > 0) {
            cooldown--;
            return;
        }

        LivingEntity target = CombatUtil.findTarget(targetRange.getValue(), true, true);
        if (target == null) return;

        int anchorSlot = CombatUtil.findHotbarItem(Items.RESPAWN_ANCHOR);
        int glowSlot = CombatUtil.findHotbarItem(Items.GLOWSTONE);
        int radius = (int) Math.ceil(Math.max(placeRange.getValue(), breakRange.getValue()));
        BlockPos origin = mc.player.blockPosition();
        Vec3 eye = mc.player.getEyePosition();
        Vec3 selfPos = mc.player.position();

        BlockPos detonatePos = null;
        BlockPos chargePos = null;
        BlockPos placePos = null;
        double bestDetonate = Double.MAX_VALUE;
        double bestCharge = Double.MAX_VALUE;
        double bestPlace = Double.MAX_VALUE;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (!mc.level.isLoaded(pos)) continue;

                    Vec3 center = Vec3.atCenterOf(pos);
                    BlockState state = mc.level.getBlockState(pos);

                    if (state.getBlock() == Blocks.RESPAWN_ANCHOR) {
                        if (eye.distanceTo(center) > breakRange.getValue()) continue;
                        double targetDist = target.position().distanceTo(center);
                        if (targetDist > 8.0) continue;
                        if (selfSafety.getValue() && selfPos.distanceTo(center) < 3.0) continue;

                        int charges = state.getValue(RespawnAnchorBlock.CHARGE);
                        if (charges > 0) {
                            if (targetDist < bestDetonate) {
                                bestDetonate = targetDist;
                                detonatePos = pos.immutable();
                            }
                        } else if (glowSlot != -1) {
                            if (targetDist < bestCharge) {
                                bestCharge = targetDist;
                                chargePos = pos.immutable();
                            }
                        }
                    } else if (place.getValue() && anchorSlot != -1 && glowSlot != -1) {
                        if (eye.distanceTo(center) > placeRange.getValue()) continue;
                        if (!BlockUtils.canPlace(pos, true)) continue;

                        double targetDist = target.position().distanceTo(center);
                        if (targetDist > 6.0) continue;
                        if (selfSafety.getValue() && selfPos.distanceTo(center) < 3.0) continue;

                        if (targetDist < bestPlace) {
                            bestPlace = targetDist;
                            placePos = pos.immutable();
                        }
                    }
                }
            }
        }

        boolean acted = false;

        if (detonatePos != null) {
            int slot = findNonGlowstoneSlot(glowSlot);
            if (slot != -1) {
                CombatUtil.rotateTo(Vec3.atCenterOf(detonatePos));
                selectAndInteract(slot, detonatePos);
                BlockState state = mc.level.getBlockState(detonatePos);
                mc.level.setBlock(detonatePos, state.getFluidState().createLegacyBlock(), 3);
                acted = true;
            }
        }

        if (!acted && chargePos != null) {
            CombatUtil.rotateTo(Vec3.atCenterOf(chargePos));
            selectAndInteract(glowSlot, chargePos);
            acted = true;
        }

        if (!acted && placePos != null) {
            CombatUtil.rotateTo(Vec3.atCenterOf(placePos));
            acted = BlockUtils.place(placePos, anchorSlot, swing.getValue(), true, swapBack.getValue());
        }

        if (acted) {
            cooldown = Math.round(delay.getValue());
        }
    }

    private void selectAndInteract(int slot, BlockPos pos) {
        int previous = mc.player.getInventory().getSelectedSlot();
        BlockUtils.setHotbarSlot(slot);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        BlockUtils.interact(hit, InteractionHand.MAIN_HAND, swing.getValue());
        if (swapBack.getValue()) {
            BlockUtils.setHotbarSlot(previous);
        }
    }

    private int findNonGlowstoneSlot(int glowSlot) {
        for (int slot = 0; slot < 9; slot++) {
            if (slot == glowSlot) continue;
            if (!mc.player.getInventory().getItem(slot).is(Items.GLOWSTONE)) return slot;
        }
        return -1;
    }

    @Override
    protected void onDisable() {
        cooldown = 0;
    }
}
