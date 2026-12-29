package com.ic2port.fabric.v26.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v26.Ic2DamageTypes1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import com.ic2port.fabric.v26.network.PlayerKeyState1201;
import com.ic2port.fabric.v26.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v26.mixin.ServerPlayNetworkHandlerAccessor;
import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

/**
 * IC2 armor & wearable packs: Nano 90% absorption, Quantum 100% + utilities, Hazmat/Rubber Boots
 * chemical/fall immunity, and Jetpack/Batpack/Solar/Static/Nightvision gear.
 */
public final class ElectricArmorItem1201 extends net.minecraft.world.item.Item implements Ic2Packets1201.ModeSwitchableItem {
    private static final ThreadLocal<LivingEntity> REDUCING_TARGET = new ThreadLocal<>();
    private static final ThreadLocal<Integer> ABSORBED_SLOT_MASK = new ThreadLocal<>();
    public static boolean isReducingElectricHit(LivingEntity target) {
        return target != null && REDUCING_TARGET.get() == target;
    }

    public static boolean hasNanoOrQuantumEquipped(LivingEntity target) {
        if (target == null) return false;
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack equipped = target.getItemBySlot(slot);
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
        if (source.is(DamageTypeTags.BYPASSES_ARMOR)) return residual;
        Integer maskObj = ABSORBED_SLOT_MASK.get();
        int absorbedMask = maskObj == null ? 0 : maskObj;
        Set<net.minecraft.resources.Identifier> handledArmorModIds = new java.util.HashSet<>();
        Set<net.minecraft.resources.Identifier> handledToughnessModIds = new java.util.HashSet<>();
        double[] armorStats = {0.0, 0.0, 1.0};
        double[] toughStats = {0.0, 0.0, 1.0};
        int[] nonAbsorbedIndices = new int[4];
        int nonAbsorbedCount = 0;
        EquipmentSlot[] armorSlots = new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        for (int idx = 0; idx < armorSlots.length; idx++) {
            EquipmentSlot slot = armorSlots[idx];
            ItemStack equipped = target.getItemBySlot(slot);
            if (equipped.isEmpty()) continue;
            boolean isNanoOrQuantum = equipped.getItem() instanceof ElectricArmorItem1201 ea
                    && (ea.spec.id().startsWith("nano_") || ea.spec.id().startsWith("quantum_"));
            boolean excluded = (absorbedMask & (1 << slot.ordinal())) != 0 || isNanoOrQuantum;
            if (excluded) {
                equipped.forEachModifier(slot, (attr, mod) -> {
                    if (attr.equals(Attributes.ARMOR)) {
                        handledArmorModIds.add(mod.id());
                    } else if (attr.equals(Attributes.ARMOR_TOUGHNESS)) {
                        handledToughnessModIds.add(mod.id());
                    }
                });
            } else {
                nonAbsorbedIndices[nonAbsorbedCount++] = idx;
                equipped.forEachModifier(slot, (attr, mod) -> {
                    if (attr.equals(Attributes.ARMOR)) {
                        handledArmorModIds.add(mod.id());
                        switch (mod.operation()) {
                            case ADD_VALUE -> armorStats[0] += mod.amount();
                            case ADD_MULTIPLIED_BASE -> armorStats[1] += mod.amount();
                            case ADD_MULTIPLIED_TOTAL -> armorStats[2] *= 1.0 + mod.amount();
                        }
                    } else if (attr.equals(Attributes.ARMOR_TOUGHNESS)) {
                        handledToughnessModIds.add(mod.id());
                        switch (mod.operation()) {
                            case ADD_VALUE -> toughStats[0] += mod.amount();
                            case ADD_MULTIPLIED_BASE -> toughStats[1] += mod.amount();
                            case ADD_MULTIPLIED_TOTAL -> toughStats[2] *= 1.0 + mod.amount();
                        }
                    }
                });
            }
        }
        if (nonAbsorbedCount > 0 && residual > 0.0f && target instanceof Player player
                && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) {
            int dmgAmt = Math.max(1, (int) (residual / 4.0f));
            for (int i = 0; i < nonAbsorbedCount; i++) {
                EquipmentSlot s = armorSlots[nonAbsorbedIndices[i]];
                ItemStack st = player.getItemBySlot(s);
                if (st.isEmpty() || !st.isDamageableItem()) continue;
                net.minecraft.world.item.equipment.Equippable eq = st.get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
                if (eq == null || !eq.damageOnHurt()) continue;
                if (!st.canBeHurtBy(source)) continue;
                boolean hadJetpack = s == EquipmentSlot.CHEST && isJetpackAttached(st);
                boolean wasElectric = hadJetpack && isAttachedElectricJetpack(st);
                long savedEu = wasElectric ? ChargeableItem1201.charge(st) : -1L;
                int savedFuel = hadJetpack && !wasElectric ? getFuel(st) : -1;
                st.hurtAndBreak(dmgAmt, player, s);
                if (hadJetpack && player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
                    salvageAttachedJetpack(player, wasElectric, savedEu, savedFuel);
                }
            }
        }
        float armor = (float) Math.max(0.0, Math.floor(
                computeAttributeWithSlotTotals(target, Attributes.ARMOR,
                        handledArmorModIds, armorStats[0], armorStats[1], armorStats[2])));
        float toughness = (float) Math.max(0.0,
                computeAttributeWithSlotTotals(target, Attributes.ARMOR_TOUGHNESS,
                        handledToughnessModIds, toughStats[0], toughStats[1], toughStats[2]));
        if (armor <= 0.0f && toughness <= 0.0f) return residual;
        return CombatRules.getDamageAfterAbsorb(target, residual, source, armor, toughness);
    }

    private static double computeAttributeWithSlotTotals(LivingEntity target,
            net.minecraft.core.Holder<Attribute> attr,
            Set<net.minecraft.resources.Identifier> handledIds, double slotAdd, double slotMulBase, double slotMulTotal) {
        net.minecraft.world.entity.ai.attributes.AttributeInstance inst = target.getAttribute(attr);
        double base = inst != null ? inst.getBaseValue() : 0.0;
        base += slotAdd;
        double mulBase = slotMulBase;
        double mulTotal = slotMulTotal;
        if (inst != null) {
            for (AttributeModifier mod : inst.getModifiers()) {
                if (handledIds.contains(mod.id())) continue;
                switch (mod.operation()) {
                    case ADD_VALUE -> base += mod.amount();
                    case ADD_MULTIPLIED_BASE -> mulBase += mod.amount();
                    case ADD_MULTIPLIED_TOTAL -> mulTotal *= 1.0 + mod.amount();
                }
            }
        }
        double value = (base + base * mulBase) * mulTotal;
        return attr.value().sanitizeValue(value);
    }

    public static void salvageAttachedJetpack(Player player, boolean electric, long eu, int fuel) {
        net.minecraft.world.item.Item jetpackItem = ModItems1201.byId(electric ? "electric_jetpack" : "jetpack");
        if (jetpackItem == null) return;
        ItemStack salvaged = new ItemStack(jetpackItem);
        if (electric) {
            ChargeableItem1201.setCharge(salvaged, eu);
        } else {
            addFuel(salvaged, fuel);
        }
        if (!player.getInventory().add(salvaged)) {
            com.ic2port.fabric.v26.util.World121.dropItem(player, salvaged, false);
        }
    }
    private static final Map<UUID, StaticPos> LAST_STATIC_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> LAST_PRE_ABSORB_DAMAGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Double> LAST_PLAYER_Y = new ConcurrentHashMap<>();
    private static final Map<UUID, Vec3> LAST_SWIM_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> LAST_ON_GROUND = new ConcurrentHashMap<>();
    private static final Set<UUID> NV_GRANTED = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> BLIND_GRANTED = ConcurrentHashMap.newKeySet();

    private record StaticPos(ResourceKey<Level> dim, double x, double z) { }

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

    private static void cleanupArmorVisionEffects(Player player) {
        if (player == null) return;
        UUID id = player.getUUID();
        if (NV_GRANTED.remove(id)) {
            MobEffectInstance nv = player.getEffect(MobEffects.NIGHT_VISION);
            if (nv != null && nv.getDuration() <= 300) {
                player.removeEffect(MobEffects.NIGHT_VISION);
            }
        }
        if (BLIND_GRANTED.remove(id)) {
            MobEffectInstance blind = player.getEffect(MobEffects.BLINDNESS);
            if (blind != null && blind.getDuration() <= 100) {
                player.removeEffect(MobEffects.BLINDNESS);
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
    private static final Map<EquipmentSlot, net.minecraft.resources.Identifier> HUD_MODIFIER_IDS = Map.of(
            EquipmentSlot.HEAD, net.minecraft.resources.Identifier.fromNamespaceAndPath("ic2port", "armor_head"),
            EquipmentSlot.CHEST, net.minecraft.resources.Identifier.fromNamespaceAndPath("ic2port", "armor_chest"),
            EquipmentSlot.LEGS, net.minecraft.resources.Identifier.fromNamespaceAndPath("ic2port", "armor_legs"),
            EquipmentSlot.FEET, net.minecraft.resources.Identifier.fromNamespaceAndPath("ic2port", "armor_feet"));

    private final ArmorCatalog.ArmorSpec spec;

    /*private static Settings applyArmorSettings1212(Settings settings, ArmorMaterial material, EquipmentType type, ArmorCatalog.ArmorSpec spec) {
        Settings out = material.applySettings(settings, type);
        if (spec.baseProtection() <= 0 && spec.baseToughness() <= 0.0f) {
            out = out.attributeModifiers(net.minecraft.component.type.AttributeModifiersComponent.DEFAULT);
        }
        return out;
    }

    public ElectricArmorItem1201(Settings settings, ArmorMaterial material, EquipmentType type, ArmorCatalog.ArmorSpec spec) {
        super(applyArmorSettings1212(settings, material, type, spec));
        this.spec = spec;
    }*/
    private static Properties applyArmorSettings1215(Properties settings, ArmorMaterial material, ArmorType type, ArmorCatalog.ArmorSpec spec) {
        Properties out;
        if (material.durability() > 0 && material.enchantmentValue() > 0) {
            out = settings.humanoidArmor(material, type);
        } else {
            out = (material.durability() > 0
                    ? settings.durability(type.getDurability(material.durability()))
                    : settings.stacksTo(1))
                    .attributes(material.createAttributes(type))
                    .component(net.minecraft.core.component.DataComponents.EQUIPPABLE,
                            net.minecraft.world.item.equipment.Equippable.builder(type.getSlot())
                                    .setEquipSound(material.equipSound())
                                    .setAsset(material.assetId())
                                    .build());
            if (material.durability() > 0 && material.repairIngredient() != null) {
                out = out.repairable(material.repairIngredient());
            }
            if (material.enchantmentValue() > 0) {
                out = out.enchantable(material.enchantmentValue());
            }
        }
        if (spec.baseProtection() <= 0 && spec.baseToughness() <= 0.0f) {
            out = out.attributes(net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
        }
        return out;
    }

    public ElectricArmorItem1201(Properties settings, ArmorMaterial material, ArmorType type, ArmorCatalog.ArmorSpec spec) {
        super(applyArmorSettings1215(settings, material, type, spec));
        this.spec = spec;
    }

    public ArmorCatalog.ArmorSpec spec() { return spec; }

    public static long charge(ItemStack stack) {
        return com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null ? 0 : Math.max(0L, Math.min(capacity(stack), com.ic2port.fabric.v26.util.Nbt121.getLong(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        long clamped = Math.max(0L, Math.min(amount, capacity(stack)));
        if (clamped == 0L) {
            com.ic2port.fabric.v26.util.ItemNbt1206.remove(stack, "charge");
        } else {
            com.ic2port.fabric.v26.util.ItemNbt1206.putLong(stack, "charge", clamped);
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
            return com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "nvActive");
        }
        return com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null || !com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("modeDisabled")
                || !com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "modeDisabled");
    }

    public boolean hasToggleableMode(ItemStack stack) {
        return spec.hasEffect(ArmorCatalog.Effect.FLIGHT) || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(stack)
                || spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)
                || spec.hasEffect(ArmorCatalog.Effect.SPEED)
                || spec.hasEffect(ArmorCatalog.Effect.JUMP_BOOST);
    }

    public static boolean isAttachedElectricJetpack(ItemStack stack) {
        if (stack.isEmpty() || com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null || !com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "jetpackAttached")) return false;
        return com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "jetpackElectric");
    }

    public static boolean isHoverMode(ItemStack stack) {
        return com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "hoverMode");
    }

    public static void setHoverMode(ItemStack stack, boolean active) {
        if (!active) {
            com.ic2port.fabric.v26.util.ItemNbt1206.remove(stack, "hoverMode");
        } else {
            com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "hoverMode", true);
        }
    }

    public static void toggleHoverMode(ItemStack stack) {
        setHoverMode(stack, !isHoverMode(stack));
    }

    public static void toggleHoverModeMessage(ServerPlayer player, ItemStack stack) {
        toggleHoverMode(stack);
        if (player != null) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.hover_mode",
                    Component.translatable(isHoverMode(stack) ? "message.ic2port.on" : "message.ic2port.off")));
        }
    }

    public static boolean hasChargedQuantumSuit(Player player) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack st = player.getItemBySlot(slot);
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
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    public static double jetpackCeiling(Level world, String id) {
        int topY = world == null ? 320 : world.getMaxY() + 1;
        if ("jetpack".equals(id) || "advanced_electric_jetpack".equals(id) || "jetpack_electric_advanced".equals(id)) return topY;
        if ("electric_jetpack".equals(id) || (id != null && !id.startsWith("nano_") && !id.startsWith("quantum_"))) {
            return topY / 1.28;
        }
        return topY / 0.9;
    }

    public static boolean isJetpackAttached(ItemStack stack) {
        return com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "jetpackAttached");
    }

    public static void setJetpackAttached(ItemStack stack, boolean attached) {
        com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "jetpackAttached", attached);
    }

    public static boolean shouldBlindNightVision(Level world, BlockPos pos) {
        return world != null && ((world.dimensionType().hasSkyLight()
                && world.isBrightOutside() && world.getBrightness(LightLayer.SKY, pos) >= 13 && world.canSeeSky(pos))
                || world.getBrightness(LightLayer.BLOCK, pos) > 8);
    }

    @Override public void toggleItemMode(ServerPlayer player, ItemStack stack) {
        if (spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION) && (player.isShiftKeyDown()
                || !(spec.hasEffect(ArmorCatalog.Effect.FLIGHT) || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(stack)))) {
            boolean next = !isModeActive(stack);
            com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "nvActive", next);
            if (!next) {
                com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "nvApplied", false);
                cleanupArmorVisionEffects(player);
            }
            player.sendOverlayMessage(Component.translatable("message.ic2port.nv_mode",
                    Component.translatable(next ? "message.ic2port.on" : "message.ic2port.off")));
            return;
        }
        if (spec.hasEffect(ArmorCatalog.Effect.FLIGHT) || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(stack)) {
            toggleHoverMode(stack);
            player.sendOverlayMessage(Component.translatable("message.ic2port.hover_mode",
                    Component.translatable(isHoverMode(stack) ? "message.ic2port.on" : "message.ic2port.off")));
            return;
        }
        if (spec.hasEffect(ArmorCatalog.Effect.JUMP_BOOST) || spec.hasEffect(ArmorCatalog.Effect.SPEED)) {
            boolean next = !isModeActive(stack);
            com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "modeDisabled", !next);
            player.sendOverlayMessage(Component.translatable("message.ic2port.item_mode", stack.getHoverName(),
                    Component.translatable(next ? "message.ic2port.on" : "message.ic2port.off")));
        }
    }

    private static boolean isFullyBlockedByShield(Player player, DamageSource source, float amount) {
        ItemStack blocking = player.getItemBlockingWith();
        if (blocking == null || blocking.isEmpty()) return false;
        net.minecraft.world.item.component.BlocksAttacks ba = blocking.get(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS);
        if (ba == null) return false;
        if (ba.bypassedBy().isPresent() && ba.bypassedBy().get().contains(source.typeHolder())) return false;
        if (source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow && arrow.getPierceLevel() > 0) {
            return false;
        }
        double angle;
        Vec3 pos = source.getSourcePosition();
        if (pos != null) {
            Vec3 rot = player.calculateViewVector(0.0F, player.getYHeadRot());
            Vec3 delta = pos.subtract(com.ic2port.fabric.v26.util.World121.entityPos(player));
            Vec3 flat = new Vec3(delta.x, 0.0, delta.z);
            angle = flat.lengthSqr() < 1.0e-8 ? Math.PI : Math.acos(Math.max(-1.0, Math.min(1.0, flat.normalize().dot(rot))));
        } else {
            angle = Math.PI;
        }
        //? if <26.4 {
        return ba.resolveBlockedDamage(source, amount, angle) >= amount;
        //? } else {
        /*return ba.resolveBlockedDamage(source, amount, angle).orElse(0.0f) >= amount;*///? }
    }

    /** Fabric ALLOW_DAMAGE callback: returns {@code false} to cancel absorbed damage, {@code true} to allow. */
    public static boolean absorbHit(LivingEntity entity, DamageSource source, float amount) {
        if (REDUCING_TARGET.get() == entity) return true;
        if (!(entity instanceof Player player) || amount <= 0 || player.isCreative() || player.isSpectator()) {
            return true;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }

        // Fall damage negation via boots (Quantum, Nano, Rubber, Hazmat)
        if (source.is(DamageTypeTags.IS_FALL)) {
            ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
            if (boots.getItem() instanceof ElectricArmorItem1201 armor
                    && armor.spec.hasEffect(ArmorCatalog.Effect.FALL_DAMAGE_NEGATION)) {
                String bootId = armor.spec.id();
                if ("quantum_boots".equals(bootId)) {
                    if (amount <= 7.0f && charge(boots) > 0L) {
                        com.ic2port.fabric.v26.util.World121.setInvuln(player, 20);
                        return false;
                    }
                    float fallEuBasis = (com.ic2port.fabric.v26.util.World121.entityWorld(player) instanceof net.minecraft.server.level.ServerLevel sw)
                            ? net.minecraft.world.damagesource.CombatRules.getDamageAfterMagicAbsorb(amount, net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageProtection(sw, player, source))
                            : amount;
                    long cost = Math.max(100L, (long) (fallEuBasis * 100.0f));
                    if (consume(boots, cost)) {
                        com.ic2port.fabric.v26.util.World121.setInvuln(player, 20);
                        return false;
                    }
                } else if ("nano_boots".equals(bootId)) {
                    float fallEuBasis = (com.ic2port.fabric.v26.util.World121.entityWorld(player) instanceof net.minecraft.server.level.ServerLevel sw)
                            ? net.minecraft.world.damagesource.CombatRules.getDamageAfterMagicAbsorb(amount, net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageProtection(sw, player, source))
                            : amount;
                    long cost = Math.max(100L, (long) (fallEuBasis * 120.0f));
                    if (consume(boots, cost)) {
                        if (amount <= 5.0f) {
                            com.ic2port.fabric.v26.util.World121.setInvuln(player, 20);
                            return false;
                        }
                        applyReducedDamage(player, source, amount * 0.125f);
                        return false;
                    }
                } else if ("rubber_boots".equals(bootId)) {
                    int wear = Math.max(1, Math.round(amount * 0.5f));
                    boots.hurtAndBreak(wear, player, EquipmentSlot.FEET);
                    if (amount < 8.0f) {
                        com.ic2port.fabric.v26.util.World121.setInvuln(player, 20);
                        return false;
                    }
                    applyReducedDamage(player, source, amount * 0.125f);
                    return false;
                } else {
                    int wear = (int) Math.max(1, Math.ceil(amount));
                    boots.hurtAndBreak(wear, player, EquipmentSlot.FEET);
                    if (amount <= 5.0f) {
                        com.ic2port.fabric.v26.util.World121.setInvuln(player, 20);
                        return false;
                    }
                    applyReducedDamage(player, source, amount * 0.125f);
                    return false;
                }
            }
        }

        // Fire immunity via Electric Boat, Quantum Chestplate, or full Hazmat set (0 durability loss on Hazmat; 0 EU on Quantum extinguish)
        if (source.is(DamageTypeTags.IS_FIRE)) {
            if (player.getVehicle() instanceof Ic2BoatEntity1201 boat
                    && Ic2BoatEntity1201.KIND_ELECTRIC.equals(boat.boatKind())
                    && boat.isInLava()
                    && !boat.isEyeInFluid(net.minecraft.tags.FluidTags.LAVA)
                    && !boat.isUnderWater()
                    && (source.is(DamageTypes.LAVA) || source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.IN_FIRE))) {
                player.clearFire();
                return false;
            }
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            boolean quantumChest = chest.getItem() instanceof ElectricArmorItem1201 armor
                    && armor.spec.isElectric() && armor.spec.hasEffect(ArmorCatalog.Effect.FIRE_IMMUNITY)
                    && charge(chest) > 0L
                    && !source.is(DamageTypes.LAVA);
            boolean hazmat = RadiationStatusEffect1201.hasFullHazmatOnly(player);
            if (quantumChest || hazmat) {
                player.clearFire();
                return false;
            }
        }

        // Hazmat Suit suffocation (in_wall) immunity with 0 durability loss
        if (source.is(DamageTypes.IN_WALL)
                && RadiationStatusEffect1201.hasFullHazmatOnly(player)) {
            return false;
        }

        if (isFullyBlockedByShield(player, source, amount)) {
            return true;
        }

        boolean bypassesArmor = source.is(DamageTypeTags.BYPASSES_ARMOR);
        if (bypassesArmor) {
            return true;
        }
        boolean bypassCooldown = source.is(DamageTypeTags.BYPASSES_COOLDOWN);
        boolean inIFrame = !bypassCooldown && com.ic2port.fabric.v26.util.World121.getInvuln(player) > 10;
        if (!inIFrame) {
            LAST_PRE_ABSORB_DAMAGE.remove(player.getUUID());
        }
        float prevPreAbsorb = inIFrame ? LAST_PRE_ABSORB_DAMAGE.getOrDefault(player.getUUID(), 0.0f) : 0.0f;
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
            ItemStack stack = player.getItemBySlot(slot);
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
            float euBasis = (com.ic2port.fabric.v26.util.World121.entityWorld(player) instanceof net.minecraft.server.level.ServerLevel sw)
                    ? net.minecraft.world.damagesource.CombatRules.getDamageAfterMagicAbsorb(effectiveAmount, net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageProtection(sw, player, source))
                    : effectiveAmount;
            float pieceAbsorbed = (float) (euBasis * pieceRatio);
            long cost = Math.max(100L, (long) Math.ceil(pieceAbsorbed * (isNano ? 1600.0 : 1000.0)));
            if (charge(stack) >= cost && consume(stack, cost)) {
                absorption += pieceRatio;
                absorbedMask |= (1 << slot.ordinal());
            }
        }
        if (absorption > 0.0) {
            if (!source.is(DamageTypes.THORNS) && source.getDirectEntity() == source.getEntity() && source.getEntity() instanceof LivingEntity attacker) {
                ItemStack weapon = attacker.getMainHandItem();
                if (weapon.getItem() instanceof NanoSaberItem1201 saber && NanoSaberItem1201.isActive(weapon)) {
                    saber.hurtEnemy(weapon, player, attacker);
                }
            }
            if (!bypassCooldown) {
                LAST_PRE_ABSORB_DAMAGE.put(player.getUUID(), Math.max(prevPreAbsorb, amount));
            }
            float residual = effectiveAmount * (float) Math.max(0.0, 1.0 - absorption);
            if (residual >= 0.05f) {
                int savedRegen = com.ic2port.fabric.v26.util.World121.getInvuln(player);
                if (inIFrame) com.ic2port.fabric.v26.util.World121.setInvuln(player, 0);
                applyReducedDamage(player, source, residual, absorbedMask | electricMask);
                if (inIFrame) com.ic2port.fabric.v26.util.World121.setInvuln(player, savedRegen);
            } else if (!inIFrame) {
                com.ic2port.fabric.v26.util.World121.setInvuln(player, 20);
                player.hurtTime = 10;
            }
            return false;
        }
        if (inIFrame && prevPreAbsorb > 0.0f) {
            LAST_PRE_ABSORB_DAMAGE.put(player.getUUID(), amount);
            int savedRegen = com.ic2port.fabric.v26.util.World121.getInvuln(player);
            com.ic2port.fabric.v26.util.World121.setInvuln(player, 0);
            applyReducedDamage(player, source, effectiveAmount, 0);
            com.ic2port.fabric.v26.util.World121.setInvuln(player, savedRegen);
            return false;
        }
        return true;
    }

    private static void applyReducedDamage(Player player, DamageSource source, float residual) {
        applyReducedDamage(player, source, residual, 0);
    }

    private static void applyReducedDamage(Player player, DamageSource source, float residual, int absorbedMask) {
        LivingEntity prev = REDUCING_TARGET.get();
        Integer prevMask = ABSORBED_SLOT_MASK.get();
        REDUCING_TARGET.set(player);
        ABSORBED_SLOT_MASK.set(absorbedMask);
        try {
            com.ic2port.fabric.v26.util.Damage121.damage(player, com.ic2port.fabric.v26.util.World121.entityWorld(player), source, residual);
        } finally {
            if (prev == null) REDUCING_TARGET.remove();
            else REDUCING_TARGET.set(prev);
            if (prevMask == null) ABSORBED_SLOT_MASK.remove();
            else ABSORBED_SLOT_MASK.set(prevMask);
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel world, Entity entity, EquipmentSlot slot) {
        tickArmorItem121(stack, world, entity);
    }

    private void tickArmorItem121(ItemStack stack, Level world, Entity entity) {
        if (world.isClientSide() || !(entity instanceof Player player)) return;
        EquipmentSlot equipSlot = getSlotForType(spec.type());
        if (player.getItemBySlot(equipSlot) != stack) {
            if (spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)
                    && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "nvApplied")) {
                com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "nvApplied", false);
                ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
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
    public static void tickPlayerArmorServer(ServerPlayer player) {
        if (!player.isAlive()) return; /* LOW-ARMOR */
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!(head.getItem() instanceof ElectricArmorItem1201 ha
                && ha.spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)
                && charge(head) > 0L && isModeActive(head))) {
            cleanupArmorVisionEffects(player);
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.isEmpty() && !(chest.getItem() instanceof ElectricArmorItem1201) && isJetpackAttached(chest)) {
            tickJetpackServer(com.ic2port.fabric.v26.util.World121.entityWorld(player), player, chest,
                    effectiveJetpackId(chest),
                    isAttachedElectricJetpack(chest));
        } else if (chest.isEmpty() || !(chest.getItem() instanceof ElectricArmorItem1201 ca
                && (ca.spec.hasEffect(ArmorCatalog.Effect.FLIGHT)
                || ca.spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(chest)))) {
            LAST_ON_GROUND.put(player.getUUID(), player.onGround());
        }
    }

    private static void tickJetpackServer(Level world, Player player, ItemStack stack, String id, boolean hasElectricPool) {
        boolean jumping = player instanceof ServerPlayer sp && PlayerKeyState1201.isJumpDown(sp);
        boolean hover = isHoverMode(stack);
        if (!(player.isCreative() || player.isSpectator() || player.isPassenger() || player.isFallFlying() || player.isSwimming() || player.onClimbable() || player.isAutoSpinAttack())) {
            Boolean prevOnGroundObj = LAST_ON_GROUND.put(player.getUUID(), player.onGround());
            boolean wasOnGround = prevOnGroundObj == null || prevOnGroundObj;
            if (hover && !wasOnGround && player.onGround() && !jumping) {
                setHoverMode(stack, false);
                hover = false;
            }
        }
        if (!canUseJetpack(stack)) return;
        if (player.isCreative() || player.isSpectator() || player.isPassenger() || player.isFallFlying()
                || player.isSwimming() || player.onClimbable() || player.isAutoSpinAttack()) return;
        boolean boostKey = player instanceof ServerPlayer sp && PlayerKeyState1201.isBoostDown(sp);
        double ceiling = jetpackCeiling(world, id);
        boolean belowCeiling = player.getY() < ceiling;
        long stored = charge(stack);
        boolean electricUse = hasElectricPool && stored >= 7L;
        boolean inFluidOrClimb = player.isInWater() || player.isInLava() || player.onClimbable();
        boolean activeFlight = false;
        if (jumping && belowCeiling) {
            player.fallDistance = 0;
            activeFlight = true;
            long thrustCost = (boostKey && electricUse && stored >= 12L) ? 12L : 7L;
            if (electricUse) consume(stack, thrustCost);
            else addFuel(stack, -1);
            if (world instanceof ServerLevel sw && player.tickCount % 2 == 0) {
                var particle = !electricUse ? ParticleTypes.FLAME : ParticleTypes.CLOUD;
                sw.sendParticles(particle, player.getX(), player.getY() + 0.2, player.getZ(),
                        2, 0.15, 0.05, 0.15, 0.02);
            }
        } else if (!belowCeiling && jumping && !player.onGround()) {
            Vec3 vel = player.getDeltaMovement();
            player.setDeltaMovement(vel.x, Math.min(0.0, vel.y), vel.z);
            com.ic2port.fabric.v26.util.World121.markVelocityDirty(player);
            player.fallDistance = 0;
            activeFlight = true;
            if (electricUse) consume(stack, 7L);
            else addFuel(stack, -1);
        } else if (hover && !player.onGround() && !inFluidOrClimb) {
            player.fallDistance = 0;
            activeFlight = true;
            if (electricUse) consume(stack, 7L);
            else addFuel(stack, -1);
        }
        if (activeFlight && player instanceof ServerPlayer sp && sp.connection != null) {
            ((ServerPlayNetworkHandlerAccessor) sp.connection).ic2port$setFloatingTicks(0);
        }
    }

    private void applyPieceEffects(Level world, Player player, ItemStack stack) {
        if (player.isSpectator()) return;
        long stored = charge(stack);
        boolean jumping = player instanceof ServerPlayer sp && PlayerKeyState1201.isJumpDown(sp);
        boolean boostKey = player instanceof ServerPlayer sp && PlayerKeyState1201.isBoostDown(sp);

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
        if (spec.hasEffect(ArmorCatalog.Effect.SOLAR_CHARGE) && world.dimensionType().hasSkyLight()
                && world.isBrightOutside()
                && !(world.isRaining() && world.getBiome(player.blockPosition()).value().getPrecipitationAt(player.blockPosition(), world.getSeaLevel()) != net.minecraft.world.level.biome.Biome.Precipitation.NONE)
                && world.canSeeSky(player.blockPosition().above())) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (ChargeableItem1201.capacityOf(chest) > 0) {
                int gen = Math.max(0, (int) Math.round(
                        Ic2Config1201.get().solarFactor() * Ic2Config1201.get().globalEuGenerationFactor()));
                if (gen > 0) ChargeableItem1201.insert(chest, gen);
            }
        }

        // Static Boots: recharges worn pack only while walking on ground (1 EU per 5 blocks)
        if (spec.hasEffect(ArmorCatalog.Effect.STATIC_CHARGE)) {
            StaticPos prev = LAST_STATIC_POS.put(player.getUUID(),
                    new StaticPos(world.dimension(), player.getX(), player.getZ()));
            if (prev != null && prev.dim().equals(world.dimension())
                    && player.onGround() && !player.isPassenger() && !player.isInWater()) {
                double dx = player.getX() - prev.x();
                double dz = player.getZ() - prev.z();
                double step = Math.hypot(dx, dz);
                if (step > 0.01 && step < 4.0) {
                    double prevDist = com.ic2port.fabric.v26.util.ItemNbt1206.getDouble(stack, "staticDist"); if (!Double.isFinite(prevDist) || prevDist < 0.0) prevDist = 0.0; if (prevDist > 1000.0) prevDist = 1000.0; double dist = prevDist + step;
                    if (dist >= 5.0) {
                        int gain = (int) (dist / 5.0);
                        dist -= gain * 5.0;
                        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
                        if (ChargeableItem1201.capacityOf(chest) > 0) {
                            ChargeableItem1201.insert(chest, gain);
                        }
                    }
                    com.ic2port.fabric.v26.util.ItemNbt1206.putDouble(stack, "staticDist", dist);
                }
            }
        }

        // Pack charging: charges held items + worn electric armor slots respecting voltage tier & pack transfer limit
        if (spec.hasEffect(ArmorCatalog.Effect.PACK_CHARGE) && stored > 0) {
            long transferLimit = packTransferRate(spec);
            ItemStack[] targets = new ItemStack[]{
                    player.getMainHandItem(), player.getOffhandItem(),
                    player.getItemBySlot(EquipmentSlot.HEAD),
                    player.getItemBySlot(EquipmentSlot.LEGS),
                    player.getItemBySlot(EquipmentSlot.FEET)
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
            Vec3 prevSwimPos = LAST_SWIM_POS.put(player.getUUID(), com.ic2port.fabric.v26.util.World121.entityPos(player));
            double movedHoriz = prevSwimPos == null ? 0.0
                    : Math.hypot(player.getX() - prevSwimPos.x, player.getZ() - prevSwimPos.z);
            if (isModeActive(stack) && stored >= 50L) {
                if (player.onGround() && !player.isInWater()
                        && (player.isSprinting() || (!Ic2Config1201.get().quantumSpeedOnSprint() && boostKey))) {
                    boolean superSprint = boostKey && stored >= 100L;
                    player.addEffect(new MobEffectInstance(MobEffects.SPEED, 6, superSprint ? 4 : 3, false, false, false));
                    consume(stack, superSprint ? 100L : 50L);
                } else if (player.isInWater() && (player.isSwimming() || jumping
                        || Math.abs(player.zza) > 0.01f || movedHoriz > 0.015)) {
                    player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 10, 0, false, false, false));
                    consume(stack, 50L);
                }
            }
        }

        // Per-tick Quantum Boots active Boost+Jump (no passive Jump Boost III indoors!)
        if (spec.hasEffect(ArmorCatalog.Effect.JUMP_BOOST)) {
            Double prevY = LAST_PLAYER_Y.put(player.getUUID(), player.getY());
            boolean rising = prevY != null && player.getY() > prevY + 0.15;
            if (stored >= 200L && isModeActive(stack)) {
                if (boostKey && player.onGround()) {
                    player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 6, 4, false, false, false));
                    com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "jumpCharged", true);
                } else if (player.onGround() && !boostKey && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "jumpCharged")) {
                    com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "jumpCharged", false);
                } else if (!player.onGround() && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "jumpCharged")
                        && (jumping || rising)) {
                    consume(stack, 200L);
                    com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "jumpCharged", false);
                }
            }
        }

        // Per-tick Quantum Helmet poison/wither/radiation cure, air refill & auto-feed
        if ("quantum_helmet".equals(spec.id()) && stored > 0) {
            if (player.hasEffect(MobEffects.POISON) && consume(stack, 10_000L)) {
                player.removeEffect(MobEffects.POISON);
            }
            if (player.hasEffect(RadiationStatusEffect1201.RADIATION)
                    && consume(stack, 10_000L)) {
                player.removeEffect(RadiationStatusEffect1201.RADIATION);
            }
            if (player.hasEffect(MobEffects.WITHER) && consume(stack, 25_000L)) {
                player.removeEffect(MobEffects.WITHER);
            }
            if (player.getAirSupply() < 100 && consume(stack, 1_000L)) {
                player.setAirSupply(player.getMaxAirSupply());
            }
            if (player.getFoodData().getFoodLevel() <= 18 && charge(stack) >= 500L) {
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack invStack = player.getInventory().getItem(i);
                    if (invStack.is(ModItems1201.byId("filled_tin_can"))) {
                        if (!player.isCreative()) {
                            invStack.shrink(1);
                            ItemStack empty = new ItemStack(ModItems1201.byId("tin_can"));
                            if (!player.getInventory().add(empty)) com.ic2port.fabric.v26.util.World121.dropItem(player, empty, false);
                        }
                        player.getFoodData().eat(2, 0.6f);
                        consume(stack, 500L);
                        break;
                    }
                }
            }
        }

        // Hazmat/Scuba Helmet compressed air cell refill & full Hazmat poison cure
        if (("hazmat_helmet".equals(spec.id()) || "scuba_helmet".equals(spec.id()))) {
            if (player.getAirSupply() < 100) {
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack invStack = player.getInventory().getItem(i);
                    boolean isLegacyAir = invStack.is(ModItems1201.byId("compressed_air_cell"));
                    boolean isAirCell = invStack.is(ModItems1201.byId("air_cell"));
                    boolean isUniversalAir = false;
                    if (FluidCellItem1201.isUniversalCell(invStack)) {
                        var fv = FluidCellItem1201.fluid(invStack);
                        isUniversalAir = !fv.isBlank()
                                && FluidCellItem1201.amountMb(invStack) >= 1000
                                && "ic2port:air".equals(
                                        BuiltInRegistries.FLUID.getKey(fv.getFluid()).toString());
                    }
                    if (isLegacyAir || isAirCell || isUniversalAir) {
                        if (!player.isCreative()) {
                            if (isUniversalAir) {
                                ItemStack emptyCell = invStack.copyWithCount(1);
                                invStack.shrink(1);
                                FluidCellItem1201.clearFluid(emptyCell);
                                if (!player.getInventory().add(emptyCell)) com.ic2port.fabric.v26.util.World121.dropItem(player, emptyCell, false);
                            } else {
                                invStack.shrink(1);
                                ItemStack empty = new ItemStack(ModItems1201.byId("empty_cell"));
                                if (!player.getInventory().add(empty)) com.ic2port.fabric.v26.util.World121.dropItem(player, empty, false);
                            }
                        }
                        player.setAirSupply(player.getMaxAirSupply());
                        break;
                    }
                }
            }
            if (player.hasEffect(MobEffects.POISON)
                    && RadiationStatusEffect1201.hasFullHazmatOnly(player)) {
                player.removeEffect(MobEffects.POISON);
            }
        }

        // Night vision (1 EU/t while active; refresh at 300 ticks to avoid vanilla flicker; blind Nano & Goggles on bright light > 8; Quantum Helmet compensates)
        if (spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)) {
            if (stored > 0 && isModeActive(stack)) {
                boolean blinds = !"quantum_helmet".equals(spec.id()) && shouldBlindNightVision(world, player.blockPosition().above());
                if (blinds) {
                    if (NV_GRANTED.remove(player.getUUID())) {
                        MobEffectInstance nv = player.getEffect(MobEffects.NIGHT_VISION);
                        if (nv != null && nv.getDuration() <= 300) {
                            player.removeEffect(MobEffects.NIGHT_VISION);
                        }
                    }
                    BLIND_GRANTED.add(player.getUUID());
                    com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "nvApplied", false);
                    if (player.tickCount % 10 == 0) {
                        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0, false, false));
                    }
                } else {
                    if (BLIND_GRANTED.remove(player.getUUID())) {
                        MobEffectInstance blind = player.getEffect(MobEffects.BLINDNESS);
                        if (blind != null && blind.getDuration() <= 100) {
                            player.removeEffect(MobEffects.BLINDNESS);
                        }
                    }
                    if (player.tickCount % 10 == 0 || !player.hasEffect(MobEffects.NIGHT_VISION)) {
                        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, false, false));
                    }
                    NV_GRANTED.add(player.getUUID());
                    com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "nvApplied", true);
                }
                consume(stack, 1L);
            } else {
                cleanupArmorVisionEffects(player);
                if (com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "nvApplied")) {
                    com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "nvApplied", false);
                }
            }
        }

        // Extinguish fire (charged electric armor with FIRE_IMMUNITY or full Hazmat Suit, 0 EU)
        if (spec.hasEffect(ArmorCatalog.Effect.FIRE_IMMUNITY)
                && ((spec.isElectric() && stored > 0L)
                || (!spec.isElectric() && RadiationStatusEffect1201.hasFullHazmatOnly(player)))
                && player.isOnFire()) {
            player.clearFire();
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
        return com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null ? 0 : com.ic2port.fabric.v26.util.Nbt121.getInt(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "cfFoam");
    }

    public static void addCfFoam(ItemStack stack, int delta) {
        int next = Math.max(0, Math.min(2560, getCfFoam(stack) + delta));
        if (next == 0) {
            com.ic2port.fabric.v26.util.ItemNbt1206.remove(stack, "cfFoam");
        } else {
            com.ic2port.fabric.v26.util.ItemNbt1206.putInt(stack, "cfFoam", next);
        }
    }

    public static int getFuel(ItemStack stack) {
        return com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null ? 0 : com.ic2port.fabric.v26.util.Nbt121.getInt(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "fuel");
    }

    public static void addFuel(ItemStack stack, int delta) {
        int next = Math.max(0, Math.min(30_000, getFuel(stack) + delta));
        if (next == 0) {
            com.ic2port.fabric.v26.util.ItemNbt1206.remove(stack, "fuel");
        } else {
            com.ic2port.fabric.v26.util.ItemNbt1206.putInt(stack, "fuel", next);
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
        net.minecraft.resources.Identifier modId = HUD_MODIFIER_IDS.get(slot);
        if (modId == null) return;
        var curComp = stack.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS); /* BUG-49 */
        boolean hasOurMod = false;
        if (curComp != null) {
            for (var e : curComp.modifiers()) {
                if (e.modifier().id().equals(modId)) { hasOurMod = true; break; }
            }
        }
        boolean wantMod = charge(stack) > 0L;
        if (hasOurMod == wantMod) return;
        var builder = net.minecraft.world.item.component.ItemAttributeModifiers.builder();
        if (curComp != null) {
            for (var e : curComp.modifiers()) {
                if (!e.modifier().id().equals(modId)) builder.add(e.attribute(), e.modifier(), e.slot());
            }
        }
        if (!wantMod) {
            stack.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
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
        var modSlot = net.minecraft.world.entity.EquipmentSlotGroup.bySlot(slot);

        if (armorPts > 0) {
            builder.add(Attributes.ARMOR,
                    new AttributeModifier(modId,
                            armorPts, AttributeModifier.Operation.ADD_VALUE), modSlot);
            if (quantum) {
                builder.add(Attributes.ARMOR_TOUGHNESS,
                        new AttributeModifier(modId,
                                2.0, AttributeModifier.Operation.ADD_VALUE), modSlot);
            }
        }
        stack.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
    }


    private boolean usesCustomBar(ItemStack stack) {
        return spec.isElectric() || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)
                || isJetpackAttached(stack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return usesCustomBar(stack) || super.isBarVisible(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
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
        return super.getBarWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        if (spec.isElectric() || isAttachedElectricJetpack(stack)) return 0x4AA3FF;
        if (spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)) return 0xB8C0C8;
        if (spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || (isJetpackAttached(stack) && !isAttachedElectricJetpack(stack))) return 0xFF9922;
        return super.getBarColor(stack);
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        if (spec.isElectric() || isAttachedElectricJetpack(stack)) {
            long cap = capacity(stack);
            tooltip.add(Component.translatable("tooltip.ic2port.charge", charge(stack), cap));
            tooltip.add(Component.translatable("tooltip.ic2port.tier",
                    isAttachedElectricJetpack(stack) && !spec.isElectric() ? "LV" : spec.tier().label()));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)) {
            tooltip.add(Component.translatable("tooltip.ic2port.cf_foam", getCfFoam(stack), 2560));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT) || (isJetpackAttached(stack) && !isAttachedElectricJetpack(stack))) {
            tooltip.add(Component.translatable("tooltip.ic2port.fuel", getFuel(stack), 30_000));
        }
        if (isJetpackAttached(stack)) {
            tooltip.add(Component.translatable("tooltip.ic2port.jetpack_attached"));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.FLIGHT) || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(stack)) {
            tooltip.add(Component.translatable("message.ic2port.hover_mode",
                    Component.translatable(isHoverMode(stack) ? "message.ic2port.on" : "message.ic2port.off")));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)) {
            tooltip.add(Component.translatable("message.ic2port.nv_mode",
                    Component.translatable(isModeActive(stack) ? "message.ic2port.on" : "message.ic2port.off")));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.JUMP_BOOST)) {
            tooltip.add(Component.translatable("message.ic2port.jump_boost",
                    Component.translatable(isModeActive(stack) ? "message.ic2port.on" : "message.ic2port.off")));
        }
    }

}
