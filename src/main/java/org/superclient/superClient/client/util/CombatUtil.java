package org.superclient.superClient.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/** Shared combat helpers used by the combat and utility modules. */
public final class CombatUtil {
    private static final Minecraft mc = Minecraft.getInstance();

    private CombatUtil() {}

    public static LivingEntity findTarget(double range, boolean playersOnly, boolean ignoreInvisible) {
        if (mc.player == null || mc.level == null) return null;
        double rangeSq = range * range;
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity entity : mc.level.getEntitiesOfClass(LivingEntity.class,
                mc.player.getBoundingBox().inflate(range),
                e -> isValidTargetSq(e, rangeSq, playersOnly, ignoreInvisible))) {
            double distance = mc.player.distanceToSqr(entity);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = entity;
            }
        }
        return best;
    }

    public static boolean isValidTargetSq(LivingEntity entity, double rangeSq, boolean playersOnly,
                                          boolean ignoreInvisible) {
        if (entity == null || mc.player == null) return false;
        if (entity == mc.player) return false;
        if (!entity.isAlive() || entity.isRemoved() || entity.isDeadOrDying() || entity.isSpectator()) return false;
        if (playersOnly && !(entity instanceof Player)) return false;
        if (entity instanceof Player player && player.isCreative()) return false;
        if (ignoreInvisible && entity.isInvisible()) return false;
        return mc.player.distanceToSqr(entity) <= rangeSq;
    }

    public static boolean isValidTarget(LivingEntity entity, double range, boolean playersOnly,
                                        boolean ignoreInvisible) {
        return isValidTargetSq(entity, range * range, playersOnly, ignoreInvisible);
    }

    public static void rotateTo(LivingEntity target) {
        if (target == null) return;
        rotateTo(target.getEyePosition());
    }

    public static void rotateTo(Vec3 point) {
        if (mc.player == null || point == null) return;
        Vec3 eye = mc.player.getEyePosition();
        double dx = point.x - eye.x;
        double dy = point.y - eye.y;
        double dz = point.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horizontal)));
        setRotation(yaw, pitch);
    }

    public static void setRotation(float yaw, float pitch) {
        if (mc.player == null) return;
        mc.player.setYRot(yaw);
        mc.player.setXRot(Math.max(-90.0f, Math.min(90.0f, pitch)));
        if (mc.getConnection() != null) {
            mc.getConnection().send(new ServerboundMovePlayerPacket.Rot(
                    mc.player.getYRot(), mc.player.getXRot(), mc.player.onGround(), false));
        }
    }

    public static int getEnchantLevel(ItemStack stack, ResourceKey<Enchantment> key) {
        if (stack == null || stack.isEmpty()) return 0;
        ItemEnchantments enchantments = stack.getEnchantments();
        if (enchantments.isEmpty()) return 0;
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            if (holder.is(key)) return enchantments.getLevel(holder);
        }
        return 0;
    }

    public static boolean hasEnchantment(ItemStack stack, ResourceKey<Enchantment> key) {
        return getEnchantLevel(stack, key) > 0;
    }

    public static double getAttributeAmount(ItemStack stack, Holder<Attribute> attribute) {
        if (stack == null || stack.isEmpty()) return 0.0;
        ItemAttributeModifiers modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers == null) return 0.0;
        double total = 0.0;
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (entry.attribute().is(attribute)) {
                total += entry.modifier().amount();
            }
        }
        return total;
    }

    /** Approximate main-hand attack damage of an item, including the player's base damage of 1. */
    public static double getAttackDamage(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0.0;
        double base = 1.0;
        ItemAttributeModifiers modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers == null) return base;
        double total = base;
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (!entry.attribute().is(Attributes.ATTACK_DAMAGE)) continue;
            double amount = entry.modifier().amount();
            switch (entry.modifier().operation()) {
                case ADD_VALUE -> total += amount;
                case ADD_MULTIPLIED_BASE -> total += base * amount;
                case ADD_MULTIPLIED_TOTAL -> total *= 1.0 + amount;
            }
        }
        return total;
    }

    /** Rough defensive score used to compare armor pieces. */
    public static double getArmorScore(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0.0;
        double score = getAttributeAmount(stack, Attributes.ARMOR)
                + getAttributeAmount(stack, Attributes.ARMOR_TOUGHNESS) * 0.5
                + getAttributeAmount(stack, Attributes.KNOCKBACK_RESISTANCE) * 5.0;
        score += getEnchantLevel(stack, net.minecraft.world.item.enchantment.Enchantments.PROTECTION) * 0.6;
        score += getEnchantLevel(stack, net.minecraft.world.item.enchantment.Enchantments.FIRE_PROTECTION) * 0.15;
        score += getEnchantLevel(stack, net.minecraft.world.item.enchantment.Enchantments.BLAST_PROTECTION) * 0.15;
        score += getEnchantLevel(stack, net.minecraft.world.item.enchantment.Enchantments.PROJECTILE_PROTECTION) * 0.15;
        if (stack.isDamageableItem() && stack.getMaxDamage() > 0) {
            float remaining = (stack.getMaxDamage() - stack.getDamageValue()) / (float) stack.getMaxDamage();
            score += 0.01 * remaining;
        }
        return score;
    }

    public static boolean isWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(ItemTags.SPEARS)
                || stack.getItem() instanceof MaceItem || stack.getItem() instanceof TridentItem;
    }

    public static int findHotbarSlot(Predicate<ItemStack> predicate) {
        if (mc.player == null) return -1;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.player.getInventory().getItem(slot);
            if (!stack.isEmpty() && predicate.test(stack)) return slot;
        }
        return -1;
    }

    public static int findHotbarItem(Item item) {
        return findHotbarSlot(stack -> stack.is(item));
    }

    /** Converts an inventory index (0-35) into the matching slot of the player inventory menu. */
    public static int inventoryToMenuSlot(int inventoryIndex) {
        if (inventoryIndex < 9) return net.minecraft.world.inventory.InventoryMenu.USE_ROW_SLOT_START + inventoryIndex;
        return inventoryIndex;
    }

    public static int armorMenuSlot(net.minecraft.world.entity.EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> net.minecraft.world.inventory.InventoryMenu.ARMOR_SLOT_START;
            case CHEST -> net.minecraft.world.inventory.InventoryMenu.ARMOR_SLOT_START + 1;
            case LEGS -> net.minecraft.world.inventory.InventoryMenu.ARMOR_SLOT_START + 2;
            case FEET -> net.minecraft.world.inventory.InventoryMenu.ARMOR_SLOT_START + 3;
            default -> -1;
        };
    }

    public static void notifyChat(String message) {
        if (mc.player == null) return;
        mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(message), false);
    }
}
