package org.superclient.superClient.client.modules.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.BlockUtils;
import org.superclient.superClient.client.util.CombatUtil;

import java.util.ArrayList;
import java.util.List;

public class AutoWeb extends Module {
    private final SliderSetting targetRange = register(
            new SliderSetting("Target Range", "Maximum distance to look for a target", 10.0f, 1.0f, 30.0f, 0.5f)
    );
    private final SliderSetting placeRange = register(
            new SliderSetting("Place Range", "Maximum distance at which webs can be placed", 4.5f, 0.0f, 6.0f, 0.1f)
    );
    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Ticks between web placements", 2.0f, 0.0f, 10.0f, 1.0f)
    );
    private final BooleanSetting predictMovement = register(
            new BooleanSetting("Predict Movement", "Place webs where the target is moving to", true)
    );
    private final SliderSetting ticksToPredict = register(
            new SliderSetting("Ticks To Predict", "How many ticks ahead to predict target movement",
                    4.0f, 1.0f, 20.0f, 1.0f)
    );
    private final BooleanSetting doubles = register(
            new BooleanSetting("Doubles", "Also place a web in the target's upper hitbox", false)
    );
    private final BooleanSetting breakWebs = register(
            new BooleanSetting("Break Webs", "Break your placed webs when no target is nearby", true)
    );

    private final List<BlockPos> placedWebs = new ArrayList<>();
    private int cooldown;

    public AutoWeb() {
        super("AutoWeb", "Automatically places cobwebs on other players", Category.COMBAT);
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
        if (target == null) {
            cleanupWebs();
            return;
        }

        int webSlot = CombatUtil.findHotbarItem(Items.COBWEB);
        if (webSlot == -1) return;

        Vec3 pos = target.position();
        if (predictMovement.getValue()) {
            Vec3 velocity = target.getDeltaMovement();
            double ticks = ticksToPredict.getValue();
            pos = pos.add(velocity.x * ticks, velocity.y * ticks, velocity.z * ticks);
        }

        BlockPos blockPos = BlockPos.containing(pos);
        boolean placed = false;

        if (canPlaceWebAt(blockPos)) {
            placed = BlockUtils.place(blockPos, webSlot, true, false, true);
            if (placed) recordWeb(blockPos);
        }

        if (doubles.getValue() && canPlaceWebAt(blockPos.above())) {
            if (BlockUtils.place(blockPos.above(), webSlot, true, false, true)) {
                recordWeb(blockPos.above());
                placed = true;
            }
        }

        if (placed) {
            cooldown = Math.round(delay.getValue());
        }
    }

    private void recordWeb(BlockPos pos) {
        BlockPos immutable = pos.immutable();
        if (!placedWebs.contains(immutable)) placedWebs.add(immutable);
    }

    private void cleanupWebs() {
        if (!breakWebs.getValue() || placedWebs.isEmpty()) {
            placedWebs.clear();
            return;
        }
        BlockPos pos = placedWebs.get(0);
        if (mc.level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.COBWEB)) {
            mc.gameMode.destroyBlock(pos);
        }
        placedWebs.remove(0);
    }

    private boolean canPlaceWebAt(BlockPos blockPos) {
        if (!mc.level.isLoaded(blockPos)) return false;
        if (!mc.level.getBlockState(blockPos).canBeReplaced()) return false;
        Vec3 center = Vec3.atCenterOf(blockPos);
        return mc.player.getEyePosition().distanceTo(center) <= placeRange.getValue();
    }

    @Override
    protected void onDisable() {
        placedWebs.clear();
        cooldown = 0;
    }
}
