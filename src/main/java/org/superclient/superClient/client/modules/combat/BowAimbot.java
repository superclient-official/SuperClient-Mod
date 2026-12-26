package org.superclient.superClient.client.modules.combat;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.EntitySelectorSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.CombatUtil;

public class BowAimbot extends Module {
    private final SliderSetting range = register(
            new SliderSetting("Range", "Maximum distance to aim at targets", 30.0f, 1.0f, 80.0f, 1.0f)
    );
    private final EntitySelectorSetting entities = register(
            new EntitySelectorSetting("Entities", "Entities to aim at",
                    EntityType.PLAYER, EntityType.ZOMBIE, EntityType.SKELETON)
    );
    private final SliderSetting gravity = register(
            new SliderSetting("Gravity", "Gravity compensation used for the arrow trajectory",
                    0.05f, 0.0f, 0.1f, 0.005f)
    );
    private final BooleanSetting predictMovement = register(
            new BooleanSetting("Predict Movement", "Aim ahead of moving targets", true)
    );
    private final BooleanSetting requireLineOfSight = register(
            new BooleanSetting("Require Line Of Sight", "Only aim at targets you can see", true)
    );
    private final BooleanSetting onlyWhenUsing = register(
            new BooleanSetting("Only When Using", "Only aim while drawing the bow or charging the crossbow", true)
    );

    public BowAimbot() {
        super("BowAimbot", "Automatically aims your bow or crossbow at nearby targets", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null) return;
        if (mc.screen != null || mc.player.isSpectator() || mc.player.isDeadOrDying()) return;

        ItemStack hand = mc.player.getMainHandItem();
        boolean isBow = hand.getItem() instanceof BowItem;
        boolean isCrossbow = hand.getItem() instanceof CrossbowItem;
        if (!isBow && !isCrossbow) return;
        if (onlyWhenUsing.getValue() && !mc.player.isUsingItem()) return;

        LivingEntity target = findTarget();
        if (target == null) return;

        float velocity;
        if (isCrossbow) {
            velocity = 3.15f;
        } else {
            velocity = BowItem.getPowerForTime(mc.player.getTicksUsingItem()) * 3.0f;
        }
        if (velocity < 0.05f) return;

        Vec3 eye = mc.player.getEyePosition();
        Vec3 aim = target.position();
        double dx = aim.x - eye.x;
        double dz = aim.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        if (predictMovement.getValue()) {
            Vec3 delta = target.getDeltaMovement();
            double flightTicks = velocity > 0.0f ? horizontal / velocity : 0.0;
            aim = aim.add(delta.x * flightTicks, 0.0, delta.z * flightTicks);
            dx = aim.x - eye.x;
            dz = aim.z - eye.z;
            horizontal = Math.sqrt(dx * dx + dz * dz);
        }

        double aimY = aim.y + target.getBbHeight() * 0.5;
        double relativeY = aimY - eye.y;

        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch;

        double g = gravity.getValue();
        double v = velocity;
        double v2 = v * v;
        double v4 = v2 * v2;
        if (g > 0.0 && horizontal > 1.0E-4) {
            double disc = v4 - g * (g * horizontal * horizontal + 2.0 * relativeY * v2);
            if (disc >= 0.0) {
                double tan = (v2 - Math.sqrt(disc)) / (g * horizontal);
                pitch = (float) -Math.toDegrees(Math.atan(tan));
            } else {
                pitch = (float) -Math.toDegrees(Math.atan2(relativeY, horizontal));
            }
        } else {
            pitch = (float) -Math.toDegrees(Math.atan2(relativeY, horizontal));
        }

        if (Float.isNaN(yaw) || Float.isNaN(pitch)) return;
        CombatUtil.setRotation(yaw, pitch);
    }

    private LivingEntity findTarget() {
        double rangeSq = range.getValue() * range.getValue();
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity entity : mc.level.getEntitiesOfClass(LivingEntity.class,
                mc.player.getBoundingBox().inflate(range.getValue()),
                e -> isValid(e, rangeSq))) {
            double distance = mc.player.distanceToSqr(entity);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = entity;
            }
        }
        return best;
    }

    private boolean isValid(LivingEntity entity, double rangeSq) {
        if (entity == mc.player || entity == mc.getCameraEntity()) return false;
        if (!entity.isAlive() || entity.isRemoved() || entity.isDeadOrDying() || entity.isSpectator()) return false;
        if (!entities.isSelected(entity.getType())) return false;
        if (entity instanceof Player player && player.isCreative()) return false;
        if (mc.player.distanceToSqr(entity) > rangeSq) return false;
        if (requireLineOfSight.getValue() && !mc.player.hasLineOfSight(entity)) return false;
        return true;
    }
}
