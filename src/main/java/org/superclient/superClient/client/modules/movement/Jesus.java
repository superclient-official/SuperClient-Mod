package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.superclient.superClient.client.mixin.ServerboundMovePlayerPacketAccessor;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class Jesus extends Module {
    public enum Mode {
        SOLID,
        IGNORE
    }

    private final BooleanSetting powderSnow = register(
            new BooleanSetting("Powder Snow", "Walk on powder snow", true)
    );
    private final BooleanSetting ncpBypass = register(
            new BooleanSetting("NCP Bypass", "Whether to apply a bypass for NCP", false)
    );
    private final BooleanSetting slowDown = register(
            new BooleanSetting("Slow Down", "Further movement option to try bypassing NCP", false)
    );

    private final EnumSetting<Mode> waterMode = register(
            new EnumSetting<>("Water Mode", "How to treat the water", Mode.SOLID)
    );
    private final BooleanSetting dipIfBurning = register(
            new BooleanSetting("Dip If Burning", "Lets you go into the water when you are burning", true)
    );
    private final BooleanSetting dipOnSneakWater = register(
            new BooleanSetting("Dip On Sneak Water", "Lets you go into the water when your sneak key is held", true)
    );
    private final BooleanSetting dipOnFallWater = register(
            new BooleanSetting("Dip On Fall Water", "Lets you go into the water when you fall over a certain height", true)
    );
    private final SliderSetting dipFallHeightWater = register(
            new SliderSetting("Dip Fall Height Water", "The fall height at which you will go into the water", 4.0f, 1.0f, 255.0f, 1.0f)
    );

    private final EnumSetting<Mode> lavaMode = register(
            new EnumSetting<>("Lava Mode", "How to treat the lava", Mode.SOLID)
    );
    private final BooleanSetting dipIfFireResistant = register(
            new BooleanSetting("Dip If Resistant", "Lets you go into the lava if you have Fire Resistance effect", true)
    );
    private final BooleanSetting dipOnSneakLava = register(
            new BooleanSetting("Dip On Sneak Lava", "Lets you go into the lava when your sneak key is held", true)
    );
    private final BooleanSetting dipOnFallLava = register(
            new BooleanSetting("Dip On Fall Lava", "Lets you go into the lava when you fall over a certain height", true)
    );
    private final SliderSetting dipFallHeightLava = register(
            new SliderSetting("Dip Fall Height Lava", "The fall height at which you will go into the lava", 4.0f, 1.0f, 255.0f, 1.0f)
    );

    private int ascending = 10;
    private int swimmingTicks = 0;

    /** Set from the Entity bubble column hook. */
    public boolean isInBubbleColumn = false;

    public Jesus() {
        super("Jesus", "Walk on liquids and powder snow like Jesus", Category.MOVEMENT);
    }

    @Override
    protected void onDisable() {
        isInBubbleColumn = false;
        swimmingTicks = 0;
        ascending = 10;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.options == null) return;

        boolean bubbleColumn = isInBubbleColumn;
        isInBubbleColumn = false;

        if (mc.player.isVisuallySwimming()) return;
        if (mc.player.isInWater() && !waterShouldBeSolid()) return;
        if (mc.player.isInLava() && !lavaShouldBeSolid()) return;

        Entity movingEntity = mc.player.isPassenger() ? mc.player.getVehicle() : mc.player;
        if (movingEntity == null) return;

        if (bubbleColumn) {
            if (mc.options.keyJump.isDown() && movingEntity.getDeltaMovement().y < 0.11) {
                setY(movingEntity, 0.11);
            }
            applyNcpMovement();
            return;
        }

        if (movingEntity.isInWater() || movingEntity.isInLava()) {
            setY(movingEntity, 0.11);
            ascending = 0;
            applyNcpMovement();
            return;
        }

        BlockState blockBelowState = mc.level.getBlockState(movingEntity.blockPosition().below());
        boolean waterLogged = blockBelowState.getValueOrElse(BlockStateProperties.WATERLOGGED, false);

        if (ascending == 0) {
            setY(movingEntity, 0.11);
        } else if (ascending == 1 && (blockBelowState.getBlock() == Blocks.WATER
                || blockBelowState.getBlock() == Blocks.LAVA || waterLogged)) {
            setY(movingEntity, 0);
        }

        ascending++;
        applyNcpMovement();
    }

    private static void setY(Entity entity, double y) {
        Vec3 velocity = entity.getDeltaMovement();
        entity.setDeltaMovement(velocity.x, y, velocity.z);
    }

    public boolean shouldWalkOnFluid(FluidState fluidState) {
        if (!isEnabled() || mc.player == null) return false;
        if (mc.player.isSwimming()) return false;

        Fluid type = fluidState.getType();
        if ((type == Fluids.WATER || type == Fluids.FLOWING_WATER) && waterShouldBeSolid()) return true;
        return (type == Fluids.LAVA || type == Fluids.FLOWING_LAVA) && lavaShouldBeSolid();
    }

    public VoxelShape modifyCollisionShape(BlockState state, BlockPos pos, VoxelShape shape) {
        if (!isEnabled() || mc.player == null || mc.player.isSpectator()) return shape;
        if (state.getFluidState().isEmpty()) return shape;

        if ((state.getBlock() == Blocks.WATER || state.getFluidState().getType() == Fluids.WATER)
                && !mc.player.isInWater() && waterShouldBeSolid()
                && pos.getY() <= mc.player.getY() - 1) {
            return Shapes.block();
        }
        if (state.getBlock() == Blocks.LAVA && !mc.player.isInLava() && lavaShouldBeSolid()
                && (isLavaDangerous() || pos.getY() <= mc.player.getY() - 1)) {
            return Shapes.block();
        }
        return shape;
    }

    public void onSendPacket(ServerboundMovePlayerPacket packet) {
        if (!isEnabled() || mc.player == null || mc.level == null) return;
        if (mc.player.isInWater() && !waterShouldBeSolid()) return;
        if (mc.player.isInLava() && !lavaShouldBeSolid()) return;
        if (!ncpBypass.getValue()) return;

        Pair<Boolean, Boolean> overLiquid = isOverLiquid();
        boolean shouldWork = (overLiquid.getFirst() && waterShouldBeSolid())
                || (overLiquid.getSecond() && lavaShouldBeSolid());
        if (mc.player.isInWater() || mc.player.isInLava() || mc.player.fallDistance > 3f || !shouldWork) return;

        ServerboundMovePlayerPacketAccessor accessor = (ServerboundMovePlayerPacketAccessor) packet;
        accessor.superclient$setOnGround(false);
        if (!mc.player.onGround() || !packet.hasPosition()) return;

        accessor.superclient$setY(packet.getY(0) - (0.02 + (0.0001 * swimmingTicks)));
    }

    /** NCP bypass movement tweaks, approximated without a dedicated strafe helper. */
    private void applyNcpMovement() {
        if (mc.player == null || mc.options == null) return;
        if (!ncpBypass.getValue()) {
            swimmingTicks = 0;
            return;
        }
        Pair<Boolean, Boolean> overLiquid = isOverLiquid();
        boolean water = overLiquid.getFirst() && waterShouldBeSolid();
        boolean lava = overLiquid.getSecond() && lavaShouldBeSolid();
        if (!water && !lava) {
            swimmingTicks = 0;
            return;
        }

        if (++swimmingTicks < 15) {
            if (mc.player.onGround() && (mc.options.keyUp.isDown() || mc.options.keyDown.isDown()
                    || mc.options.keyLeft.isDown() || mc.options.keyRight.isDown())) {
                Vec3 delta = mc.player.getDeltaMovement();
                mc.player.setDeltaMovement(delta.x * 1.2, delta.y, delta.z * 1.2);
            }
            return;
        }

        swimmingTicks = 0;
        if (slowDown.getValue()) {
            Vec3 delta = mc.player.getDeltaMovement();
            mc.player.setDeltaMovement(0, delta.y, 0);
        }
        setY(mc.player, 0.08);
    }

    private boolean waterShouldBeSolid() {
        if (mc.player == null) return false;
        if (mc.player.isSpectator() || mc.player.getAbilities().flying) return false;
        if (mc.player.getVehicle() instanceof AbstractBoat) return false;

        Module flight = org.superclient.superClient.client.managers.ModuleManager.get("Flight");
        if (flight instanceof Flight f && f.isEnabled()) return false;

        if (dipIfBurning.getValue() && mc.player.isOnFire()) return false;
        if (dipOnSneakWater.getValue() && mc.player.isShiftKeyDown()) return false;
        if (dipOnFallWater.getValue() && mc.player.fallDistance > dipFallHeightWater.getValue()) return false;

        return waterMode.getValue() == Mode.SOLID;
    }

    private boolean lavaShouldBeSolid() {
        if (mc.player == null) return false;
        if (mc.player.isSpectator() || mc.player.getAbilities().flying) return false;
        if (mc.player.getVehicle() instanceof Strider) return false;

        if (isLavaDangerous() && lavaMode.getValue() == Mode.SOLID) return true;

        if (dipOnSneakLava.getValue() && mc.player.isShiftKeyDown()) return false;
        if (dipOnFallLava.getValue() && mc.player.fallDistance > dipFallHeightLava.getValue()) return false;

        return lavaMode.getValue() == Mode.SOLID;
    }

    private boolean isLavaDangerous() {
        if (mc.player == null) return true;
        if (!dipIfFireResistant.getValue()) return true;
        var resistance = mc.player.getEffect(MobEffects.FIRE_RESISTANCE);
        return resistance == null
                || resistance.getDuration() <= (15 * 20 * mc.player.getAttributeValue(Attributes.BURNING_TIME));
    }

    private Pair<Boolean, Boolean> isOverLiquid() {
        AABB box = mc.player.isPassenger() && mc.player.getVehicle() != null
                ? mc.player.getBoundingBox().minmax(mc.player.getVehicle().getBoundingBox())
                : mc.player.getBoundingBox();
        BlockState[] states = mc.level.getBlockStates(box.move(0.0, -0.01, 0.0)).toArray(BlockState[]::new);

        boolean water = false, lava = false;
        boolean foundSolid = false;

        for (BlockState state : states) {
            if (state.getBlock() == Blocks.WATER || state.getFluidState().getType() == Fluids.WATER) {
                water = true;
            } else if (state.getBlock() == Blocks.LAVA) {
                lava = true;
            } else if (!state.isAir()) {
                foundSolid = true;
                break;
            }
        }

        return Pair.of(water && !foundSolid, lava && !foundSolid);
    }

    public boolean canWalkOnPowderSnow() {
        return isEnabled() && powderSnow.getValue();
    }
}
