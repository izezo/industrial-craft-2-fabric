package com.ic2port.fabric.v121.radiation;

import com.ic2port.fabric.v121.Ic2DamageTypes1201;
import com.ic2port.fabric.v121.Ic2PortFabric1201;
import com.ic2port.fabric.v121.config.Ic2Config1201;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import com.ic2port.fabric.v121.item.ContainmentBoxItem1201;
import com.ic2port.fabric.v121.item.ElectricArmorItem1201;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtList;

/** IC2 Radiation status effect and server-side inventory/hazmat evaluation. */
public final class RadiationStatusEffect1201 extends StatusEffect {
    public static final RadiationStatusEffect1201 INSTANCE = new RadiationStatusEffect1201();
    public static net.minecraft.registry.entry.RegistryEntry<StatusEffect> RADIATION;

    private RadiationStatusEffect1201() {
        super(StatusEffectCategory.HARMFUL, 0x66BB22);
    }

    public static void initialize() {
        RADIATION = Registry.registerReference(Registries.STATUS_EFFECT, Identifier.of(Ic2PortFabric1201.MOD_ID, "radiation"), INSTANCE);
    }

    @Override public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    //? if <1.21.2 {
    @Override public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (!entity.getWorld().isClient) {
            entity.damage(Ic2DamageTypes1201.source(entity.getWorld(),
                    Ic2DamageTypes1201.RADIATION, entity.getDamageSources().magic()),
                    1.0f * (amplifier + 1));
        }
        return true;
    }
    //? } else {
    /*@Override public boolean applyUpdateEffect(ServerWorld world, LivingEntity entity, int amplifier) {
        entity.damage(world, Ic2DamageTypes1201.source(world,
                Ic2DamageTypes1201.RADIATION, entity.getDamageSources().magic()),
                1.0f * (amplifier + 1));
        return true;
    }*/
    //? }

    public static boolean hasFullHazmatOnly(LivingEntity entity) {
        String head = itemPath(entity.getEquippedStack(EquipmentSlot.HEAD));
        String chest = itemPath(entity.getEquippedStack(EquipmentSlot.CHEST));
        String legs = itemPath(entity.getEquippedStack(EquipmentSlot.LEGS));
        String feet = itemPath(entity.getEquippedStack(EquipmentSlot.FEET));
        return ("scuba_helmet".equals(head) || "hazmat_helmet".equals(head))
                && ("hazmat_chestplate".equals(chest) || "hazmat_suit_piece".equals(chest))
                && "hazmat_leggings".equals(legs)
                && ("rubber_boots".equals(feet) || "hazmat_boots".equals(feet));
    }

    public static boolean hasHazmatProtection(LivingEntity entity) {
        ItemStack headStack = entity.getEquippedStack(EquipmentSlot.HEAD);
        ItemStack chestStack = entity.getEquippedStack(EquipmentSlot.CHEST);
        ItemStack legsStack = entity.getEquippedStack(EquipmentSlot.LEGS);
        ItemStack feetStack = entity.getEquippedStack(EquipmentSlot.FEET);
        String head = itemPath(headStack);
        String chest = itemPath(chestStack);
        String legs = itemPath(legsStack);
        String feet = itemPath(feetStack);
        boolean okHead = "scuba_helmet".equals(head) || "hazmat_helmet".equals(head)
                || ("quantum_helmet".equals(head)
                        && ElectricArmorItem1201.charge(headStack) > 0);
        boolean okChest = "hazmat_chestplate".equals(chest) || "hazmat_suit_piece".equals(chest)
                || ("quantum_chestplate".equals(chest)
                        && ElectricArmorItem1201.charge(chestStack) > 0);
        boolean okLegs = "hazmat_leggings".equals(legs)
                || ("quantum_leggings".equals(legs)
                        && ElectricArmorItem1201.charge(legsStack) > 0);
        boolean okFeet = "rubber_boots".equals(feet) || "hazmat_boots".equals(feet)
                || ("quantum_boots".equals(feet)
                        && ElectricArmorItem1201.charge(feetStack) > 0);
        return okHead && okChest && okLegs && okFeet;
    }

    /** Returns {@code [durationTicks, amplifier]} for a radioactive item, or {@code null} if safe. */
    public static int[] radiationProfile(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() instanceof ContainmentBoxItem1201) return null;
        if (!"ic2port".equals(net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getNamespace())) return null;
        String path = itemPath(stack);
        return switch (path) {
            case "rtg_pellet", "radioisotope_heat_generator_pellet" -> new int[]{40, 0};
            case "uranium_238", "small_uranium_238", "tiny_uranium_238", "tiny_pile_of_uranium_238",
                    "small_uranium_238_dust" -> new int[]{200, 0};
            case "uranium_fuel_rod", "dual_uranium_fuel_rod", "quad_uranium_fuel_rod",
                    "mox_fuel_rod", "dual_mox_fuel_rod", "quad_mox_fuel_rod",
                    "dual_uranium", "quad_uranium", "dual_mox", "quad_mox" -> new int[]{200, 1};
            case "near_depleted_uranium_fuel_rod", "near_depleted_dual_uranium_fuel_rod",
                    "near_depleted_quad_uranium_fuel_rod", "near_depleted_mox_fuel_rod",
                    "near_depleted_dual_mox_fuel_rod", "near_depleted_quad_mox_fuel_rod" -> new int[]{300, 1};
            case "re_enriched_uranium_fuel_rod", "re_enriched_dual_uranium_fuel_rod",
                    "re_enriched_quad_uranium_fuel_rod", "re_enriched_mox_fuel_rod",
                    "re_enriched_dual_mox_fuel_rod", "re_enriched_quad_mox_fuel_rod" -> new int[]{600, 1};
            case "uranium", "uranium_pellet", "uranium_ingot", "uranium_fuel_ingot",
                    "enriched_uranium_nuclear_fuel" -> new int[]{1200, 1};
            case "uranium_235", "small_uranium_235", "tiny_uranium_235", "small_uranium_235_dust",
                    "plutonium", "small_plutonium", "tiny_plutonium", "small_plutonium_dust",
                    "uranium_drop", "plutonium_drop", "uranium_block" -> new int[]{3000, 1};
            case "mox", "mox_pellet", "mox_fuel", "mox_fuel_ingot", "mox_nuclear_fuel" -> new int[]{6000, 1};
            default -> {
                if (path.startsWith("depleted_")) yield new int[]{200, 1};
                if (path.startsWith("near_depleted_")) yield new int[]{300, 1};
                if (path.startsWith("re_enriched_")) yield new int[]{600, 1};
                yield null;
            }
        };
    }

    public static boolean isRadioactiveItem(ItemStack stack) {
        return radiationProfile(stack) != null;
    }

    public static void tickWorldRadiation(ServerWorld world) {
        if (!Ic2Config1201.get().enableRadiation() || world.getTime() % 20 != 0) return;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isCreative() || player.isSpectator() || hasHazmatProtection(player)) continue;
            int[] strongest = strongestCarriedRadiation(player);
            if (strongest != null) {
                player.addStatusEffect(new StatusEffectInstance(
                        RADIATION, strongest[0], strongest[1], false, true, true));
            }
        }
    }

    public static boolean carriesRadioactive(LivingEntity entity) {
        return strongestCarriedRadiation(entity) != null;
    }

    private static int[] strongestCarriedRadiation(LivingEntity entity) {
        int[] best = null;
        if (entity instanceof PlayerEntity player) {
            for (int i = 0; i < player.getInventory().size(); i++) {
                best = strongerProfile(best, profileOrToolbox(player.getInventory().getStack(i)));
            }
            if (player.currentScreenHandler != null) {
                best = strongerProfile(best, profileOrToolbox(player.currentScreenHandler.getCursorStack()));
            }
            return best;
        }
        best = strongerProfile(best, profileOrToolbox(entity.getMainHandStack()));
        best = strongerProfile(best, profileOrToolbox(entity.getOffHandStack()));
        return best;
    }

    private static int[] strongerProfile(int[] a, int[] b) {
        if (b == null) return a;
        if (a == null) return b;
        if (b[1] != a[1]) return b[1] > a[1] ? b : a;
        return b[0] > a[0] ? b : a;
    }

    private static int[] profileOrToolbox(ItemStack stack) {
        return profileRecursive(stack, 0);
    }

    private static int[] profileRecursive(ItemStack stack, int depth) {
        if (stack == null || stack.isEmpty() || depth > 4) return null;
        if (stack.getItem() instanceof ContainmentBoxItem1201) return null;
        int[] direct = radiationProfile(stack);
        if (direct != null) return direct;
        net.minecraft.nbt.NbtCompound customData = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack);
        if (stack.getItem() instanceof UtilityToolItem1201 tool
                && tool.kind() == UtilityToolItem1201.Kind.TOOLBOX
                && customData != null && customData.contains("toolbox")) {
            NbtList list = com.ic2port.fabric.v121.util.Nbt121.getList(customData, "toolbox", 10);
            int limit = Math.min(list.size(), 9);
            int[] best = null;
            for (int i = 0; i < limit; i++) {
                net.minecraft.nbt.NbtCompound entry = com.ic2port.fabric.v121.util.Nbt121.listCompound(list, i);
                if (!entry.isEmpty()) {
                    best = strongerProfile(best, profileRecursive(com.ic2port.fabric.v121.util.ItemNbt1206.decodeItem(entry), depth + 1));
                }
            }
            return best;
        }
        String p = itemPath(stack);
        boolean isSafeOrShulker = "personal_safe".equals(p) || "personal_chest".equals(p)
                || (stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock);
        if (isSafeOrShulker) {
            net.minecraft.component.type.ContainerComponent container = stack.get(net.minecraft.component.DataComponentTypes.CONTAINER);
            if (container != null) {
                int[] best = null;
                for (ItemStack inner : container.iterateNonEmpty()) {
                    best = strongerProfile(best, profileRecursive(inner, depth + 1));
                }
                if (best != null) return best;
            }
            //? if <1.21.9 {
            net.minecraft.component.type.NbtComponent beComp = stack.get(net.minecraft.component.DataComponentTypes.BLOCK_ENTITY_DATA);
            if (beComp != null) {
                net.minecraft.nbt.NbtCompound beTag = beComp.copyNbt();
                if (beTag.contains("Items")) {
                    NbtList list = com.ic2port.fabric.v121.util.Nbt121.getList(beTag, "Items", 10);
                    int limit = Math.min(list.size(), 64);
                    int[] best = null;
                    for (int i = 0; i < limit; i++) {
                        net.minecraft.nbt.NbtCompound entry = com.ic2port.fabric.v121.util.Nbt121.listCompound(list, i);
                        if (!entry.isEmpty()) {
                            best = strongerProfile(best, profileRecursive(com.ic2port.fabric.v121.util.ItemNbt1206.decodeItem(entry), depth + 1));
                        }
                    }
                    if (best != null) return best;
                }
            }
            //? } else {
            /*net.minecraft.entity.TypedEntityData<net.minecraft.block.entity.BlockEntityType<?>> beComp = stack.get(net.minecraft.component.DataComponentTypes.BLOCK_ENTITY_DATA);
            if (beComp != null) {
                net.minecraft.nbt.NbtCompound beTag = beComp.copyNbtWithoutId();
                if (beTag.contains("Items")) {
                    NbtList list = com.ic2port.fabric.v121.util.Nbt121.getList(beTag, "Items", 10);
                    int limit = Math.min(list.size(), 64);
                    int[] best = null;
                    for (int i = 0; i < limit; i++) {
                        net.minecraft.nbt.NbtCompound entry = com.ic2port.fabric.v121.util.Nbt121.listCompound(list, i);
                        if (!entry.isEmpty()) {
                            best = strongerProfile(best, profileRecursive(com.ic2port.fabric.v121.util.ItemNbt1206.decodeItem(entry), depth + 1));
                        }
                    }
                    if (best != null) return best;
                }
            }*/
            //? }
            if (customData != null && customData.contains("BlockEntityTag")) {
                var beTag = com.ic2port.fabric.v121.util.Nbt121.getCompound(customData, "BlockEntityTag");
                if (beTag.contains("Items")) {
                    NbtList list = com.ic2port.fabric.v121.util.Nbt121.getList(beTag, "Items", 10);
                    int limit = Math.min(list.size(), 64);
                    int[] best = null;
                    for (int i = 0; i < limit; i++) {
                        net.minecraft.nbt.NbtCompound entry = com.ic2port.fabric.v121.util.Nbt121.listCompound(list, i);
                        if (!entry.isEmpty()) {
                            best = strongerProfile(best, profileRecursive(com.ic2port.fabric.v121.util.ItemNbt1206.decodeItem(entry), depth + 1));
                        }
                    }
                    return best;
                }
            }
        }
        //? if <1.21.2 {
        boolean isBundle = stack.isOf(Items.BUNDLE) || stack.contains(net.minecraft.component.DataComponentTypes.BUNDLE_CONTENTS);
        //? } else {
        /*boolean isBundle = stack.isIn(net.minecraft.registry.tag.ItemTags.BUNDLES) || stack.contains(net.minecraft.component.DataComponentTypes.BUNDLE_CONTENTS);*/
        //? }
        if (isBundle) {
            net.minecraft.component.type.BundleContentsComponent bundle = stack.get(net.minecraft.component.DataComponentTypes.BUNDLE_CONTENTS);
            if (bundle != null) {
                int[] best = null;
                for (ItemStack inner : bundle.iterate()) {
                    best = strongerProfile(best, profileRecursive(inner, depth + 1));
                }
                return best;
            }
            if (customData != null && customData.contains("Items")) {
                NbtList list = com.ic2port.fabric.v121.util.Nbt121.getList(customData, "Items", 10);
                int limit = Math.min(list.size(), 64);
                int[] best = null;
                for (int i = 0; i < limit; i++) {
                    net.minecraft.nbt.NbtCompound entry = com.ic2port.fabric.v121.util.Nbt121.listCompound(list, i);
                    if (!entry.isEmpty()) {
                        best = strongerProfile(best, profileRecursive(com.ic2port.fabric.v121.util.ItemNbt1206.decodeItem(entry), depth + 1));
                    }
                }
                return best;
            }
        }
        return null;
    }

    private static String itemPath(ItemStack stack) {
        return stack.isEmpty() ? "" : Registries.ITEM.getId(stack.getItem()).getPath();
    }
}
