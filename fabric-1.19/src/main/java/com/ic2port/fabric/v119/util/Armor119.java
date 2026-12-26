package com.ic2port.fabric.v119.util;

import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v119.item.Ic2ArmorMaterials;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;

/** Unified armor slot/type adapter across 1.19.4 ({@code ArmorItem.Type}) and 1.18.2-1.19.2 ({@code EquipmentSlot}). */
public final class Armor119 {
    private Armor119() { }

    public static EquipmentSlot toSlot(ArmorCatalog.ArmorType type) {
        if (type == null) return EquipmentSlot.HEAD;
        return switch (type) {
            case HELMET -> EquipmentSlot.HEAD;
            case CHESTPLATE -> EquipmentSlot.CHEST;
            case LEGGINGS -> EquipmentSlot.LEGS;
            case BOOTS -> EquipmentSlot.FEET;
        };
    }

    //? if >=1.19.4 {
    public static ArmorItem.Type toArmorType(ArmorCatalog.ArmorType type) {
        if (type == null) return ArmorItem.Type.HELMET;
        return switch (type) {
            case HELMET -> ArmorItem.Type.HELMET;
            case CHESTPLATE -> ArmorItem.Type.CHESTPLATE;
            case LEGGINGS -> ArmorItem.Type.LEGGINGS;
            case BOOTS -> ArmorItem.Type.BOOTS;
        };
    }

    public static boolean isChestplate(ArmorItem armor) {
        return armor != null && armor.getType() == ArmorItem.Type.CHESTPLATE;
    }

    public static int protection(Ic2ArmorMaterials material, ArmorCatalog.ArmorType type) {
        return material.getProtection(toArmorType(type));
    }
    //?} else {
    /*public static boolean isChestplate(ArmorItem armor) {
        return armor != null && armor.getSlotType() == EquipmentSlot.CHEST;
    }

    public static int protection(Ic2ArmorMaterials material, ArmorCatalog.ArmorType type) {
        return material.getProtectionAmount(toSlot(type));
    }*/
    //?}
}
