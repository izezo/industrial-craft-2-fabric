package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.Ic2PortFabric1201;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;

/**
 * Registered ArmorMaterials for IC2 armor sets (Minecraft 1.20.5+ RegistryEntry API).
 */
public enum Ic2ArmorMaterials {
    BRONZE("bronze", 15, new int[]{2, 5, 6, 2}, 9, SoundEvents.ARMOR_EQUIP_IRON, 0.0f, 0.0f, false),
    COMPOSITE("composite", 50, new int[]{0, 0, 9, 0}, 12, SoundEvents.ARMOR_EQUIP_IRON, 2.0f, 0.0f, false),
    HAZMAT("hazmat", 8, new int[]{2, 3, 4, 2}, 12, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, false),
    RUBBER("rubber", 5, new int[]{0, 0, 0, 0}, 0, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, false),
    STATIC("static", 5, new int[]{0, 0, 0, 0}, 0, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, true),
    BATPACK("batpack", 10, new int[]{0, 0, 0, 0}, 0, SoundEvents.ARMOR_EQUIP_IRON, 0.0f, 0.0f, true),
    ADV_BATPACK("advbatpack", 15, new int[]{0, 0, 0, 0}, 0, SoundEvents.ARMOR_EQUIP_IRON, 0.0f, 0.0f, true),
    LAPPACK("lappack", 15, new int[]{0, 0, 0, 0}, 0, SoundEvents.ARMOR_EQUIP_IRON, 0.0f, 0.0f, true),
    ENERGYPACK("energypack", 20, new int[]{0, 0, 0, 0}, 0, SoundEvents.ARMOR_EQUIP_DIAMOND, 0.0f, 0.0f, true),
    JETPACK("jetpack", 15, new int[]{0, 0, 0, 0}, 0, SoundEvents.ARMOR_EQUIP_IRON, 0.0f, 0.0f, true),
    SOLAR("solar", 10, new int[]{0, 0, 0, 0}, 0, SoundEvents.ARMOR_EQUIP_IRON, 0.0f, 0.0f, true),
    NIGHTVISION("nightvision", 10, new int[]{0, 0, 0, 0}, 0, SoundEvents.ARMOR_EQUIP_IRON, 0.0f, 0.0f, true),
    NANO("nano", 30, new int[]{0, 0, 0, 0}, 0, SoundEvents.ARMOR_EQUIP_DIAMOND, 0.0f, 0.0f, true),
    QUANTUM("quantum", 40, new int[]{0, 0, 0, 0}, 0, SoundEvents.ARMOR_EQUIP_NETHERITE, 0.0f, 0.0f, true);

    private final String name;
    private final int durabilityMultiplier;
    private final int[] protectionAmounts;
    private final float toughness;
    private final boolean indestructible;
    private final ArmorMaterial material1212;

    Ic2ArmorMaterials(String name, int durabilityMultiplier, int[] protectionAmounts, int enchantability,
                      Holder<SoundEvent> equipSound, float toughness, float knockbackResistance,
                      boolean indestructible) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.protectionAmounts = protectionAmounts;
        this.toughness = toughness;
        this.indestructible = indestructible;

        /*Map<EquipmentType, Integer> defense = new EnumMap<>(EquipmentType.class);
        defense.put(EquipmentType.BOOTS, protectionAmounts[0]);
        defense.put(EquipmentType.LEGGINGS, protectionAmounts[1]);
        defense.put(EquipmentType.CHESTPLATE, protectionAmounts[2]);
        defense.put(EquipmentType.HELMET, protectionAmounts[3]);
        defense.put(EquipmentType.BODY, protectionAmounts[2]);
        this.material1212 = new ArmorMaterial(
                indestructible ? 0 : durabilityMultiplier,
                defense,
                Math.max(1, enchantability),
                equipSound,
                toughness,
                knockbackResistance,
                ItemTags.REPAIRS_IRON_ARMOR,
                Identifier.of(Ic2PortFabric1201.MOD_ID, "static".equals(name) ? "rubber" : name));*/
        Map<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        defense.put(ArmorType.BOOTS, protectionAmounts[0]);
        defense.put(ArmorType.LEGGINGS, protectionAmounts[1]);
        defense.put(ArmorType.CHESTPLATE, protectionAmounts[2]);
        defense.put(ArmorType.HELMET, protectionAmounts[3]);
        defense.put(ArmorType.BODY, protectionAmounts[2]);
        net.minecraft.tags.TagKey<net.minecraft.world.item.Item> repairTag = switch (name) {
            case "bronze" -> net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/bronze"));
            case "composite" -> net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.ITEM, Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "repairs_composite_armor"));
            case "hazmat", "rubber" -> net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.ITEM, Identifier.fromNamespaceAndPath("c", "rubbers"));
            default -> net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.ITEM, Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "non_repairable"));
        };
        this.material1212 = new ArmorMaterial(
                indestructible ? 0 : durabilityMultiplier,
                defense,
                enchantability,
                equipSound,
                toughness,
                knockbackResistance,
                repairTag,
                ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID,
                        Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "static".equals(name) ? "rubber" : name)));
    }

    public ArmorMaterial entry() { return material1212; }
    public int getDurability(ArmorType type) {
        if (indestructible) return 0;
        return type.getDurability(durabilityMultiplier);
    }
    public int getProtection(ArmorType type) { return protectionAmounts[type.getSlot().getIndex()]; }
    public float getToughness() { return toughness; }
    public String getName() { return "ic2port:" + name; }
}
