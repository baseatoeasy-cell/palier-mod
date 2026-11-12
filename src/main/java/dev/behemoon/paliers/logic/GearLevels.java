package dev.behemoon.paliers.logic;

import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import net.minecraftforge.common.ToolActions;

import java.util.ArrayList;
import java.util.List;

/**
 * Level of a piece of gear, from its stats, on Just Leveling's scale: like iron = 8, like diamond = 16,
 * like netherite = 24, above = 32 (below iron: 0 or 4). Same result on the server and the client.
 */
public final class GearLevels {

    /** Just Leveling aptitude name ("Defense", "Strength"...) and level. */
    public record Requirement(String aptitude, int level) {
    }

    // armor points + toughness per slot (head, chest, legs, feet)
    private static final int[] CHAIN = {2, 5, 4, 1};
    private static final int[] IRON = {2, 6, 5, 2};
    private static final int[] DIAMOND = {5, 10, 8, 5};
    private static final int[] NETHERITE = {6, 11, 9, 6};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private GearLevels() {
    }

    /** Highest requirement level of the item (0 = not gear, or weaker than iron). */
    public static int level(Item item) {
        int max = 0;
        for (Requirement r : requirements(item)) {
            max = Math.max(max, r.level());
        }
        return max;
    }

    public static List<Requirement> requirements(Item item) {
        List<Requirement> out = new ArrayList<>();
        ItemStack stack;
        try {
            stack = new ItemStack(item);
        } catch (Throwable t) {
            return out;
        }
        try {
            if (item instanceof ArmorItem armor) {
                int slot = slotIndex(armor.getEquipmentSlot());
                if (slot >= 0) {
                    int score = Math.max(armor.getDefense() + Math.round(armor.getToughness()),
                            (int) Math.floor(sum(stack, armor.getEquipmentSlot(), Attributes.ARMOR)
                                    + sum(stack, armor.getEquipmentSlot(), Attributes.ARMOR_TOUGHNESS) + 0.001));
                    out.add(new Requirement("Defense", armorLevel(slot, score)));
                }
            } else if (item instanceof ElytraItem) {
                out.add(new Requirement("Dexterity", 30));
            } else if (item instanceof ShieldItem || stack.canPerformAction(ToolActions.SHIELD_BLOCK)) {
                int level = durabilityLevel(stack.getMaxDamage(), 336, 800, 1600, 4);
                out.add(new Requirement("Defense", level));
                out.add(new Requirement("Constitution", level));
            } else if (item instanceof ProjectileWeaponItem) {
                int level = durabilityLevel(stack.getMaxDamage(), 465, 1000, 2000, 6);
                out.add(new Requirement("Dexterity", level));
                out.add(new Requirement("Strength", Math.max(2, level * 2 / 3)));
            } else if (item instanceof TieredItem tiered) {
                int level = tierLevel(tiered.getTier());
                if (item instanceof AxeItem || stack.canPerformAction(ToolActions.AXE_DIG)) {
                    out.add(new Requirement("Strength", level));
                    out.add(new Requirement("Building", level));
                } else if (item instanceof SwordItem) {
                    out.add(new Requirement("Strength", level));
                } else if (item instanceof DiggerItem || stack.canPerformAction(ToolActions.PICKAXE_DIG)
                        || stack.canPerformAction(ToolActions.SHOVEL_DIG) || stack.canPerformAction(ToolActions.HOE_DIG)) {
                    out.add(new Requirement("Building", level));
                } else {
                    out.add(new Requirement("Strength", Math.max(level, damageLevel(sum(stack, EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE)))));
                }
            } else if (stack.getMaxStackSize() == 1 && stack.isDamageableItem()) {
                double damage = sum(stack, EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE);
                if (damage > 0) {
                    out.add(new Requirement("Strength", damageLevel(damage)));
                }
            }
        } catch (Throwable ignored) {
            // an item that fails to describe itself is left alone
        }
        out.removeIf(r -> r.level() < 2);
        return out;
    }

    private static int slotIndex(EquipmentSlot slot) {
        for (int i = 0; i < SLOTS.length; i++) {
            if (SLOTS[i] == slot) {
                return i;
            }
        }
        return -1;
    }

    private static int armorLevel(int slot, int score) {
        if (score < CHAIN[slot]) {
            return 0;
        }
        if (score < IRON[slot]) {
            return 4;
        }
        if (score <= IRON[slot]) {
            return 8;
        }
        if (score <= DIAMOND[slot]) {
            return 16;
        }
        if (score <= NETHERITE[slot]) {
            return 24;
        }
        return 32;
    }

    /** Vanilla tiers: iron (level 2, +2) = 8, diamond (3, +3) = 16, netherite (4, +4) = 24, above = 32. */
    private static int tierLevel(net.minecraft.world.item.Tier tier) {
        @SuppressWarnings("deprecation")
        int harvest = tier.getLevel();
        float bonus = tier.getAttackDamageBonus();
        int byHarvest = harvest <= 1 ? 0 : harvest == 2 ? 8 : harvest == 3 ? 16 : harvest == 4 ? 24 : 32;
        int byBonus = bonus <= 1.0F ? 0 : bonus <= 2.0F ? 8 : bonus <= 3.0F ? 16 : bonus <= 4.0F ? 24 : 32;
        return Math.max(byHarvest, byBonus);
    }

    /** Weapons without a tier: compared to the swords (iron 5, diamond 6, netherite 7 attack damage). */
    private static int damageLevel(double damage) {
        if (damage <= 4.0) {
            return 0;
        }
        if (damage <= 5.0) {
            return 8;
        }
        if (damage <= 6.5) {
            return 16;
        }
        if (damage <= 8.0) {
            return 24;
        }
        return 32;
    }

    private static int durabilityLevel(int durability, int a, int b, int c, int base) {
        if (durability <= a) {
            return base;
        }
        if (durability <= b) {
            return Math.max(base, 8);
        }
        if (durability <= c) {
            return 16;
        }
        return 24;
    }

    private static double sum(ItemStack stack, EquipmentSlot slot, Attribute attribute) {
        double total = 0;
        Multimap<Attribute, AttributeModifier> modifiers = stack.getAttributeModifiers(slot);
        for (AttributeModifier modifier : modifiers.get(attribute)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                total += modifier.getAmount();
            }
        }
        return total;
    }
}
