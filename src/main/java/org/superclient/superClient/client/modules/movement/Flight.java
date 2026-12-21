package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.mixin.LocalPlayerAccessor;
import org.superclient.superClient.client.mixin.ServerboundMovePlayerPacketAccessor;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class Flight extends Module {
    public enum Mode {
        ABILITIES,
        VELOCITY
    }

    public enum AntiKickMode {
        NORMAL,
        PACKET,
        NONE
    }

    public final EnumSetting<Mode> mode = register(
            new EnumSetting<>("Mode", "The mode for Flight", Mode.ABILITIES)
    );
    private final SliderSetting speed = register(
            new SliderSetting("Speed", "Your speed when flying", 0.1f, 0.0f, 2.0f, 0.01f)
    );
    private final BooleanSetting verticalSpeedMatch = register(
            new BooleanSetting("Vertical Speed Match", "Matches vertical speed to horizontal speed", false)
    );
    private final BooleanSetting noSneak = register(
            new BooleanSetting("No Sneak", "Prevents you from sneaking while flying (Velocity mode)", false)
    );
    private final EnumSetting<AntiKickMode> antiKickMode = register(
            new EnumSetting<>("Anti Kick Mode", "The mode for anti kick", AntiKickMode.PACKET)
    );
    private final SliderSetting delay = register(
            new SliderSetting("Anti Kick Delay", "Ticks between flying down a bit and returning", 20.0f, 1.0f, 200.0f, 1.0f)
    );
    private final SliderSetting offTime = register(
            new SliderSetting("Anti Kick Off Time", "Ticks to fly down a bit to reset floating ticks", 1.0f, 1.0f, 20.0f, 1.0f)
    );

    private int delayLeft = 20;
    private int offLeft = 1;
    private boolean flip;
    private float lastYaw;
    private double lastPacketY = Double.MAX_VALUE;

    public Flight() {
        super("Flight", "FLYYYY! No Fall is recommended with this module", Category.MOVEMENT);
        mode.onChange(m -> {
            if (isEnabled() && mc.player != null && mc.level != null) {
                abilitiesOff();
            }
        });
    }

    @Override
    protected void onEnable() {
        delayLeft = Math.round(delay.getValue());
        offLeft = Math.round(offTime.getValue());
        lastPacketY = Double.MAX_VALUE;
        if (mc.player == null) return;
        if (mode.getValue() == Mode.ABILITIES && !mc.player.isSpectator()) {
            Abilities abilities = mc.player.getAbilities();
            abilities.flying = true;
            if (!abilities.instabuild) {
                abilities.mayfly = true;
            }
        }
    }

    @Override
    protected void onDisable() {
        if (mc.player != null && mode.getValue() == Mode.ABILITIES && !mc.player.isSpectator()) {
            abilitiesOff();
        }
    }

    private void abilitiesOff() {
        if (mc.player == null) return;
        Abilities abilities = mc.player.getAbilities();
        abilities.flying = false;
        abilities.setFlyingSpeed(0.05f);
        if (!abilities.instabuild) {
            abilities.mayfly = false;
        }
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.options == null) return;

        float currentYaw = mc.player.getYRot();
        if (mc.player.fallDistance >= 3f && currentYaw == lastYaw && mc.player.getDeltaMovement().length() < 0.003d) {
            mc.player.setYRot(currentYaw + (flip ? 1 : -1));
            flip = !flip;
        }
        lastYaw = currentYaw;

        int delayTicks = Math.round(delay.getValue());
        int offTicks = Math.round(offTime.getValue());

        if (delayLeft > 0) delayLeft--;

        if (offLeft <= 0 && delayLeft <= 0) {
            delayLeft = delayTicks;
            offLeft = offTicks;
            if (antiKickMode.getValue() == AntiKickMode.PACKET) {
                ((LocalPlayerAccessor) mc.player).superclient$setPositionReminder(20);
            }
        } else if (delayLeft <= 0) {
            boolean shouldReturn = false;
            if (antiKickMode.getValue() == AntiKickMode.NORMAL) {
                if (mode.getValue() == Mode.ABILITIES) {
                    abilitiesOff();
                    shouldReturn = true;
                }
            } else if (antiKickMode.getValue() == AntiKickMode.PACKET && offLeft == offTicks) {
                ((LocalPlayerAccessor) mc.player).superclient$setPositionReminder(20);
            }

            offLeft--;
            if (shouldReturn) return;
        }

        if (mc.player.getYRot() != lastYaw) mc.player.setYRot(lastYaw);

        switch (mode.getValue()) {
            case VELOCITY -> {
                mc.player.getAbilities().flying = false;
                mc.player.setDeltaMovement(0, 0, 0);
                Vec3 playerVelocity = mc.player.getDeltaMovement();
                float verticalFactor = verticalSpeedMatch.getValue() ? 10f : 5f;
                if (mc.options.keyJump.isDown()) {
                    playerVelocity = playerVelocity.add(0, speed.getValue() * verticalFactor, 0);
                }
                if (mc.options.keyShift.isDown()) {
                    playerVelocity = playerVelocity.subtract(0, speed.getValue() * verticalFactor, 0);
                }
                mc.player.setDeltaMovement(playerVelocity);
                if (noSneak.getValue()) {
                    mc.player.setOnGround(false);
                }
            }
            case ABILITIES -> {
                if (mc.player.isSpectator()) return;
                Abilities abilities = mc.player.getAbilities();
                abilities.setFlyingSpeed(speed.getValue());
                abilities.flying = true;
                if (abilities.instabuild) return;
                abilities.mayfly = true;
            }
        }
    }

    /** Returns true when the original packet must be cancelled because it was replaced. */
    public boolean handleSendPacket(Packet<?> packet) {
        if (!(packet instanceof ServerboundMovePlayerPacket move)) return false;
        if (antiKickMode.getValue() != AntiKickMode.PACKET) return false;
        if (mc.player == null || mc.getConnection() == null) return false;

        double currentY = move.getY(Double.MAX_VALUE);
        if (currentY != Double.MAX_VALUE) {
            antiKickPacket(move, currentY);
            return false;
        }

        ServerboundMovePlayerPacket fullPacket;
        if (move.hasRotation()) {
            fullPacket = new ServerboundMovePlayerPacket.PosRot(
                    mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    move.getYRot(0), move.getXRot(0),
                    move.isOnGround(), mc.player.horizontalCollision);
        } else {
            fullPacket = new ServerboundMovePlayerPacket.Pos(
                    mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    move.isOnGround(), mc.player.horizontalCollision);
        }
        antiKickPacket(fullPacket, mc.player.getY());
        mc.getConnection().send(fullPacket);
        return true;
    }

    private void antiKickPacket(ServerboundMovePlayerPacket packet, double currentY) {
        if (delayLeft <= 0 && lastPacketY != Double.MAX_VALUE
                && shouldFlyDown(currentY, lastPacketY) && isOnAir()) {
            ((ServerboundMovePlayerPacketAccessor) packet).superclient$setY(lastPacketY - 0.03130D);
        } else {
            lastPacketY = currentY;
        }
    }

    private boolean isOnAir() {
        return mc.level.getBlockStates(mc.player.getBoundingBox().inflate(0.0625).expandTowards(0.0, -0.55, 0.0))
                .allMatch(BlockBehaviour.BlockStateBase::isAir);
    }

    private boolean shouldFlyDown(double currentY, double lastY) {
        return currentY >= lastY || lastY - currentY < 0.03130D;
    }

    public boolean handlePlayerAbilities(ClientboundPlayerAbilitiesPacket packet) {
        if (mc.player == null || mode.getValue() != Mode.ABILITIES) return false;
        Abilities abilities = mc.player.getAbilities();
        abilities.invulnerable = packet.isInvulnerable();
        abilities.instabuild = packet.canInstabuild();
        abilities.setWalkingSpeed(packet.getWalkingSpeed());
        return true;
    }

    public float getFlyingSpeed() {
        if (!isEnabled() || mode.getValue() != Mode.VELOCITY || mc.player == null) return -1;
        return speed.getValue() * (mc.player.isSprinting() ? 15f : 10f);
    }

    public boolean noSneak() {
        return isEnabled() && mode.getValue() == Mode.VELOCITY && noSneak.getValue();
    }
}
