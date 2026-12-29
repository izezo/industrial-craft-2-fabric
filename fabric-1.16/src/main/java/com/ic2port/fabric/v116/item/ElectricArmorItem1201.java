package com.ic2port.fabric.v116.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v116.Ic2DamageTypes1201;
import com.ic2port.fabric.v116.ModItems1201;
import com.ic2port.fabric.v116.config.Ic2Config1201;
import com.ic2port.fabric.v116.network.Ic2Packets1201;
import com.ic2port.fabric.v116.network.PlayerKeyState1201;
import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import com.ic2port.fabric.v116.util.Damage119;
//? if >=1.19.4 {
/*import net.minecraft.tag.DamageTypeTags;
import net.minecraft.entity.damage.DamageTypes;
*///?}
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import com.ic2port.fabric.v116.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v116.mixin.ServerPlayNetworkHandlerAccessor;
import com.ic2port.fabric.v116.radiation.RadiationStatusEffect1201;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
//? if >=1.19.4 {
/* already imported */
//?}
import com.ic2port.fabric.v116.util.Reg119;
import net.minecraft.util.registry.RegistryKey;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * IC2 armor & wearable packs: Nano 90% absorption, Quantum 100% + utilities, Hazmat/Rubber Boots
 * chemical/fall immunity, and Jetpack/Batpack/Solar/Static/Nightvision gear.
 */
public final class ElectricArmorItem1201 extends ArmorItem
        implements Ic2Packets1201.ModeSwitchableItem, net.fabricmc.fabric.api.tool.attribute.v1.DynamicAttributeTool {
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
            if (equipped.getItem() instanceof ElectricArmorItem1201
                    && (((ElectricArmorItem1201) equipped.getItem()).spec.id().startsWith("nano_") || ((ElectricArmorItem1201) equipped.getItem()).spec.id().startsWith("quantum_"))) {
                return true;
            }
        }
        return false;
    }
    /** Applies vanilla armor/toughness mitigation excluding only Nano/Quantum and already EU-absorbed slots,
     * while preserving non-slot attribute modifiers (e.g. Trinkets, Curios, status effects) and all modifier operations. */
    public static float applyNonElectricArmor(LivingEntity target, DamageSource source, float residual) {
        if (Damage119.isBypassArmor(source)) return residual;
        Integer maskObj = ABSORBED_SLOT_MASK.get();
        int absorbedMask = maskObj == null ? 0 : maskObj;
        Set<UUID> handledArmorModIds = new java.util.HashSet<>();
        Set<UUID> handledToughnessModIds = new java.util.HashSet<>();
        double armorAdd = 0.0, armorMulBase = 0.0, armorMulTotal = 1.0;
        double toughAdd = 0.0, toughMulBase = 0.0, toughMulTotal = 1.0;
        int[] nonAbsorbedIndices = new int[4];
        int nonAbsorbedCount = 0;
        EquipmentSlot[] armorSlots = new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        for (int idx = 0; idx < armorSlots.length; idx++) {
            EquipmentSlot slot = armorSlots[idx];
            ItemStack equipped = target.getEquippedStack(slot);
            if (equipped.isEmpty()) continue;
            boolean isNanoOrQuantum = equipped.getItem() instanceof ElectricArmorItem1201
                    && (((ElectricArmorItem1201) equipped.getItem()).spec.id().startsWith("nano_") || ((ElectricArmorItem1201) equipped.getItem()).spec.id().startsWith("quantum_"));
            boolean excluded = (absorbedMask & (1 << slot.ordinal())) != 0 || isNanoOrQuantum;
            com.google.common.collect.Multimap<net.minecraft.entity.attribute.EntityAttribute, net.minecraft.entity.attribute.EntityAttributeModifier> mods = equipped.getAttributeModifiers(slot);
            if (excluded) {
                for (net.minecraft.entity.attribute.EntityAttributeModifier mod : mods.get(EntityAttributes.GENERIC_ARMOR)) {
                    handledArmorModIds.add(mod.getId());
                }
                for (net.minecraft.entity.attribute.EntityAttributeModifier mod : mods.get(EntityAttributes.GENERIC_ARMOR_TOUGHNESS)) {
                    handledToughnessModIds.add(mod.getId());
                }
            } else {
                nonAbsorbedIndices[nonAbsorbedCount++] = idx;
                for (net.minecraft.entity.attribute.EntityAttributeModifier mod : mods.get(EntityAttributes.GENERIC_ARMOR)) {
                    handledArmorModIds.add(mod.getId());
                    switch (mod.getOperation()) {
    case ADDITION:
        armorAdd += mod.getValue();
        break;
    case MULTIPLY_BASE:
        armorMulBase += mod.getValue();
        break;
    case MULTIPLY_TOTAL:
        armorMulTotal *= 1.0 + mod.getValue();
        break;
}
                }
                for (net.minecraft.entity.attribute.EntityAttributeModifier mod : mods.get(EntityAttributes.GENERIC_ARMOR_TOUGHNESS)) {
                    handledToughnessModIds.add(mod.getId());
                    switch (mod.getOperation()) {
    case ADDITION:
        toughAdd += mod.getValue();
        break;
    case MULTIPLY_BASE:
        toughMulBase += mod.getValue();
        break;
    case MULTIPLY_TOTAL:
        toughMulTotal *= 1.0 + mod.getValue();
        break;
}
                }
            }
        }
        if (nonAbsorbedCount > 0 && residual > 0.0f && target instanceof PlayerEntity) { PlayerEntity player = (PlayerEntity) (target);
            int dmgAmt = Math.max(1, (int) (residual / 4.0f));
            for (int ni = 0; ni < nonAbsorbedCount; ni++) {
                final EquipmentSlot s = armorSlots[nonAbsorbedIndices[ni]];
                ItemStack st = player.getEquippedStack(s);
                if (!st.isEmpty() && st.isDamageable() && st.getItem() instanceof ArmorItem
                        && !(source.isFire() && st.getItem().isFireproof())) {
                    boolean hadJetpack = (s == EquipmentSlot.CHEST) && isJetpackAttached(st);
                    boolean jetpackElectric = hadJetpack && isAttachedElectricJetpack(st);
                    long jetpackEu = jetpackElectric ? ChargeableItem1201.charge(st) : -1L;
                    int jetpackFuel = (hadJetpack && !jetpackElectric) ? getFuel(st) : -1;
                    st.damage(dmgAmt, player, p -> p.sendEquipmentBreakStatus(s));
                    if (hadJetpack && player.getEquippedStack(EquipmentSlot.CHEST).isEmpty()) {
                        net.minecraft.item.Item jetpackItem = ModItems1201.byId(jetpackElectric ? "electric_jetpack" : "jetpack");
                        if (jetpackItem != null) {
                            ItemStack salvaged = new ItemStack(jetpackItem);
                            if (jetpackElectric) ChargeableItem1201.setCharge(salvaged, jetpackEu);
                            else addFuel(salvaged, jetpackFuel);
                            if (!player.inventory.insertStack(salvaged)) player.dropItem(salvaged, false);
                        }
                    }
                }
            }
        }
        float armor = (float) Math.max(0.0, Math.floor(
                computeAttributeWithSlotTotals(target, EntityAttributes.GENERIC_ARMOR,
                        handledArmorModIds, armorAdd, armorMulBase, armorMulTotal)));
        float toughness = (float) Math.max(0.0,
                computeAttributeWithSlotTotals(target, EntityAttributes.GENERIC_ARMOR_TOUGHNESS,
                        handledToughnessModIds, toughAdd, toughMulBase, toughMulTotal));
        if (armor <= 0.0f && toughness <= 0.0f) return residual;
        return DamageUtil.getDamageLeft(residual, armor, toughness);
    }

    private static double computeAttributeWithSlotTotals(LivingEntity target, EntityAttribute attr,
            Set<UUID> handledIds, double slotAdd, double slotMulBase, double slotMulTotal) {
        net.minecraft.entity.attribute.EntityAttributeInstance inst = target.getAttributeInstance(attr);
        double base = inst != null ? inst.getBaseValue() : 0.0;
        base += slotAdd;
        double mulBase = slotMulBase;
        double mulTotal = slotMulTotal;
        if (inst != null) {
            for (EntityAttributeModifier mod : inst.getModifiers(EntityAttributeModifier.Operation.ADDITION)) {
                if (!handledIds.contains(mod.getId())) {
                    base += mod.getValue();
                }
            }
            for (EntityAttributeModifier mod : inst.getModifiers(EntityAttributeModifier.Operation.MULTIPLY_BASE)) {
                if (!handledIds.contains(mod.getId())) {
                    mulBase += mod.getValue();
                }
            }
            for (EntityAttributeModifier mod : inst.getModifiers(EntityAttributeModifier.Operation.MULTIPLY_TOTAL)) {
                if (!handledIds.contains(mod.getId())) {
                    mulTotal *= 1.0 + mod.getValue();
                }
            }
        }
        double value = (base + base * mulBase) * mulTotal;
        return attr.clamp(value);
    }
    private static final Map<UUID, StaticPos> LAST_STATIC_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> LAST_PRE_ABSORB_DAMAGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Double> LAST_PLAYER_Y = new ConcurrentHashMap<>();
    private static final Map<UUID, Vec3d> LAST_SWIM_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> LAST_ON_GROUND = new ConcurrentHashMap<>();
    private static final Set<UUID> NV_GRANTED = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> BLIND_GRANTED = ConcurrentHashMap.newKeySet();

    private static final class StaticPos {
    private final RegistryKey<World> dim;
    private final double x;
    private final double z;
    private StaticPos(RegistryKey<World> dim, double x, double z) {
        this.dim = dim;
        this.x = x;
        this.z = z;
    }
    public RegistryKey<World> dim() { return this.dim; }
    public double x() { return this.x; }
    public double z() { return this.z; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StaticPos)) return false;
        StaticPos that = (StaticPos) o;
        return java.util.Objects.equals(this.dim, that.dim) && java.util.Objects.equals(this.x, that.x) && java.util.Objects.equals(this.z, that.z);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.dim, this.x, this.z); }
    @Override public String toString() { return "StaticPos[dim=" + this.dim + ", x=" + this.x + ", z=" + this.z + "]"; }
}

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
        if (stack.getItem() instanceof ElectricArmorItem1201) {
            ElectricArmorItem1201 ea = (ElectricArmorItem1201) stack.getItem();
            if (ea.spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                    || ea.spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)) {
                return true;
            }
        }
        return stack.getItem() instanceof CFSprayerItem1201;
    }
    private static final Map<EquipmentSlot, UUID> HUD_MODIFIER_UUIDS = com.ic2port.fabric.v116.util.Col116.mapOf(
            EquipmentSlot.HEAD, UUID.fromString("2AD3F246-FEE1-4E67-B886-69FD380BB150"),
            EquipmentSlot.CHEST, UUID.fromString("9F3D476D-C118-4544-8365-64846904B48E"),
            EquipmentSlot.LEGS, UUID.fromString("D8499B04-0E66-4726-AB29-64469D734E0D"),
            EquipmentSlot.FEET, UUID.fromString("845DB27C-C624-495F-8C9F-6020A9A58B6B"));

    private final ArmorCatalog.ArmorSpec spec;

    //? if >=1.19.4 {
    /*public ElectricArmorItem1201(Settings settings, ArmorMaterial material, Type type, ArmorCatalog.ArmorSpec spec) {
        super(material, type, (spec.isElectric() || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)
                || spec.hasEffect(ArmorCatalog.Effect.STATIC_CHARGE)
                || spec.hasEffect(ArmorCatalog.Effect.SOLAR_CHARGE)) ? settings.maxDamage(-1) : settings);
        this.spec = spec;
    }
    *///?} else {
    public ElectricArmorItem1201(Settings settings, ArmorMaterial material, EquipmentSlot slot, ArmorCatalog.ArmorSpec spec) {
        super(material, slot, (spec.isElectric() || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)
                || spec.hasEffect(ArmorCatalog.Effect.STATIC_CHARGE)
                || spec.hasEffect(ArmorCatalog.Effect.SOLAR_CHARGE)) ? settings.maxDamage(-1) : settings);
        this.spec = spec;
    }
    //?}

    public ArmorCatalog.ArmorSpec spec() { return spec; }

    public static long charge(ItemStack stack) {
        return stack.getTag() == null ? 0 : Math.max(0L, Math.min(capacity(stack), stack.getTag().getLong("charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        long clamped = Math.max(0L, Math.min(amount, capacity(stack)));
        if (clamped == 0L) {
            if (stack.getTag() != null) {
                stack.getTag().remove("charge");
                if (stack.getTag().isEmpty()) stack.setTag(null);
            }
        } else {
            stack.getOrCreateTag().putLong("charge", clamped);
        }
    }

    private static long capacity(ItemStack stack) {
        if (stack.getItem() instanceof ElectricArmorItem1201 && ((ElectricArmorItem1201) (stack.getItem())).spec.energyCapacity() > 0L) { ElectricArmorItem1201 armor = (ElectricArmorItem1201) (stack.getItem()); 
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
        if (stack.getItem() instanceof ElectricArmorItem1201
                && ((ElectricArmorItem1201) (stack.getItem())).spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)) { ElectricArmorItem1201 armor = (ElectricArmorItem1201) (stack.getItem()); 
            return stack.getTag() != null && stack.getTag().getBoolean("nvActive");
        }
        return stack.getTag() == null || !stack.getTag().contains("modeDisabled")
                || !stack.getTag().getBoolean("modeDisabled");
    }

    public boolean hasToggleableMode(ItemStack stack) {
        return spec.hasEffect(ArmorCatalog.Effect.FLIGHT) || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(stack)
                || spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)
                || spec.hasEffect(ArmorCatalog.Effect.SPEED)
                || spec.hasEffect(ArmorCatalog.Effect.JUMP_BOOST);
    }

    public static boolean isAttachedElectricJetpack(ItemStack stack) {
        if (stack.isEmpty() || stack.getTag() == null || !stack.getTag().getBoolean("jetpackAttached")) return false;
        return stack.getTag().getBoolean("jetpackElectric");
    }

    public static boolean isHoverMode(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean("hoverMode");
    }

    public static void setHoverMode(ItemStack stack, boolean active) {
        if (!active) {
            if (stack.getTag() != null) {
                stack.getTag().remove("hoverMode");
                if (stack.getTag().isEmpty()) stack.setTag(null);
            }
        } else {
            stack.getOrCreateTag().putBoolean("hoverMode", true);
        }
    }

    public static void toggleHoverMode(ItemStack stack) {
        setHoverMode(stack, !isHoverMode(stack));
    }

    public static void toggleHoverModeMessage(ServerPlayerEntity player, ItemStack stack) {
        toggleHoverMode(stack);
        if (player != null) {
            player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.hover_mode",
                    com.ic2port.fabric.v116.util.Text119.translatable(isHoverMode(stack) ? "message.ic2port.on" : "message.ic2port.off")), true);
        }
    }

    public static boolean hasChargedQuantumSuit(PlayerEntity player) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack st = player.getEquippedStack(slot);
            if (!(st.getItem() instanceof ElectricArmorItem1201)
                    || !((ElectricArmorItem1201) (st.getItem())).spec.id().startsWith("quantum_") || charge(st) <= 0) {
                return false;
            } ElectricArmorItem1201 armor = (ElectricArmorItem1201) (st.getItem()); 
        }
        return true;
    }

    public static boolean canUseJetpack(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof ElectricArmorItem1201) { ElectricArmorItem1201 armor = (ElectricArmorItem1201) (stack.getItem()); 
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
        return Reg119.ITEM.getId(stack.getItem()).getPath();
    }

    public static double jetpackCeiling(World world, String id) {
        int topY = world == null ? 320 : 256;
        if ("jetpack".equals(id) || "advanced_electric_jetpack".equals(id) || "jetpack_electric_advanced".equals(id)) return topY;
        if ("electric_jetpack".equals(id) || (id != null && !id.startsWith("nano_") && !id.startsWith("quantum_"))) {
            return topY / 1.28;
        }
        return topY / 0.9;
    }

    public static boolean isJetpackAttached(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean("jetpackAttached");
    }

    public static void setJetpackAttached(ItemStack stack, boolean attached) {
        stack.getOrCreateTag().putBoolean("jetpackAttached", attached);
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
            stack.getOrCreateTag().putBoolean("nvActive", next);
            if (!next) {
                stack.getOrCreateTag().putBoolean("nvApplied", false);
                cleanupArmorVisionEffects(player);
            }
            player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.nv_mode",
                    com.ic2port.fabric.v116.util.Text119.translatable(next ? "message.ic2port.on" : "message.ic2port.off")), true);
            return;
        }
        if (spec.hasEffect(ArmorCatalog.Effect.FLIGHT) || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(stack)) {
            toggleHoverMode(stack);
            player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.hover_mode",
                    com.ic2port.fabric.v116.util.Text119.translatable(isHoverMode(stack) ? "message.ic2port.on" : "message.ic2port.off")), true);
            return;
        }
        if (spec.hasEffect(ArmorCatalog.Effect.JUMP_BOOST) || spec.hasEffect(ArmorCatalog.Effect.SPEED)) {
            boolean next = !isModeActive(stack);
            stack.getOrCreateTag().putBoolean("modeDisabled", !next);
            player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.item_mode", stack.getName(),
                    com.ic2port.fabric.v116.util.Text119.translatable(next ? "message.ic2port.on" : "message.ic2port.off")), true);
        }
    }

    /** Fabric ALLOW_DAMAGE callback: returns {@code false} to cancel absorbed damage, {@code true} to allow. */
    public static boolean absorbHit(LivingEntity entity, DamageSource source, float amount) {
        if (REDUCING_TARGET.get() == entity) return true;
        if (!(entity instanceof PlayerEntity) || amount <= 0 || ((PlayerEntity) (entity)).isCreative() || ((PlayerEntity) (entity)).isSpectator()) {
            return true;
        } PlayerEntity player = (PlayerEntity) (entity); 
        if (Damage119.isBypassInvuln(source)) {
            return true;
        }

        // Fall damage negation via boots (Quantum, Nano, Rubber, Hazmat)
        if (Damage119.isFall(source)) {
            ItemStack boots = player.getEquippedStack(EquipmentSlot.FEET);
            if (boots.getItem() instanceof ElectricArmorItem1201
                    && ((ElectricArmorItem1201) (boots.getItem())).spec.hasEffect(ArmorCatalog.Effect.FALL_DAMAGE_NEGATION)) { ElectricArmorItem1201 armor = (ElectricArmorItem1201) (boots.getItem()); 
                String bootId = armor.spec.id();
                if ("quantum_boots".equals(bootId)) {
                    if (amount <= 7.0f && charge(boots) > 0L) {
                        player.timeUntilRegen = 20;
                        return false;
                    }
                    float fallEuBasis = DamageUtil.getInflictedDamage(amount,
                            net.minecraft.enchantment.EnchantmentHelper.getProtectionAmount(player.getArmorItems(), source));
                    long cost = Math.max(100L, (long) (fallEuBasis * 100.0f));
                    if (consume(boots, cost)) {
                        player.timeUntilRegen = 20;
                        return false;
                    }
                } else if ("nano_boots".equals(bootId)) {
                    float fallEuBasis = DamageUtil.getInflictedDamage(amount,
                            net.minecraft.enchantment.EnchantmentHelper.getProtectionAmount(player.getArmorItems(), source));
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
                    boots.damage(wear, player, p -> p.sendEquipmentBreakStatus(EquipmentSlot.FEET));
                    if (amount < 8.0f) {
                        player.timeUntilRegen = 20;
                        return false;
                    }
                    applyReducedDamage(player, source, amount * 0.125f);
                    return false;
                } else {
                    int wear = (int) Math.max(1, Math.ceil(amount));
                    boots.damage(wear, player, p -> p.sendEquipmentBreakStatus(EquipmentSlot.FEET));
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
        if (Damage119.isFire(source)) {
            if (player.getVehicle() instanceof Ic2BoatEntity1201) {
                Ic2BoatEntity1201 boat = (Ic2BoatEntity1201) player.getVehicle();
                if (Ic2BoatEntity1201.KIND_ELECTRIC.equals(boat.boatKind())
                        && boat.isInLava()
                        && !boat.isSubmergedIn(net.minecraft.tag.FluidTags.LAVA)
                        && !boat.isSubmergedInWater()
                        && (Damage119.isLava(source) || Damage119.isOnFire(source) || Damage119.isInFire(source))) {
                    player.extinguish();
                    return false;
                }
            }
            ItemStack chest = player.getEquippedStack(EquipmentSlot.CHEST);
            boolean quantumChest = chest.getItem() instanceof ElectricArmorItem1201
                    && ((ElectricArmorItem1201) chest.getItem()).spec.isElectric()
                    && ((ElectricArmorItem1201) chest.getItem()).spec.hasEffect(ArmorCatalog.Effect.FIRE_IMMUNITY)
                    && charge(chest) > 0L
                    && !Damage119.isLava(source);
            boolean hazmat = RadiationStatusEffect1201.hasFullHazmatOnly(player);
            if (quantumChest || hazmat) {
                player.extinguish();
                return false;
            }
        }

        // Hazmat Suit suffocation (in_wall) immunity with 0 durability loss
        if (Damage119.isInWall(source)
                && RadiationStatusEffect1201.hasFullHazmatOnly(player)) {
            return false;
        }

        boolean bypassesArmor = Damage119.isBypassArmor(source);
        if (bypassesArmor) {
            return true;
        }
        boolean bypassCooldown = Damage119.isBypassCooldown(source);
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
            if (!(stack.getItem() instanceof ElectricArmorItem1201) || !((ElectricArmorItem1201) (stack.getItem())).spec.isElectric()) continue; ElectricArmorItem1201 armor = (ElectricArmorItem1201) (stack.getItem()); 
            if (armor.spec.energyPerHit() <= 0) continue;
            String id = armor.spec.id();
            boolean isNano = id.startsWith("nano_");
            boolean isQuantum = id.startsWith("quantum_");
            if (!isNano && !isQuantum) continue;
            if (charge(stack) > 0L) {
                electricMask |= (1 << slot.ordinal());
            }
            double slotWeight = ((java.util.function.Supplier<Double>) (() -> { switch (slot) {
            case HEAD:
            case FEET:
                return 0.15;
            case CHEST:
                return 0.40;
            case LEGS:
                return 0.30;
            default:
                return 0.0;
        } })).get();
            double pieceRatio = slotWeight * (isNano ? 0.9 : 1.0);
            float euBasis = DamageUtil.getInflictedDamage(effectiveAmount,
                    net.minecraft.enchantment.EnchantmentHelper.getProtectionAmount(player.getArmorItems(), source));
            float pieceAbsorbed = (float) (euBasis * pieceRatio);
            long cost = Math.max(100L, (long) Math.ceil(pieceAbsorbed * (isNano ? 1600.0 : 1000.0)));
            if (charge(stack) >= cost && consume(stack, cost)) {
                absorption += pieceRatio;
                absorbedMask |= (1 << slot.ordinal());
            }
        }
        if (absorption > 0.0) {
            if (!"thorns".equals(source.getName()) && source.getSource() == source.getAttacker() && source.getAttacker() instanceof LivingEntity) { LivingEntity attacker = (LivingEntity) (source.getAttacker()); 
                ItemStack weapon = attacker.getMainHandStack();
                if (weapon.getItem() instanceof NanoSaberItem1201 && NanoSaberItem1201.isActive(weapon)) { NanoSaberItem1201 saber = (NanoSaberItem1201) (weapon.getItem()); 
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
            player.damage(source, residual);
        } finally {
            if (prev == null) REDUCING_TARGET.remove();
            else REDUCING_TARGET.set(prev);
            if (prevMask == null) ABSORBED_SLOT_MASK.remove();
            else ABSORBED_SLOT_MASK.set(prevMask);
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world.isClient || !(entity instanceof PlayerEntity)) return; PlayerEntity player = (PlayerEntity) (entity); 
        EquipmentSlot equipSlot = getSlotForType(spec.type());
        if (player.getEquippedStack(equipSlot) != stack) {
            if (spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)
                    && stack.getTag() != null && stack.getTag().getBoolean("nvApplied")) {
                stack.getTag().putBoolean("nvApplied", false);
                ItemStack head = player.getEquippedStack(EquipmentSlot.HEAD);
                if (!(head.getItem() instanceof ElectricArmorItem1201
                        && ((ElectricArmorItem1201) head.getItem()).spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)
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
        if (!(head.getItem() instanceof ElectricArmorItem1201
                && ((ElectricArmorItem1201) head.getItem()).spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)
                && charge(head) > 0L && isModeActive(head))) {
            cleanupArmorVisionEffects(player);
        }
        ItemStack chest = player.getEquippedStack(EquipmentSlot.CHEST);
        if (!chest.isEmpty() && !(chest.getItem() instanceof ElectricArmorItem1201) && isJetpackAttached(chest)) {
            tickJetpackServer(player.world, player, chest,
                    effectiveJetpackId(chest),
                    isAttachedElectricJetpack(chest));
        } else if (chest.isEmpty() || !(chest.getItem() instanceof ElectricArmorItem1201
                && (((ElectricArmorItem1201) chest.getItem()).spec.hasEffect(ArmorCatalog.Effect.FLIGHT)
                || ((ElectricArmorItem1201) chest.getItem()).spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(chest)))) {
            LAST_ON_GROUND.put(player.getUuid(), player.isOnGround());
        }
    }

    private static void tickJetpackServer(World world, PlayerEntity player, ItemStack stack, String id, boolean hasElectricPool) {
        boolean jumping = player instanceof ServerPlayerEntity && PlayerKeyState1201.isJumpDown((ServerPlayerEntity) player);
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
        if (player.isCreative() || player.isSpectator() || player.hasVehicle() || player.isFallFlying()) return;
        boolean boostKey = player instanceof ServerPlayerEntity && PlayerKeyState1201.isBoostDown((ServerPlayerEntity) player);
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
            if (world instanceof ServerWorld && player.age % 2 == 0) { ServerWorld sw = (ServerWorld) (world); 
                net.minecraft.particle.DefaultParticleType particle = !electricUse ? ParticleTypes.FLAME : ParticleTypes.CLOUD;
                sw.spawnParticles(particle, player.getX(), player.getY() + 0.2, player.getZ(),
                        2, 0.15, 0.05, 0.15, 0.02);
            }
        } else if (!belowCeiling && jumping && !player.isOnGround()) {
            Vec3d vel = player.getVelocity();
            player.setVelocity(vel.x, Math.min(0.0, vel.y), vel.z);
            player.velocityModified = true;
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
        if (activeFlight && player instanceof ServerPlayerEntity && ((ServerPlayerEntity) (player)).networkHandler != null) { ServerPlayerEntity sp = (ServerPlayerEntity) (player); 
            ((ServerPlayNetworkHandlerAccessor) sp.networkHandler).ic2port$setFloatingTicks(0);
        }
    }

    private void applyPieceEffects(World world, PlayerEntity player, ItemStack stack) {
        if (player.isSpectator()) return;
        long stored = charge(stack);
        boolean jumping = player instanceof ServerPlayerEntity && PlayerKeyState1201.isJumpDown((ServerPlayerEntity) player);
        boolean boostKey = player instanceof ServerPlayerEntity && PlayerKeyState1201.isBoostDown((ServerPlayerEntity) player);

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
                && !(world.isRaining() && world.getBiome(player.getBlockPos()).getPrecipitation() != net.minecraft.world.biome.Biome.Precipitation.NONE)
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
                    double prevDist = stack.getOrCreateTag().getDouble("staticDist"); if (!Double.isFinite(prevDist) || prevDist < 0.0) prevDist = 0.0; if (prevDist > 1000.0) prevDist = 1000.0; double dist = prevDist + step;
                    if (dist >= 5.0) {
                        int gain = (int) (dist / 5.0);
                        dist -= gain * 5.0;
                        ItemStack chest = player.getEquippedStack(EquipmentSlot.CHEST);
                        if (ChargeableItem1201.capacityOf(chest) > 0) {
                            ChargeableItem1201.insert(chest, gain);
                        }
                    }
                    stack.getOrCreateTag().putDouble("staticDist", dist);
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
            Vec3d prevSwimPos = LAST_SWIM_POS.put(player.getUuid(), player.getPos());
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
                    stack.getOrCreateTag().putBoolean("jumpCharged", true);
                } else if (player.isOnGround() && !boostKey && stack.getTag() != null && stack.getTag().getBoolean("jumpCharged")) {
                    stack.getOrCreateTag().putBoolean("jumpCharged", false);
                } else if (!player.isOnGround() && stack.getTag() != null && stack.getTag().getBoolean("jumpCharged")
                        && (jumping || rising)) {
                    consume(stack, 200L);
                    stack.getOrCreateTag().putBoolean("jumpCharged", false);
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
                for (int i = 0; i < player.inventory.size(); i++) {
                    ItemStack invStack = player.inventory.getStack(i);
                    if (com.ic2port.fabric.v116.util.Misc116.isOf(invStack, ModItems1201.byId("filled_tin_can"))) {
                        if (!player.isCreative()) {
                            invStack.decrement(1);
                            ItemStack empty = new ItemStack(ModItems1201.byId("tin_can"));
                            if (!player.inventory.insertStack(empty)) player.dropItem(empty, false);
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
                for (int i = 0; i < player.inventory.size(); i++) {
                    ItemStack invStack = player.inventory.getStack(i);
                    boolean isLegacyAir = com.ic2port.fabric.v116.util.Misc116.isOf(invStack, ModItems1201.byId("compressed_air_cell"));
                    boolean isAirCell = com.ic2port.fabric.v116.util.Misc116.isOf(invStack, ModItems1201.byId("air_cell"));
                    boolean isUniversalAir = false;
                    if (FluidCellItem1201.isUniversalCell(invStack)) {
                        com.ic2port.fabric.v116.fluid.compat.FluidVariant fv = FluidCellItem1201.fluid(invStack);
                        isUniversalAir = !fv.isBlank()
                                && FluidCellItem1201.amountMb(invStack) >= 1000
                                && "ic2port:air".equals(
                                        Reg119.FLUID.getId(fv.getFluid()).toString());
                    }
                    if (isLegacyAir || isAirCell || isUniversalAir) {
                        if (!player.isCreative()) {
                            if (isUniversalAir) {
                                ItemStack emptyCell = com.ic2port.fabric.v116.util.Misc119.copyWithCount(invStack, 1);
                                invStack.decrement(1);
                                FluidCellItem1201.clearFluid(emptyCell);
                                if (!player.inventory.insertStack(emptyCell)) player.dropItem(emptyCell, false);
                            } else {
                                invStack.decrement(1);
                                ItemStack empty = new ItemStack(ModItems1201.byId("empty_cell"));
                                if (!player.inventory.insertStack(empty)) player.dropItem(empty, false);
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
                    stack.getOrCreateTag().putBoolean("nvApplied", false);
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
                    stack.getOrCreateTag().putBoolean("nvApplied", true);
                }
                consume(stack, 1L);
            } else {
                cleanupArmorVisionEffects(player);
                if (stack.getTag() != null && stack.getTag().getBoolean("nvApplied")) {
                    stack.getTag().putBoolean("nvApplied", false);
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
        switch (spec.id()) {
    case "batpack":
return 100L;
    case "advanced_batpack":
    case "batpack_advanced":
    case "energy_pack":
return 1_000L;
    case "lappack":
    case "lappack_advanced":
return 2_500L;
    default:
return spec.tier().packetLimit();
}
    }

    public static int getCfFoam(ItemStack stack) {
        return stack.getTag() == null ? 0 : stack.getTag().getInt("cfFoam");
    }

    public static void addCfFoam(ItemStack stack, int delta) {
        int next = Math.max(0, Math.min(2560, getCfFoam(stack) + delta));
        if (next == 0) {
            if (stack.getTag() != null) {
                stack.getTag().remove("cfFoam");
                if (stack.getTag().isEmpty()) stack.setTag(null);
            }
        } else {
            stack.getOrCreateTag().putInt("cfFoam", next);
        }
    }

    public static int getFuel(ItemStack stack) {
        return stack.getTag() == null ? 0 : stack.getTag().getInt("fuel");
    }

    public static void addFuel(ItemStack stack, int delta) {
        int next = Math.max(0, Math.min(30_000, getFuel(stack) + delta));
        if (next == 0) {
            if (stack.getTag() != null) {
                stack.getTag().remove("fuel");
                if (stack.getTag().isEmpty()) stack.setTag(null);
            }
        } else {
            stack.getOrCreateTag().putInt("fuel", next);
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

    @Override
    public Multimap<EntityAttribute, EntityAttributeModifier> getAttributeModifiers(EquipmentSlot slot) {
        if (slot != getSlotForType(spec.type())
                || spec.id().startsWith("nano_")
                || spec.id().startsWith("quantum_")
                || (com.ic2port.fabric.v116.util.Armor119.protection((Ic2ArmorMaterials) getMaterial(), spec.type()) <= 0
                && getMaterial().getToughness() <= 0.0f
                && getMaterial().getKnockbackResistance() <= 0.0f)) {
            return ImmutableMultimap.of();
        }
        return super.getAttributeModifiers(slot);
    }

    @Override
    public Multimap<EntityAttribute, EntityAttributeModifier> getDynamicModifiers(
            EquipmentSlot slot, ItemStack stack, LivingEntity user) {
        if (spec.id().startsWith("nano_") || spec.id().startsWith("quantum_")) {
            return getAttributeModifiers(stack, slot);
        }
        return ImmutableMultimap.of();
    }

    public Multimap<EntityAttribute, EntityAttributeModifier> getAttributeModifiers(
            ItemStack stack, EquipmentSlot slot) {
        if (slot != getSlotForType(spec.type())) {
            return ImmutableMultimap.of();
        }
        if (spec.id().startsWith("nano_") || spec.id().startsWith("quantum_")) {
            if (charge(stack) <= 0L) {
                return ImmutableMultimap.of();
            }
            boolean quantum = spec.id().startsWith("quantum_");
            int armorPts = ((java.util.function.Supplier<Integer>) (() -> { switch (slot) {
            case HEAD:
                return 3;
            case CHEST:
                return 8;
            case LEGS:
                return quantum ? 6 : 5;
            case FEET:
                return quantum ? 3 : 2;
            default:
                return 0;
        } })).get();
            com.google.common.collect.ImmutableMultimap.Builder<net.minecraft.entity.attribute.EntityAttribute, net.minecraft.entity.attribute.EntityAttributeModifier> builder = ImmutableMultimap.<EntityAttribute, EntityAttributeModifier>builder();
            UUID uuid = HUD_MODIFIER_UUIDS.get(slot);
            if (uuid != null && armorPts > 0) {
                builder.put(EntityAttributes.GENERIC_ARMOR,
                        new EntityAttributeModifier(uuid, "IC2 armor",
                                armorPts, EntityAttributeModifier.Operation.ADDITION));
                if (quantum) {
                    builder.put(EntityAttributes.GENERIC_ARMOR_TOUGHNESS,
                            new EntityAttributeModifier(uuid, "IC2 armor toughness",
                                    2.0, EntityAttributeModifier.Operation.ADDITION));
                }
            }
            return builder.build();
        }
        if (com.ic2port.fabric.v116.util.Armor119.protection((Ic2ArmorMaterials) getMaterial(), spec.type()) <= 0
                && getMaterial().getToughness() <= 0.0f
                && getMaterial().getKnockbackResistance() <= 0.0f) {
            return ImmutableMultimap.of();
        }
        return super.getAttributeModifiers(slot);
    }

    public int getProtection() {
        return spec.baseProtection();
    }

    public float getToughness() {
        return spec.baseToughness();
    }

    private boolean usesCustomBar(ItemStack stack) {
        return spec.isElectric() || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)
                || isJetpackAttached(stack);
    }

    public boolean isItemBarVisible(ItemStack stack) {
        return usesCustomBar(stack) || stack.isDamaged();
    }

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
        return Math.round(13.0f - (float) stack.getDamage() * 13.0f / (float) Math.max(1, stack.getMaxDamage()));
    }

    public int getItemBarColor(ItemStack stack) {
        if (spec.isElectric() || isAttachedElectricJetpack(stack)) return 0x4AA3FF;
        if (spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)) return 0xB8C0C8;
        if (spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || (isJetpackAttached(stack) && !isAttachedElectricJetpack(stack))) return 0xFF9922;
        return 0xFF00FF00;
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip,
            TooltipContext context) {
        if (spec.isElectric() || isAttachedElectricJetpack(stack)) {
            long cap = capacity(stack);
            tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.charge", charge(stack), cap));
            tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.tier",
                    isAttachedElectricJetpack(stack) && !spec.isElectric() ? "LV" : spec.tier().label()));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)) {
            tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.cf_foam", getCfFoam(stack), 2560));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT) || (isJetpackAttached(stack) && !isAttachedElectricJetpack(stack))) {
            tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.fuel", getFuel(stack), 30_000));
        }
        if (isJetpackAttached(stack)) {
            tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.jetpack_attached"));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.FLIGHT) || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || isJetpackAttached(stack)) {
            tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.hover_mode",
                    com.ic2port.fabric.v116.util.Text119.translatable(isHoverMode(stack) ? "message.ic2port.on" : "message.ic2port.off")));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.NIGHT_VISION)) {
            tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.nv_mode",
                    com.ic2port.fabric.v116.util.Text119.translatable(isModeActive(stack) ? "message.ic2port.on" : "message.ic2port.off")));
        }
        if (spec.hasEffect(ArmorCatalog.Effect.JUMP_BOOST)) {
            tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.jump_boost",
                    com.ic2port.fabric.v116.util.Text119.translatable(isModeActive(stack) ? "message.ic2port.on" : "message.ic2port.off")));
        }
    }

    @Override
    public boolean canRepair(ItemStack stack, ItemStack ingredient) {
        if (spec.isElectric() || spec.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                || spec.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)
                || spec.hasEffect(ArmorCatalog.Effect.SOLAR_CHARGE)
                || spec.hasEffect(ArmorCatalog.Effect.STATIC_CHARGE)) {
            return false;
        }
        String id = spec.id();
        if (id.startsWith("bronze_")) return com.ic2port.fabric.v116.util.Misc116.isOf(ingredient, ModItems1201.byId("bronze_ingot"));
        if ("alloy_chestplate".equals(id) || "composite_vest".equals(id)) {
            return com.ic2port.fabric.v116.util.Misc116.isOf(ingredient, ModItems1201.byId("advanced_alloy"));
        }
        if (id.startsWith("hazmat_") || id.startsWith("scuba_") || id.startsWith("rubber_")) {
            return com.ic2port.fabric.v116.util.Misc116.isOf(ingredient, ModItems1201.byId("rubber"));
        }
        return false;
    }
}
