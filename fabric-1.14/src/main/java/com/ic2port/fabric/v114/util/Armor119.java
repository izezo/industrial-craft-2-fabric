package com.ic2port.fabric.v114.util;

import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v114.item.Ic2ArmorMaterials;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;

/** MC 1.16.5 armor slot/type adapter. */
public final class Armor119 {
    private Armor119() { }

    public static EquipmentSlot toSlot(ArmorCatalog.ArmorType type) {
        if (type == null) return EquipmentSlot.HEAD;
        switch (type) {
    case HELMET:
return EquipmentSlot.HEAD;
    case CHESTPLATE:
return EquipmentSlot.CHEST;
    case LEGGINGS:
return EquipmentSlot.LEGS;
    case BOOTS:
return EquipmentSlot.FEET;
    default:
return EquipmentSlot.HEAD;
}
    }

    public static boolean isChestplate(ArmorItem armor) {
        return armor != null && armor.getSlotType() == EquipmentSlot.CHEST;
    }

    public static int protection(Ic2ArmorMaterials material, ArmorCatalog.ArmorType type) {
        return material.getProtectionAmount(toSlot(type));
    }
}
