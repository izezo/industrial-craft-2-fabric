package com.ic2port.fabric.v121.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v121.Ic2DamageTypes1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.config.Ic2Config1201;
import com.ic2port.fabric.v121.network.Ic2Packets1201;
import com.ic2port.fabric.v121.network.PlayerKeyState1201;
import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
//? if <1.21.2 {
import net.minecraft.item.ArmorMaterial;
//? } else {
/*import net.minecraft.item.equipment.ArmorMaterial;
import net.minecraft.item.equipment.EquipmentType;*/
//? }
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import com.ic2port.fabric.v121.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v121.mixin.ServerPlayNetworkHandlerAccessor;
import com.ic2port.fabric.v121.radiation.RadiationStatusEffect1201;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * IC2 armor & wearable packs: Nano 90% absorption, Quantum 100% + utilities, Hazmat/Rubber Boots
 * chemical/fall immunity, and Jetpack/Batpack/Solar/Static/Nightvision gear.
 */
//? if <1.21.2 {
public final class ElectricArmorItem1201 extends ArmorItem implements Ic2Packets1201.ModeSwitchableItem {
//? } else {
/*public final class ElectricArmorItem1201 extends net.minecraft.item.Item implements Ic2Packets1201.ModeSwitchableItem {*/
//? }
    private static final ThreadLocal<LivingEntity> REDUCING_TARGET = new ThreadLocal<>();
    private static final ThreadLocal<Integer> ABSORBED_SLOT_MASK = new ThreadLocal<>();
    public static boolean isReducingElectricHit(LivingEntity target) {
        return target != null && REDUCING_TARGET.get() == target;
    }

    public static boolean hasNanoOrQuantumEquipped(LivingEntity target) {
        if (target == null) return false;
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack equipped = target.getEquippedStack(slot);
            if (equipped.getItem() instanceof ElectricArmorItem1201 ea
                    && (ea.spec.id().startsWith("nano_") || ea.spec.id().startsWith("quantum_"))) {
                return true;
            }
        }
        return false;
    }
    /** Applies vanilla armor/toughness mitigation excluding only Nano/Quantum and already EU-absorbed slots,
     * while preserving non-slot attribute modifiers (e.g. Trinkets, Curios, status effects) and all modifier operations. */
    public static float applyNonElectricArmor(LivingEntity target, DamageSource source, float residual) {
        if (source.isIn(DamageTypeTags.BYPASSES_ARMOR)) return residual;
        Integer maskObj = ABSORBED_SLOT_MASK.get();
        int absorbedMask = maskObj == null ? 0 : maskObj;
        Set<net.minecraft.util.Identifier> handledArmorModIds = new java.util.HashSet<>();
        Set<net.minecraft.util.Identifier> handledToughnessModIds = new java.util.HashSet<>();
        double[] armorStats = {0.0, 0.0, 1.0};
        double[] toughStats = {0.0, 0.0, 1.0};
        int[] nonAbsorbedIndices = new int[4];
        int nonAbsorbedCount = 0;
        EquipmentSlot[] armorSlots = new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        for (int idx = 0; idx < armorSlots.length; idx++) {
            EquipmentSlot slot = armorSlots[idx];
            ItemStack equipped = target.getEquippedStack(slot);
            if (equipped.isEmpty()) continue;
            boolean isNanoOrQuantum = equipped.getItem() instanceof ElectricArmorItem1201 ea
                    && (ea.spec.id().startsWith("nano_") || ea.spec.id().startsWith("quantum_"));
            boolean excluded = (absorbedMask & (1 << slot.ordinal())) != 0 || isNanoOrQuantum;
            if (excluded) {
                equipped.applyAttributeModifiers(slot, (attr, mod) -> {
                    if (attr.equals(EntityAttributes.GENERIC_ARMOR)) {
                        handledArmorModIds.add(mod.id());
                    } else if (attr.equals(EntityAttributes.GENERIC_ARMOR_TOUGHNESS)) {
                        handledToughnessModIds.add(mod.id());
                    }
                });
            } else {
                nonAbsorbedIndices[nonAbsorbedCount++] = idx;
                equipped.applyAttributeModifiers(slot, (attr, mod) -> {
                    if (attr.equals(EntityAttributes.GENERIC_ARMOR)) {
                        handledArmorModIds.add(mod.id());
                        switch (mod.operation()) {
                            case ADD_VALUE -> armorStats[0] += mod.value();
                            case ADD_MULTIPLIED_BASE -> armorStats[1] += mod.value();
                            case ADD_MULTIPLIED_TOTAL -> armorStats[2] *= 1.0 + mod.value();
                        }
                    } else if (attr.equals(EntityAttributes.GENERIC_ARMOR_TOUGHNESS)) {
                        handledToughnessModIds.add(mod.id());
                        switch (mod.operation()) {
                            case ADD_VALUE -> toughStats[0] += mod.value();
                            case ADD_MULTIPLIED_BASE -> toughStats[1] += mod.value();
                            case ADD_MULTIPLIED_TOTAL -> toughStats[2] *= 1.0 + mod.value();
                        }
                    }
                });
            }
        }
        if (nonAbsorbedCount > 0 && residual > 0.0f && target instanceof PlayerEntity player
                && !source.isIn(net.minecraft.registry.tag.DamageTypeTags.BYPASSES_ARMOR)) {
            int dmgAmt = Math.max(1, (int) (residual / 4.0f));
            for (int i = 0; i < nonAbsorbedCount; i++) {
                EquipmentSlot s = armorSlots[nonAbsorbedIndices[i]];
                ItemStack st = player.getEquippedStack(s);
                if (st.isEmpty() || !st.isDamageable()) continue;
                //? if <1.21.2 {
                if (!(st.getItem() instanceof net.minecraft.item.ArmorItem)) continue;
                //? } else {
                /*net.minecraft.component.type.EquippableComponent eq = st.get(net.minecraft.component.DataComponentTypes.EQUIPPABLE);
                if (eq == null || !eq.damageOnHurt()) continue;*/
                //? }
                if (!st.takesDamageFrom(source)) continue;
                boolean hadJetpack = s == EquipmentSlot.CHEST && isJetpackAttached(st);
                boolean wasElectric = hadJetpack && isAttachedElectricJetpack(st);
                long savedEu = wasElectric ? ChargeableItem1201.charge(st) : -1L;
                int savedFuel = hadJetpack && !wasElectric ? getFuel(st) : -1;
                st.damage(dmgAmt, player, s);
                if (hadJetpack && player.getEquippedStack(EquipmentSlot.CHEST).isEmpty()) {
                    salvageAttachedJetpack(player, wasElectric, savedEu, savedFuel);
                }
            }
        }
        float armor = (float) Math.max(0.0, Math.floor(
                computeAttributeWithSlotTotals(target, EntityAttributes.GENERIC_ARMOR,
                        handledArmorModIds, armorStats[0], armorStats[1], armorStats[2])));
        float toughness = (float) Math.max(0.0,
                computeAttributeWithSlotTotals(target, EntityAttributes.GENERIC_ARMOR_TOUGHNESS,
                        handledToughnessModIds, toughStats[0], toughStats[1], toughStats[2]));
        if (armor <= 0.0f && toughness <= 0.0f) return residual;
        return DamageUtil.getDamageLeft(target, residual, source, armor, toughness);
    }

    private static double computeAttributeWithSlotTotals(LivingEntity target,
            net.minecraft.registry.entry.RegistryEntry<EntityAttribute> attr,
            Set<net.minecraft.util.Identifier> handledIds, double slotAdd, double slotMulBase, double slotMulTotal) {
        net.minecraft.entity.attribute.EntityAttributeInstance inst = target.getAttributeInstance(attr);
        double base = inst != null ? inst.getBaseValue() : 0.0;
        base += slotAdd;
        double mulBase = slotMulBase;
        double mulTotal = slotMulTotal;
        if (inst != null) {
            for (EntityAttributeModifier mod : inst.getModifiers()) {
                if (handledIds.contains(mod.id())) continue;
                switch (mod.operation()) {
                    case ADD_VALUE -> base += mod.value();
                    case ADD_MULTIPLIED_BASE -> mulBase += mod.value();
                    case ADD_MULTIPLIED_TOTAL -> mulTotal *= 1.0 + mod.value();
                }
            }
        }
        double value = (base + base * mulBase) * mulTotal;
        return attr.value().clamp(value);
    }

    public static void salvageAttachedJetpack(PlayerEntity player, boolean electric, long eu, int fuel) {
        net.minecraft.item.Item jetpackItem = ModItems1201.byId(electric ? "electric_jetpack" : "jetpack");
        if (jetpackItem == null) return;
        ItemStack salvaged = new ItemStack(jetpackItem);
        if (electric) {
            ChargeableItem1201.setCharge(salvaged, eu);
        } else {
            addFuel(salvaged, fuel);
        }
        if (!player.getInventory().insertStack(salvaged)) {
            player.dropItem(salvaged, false);
        }
    }
    private static final Map<UUID, StaticPos> LAST_STATIC_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> LAST_PRE_ABSORB_DAMAGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Double> LAST_PLAYER_Y = new ConcurrentHashMap<>();
    private static final Map<UUID, Vec3d> LAST_SWIM_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> LAST_ON_GROUND = new ConcurrentHashMap<>();
    private static final Set<UUID> NV_GRANTED = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> BLIND_GRANTED = ConcurrentHashMap.newKeySet();

    private record StaticPos(RegistryKey<World> dim, double x, double z) { }

    public static void clearPlayerState(UUID playerId) {
        if (playerId != null) {
            LAST_STATIC_POS.remove(playerId);
            LAST_PRE_ABSORB_DAMAGE.remove(playerId);
            LAST_PLAYER_Y.remove(playerId);
            LAST_SWIM_POS.remove(playerId);
            LAST_ON_GROUND.remove(playerId);
            NV_GRANTED.remove(playerId);
            BLIND_GRANTED.remove(playerId);
        }
    }

    public static void clearAllState() {
        LAST_STATIC_POS.clear();
        LAST_PRE_ABSORB_DAMAGE.clear();
        LAST_PLAYER_Y.clear();
        LAST_SWIM_POS.clear();
        LAST_ON_GROUND.clear();
        NV_GRANTED.clear();
        BLIND_GRANTED.clear();
    }

    private static void cleanupArmorVisionEffects(PlayerEntity player) {
        if (player == null) return;
        UUID id = player.getUuid();
        if (NV_GRANTED.remove(id)) {
            StatusEffectInstance nv = player.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (nv != null && nv.getDuration() <= 300) {
                player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            }
        }
        if (BLIND_GRANTED.remove(id)) {
            StatusEffectInstance blind = player.getStatusEffect(StatusEffects.BLINDNESS);
            if (blind != null && blind.getDuration() <= 100) {
                player.removeStatusEffect(StatusEffects.BLINDNESS);
            }
        }
    }

    public static boolean hasProtectedCustomNbt(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (isJetpackAttached(stack) || ChargeableItem1201.capacityOf(stack) > 0L) return true;
        if (stack.getItem() instanceof ElectricArmorItem1201 ea
                && (ea.spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || ea.spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY))) {
            return true;
        }
        return stack.getItem() instanceof CFSprayerItem1201;
    }
    private static final Map<EquipmentSlot, net.minecraft.util.Identifier> HUD_MODIFIER_IDS = Map.of(
            EquipmentSlot.HEAD, net.minecraft.util.Identifier.of("ic2port", "armor_head"),
            EquipmentSlot.CHEST, net.minecraft.util.Identifier.of("ic2port", "armor_chest"),
            EquipmentSlot.LEGS, net.minecraft.util.Identifier.of("ic2port", "armor_legs"),
            EquipmentSlot.FEET, net.minecraft.util.Identifier.of("ic2port", "armor_feet"));

    private final ArmorCatalog.ArmorSpec spec;

    //? if <1.21.2 {
    public ElectricArmorItem1201(Settings settings, net.minecraft.registry.entry.RegistryEntry<ArmorMaterial> material, Type type, ArmorCatalog.ArmorSpec spec) {
        super(material, type, settings);
        this.spec = spec;
    }
    //? } else if <1.21.4 {
    /*private static Settings applyArmorSettings1212(Settings settings, ArmorMaterial material, EquipmentType type, ArmorCatalog.ArmorSpec spec) {
        Settings out;
        if (material.durability() > 0 && material.enchantmentValue() > 0) {
            out = material.applySettings(settings, type);
        } else {
            out = settings.maxCount(1)
                    .attributeModifiers(net.minecraft.component.type.AttributeModifiersComponent.DEFAULT)
                    .component(net.minecraft.component.DataComponentTypes.EQUIPPABLE,
                            net.minecraft.component.type.EquippableComponent.builder(type.getEquipmentSlot())
                                    .equipSound(material.equipSound())
                                    .model(material.modelId())
                                    .build());
            if (material.durability() > 0 && material.repairIngredient() != null) {
                out = out.repairable(material.repairIngredient());
            }
            if (material.enchantmentValue() > 0) {
                out = out.enchantable(material.enchantmentValue());
            }
        }
        if (spec.baseProtection() <= 0 && spec.baseToughness() <= 0.0f) {
            out = out.attributeModifiers(net.minecraft.component.type.AttributeModifiersComponent.DEFAULT);
        }
        return out;
    }

    public ElectricArmorItem1201(Settings settings, ArmorMaterial material, EquipmentType type, ArmorCatalog.ArmorSpec spec) {
        super(applyArmorSettings1212(settings, material, type, spec));
        this.spec = spec;
    }*/
    //? } else if <1.21.5 {
    /*private static Settings applyArmorSettings1212(Settings settings, ArmorMaterial material, EquipmentType type, ArmorCatalog.ArmorSpec spec) {
        Settings out;
        if (material.durability() > 0 && material.enchantmentValue() > 0) {
            out = material.applySettings(settings, type);
        } else {
            out = settings.maxCount(1)
                    .attributeModifiers(net.minecraft.component.type.AttributeModifiersComponent.DEFAULT)
                    .component(net.minecraft.component.DataComponentTypes.EQUIPPABLE,
                            net.minecraft.component.type.EquippableComponent.builder(type.getEquipmentSlot())
                                    .equipSound(material.equipSound())
                                    .model(material.assetId())
                                    .build());
            if (material.durability() > 0 && material.repairIngredient() != null) {
                out = out.repairable(material.repairIngredient());
            }
            if (material.enchantmentValue() > 0) {
                out = out.enchantable(material.enchantmentValue());
            }
        }
        if (spec.baseProtection() <= 0 && spec.baseToughness() <= 0.0f) {
            out = out.attributeModifiers(net.minecraft.component.type.AttributeModifiersComponent.DEFAULT);
        }
        return out;
    }

    public ElectricArmorItem1201(Settings settings, ArmorMaterial material, EquipmentType type, ArmorCatalog.ArmorSpec spec) {
        super(applyArmorSettings1212(settings, material, type, spec));
        this.spec = spec;
    }*/
    //? } else {
    /*private static Settings applyArmorSettings1215(Settings settings, ArmorMaterial material, EquipmentType type, ArmorCatalog.ArmorSpec spec) {
        Settings out;
        if (material.durability() > 0 && material.enchantmentValue() > 0) {
            out = settings.armor(material, type);
        } else {
            out = settings.maxCount(1)
                    .attributeModifiers(material.createAttributeModifiers(type))
                    .component(net.minecraft.component.DataComponentTypes.EQUIPPABLE,
                            net.minecraft.component.type.EquippableComponent.builder(type.getEquipmentSlot())
                                    .equipSound(material.equipSound())
                                    .model(material.assetId())
                                    .build());
            if (material.durability() > 0 && material.repairIngredient() != null) {
                out = out.repairable(material.repairIngredient());
            }
            if (material.enchantmentValue() > 0) {
                out = out.enchantable(material.enchantmentValue());
            }
        }
        if (spec.baseProtection() <= 0 && spec.baseToughness() <= 0.0f) {
            out = out.attributeModifiers(net.minecraft.component.type.AttributeModifiersComponent.DEFAULT);
        }
        return out;
    }

    public ElectricArmorItem1201(Settings settings, ArmorMaterial material, EquipmentType type, ArmorCatalog.ArmorSpec spec) {
        super(applyArmorSettings1215(settings, material, type, spec));
        this.spec = spec;
    }*/
    //? }

    public ArmorCatalog.ArmorSpec spec() { return spec; }

    public static long charge(ItemStack stack) {
        return com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null ? 0 : Math.max(0L, Math.min(capacity(stack), com.ic2port.fabric.v121.util.Nbt121.getLong(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        long clamped = Math.max(0L, Math.min(amount, capacity(stack)));
        if (clamped == 0L) {
            com.ic2port.fabric.v121.util.ItemNbt1206.remove(stack, "charge");
        } else {
            com.ic2port.fabric.v121.util.ItemNbt1206.putLong(stack, "charge", clamped);
        }
        if (stack.getItem() instanceof ElectricArmorItem1201 ea) {
            ea.syncArmorAttributes(stack);
        }
    }

    private static long capacity(ItemStack stack) {
        if (stack.getItem() instanceof ElectricArmorItem1201 armor && armor.spec.energyCapacity() > 0L) {
            return armor.spec.energyCapacity();
        }
        if (isAttachedElectricJetpack(stack)) return 30_000L;
        return 0;
    }

    public static boolean consume(ItemStack stack, long amount) {
        long stored = charge(stack);
        if (stored < amount) return false;
        setCharge(stack, stored - amount);
        return true;
    }

    public static boolean isModeActive(ItemStack stack) {
        if (stack.getItem() instanceof ElectricArmorItem1201 armor
                && armor.spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)) {
            return com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "nvActive");
        }
        return com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null || !com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains("modeDisabled")
                || !com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "modeDisabled");
    }

    public boolean hasToggleableMode(ItemStack stack) {
        return spec.hasEffect(ArmorCatalog.Effect.FLIGHT) || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(stack)
                || spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)
                || spec.hasEffect(ArmorCatalog.Effect.SPEED)
                || spec.hasEffect(ArmorCatalog.Effect.JUMP_BOOST);
    }

    public static boolean isAttachedElectricJetpack(ItemStack stack) {
        if (stack.isEmpty() || com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null || !com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "jetpackAttached")) return false;
        return com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "jetpackElectric");
    }

    public static boolean isHoverMode(ItemStack stack) {
        return com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "hoverMode");
    }

    public static void setHoverMode(ItemStack stack, boolean active) {
        if (!active) {
            com.ic2port.fabric.v121.util.ItemNbt1206.remove(stack, "hoverMode");
        } else {
            com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "hoverMode", true);
        }
    }

    public static void toggleHoverMode(ItemStack stack) {
        setHoverMode(stack, !isHoverMode(stack));
    }

    public static void toggleHoverModeMessage(ServerPlayerEntity player, ItemStack stack) {
        toggleHoverMode(stack);
        if (player != null) {
            player.sendMessage(Text.translatable("message.ic2port.hover_mode",
                    Text.translatable(isHoverMode(stack) ? "message.ic2port.on" : "message.ic2port.off")), true);
        }
    }

    public static boolean hasChargedQuantumSuit(PlayerEntity player) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack st = player.getEquippedStack(slot);
            if (!(st.getItem() instanceof ElectricArmorItem1201 armor)
                    || !armor.spec.id().startsWith("quantum_") || charge(st) <= 0) {
                return false;
            }
        }
        return true;
    }

    public static boolean canUseJetpack(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof ElectricArmorItem1201 armor) {
            boolean hasJetpack = armor.spec.hasEffect(ArmorCatalog.Effect.FLIGHT)
                    || armor.spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                    || isJetpackAttached(stack);
            if (!hasJetpack) return false;
            long stored = charge(stack);
            if (armor.spec.hasEffect(ArmorCatalog.Effect.FLIGHT)) return stored >= 7L;
            if (isJetpackAttached(stack)) {
                return isAttachedElectricJetpack(stack) ? stored >= 7L : getFuel(stack) > 0;
            }
            if (armor.spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)) return getFuel(stack) > 0;
            return false;
        }
        return isJetpackAttached(stack) && (isAttachedElectricJetpack(stack) ? charge(stack) >= 7L : getFuel(stack) > 0);
    }

    public static String effectiveJetpackId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        if (isJetpackAttached(stack)) {
            return isAttachedElectricJetpack(stack) ? "electric_jetpack" : "jetpack";
        }
        return Registries.ITEM.getId(stack.getItem()).getPath();
    }

    public static double jetpackCeiling(World world, String id) {
        //? if <1.21.2 {
        int topY = world == null ? 320 : world.getTopY();
        //? } else {
        /*int topY = world == null ? 320 : world.getTopYInclusive() + 1;*/
        //? }
        if ("jetpack".equals(id) || "advanced_electric_jetpack".equals(id) || "jetpack_electric_advanced".equals(id)) return topY;
        if ("electric_jetpack".equals(id) || (id != null && !id.startsWith("nano_") && !id.startsWith("quantum_"))) {
            return topY / 1.28;
        }
        return topY / 0.9;
    }

    public static boolean isJetpackAttached(ItemStack stack) {
        return com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "jetpackAttached");
    }

    public static void setJetpackAttached(ItemStack stack, boolean attached) {
        com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "jetpackAttached", attached);
    }

    public static boolean shouldBlindNightVision(World world, BlockPos pos) {
        return world != null && ((world.getDimension().hasSkyLight()
                && world.isDay() && world.getLightLevel(LightType.SKY, pos) >= 13 && world.isSkyVisible(pos))
                || world.getLightLevel(LightType.BLOCK, pos) > 8);
    }

    @Override public void toggleItemMode(ServerPlayerEntity player, ItemStack stack) {
        if (spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION) && (player.isSneaking()
                || !(spec.hasEffect(ArmorCatalog.Effect.FLIGHT) || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(stack)))) {
            boolean next = !isModeActive(stack);
            com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "nvActive", next);
            if (!next) {
                com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "nvApplied", false);
                cleanupArmorVisionEffects(player);
            }
            player.sendMessage(Text.translatable("message.ic2port.nv_mode",
                    Text.translatable(next ? "message.ic2port.on" : "message.ic2port.off")), true);
            return;
        }
        if (spec.hasEffect(ArmorCatalog.Effect.FLIGHT) || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(stack)) {
            toggleHoverMode(stack);
            player.sendMessage(Text.translatable("message.ic2port.hover_mode",
                    Text.translatable(isHoverMode(stack) ? "message.ic2port.on" : "message.ic2port.off")), true);
            return;
        }
        if (spec.hasEffect(ArmorCatalog.Effect.JUMP_BOOST) || spec.hasEffect(ArmorCatalog.Effect.SPEED)) {
            boolean next = !isModeActive(stack);
            com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "modeDisabled", !next);
            player.sendMessage(Text.translatable("message.ic2port.item_mode", stack.getName(),
                    Text.translatable(next ? "message.ic2port.on" : "message.ic2port.off")), true);
        }
    }

        //? if >=1.21.5 {
        /*private static boolean isFullyBlockedByShield(PlayerEntity player, DamageSource source, float amount) {
            ItemStack blocking = player.getBlockingItem();
            if (blocking == null || blocking.isEmpty()) return false;
            net.minecraft.component.type.BlocksAttacksComponent ba = blocking.get(net.minecraft.component.DataComponentTypes.BLOCKS_ATTACKS);
            if (ba == null) return false;
            if (ba.bypassedBy().isPresent() && source.isIn(ba.bypassedBy().get())) return false;
            if (source.getSource() instanceof net.minecraft.entity.projectile.PersistentProjectileEntity proj && proj.getPierceLevel() > 0) {
                return false;
            }
            double angle;
            Vec3d pos = source.getPosition();
            if (pos != null) {
                Vec3d rot = player.getRotationVector(0.0F, player.getHeadYaw());
                Vec3d delta = pos.subtract(com.ic2port.fabric.v121.util.World121.entityPos(player));
                Vec3d flat = new Vec3d(delta.x, 0.0, delta.z);
                angle = flat.lengthSquared() < 1.0e-8 ? Math.PI : Math.acos(Math.max(-1.0, Math.min(1.0, flat.normalize().dotProduct(rot))));
            } else {
                angle = Math.PI;
            }
            return ba.getDamageReductionAmount(source, amount, angle) >= amount;
        }*/
        //? }

        /** Fabric ALLOW_DAMAGE callback: returns {@code false} to cancel absorbed damage, {@code true} to allow. */
    public static boolean absorbHit(LivingEntity entity, DamageSource source, float amount) {
        if (REDUCING_TARGET.get() == entity) return true;
        if (!(entity instanceof PlayerEntity player) || amount <= 0 || player.isCreative() || player.isSpectator()) {
            return true;
        }
        //? if <1.21.5 {
        if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY) || player.blockedByShield(source)) {
            return true;
        }
        //? } else {
        /*if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }*/
        //? }

        // Fall damage negation via boots (Quantum, Nano, Rubber, Hazmat)
        if (source.isIn(DamageTypeTags.IS_FALL)) {
            ItemStack boots = player.getEquippedStack(EquipmentSlot.FEET);
            if (boots.getItem() instanceof ElectricArmorItem1201 armor
                    && armor.spec.hasEffect(ArmorCatalog.Effect.FALL_DAMAGE_NEGATION)) {
                String bootId = armor.spec.id();
                if ("quantum_boots".equals(bootId)) {
                    if (amount <= 7.0f && charge(boots) > 0L) {
                        player.timeUntilRegen = 20;
                        return false;
                    }
                    float fallEuBasis = (com.ic2port.fabric.v121.util.World121.entityWorld(player) instanceof ServerWorld sw)
                            ? DamageUtil.getInflictedDamage(amount, net.minecraft.enchantment.EnchantmentHelper.getProtectionAmount(sw, player, source))
                            : amount;
                    long cost = Math.max(100L, (long) (fallEuBasis * 100.0f));
                    if (consume(boots, cost)) {
                        player.timeUntilRegen = 20;
                        return false;
                    }
                } else if ("nano_boots".equals(bootId)) {
                    float fallEuBasis = (com.ic2port.fabric.v121.util.World121.entityWorld(player) instanceof ServerWorld sw)
                            ? DamageUtil.getInflictedDamage(amount, net.minecraft.enchantment.EnchantmentHelper.getProtectionAmount(sw, player, source))
                            : amount;
                    long cost = Math.max(100L, (long) (fallEuBasis * 120.0f));
                    if (consume(boots, cost)) {
                        if (amount <= 5.0f) {
                            player.timeUntilRegen = 20;
                            return false;
                        }
                        applyReducedDamage(player, source, amount * 0.125f);
                        return false;
                    }
                } else if ("rubber_boots".equals(bootId)) {
                    int wear = Math.max(1, Math.round(amount * 0.5f));
                    boots.damage(wear, player, EquipmentSlot.FEET);
                    if (amount < 8.0f) {
                        player.timeUntilRegen = 20;
                        return false;
                    }
                    applyReducedDamage(player, source, amount * 0.125f);
                    return false;
                } else {
                    int wear = (int) Math.max(1, Math.ceil(amount));
                    boots.damage(wear, player, EquipmentSlot.FEET);
                    if (amount <= 5.0f) {
                        player.timeUntilRegen = 20;
                        return false;
                    }
                    applyReducedDamage(player, source, amount * 0.125f);
                    return false;
                }
            }
        }

        // Fire immunity via Electric Boat, Quantum Chestplate, or full Hazmat set (0 durability loss on Hazmat; 0 EU on Quantum extinguish)
        if (source.isIn(DamageTypeTags.IS_FIRE)) {
            if (player.getVehicle() instanceof Ic2BoatEntity1201 boat
                    && Ic2BoatEntity1201.KIND_ELECTRIC.equals(boat.boatKind())
                    && boat.isInLava()
                    && !boat.isSubmergedIn(net.minecraft.registry.tag.FluidTags.LAVA)
                    && !boat.isSubmergedInWater()
                    && (source.isOf(DamageTypes.LAVA) || source.isOf(DamageTypes.ON_FIRE) || source.isOf(DamageTypes.IN_FIRE))) {
                player.extinguish();
                return false;
            }
            ItemStack chest = player.getEquippedStack(EquipmentSlot.CHEST);
            boolean quantumChest = chest.getItem() instanceof ElectricArmorItem1201 armor
                    && armor.spec.isElectric() && armor.spec.hasEffect(ArmorCatalog.Effect.FIRE_IMMUNITY)
                    && charge(chest) > 0L
                    && !source.isOf(DamageTypes.LAVA);
            boolean hazmat = RadiationStatusEffect1201.hasFullHazmatOnly(player);
            if (quantumChest || hazmat) {
                player.extinguish();
                return false;
            }
        }

        // Hazmat Suit suffocation (in_wall) immunity with 0 durability loss
        if (source.isOf(DamageTypes.IN_WALL)
                && RadiationStatusEffect1201.hasFullHazmatOnly(player)) {
            return false;
        }

        //? if >=1.21.5 {
        /*if (isFullyBlockedByShield(player, source, amount)) {
            return true;
        }*/
        //? }

        boolean bypassesArmor = source.isIn(DamageTypeTags.BYPASSES_ARMOR);
        if (bypassesArmor) {
            return true;
        }
        boolean bypassCooldown = source.isIn(DamageTypeTags.BYPASSES_COOLDOWN);
        boolean inIFrame = !bypassCooldown && player.timeUntilRegen > 10;
        if (!inIFrame) {
            LAST_PRE_ABSORB_DAMAGE.remove(player.getUuid());
        }
        float prevPreAbsorb = inIFrame ? LAST_PRE_ABSORB_DAMAGE.getOrDefault(player.getUuid(), 0.0f) : 0.0f;
        float effectiveAmount = amount;
        if (inIFrame && prevPreAbsorb > 0.0f) {
            if (amount <= prevPreAbsorb) {
                return false;
            }
            effectiveAmount = amount - prevPreAbsorb;
        }

        double absorption = 0.0;
        int absorbedMask = 0;
        int electricMask = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getEquippedStack(slot);
            if (!(stack.getItem() instanceof ElectricArmorItem1201 armor) || !armor.spec.isElectric()) continue;
            if (armor.spec.energyPerHit() <= 0) continue;
            String id = armor.spec.id();
            boolean isNano = id.startsWith("nano_");
            boolean isQuantum = id.startsWith("quantum_");
            if (!isNano && !isQuantum) continue;
            if (charge(stack) > 0L) {
                electricMask |= (1 << slot.ordinal());
            }
            double slotWeight = switch (slot) {
                case HEAD, FEET -> 0.15;
                case CHEST -> 0.40;
                case LEGS -> 0.30;
                default -> 0.0;
            };
            double pieceRatio = slotWeight * (isNano ? 0.9 : 1.0);
            float euBasis = (com.ic2port.fabric.v121.util.World121.entityWorld(player) instanceof ServerWorld sw)
                    ? DamageUtil.getInflictedDamage(effectiveAmount, net.minecraft.enchantment.EnchantmentHelper.getProtectionAmount(sw, player, source))
                    : effectiveAmount;
            float pieceAbsorbed = (float) (euBasis * pieceRatio);
            long cost = Math.max(100L, (long) Math.ceil(pieceAbsorbed * (isNano ? 1600.0 : 1000.0)));
            if (charge(stack) >= cost && consume(stack, cost)) {
                absorption += pieceRatio;
                absorbedMask |= (1 << slot.ordinal());
            }
        }
        if (absorption > 0.0) {
            if (!source.isOf(DamageTypes.THORNS) && source.getSource() == source.getAttacker() && source.getAttacker() instanceof LivingEntity attacker) {
                ItemStack weapon = attacker.getMainHandStack();
                if (weapon.getItem() instanceof NanoSaberItem1201 saber && NanoSaberItem1201.isActive(weapon)) {
                    saber.postHit(weapon, player, attacker);
                }
            }
            if (!bypassCooldown) {
                LAST_PRE_ABSORB_DAMAGE.put(player.getUuid(), Math.max(prevPreAbsorb, amount));
            }
            float residual = effectiveAmount * (float) Math.max(0.0, 1.0 - absorption);
            if (residual >= 0.05f) {
                int savedRegen = player.timeUntilRegen;
                if (inIFrame) player.timeUntilRegen = 0;
                applyReducedDamage(player, source, residual, absorbedMask | electricMask);
                if (inIFrame) player.timeUntilRegen = savedRegen;
            } else if (!inIFrame) {
                player.timeUntilRegen = 20;
                player.hurtTime = 10;
            }
            return false;
        }
        if (inIFrame && prevPreAbsorb > 0.0f) {
            LAST_PRE_ABSORB_DAMAGE.put(player.getUuid(), amount);
            int savedRegen = player.timeUntilRegen;
            player.timeUntilRegen = 0;
            applyReducedDamage(player, source, effectiveAmount, 0);
            player.timeUntilRegen = savedRegen;
            return false;
        }
        return true;
    }

    private static void applyReducedDamage(PlayerEntity player, DamageSource source, float residual) {
        applyReducedDamage(player, source, residual, 0);
    }

    private static void applyReducedDamage(PlayerEntity player, DamageSource source, float residual, int absorbedMask) {
        LivingEntity prev = REDUCING_TARGET.get();
        Integer prevMask = ABSORBED_SLOT_MASK.get();
        REDUCING_TARGET.set(player);
        ABSORBED_SLOT_MASK.set(absorbedMask);
        try {
            com.ic2port.fabric.v121.util.Damage121.damage(player, com.ic2port.fabric.v121.util.World121.entityWorld(player), source, residual);
        } finally {
            if (prev == null) REDUCING_TARGET.remove();
            else REDUCING_TARGET.set(prev);
            if (prevMask == null) ABSORBED_SLOT_MASK.remove();
            else ABSORBED_SLOT_MASK.set(prevMask);
        }
    }

    //? if <1.21.5 {
    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        tickArmorItem121(stack, world, entity);
    }
    //? } else {
    /*@Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.world.ServerWorld world, Entity entity, EquipmentSlot slot) {
        tickArmorItem121(stack, world, entity);
    }*/
    //? }

    private void tickArmorItem121(ItemStack stack, World world, Entity entity) {
        if (world.isClient || !(entity instanceof PlayerEntity player)) return;
        EquipmentSlot equipSlot = getSlotForType(spec.type());
        if (player.getEquippedStack(equipSlot) != stack) {
            if (spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)
                    && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "nvApplied")) {
                com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "nvApplied", false);
                ItemStack head = player.getEquippedStack(EquipmentSlot.HEAD);
                if (!(head.getItem() instanceof ElectricArmorItem1201 ha
                        && ha.spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)
                        && charge(head) > 0L && isModeActive(head))) {
                    cleanupArmorVisionEffects(player);
                }
            }
            return;
        }

        applyPieceEffects(world, player, stack);
    }

    /** Server-side tick for non-IC2 chestplates carrying an attached jetpack, plus vision cleanup. */
    public static void tickPlayerArmorServer(ServerPlayerEntity player) {
        if (!player.isAlive()) return; /* LOW-ARMOR */
        ItemStack head = player.getEquippedStack(EquipmentSlot.HEAD);
        if (!(head.getItem() instanceof ElectricArmorItem1201 ha
                && ha.spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)
                && charge(head) > 0L && isModeActive(head))) {
            cleanupArmorVisionEffects(player);
        }
        ItemStack chest = player.getEquippedStack(EquipmentSlot.CHEST);
        if (!chest.isEmpty() && !(chest.getItem() instanceof ElectricArmorItem1201) && isJetpackAttached(chest)) {
            tickJetpackServer(com.ic2port.fabric.v121.util.World121.entityWorld(player), player, chest,
                    effectiveJetpackId(chest),
                    isAttachedElectricJetpack(chest));
        } else if (chest.isEmpty() || !(chest.getItem() instanceof ElectricArmorItem1201 ca
                && (ca.spec.hasEffect(ArmorCatalog.Effect.FLIGHT)
                || ca.spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(chest)))) {
            LAST_ON_GROUND.put(player.getUuid(), player.isOnGround());
        }
    }

    private static void tickJetpackServer(World world, PlayerEntity player, ItemStack stack, String id, boolean hasElectricPool) {
        boolean jumping = player instanceof ServerPlayerEntity sp && PlayerKeyState1201.isJumpDown(sp);
        boolean hover = isHoverMode(stack);
        if (!(player.isCreative() || player.isSpectator() || player.hasVehicle() || player.isFallFlying() || player.isSwimming() || player.isClimbing() || player.isUsingRiptide())) {
            Boolean prevOnGroundObj = LAST_ON_GROUND.put(player.getUuid(), player.isOnGround());
            boolean wasOnGround = prevOnGroundObj == null || prevOnGroundObj;
            if (hover && !wasOnGround && player.isOnGround() && !jumping) {
                setHoverMode(stack, false);
                hover = false;
            }
        }
        if (!canUseJetpack(stack)) return;
        if (player.isCreative() || player.isSpectator() || player.hasVehicle() || player.isFallFlying()
                || player.isSwimming() || player.isClimbing() || player.isUsingRiptide()) return;
        boolean boostKey = player instanceof ServerPlayerEntity sp && PlayerKeyState1201.isBoostDown(sp);
        double ceiling = jetpackCeiling(world, id);
        boolean belowCeiling = player.getY() < ceiling;
        long stored = charge(stack);
        boolean electricUse = hasElectricPool && stored >= 7L;
        boolean inFluidOrClimb = player.isTouchingWater() || player.isInLava() || player.isClimbing();
        boolean activeFlight = false;
        if (jumping && belowCeiling) {
            player.fallDistance = 0;
            activeFlight = true;
            long thrustCost = (boostKey && electricUse && stored >= 12L) ? 12L : 7L;
            if (electricUse) consume(stack, thrustCost);
            else addFuel(stack, -1);
            if (world instanceof ServerWorld sw && player.age % 2 == 0) {
                var particle = !electricUse ? ParticleTypes.FLAME : ParticleTypes.CLOUD;
                sw.spawnParticles(particle, player.getX(), player.getY() + 0.2, player.getZ(),
                        2, 0.15, 0.05, 0.15, 0.02);
            }
        } else if (!belowCeiling && jumping && !player.isOnGround()) {
            Vec3d vel = player.getVelocity();
            player.setVelocity(vel.x, Math.min(0.0, vel.y), vel.z);
            com.ic2port.fabric.v121.util.World121.markVelocityDirty(player);
            player.fallDistance = 0;
            activeFlight = true;
            if (electricUse) consume(stack, 7L);
            else addFuel(stack, -1);
        } else if (hover && !player.isOnGround() && !inFluidOrClimb) {
            player.fallDistance = 0;
            activeFlight = true;
            if (electricUse) consume(stack, 7L);
            else addFuel(stack, -1);
        }
        if (activeFlight && player instanceof ServerPlayerEntity sp && sp.networkHandler != null) {
            ((ServerPlayNetworkHandlerAccessor) sp.networkHandler).ic2port$setFloatingTicks(0);
        }
    }

    private void applyPieceEffects(World world, PlayerEntity player, ItemStack stack) {
        if (player.isSpectator()) return;
        long stored = charge(stack);
        boolean jumping = player instanceof ServerPlayerEntity sp && PlayerKeyState1201.isJumpDown(sp);
        boolean boostKey = player instanceof ServerPlayerEntity sp && PlayerKeyState1201.isBoostDown(sp);

        // Jetpack / Quantum Chestplate / Attached-Jetpack server tracking: EU/fuel consumption, fallDistance=0, particles, hard ceiling & fly-kick suppression
        boolean electricCapable = spec.hasEffect(ArmorCatalog.Effect.FLIGHT)
                || isAttachedElectricJetpack(stack);
        boolean fuelCapable = spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || (isJetpackAttached(stack) && !isAttachedElectricJetpack(stack));
        if (electricCapable || fuelCapable) {
            String jetpackId = effectiveJetpackId(stack);
            tickJetpackServer(world, player, stack, jetpackId, electricCapable);
        }

        // Solar Helmet: recharges chestplate when in clear daylight under open sky
        if (spec.hasEffect(ArmorCatalog.Effect.SOLAR_CHARGE) && world.getDimension().hasSkyLight()
                && world.isDay()
                //? if <1.21.2 {
                && !(world.isRaining() && world.getBiome(player.getBlockPos()).value().getPrecipitation(player.getBlockPos()) != net.minecraft.world.biome.Biome.Precipitation.NONE)
                //? } else {
                /*&& !(world.isRaining() && world.getBiome(player.getBlockPos()).value().getPrecipitation(player.getBlockPos(), world.getSeaLevel()) != net.minecraft.world.biome.Biome.Precipitation.NONE)*/
                //? }
                && world.isSkyVisible(player.getBlockPos().up())) {
            ItemStack chest = player.getEquippedStack(EquipmentSlot.CHEST);
            if (ChargeableItem1201.capacityOf(chest) > 0) {
                int gen = Math.max(0, (int) Math.round(
                        Ic2Config1201.get().solarFactor() * Ic2Config1201.get().globalEuGenerationFactor()));
                if (gen > 0) ChargeableItem1201.insert(chest, gen);
            }
        }

        // Static Boots: recharges worn pack only while walking on ground (1 EU per 5 blocks)
        if (spec.hasEffect(ArmorCatalog.Effect.STATIC_CHARGE)) {
            StaticPos prev = LAST_STATIC_POS.put(player.getUuid(),
                    new StaticPos(world.getRegistryKey(), player.getX(), player.getZ()));
            if (prev != null && prev.dim().equals(world.getRegistryKey())
                    && player.isOnGround() && !player.hasVehicle() && !player.isTouchingWater()) {
                double dx = player.getX() - prev.x();
                double dz = player.getZ() - prev.z();
                double step = Math.hypot(dx, dz);
                if (step > 0.01 && step < 4.0) {
                    double prevDist = com.ic2port.fabric.v121.util.ItemNbt1206.getDouble(stack, "staticDist"); if (!Double.isFinite(prevDist) || prevDist < 0.0) prevDist = 0.0; if (prevDist > 1000.0) prevDist = 1000.0; double dist = prevDist + step;
                    if (dist >= 5.0) {
                        int gain = (int) (dist / 5.0);
                        dist -= gain * 5.0;
                        ItemStack chest = player.getEquippedStack(EquipmentSlot.CHEST);
                        if (ChargeableItem1201.capacityOf(chest) > 0) {
                            ChargeableItem1201.insert(chest, gain);
                        }
                    }
                    com.ic2port.fabric.v121.util.ItemNbt1206.putDouble(stack, "staticDist", dist);
                }
            }
        }

        // Pack charging: charges held items + worn electric armor slots respecting voltage tier & pack transfer limit
        if (spec.hasEffect(ArmorCatalog.Effect.PACK_CHARGE) && stored > 0) {
            long transferLimit = packTransferRate(spec);
            ItemStack[] targets = new ItemStack[]{
                    player.getMainHandStack(), player.getOffHandStack(),
                    player.getEquippedStack(EquipmentSlot.HEAD),
                    player.getEquippedStack(EquipmentSlot.LEGS),
                    player.getEquippedStack(EquipmentSlot.FEET)
            };
            long budget = transferLimit;
            for (ItemStack target : targets) {
                if (budget <= 0 || target.isEmpty() || target == stack) continue;
                if (!ChargeableItem1201.canBatteryChargeTarget(target, stack, spec.tier().level())) continue;
                long cap = ChargeableItem1201.capacityOf(target);
                if (cap > 0 && ChargeableItem1201.charge(target) < cap) {
                    long send = Math.min(budget, Math.min(charge(stack), cap - ChargeableItem1201.charge(target)));
                    if (send > 0) {
                        long acc = ChargeableItem1201.insert(target, send);
                        if (consume(stack, acc)) budget -= acc;
                    }
                }
            }
        }

        // Per-tick Quantum Leggings sprint & swim boost
        if (spec.hasEffect(ArmorCatalog.Effect.SPEED)) {
            Vec3d prevSwimPos = LAST_SWIM_POS.put(player.getUuid(), com.ic2port.fabric.v121.util.World121.entityPos(player));
            double movedHoriz = prevSwimPos == null ? 0.0
                    : Math.hypot(player.getX() - prevSwimPos.x, player.getZ() - prevSwimPos.z);
            if (isModeActive(stack) && stored >= 50L) {
                if (player.isOnGround() && !player.isTouchingWater()
                        && (player.isSprinting() || (!Ic2Config1201.get().quantumSpeedOnSprint() && boostKey))) {
                    boolean superSprint = boostKey && stored >= 100L;
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 6, superSprint ? 4 : 3, false, false, false));
                    consume(stack, superSprint ? 100L : 50L);
                } else if (player.isTouchingWater() && (player.isSwimming() || jumping
                        || Math.abs(player.forwardSpeed) > 0.01f || movedHoriz > 0.015)) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.DOLPHINS_GRACE, 10, 0, false, false, false));
                    consume(stack, 50L);
                }
            }
        }

        // Per-tick Quantum Boots active Boost+Jump (no passive Jump Boost III indoors!)
        if (spec.hasEffect(ArmorCatalog.Effect.JUMP_BOOST)) {
            Double prevY = LAST_PLAYER_Y.put(player.getUuid(), player.getY());
            boolean rising = prevY != null && player.getY() > prevY + 0.15;
            if (stored >= 200L && isModeActive(stack)) {
                if (boostKey && player.isOnGround()) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 6, 4, false, false, false));
                    com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "jumpCharged", true);
                } else if (player.isOnGround() && !boostKey && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "jumpCharged")) {
                    com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "jumpCharged", false);
                } else if (!player.isOnGround() && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "jumpCharged")
                        && (jumping || rising)) {
                    consume(stack, 200L);
                    com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "jumpCharged", false);
                }
            }
        }

        // Per-tick Quantum Helmet poison/wither/radiation cure, air refill & auto-feed
        if ("quantum_helmet".equals(spec.id()) && stored > 0) {
            if (player.hasStatusEffect(StatusEffects.POISON) && consume(stack, 10_000L)) {
                player.removeStatusEffect(StatusEffects.POISON);
            }
            if (player.hasStatusEffect(RadiationStatusEffect1201.RADIATION)
                    && consume(stack, 10_000L)) {
                player.removeStatusEffect(RadiationStatusEffect1201.RADIATION);
            }
            if (player.hasStatusEffect(StatusEffects.WITHER) && consume(stack, 25_000L)) {
                player.removeStatusEffect(StatusEffects.WITHER);
            }
            if (player.getAir() < 100 && consume(stack, 1_000L)) {
                player.setAir(player.getMaxAir());
            }
            if (player.getHungerManager().getFoodLevel() <= 18 && charge(stack) >= 500L) {
                for (int i = 0; i < player.getInventory().size(); i++) {
                    ItemStack invStack = player.getInventory().getStack(i);
                    if (invStack.isOf(ModItems1201.byId("filled_tin_can"))) {
                        if (!player.isCreative()) {
                            invStack.decrement(1);
                            ItemStack empty = new ItemStack(ModItems1201.byId("tin_can"));
                            if (!player.getInventory().insertStack(empty)) player.dropItem(empty, false);
                        }
                        player.getHungerManager().add(2, 0.6f);
                        consume(stack, 500L);
                        break;
                    }
                }
            }
        }

        // Hazmat/Scuba Helmet compressed air cell refill & full Hazmat poison cure
        if (("hazmat_helmet".equals(spec.id()) || "scuba_helmet".equals(spec.id()))) {
            if (player.getAir() < 100) {
                for (int i = 0; i < player.getInventory().size(); i++) {
                    ItemStack invStack = player.getInventory().getStack(i);
                    boolean isLegacyAir = invStack.isOf(ModItems1201.byId("compressed_air_cell"));
                    boolean isAirCell = invStack.isOf(ModItems1201.byId("air_cell"));
                    boolean isUniversalAir = false;
                    if (FluidCellItem1201.isUniversalCell(invStack)) {
                        var fv = FluidCellItem1201.fluid(invStack);
                        isUniversalAir = !fv.isBlank()
                                && FluidCellItem1201.amountMb(invStack) >= 1000
                                && "ic2port:air".equals(
                                        Registries.FLUID.getId(fv.getFluid()).toString());
                    }
                    if (isLegacyAir || isAirCell || isUniversalAir) {
                        if (!player.isCreative()) {
                            if (isUniversalAir) {
                                ItemStack emptyCell = invStack.copyWithCount(1);
                                invStack.decrement(1);
                                FluidCellItem1201.clearFluid(emptyCell);
                                if (!player.getInventory().insertStack(emptyCell)) player.dropItem(emptyCell, false);
                            } else {
                                invStack.decrement(1);
                                ItemStack empty = new ItemStack(ModItems1201.byId("empty_cell"));
                                if (!player.getInventory().insertStack(empty)) player.dropItem(empty, false);
                            }
                        }
                        player.setAir(player.getMaxAir());
                        break;
                    }
                }
            }
            if (player.hasStatusEffect(StatusEffects.POISON)
                    && RadiationStatusEffect1201.hasFullHazmatOnly(player)) {
                player.removeStatusEffect(StatusEffects.POISON);
            }
        }

        // Night vision (1 EU/t while active; refresh at 300 ticks to avoid vanilla flicker; blind Nano & Goggles on bright light > 8; Quantum Helmet compensates)
        if (spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)) {
            if (stored > 0 && isModeActive(stack)) {
                boolean blinds = !"quantum_helmet".equals(spec.id()) && shouldBlindNightVision(world, player.getBlockPos().up());
                if (blinds) {
                    if (NV_GRANTED.remove(player.getUuid())) {
                        StatusEffectInstance nv = player.getStatusEffect(StatusEffects.NIGHT_VISION);
                        if (nv != null && nv.getDuration() <= 300) {
                            player.removeStatusEffect(StatusEffects.NIGHT_VISION);
                        }
                    }
                    BLIND_GRANTED.add(player.getUuid());
                    com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "nvApplied", false);
                    if (player.age % 10 == 0) {
                        player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 100, 0, false, false));
                    }
                } else {
                    if (BLIND_GRANTED.remove(player.getUuid())) {
                        StatusEffectInstance blind = player.getStatusEffect(StatusEffects.BLINDNESS);
                        if (blind != null && blind.getDuration() <= 100) {
                            player.removeStatusEffect(StatusEffects.BLINDNESS);
                        }
                    }
                    if (player.age % 10 == 0 || !player.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
                        player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 300, 0, false, false));
                    }
                    NV_GRANTED.add(player.getUuid());
                    com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "nvApplied", true);
                }
                consume(stack, 1L);
            } else {
                cleanupArmorVisionEffects(player);
                if (com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "nvApplied")) {
                    com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "nvApplied", false);
                }
            }
        }

        // Extinguish fire (charged electric armor with FIRE_IMMUNITY or full Hazmat Suit, 0 EU)
        if (spec.hasEffect(ArmorCatalog.Effect.FIRE_IMMUNITY)
                && ((spec.isElectric() && stored > 0L)
                || (!spec.isElectric() && RadiationStatusEffect1201.hasFullHazmatOnly(player)))
                && player.isOnFire()) {
            player.extinguish();
        }
    }

    public static long packTransferRate(ArmorCatalog.ArmorSpec spec) {
        return switch (spec.id()) {
            case "batpack" -> 100L;
            case "advanced_batpack", "batpack_advanced", "energy_pack" -> 1_000L;
            case "lappack", "lappack_advanced" -> 2_500L;
            default -> spec.tier().packetLimit();
        };
    }

    public static int getCfFoam(ItemStack stack) {
        return com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null ? 0 : com.ic2port.fabric.v121.util.Nbt121.getInt(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "cfFoam");
    }

    public static void addCfFoam(ItemStack stack, int delta) {
        int next = Math.max(0, Math.min(2560, getCfFoam(stack) + delta));
        if (next == 0) {
            com.ic2port.fabric.v121.util.ItemNbt1206.remove(stack, "cfFoam");
        } else {
            com.ic2port.fabric.v121.util.ItemNbt1206.putInt(stack, "cfFoam", next);
        }
    }

    public static int getFuel(ItemStack stack) {
        return com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null ? 0 : com.ic2port.fabric.v121.util.Nbt121.getInt(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "fuel");
    }

    public static void addFuel(ItemStack stack, int delta) {
        int next = Math.max(0, Math.min(30_000, getFuel(stack) + delta));
        if (next == 0) {
            com.ic2port.fabric.v121.util.ItemNbt1206.remove(stack, "fuel");
        } else {
            com.ic2port.fabric.v121.util.ItemNbt1206.putInt(stack, "fuel", next);
        }
    }

    private static EquipmentSlot getSlotForType(ArmorCatalog.ArmorType type) {
        switch (type) {
            case HELMET: return EquipmentSlot.HEAD;
            case CHESTPLATE: return EquipmentSlot.CHEST;
            case LEGGINGS: return EquipmentSlot.LEGS;
            case BOOTS: return EquipmentSlot.FEET;
            default: return EquipmentSlot.HEAD;
        }
    }

    public void syncArmorAttributes(ItemStack stack) {
        if (!spec.id().startsWith("nano_") && !spec.id().startsWith("quantum_")) return;
        EquipmentSlot slot = getSlotForType(spec.type());
        net.minecraft.util.Identifier modId = HUD_MODIFIER_IDS.get(slot);
        if (modId == null) return;
        var curComp = stack.get(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS); /* BUG-49 */
        boolean hasOurMod = false;
        if (curComp != null) {
            for (var e : curComp.modifiers()) {
                if (e.modifier().id().equals(modId)) { hasOurMod = true; break; }
            }
        }
        boolean wantMod = charge(stack) > 0L;
        if (hasOurMod == wantMod) return;
        var builder = net.minecraft.component.type.AttributeModifiersComponent.builder();
        if (curComp != null) {
            for (var e : curComp.modifiers()) {
                if (!e.modifier().id().equals(modId)) builder.add(e.attribute(), e.modifier(), e.slot());
            }
        }
        if (!wantMod) {
            var built = builder.build();
            //? if <1.21.5 {
            if (curComp != null && !curComp.showInTooltip()) built = built.withShowInTooltip(false);
            //? }
            stack.set(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS, built);
            return;
        }
        boolean quantum = spec.id().startsWith("quantum_");
        int armorPts = switch (slot) {
            case HEAD -> 3;
            case CHEST -> 8;
            case LEGS -> quantum ? 6 : 5;
            case FEET -> quantum ? 3 : 2;
            default -> 0;
        };
        var modSlot = net.minecraft.component.type.AttributeModifierSlot.forEquipmentSlot(slot);

        if (armorPts > 0) {
            builder.add(EntityAttributes.GENERIC_ARMOR,
                    new EntityAttributeModifier(modId,
                            armorPts, EntityAttributeModifier.Operation.ADD_VALUE), modSlot);
            if (quantum) {
                builder.add(EntityAttributes.GENERIC_ARMOR_TOUGHNESS,
                        new EntityAttributeModifier(modId,
                                2.0, EntityAttributeModifier.Operation.ADD_VALUE), modSlot);
            }
        }
        var built = builder.build();
        //? if <1.21.5 {
        if (curComp != null && !curComp.showInTooltip()) built = built.withShowInTooltip(false);
        //? }
        stack.set(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS, built);
    }

    //? if <1.21.2 {
    @Override
    public net.minecraft.component.type.AttributeModifiersComponent getAttributeModifiers() {
        if (spec.baseProtection() <= 0 && spec.baseToughness() <= 0.0f) {
            return net.minecraft.component.type.AttributeModifiersComponent.DEFAULT;
        }
        return super.getAttributeModifiers();
    }

    @Override
    public int getProtection() {
        return spec.baseProtection();
    }

    @Override
    public float getToughness() {
        return spec.baseToughness();
    }
    //? }

    private boolean usesCustomBar(ItemStack stack) {
        return spec.isElectric() || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)
                || isJetpackAttached(stack);
    }

    @Override
    public boolean isItemBarVisible(ItemStack stack) {
        return usesCustomBar(stack) || super.isItemBarVisible(stack);
    }

    @Override
    public int getItemBarStep(ItemStack stack) {
        if (spec.isElectric() || isAttachedElectricJetpack(stack)) {
            long cap = capacity(stack);
            return (int) Math.min(13, charge(stack) * 13 / Math.max(1, cap));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || (isJetpackAttached(stack) && !isAttachedElectricJetpack(stack))) {
            return Math.min(13, getFuel(stack) * 13 / 30_000);
        }
        if (spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)) {
            return Math.min(13, getCfFoam(stack) * 13 / 2560);
        }
        return super.getItemBarStep(stack);
    }

    @Override
    public int getItemBarColor(ItemStack stack) {
        if (spec.isElectric() || isAttachedElectricJetpack(stack)) return 0x4AA3FF;
        if (spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)) return 0xB8C0C8;
        if (spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || (isJetpackAttached(stack) && !isAttachedElectricJetpack(stack))) return 0xFF9922;
        return super.getItemBarColor(stack);
    }

    //? if <1.21.5 {
    @Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, java.util.List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        addTooltip121_stack(stack, context, tooltip, type);
    }
    //? } else {
    /*@Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent _td, java.util.function.Consumer<Text> _out, net.minecraft.item.tooltip.TooltipType type) {
        java.util.List<Text> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }*/
    //? }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        if (spec.isElectric() || isAttachedElectricJetpack(stack)) {
            long cap = capacity(stack);
            tooltip.add(Text.translatable("tooltip.ic2port.charge", charge(stack), cap));
            tooltip.add(Text.translatable("tooltip.ic2port.tier",
                    isAttachedElectricJetpack(stack) && !spec.isElectric() ? "LV" : spec.tier().label()));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)) {
            tooltip.add(Text.translatable("tooltip.ic2port.cf_foam", getCfFoam(stack), 2560));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT) || (isJetpackAttached(stack) && !isAttachedElectricJetpack(stack))) {
            tooltip.add(Text.translatable("tooltip.ic2port.fuel", getFuel(stack), 30_000));
        }
        if (isJetpackAttached(stack)) {
            tooltip.add(Text.translatable("tooltip.ic2port.jetpack_attached"));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.FLIGHT) || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(stack)) {
            tooltip.add(Text.translatable("message.ic2port.hover_mode",
                    Text.translatable(isHoverMode(stack) ? "message.ic2port.on" : "message.ic2port.off")));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)) {
            tooltip.add(Text.translatable("message.ic2port.nv_mode",
                    Text.translatable(isModeActive(stack) ? "message.ic2port.on" : "message.ic2port.off")));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.JUMP_BOOST)) {
            tooltip.add(Text.translatable("message.ic2port.jump_boost",
                    Text.translatable(isModeActive(stack) ? "message.ic2port.on" : "message.ic2port.off")));
        }
    }

    //? if <1.21.2 {
    @Override
    public boolean canRepair(ItemStack stack, ItemStack ingredient) {
        if (spec.isElectric() || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)
                || spec.hasEffect(ArmorCatalog.Effect.SOLAR_CHARGE)
                || spec.hasEffect(ArmorCatalog.Effect.STATIC_CHARGE)) {
            return false;
        }
        String id = spec.id();
        if (id.startsWith("bronze_")) return ingredient.isOf(ModItems1201.byId("bronze_ingot"));
        if ("alloy_chestplate".equals(id) || "composite_vest".equals(id)) {
            return ingredient.isOf(ModItems1201.byId("advanced_alloy"));
        }
        if (id.startsWith("hazmat_") || id.startsWith("scuba_") || id.startsWith("rubber_")) {
            return ingredient.isOf(ModItems1201.byId("rubber"));
        }
        return false;
    }
    //? }
}
