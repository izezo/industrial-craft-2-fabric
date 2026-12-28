package com.ic2port.fabric.v121.item;

import com.ic2port.fabric.v121.Ic2PortFabric1201;
import net.minecraft.item.Item;
//? if <1.21.2 {
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
//? } else {
/*import net.minecraft.item.equipment.ArmorMaterial;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;*/
//? }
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
    //? if <1.21.2 {
    private final RegistryEntry<ArmorMaterial> entry;
    //? } else {
    /*private final ArmorMaterial material1212;*/
    //? }

    Ic2ArmorMaterials(String name, int durabilityMultiplier, int[] protectionAmounts, int enchantability,
                      RegistryEntry<SoundEvent> equipSound, float toughness, float knockbackResistance,
                      boolean indestructible) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.protectionAmounts = protectionAmounts;
        this.toughness = toughness;
        this.indestructible = indestructible;

        //? if <1.21.2 {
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
                () -> { Item r = switch (name) { case "bronze" -> com.ic2port.fabric.v121.ModItems1201.byId("bronze_ingot"); case "composite" -> com.ic2port.fabric.v121.ModItems1201.byId("advanced_alloy"); case "hazmat", "rubber" -> com.ic2port.fabric.v121.ModItems1201.byId("rubber"); default -> null; }; return r != null ? Ingredient.ofItems(r) : Ingredient.EMPTY; },
                List.of(new ArmorMaterial.Layer(Identifier.of(Ic2PortFabric1201.MOD_ID, "static".equals(name) ? "rubber" : name))),
                toughness,
                knockbackResistance);
        this.entry = Registry.registerReference(
                Registries.ARMOR_MATERIAL,
                Identifier.of(Ic2PortFabric1201.MOD_ID, name),
                material);
        //? } else if <1.21.4 {
        /*Map<EquipmentType, Integer> defense = new EnumMap<>(EquipmentType.class);
        defense.put(EquipmentType.BOOTS, protectionAmounts[0]);
        defense.put(EquipmentType.LEGGINGS, protectionAmounts[1]);
        defense.put(EquipmentType.CHESTPLATE, protectionAmounts[2]);
        defense.put(EquipmentType.HELMET, protectionAmounts[3]);
        defense.put(EquipmentType.BODY, protectionAmounts[2]);
        TagKey<Item> repairTag = switch (name) {
            case "bronze" -> TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "ingots/bronze"));
            case "composite" -> TagKey.of(RegistryKeys.ITEM, Identifier.of(Ic2PortFabric1201.MOD_ID, "repairs_composite_armor"));
            case "hazmat", "rubber" -> TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "rubbers"));
            default -> TagKey.of(RegistryKeys.ITEM, Identifier.of(Ic2PortFabric1201.MOD_ID, "non_repairable"));
        };
        this.material1212 = new ArmorMaterial(
                indestructible ? 0 : durabilityMultiplier,
                defense,
                enchantability,
                equipSound,
                toughness,
                knockbackResistance,
                repairTag,
                Identifier.of(Ic2PortFabric1201.MOD_ID, "static".equals(name) ? "rubber" : name));*/
        //? } else {
        /*Map<EquipmentType, Integer> defense = new EnumMap<>(EquipmentType.class);
        defense.put(EquipmentType.BOOTS, protectionAmounts[0]);
        defense.put(EquipmentType.LEGGINGS, protectionAmounts[1]);
        defense.put(EquipmentType.CHESTPLATE, protectionAmounts[2]);
        defense.put(EquipmentType.HELMET, protectionAmounts[3]);
        defense.put(EquipmentType.BODY, protectionAmounts[2]);
        TagKey<Item> repairTag = switch (name) {
            case "bronze" -> TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "ingots/bronze"));
            case "composite" -> TagKey.of(RegistryKeys.ITEM, Identifier.of(Ic2PortFabric1201.MOD_ID, "repairs_composite_armor"));
            case "hazmat", "rubber" -> TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "rubbers"));
            default -> TagKey.of(RegistryKeys.ITEM, Identifier.of(Ic2PortFabric1201.MOD_ID, "non_repairable"));
        };
        this.material1212 = new ArmorMaterial(
                indestructible ? 0 : durabilityMultiplier,
                defense,
                enchantability,
                equipSound,
                toughness,
                knockbackResistance,
                repairTag,
                RegistryKey.of(net.minecraft.item.equipment.EquipmentAssetKeys.REGISTRY_KEY,
                        Identifier.of(Ic2PortFabric1201.MOD_ID, "static".equals(name) ? "rubber" : name)));*/
        //? }
    }

    //? if <1.21.2 {
    public RegistryEntry<ArmorMaterial> entry() { return entry; }
    public int getDurability(ArmorItem.Type type) {
        if (indestructible) return 0;
        return type.getMaxDamage(durabilityMultiplier);
    }
    public int getProtection(ArmorItem.Type type) { return protectionAmounts[type.getEquipmentSlot().getEntitySlotId()]; }
    //? } else {
    /*public ArmorMaterial entry() { return material1212; }
    public int getDurability(EquipmentType type) {
        if (indestructible) return 0;
        return type.getMaxDamage(durabilityMultiplier);
    }
    public int getProtection(EquipmentType type) { return protectionAmounts[type.getEquipmentSlot().getEntitySlotId()]; }*/
    //? }
    public float getToughness() { return toughness; }
    public String getName() { return "ic2port:" + name; }
}
