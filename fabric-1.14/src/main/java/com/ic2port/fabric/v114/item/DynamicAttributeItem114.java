package com.ic2port.fabric.v114.item;

import com.google.common.collect.Multimap;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.item.ItemStack;

/** MC 1.14.4 replacement for FAPI 1.15+ DynamicAttributeTool stack-aware attribute modifiers. */
public interface DynamicAttributeItem114 {
    Multimap<String, EntityAttributeModifier> getDynamicModifiers(
            EquipmentSlot slot, ItemStack stack, LivingEntity user);
}
