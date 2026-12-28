package com.ic2port.fabric.v1206.item;

import com.ic2port.fabric.v1206.Ic2PortFabric1201;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Registered ArmorMaterials for IC2 armor sets (Minecraft 1.20.5+ RegistryEntry API).
 */
public enum Ic2ArmorMaterials {
    BRONZE("bronze", 15, new int[]{2, 5, 6, 2}, 9, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, false),
    COMPOSITE("composite", 50, new int[]{0, 0, 9, 0}, 12, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 2.0f, 0.0f, false),
    HAZMAT("hazmat", 8, new int[]{2, 3, 4, 2}, 12, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, false),
    RUBBER("rubber", 5, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, false),
    STATIC("static", 5, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, true),
    BATPACK("batpack", 10, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, true),
    ADV_BATPACK("advbatpack", 15, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, true),
    LAPPACK("lappack", 15, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, true),
    ENERGYPACK("energypack", 20, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, 0.0f, 0.0f, true),
    JETPACK("jetpack", 15, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, true),
    SOLAR("solar", 10, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, true),
    NIGHTVISION("nightvision", 10, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f, 0.0f, true),
    NANO("nano", 30, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, 0.0f, 0.0f, true),
    QUANTUM("quantum", 40, new int[]{0, 0, 0, 0}, 0, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE, 0.0f, 0.0f, true);

    private final String name;
    private final int durabilityMultiplier;
    private final int[] protectionAmounts;
    private final float toughness;
    private final boolean indestructible;
    private final RegistryEntry<ArmorMaterial> entry;

    Ic2ArmorMaterials(String name, int durabilityMultiplier, int[] protectionAmounts, int enchantability,
                      RegistryEntry<SoundEvent> equipSound, float toughness, float knockbackResistance,
                      boolean indestructible) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.protectionAmounts = protectionAmounts;
        this.toughness = toughness;
        this.indestructible = indestructible;

        Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, protectionAmounts[0]);
        defense.put(ArmorItem.Type.LEGGINGS, protectionAmounts[1]);
        defense.put(ArmorItem.Type.CHESTPLATE, protectionAmounts[2]);
        defense.put(ArmorItem.Type.HELMET, protectionAmounts[3]);
        defense.put(ArmorItem.Type.BODY, protectionAmounts[2]);

        ArmorMaterial material = new ArmorMaterial(
                defense,
                enchantability,
                equipSound,
                () -> Ingredient.EMPTY,
                List.of(new ArmorMaterial.Layer(new Identifier(Ic2PortFabric1201.MOD_ID, "static".equals(name) ? "rubber" : name))),
                toughness,
                knockbackResistance);
        this.entry = Registry.registerReference(
                Registries.ARMOR_MATERIAL,
                new Identifier(Ic2PortFabric1201.MOD_ID, name),
                material);
    }

    public RegistryEntry<ArmorMaterial> entry() { return entry; }
    public int getDurability(ArmorItem.Type type) {
        if (indestructible) return 0;
        return type.getMaxDamage(durabilityMultiplier);
    }
    public int getProtection(ArmorItem.Type type) { return protectionAmounts[type.getEquipmentSlot().getEntitySlotId()]; }
    public float getToughness() { return toughness; }
    public String getName() { return "ic2port:" + name; }
}
