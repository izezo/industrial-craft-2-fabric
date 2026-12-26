package com.ic2port.fabric.v116.item;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.recipe.Ingredient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/**
 * Armor materials for IC2 armor sets.
 */
public enum Ic2ArmorMaterials implements ArmorMaterial {
    BRONZE("bronze", 15, new int[]{2, 5, 6, 2}, 9, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, Ingredient.EMPTY, false),
    COMPOSITE("composite", 50, new int[]{0, 0, 9, 0}, 12, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 2.0f, 0.0f, Ingredient.EMPTY, false),
    HAZMAT("hazmat", 8, new int[]{2, 3, 4, 2}, 12, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, Ingredient.EMPTY, false),
    RUBBER("rubber", 5, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, Ingredient.EMPTY, false),
    BATPACK("batpack", 10, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, Ingredient.EMPTY, true),
    ADV_BATPACK("advbatpack", 15, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, Ingredient.EMPTY, true),
    LAPPACK("lappack", 15, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, Ingredient.EMPTY, true),
    ENERGYPACK("energypack", 20, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, 0.0f, 0.0f, Ingredient.EMPTY, true),
    JETPACK("jetpack", 15, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, Ingredient.EMPTY, true),
    SOLAR("solar", 10, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, Ingredient.EMPTY, true),
    NIGHTVISION("nightvision", 10, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, Ingredient.EMPTY, true),
    NANO("nano", 30, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, 0.0f, 0.0f, Ingredient.EMPTY, true),
    QUANTUM("quantum", 40, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE, 0.0f, 0.0f, Ingredient.EMPTY, true);

    private static final int[] BASE_DURABILITY = {13, 15, 16, 11};
    private final String name;
    private final int durabilityMultiplier;
    private final int[] protectionAmounts;
    private final int enchantability;
    private final SoundEvent equipSound;
    private final float toughness;
    private final float knockbackResistance;
    private final Ingredient repairIngredient;
    private final boolean indestructible;

    Ic2ArmorMaterials(String name, int durabilityMultiplier, int[] protectionAmounts, int enchantability,
                      SoundEvent equipSound, float toughness, float knockbackResistance, Ingredient repairIngredient,
                      boolean indestructible) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.protectionAmounts = protectionAmounts;
        this.enchantability = enchantability;
        this.equipSound = equipSound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.repairIngredient = repairIngredient;
        this.indestructible = indestructible;
    }

    //? if >=1.19.4 {
    /*@Override
    public int getDurability(ArmorItem.Type type) {
        if (indestructible) return 0;
        return BASE_DURABILITY[type.getEquipmentSlot().getEntitySlotId()] * durabilityMultiplier;
    }

    @Override
    public int getProtection(ArmorItem.Type type) {
        return protectionAmounts[type.getEquipmentSlot().getEntitySlotId()];
    }
    *///?} else {
    @Override
    public int getDurability(EquipmentSlot slot) {
        if (indestructible) return 0;
        return BASE_DURABILITY[slot.getEntitySlotId()] * durabilityMultiplier;
    }

    @Override
    public int getProtectionAmount(EquipmentSlot slot) {
        return protectionAmounts[slot.getEntitySlotId()];
    }
    //?}

    @Override
    public int getEnchantability() {
        return enchantability;
    }

    @Override
    public SoundEvent getEquipSound() {
        return equipSound;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repairIngredient;
    }

    @Override
    public String getName() {
        return "ic2port:" + name;
    }

    @Override
    public float getToughness() {
        return toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return knockbackResistance;
    }
}
