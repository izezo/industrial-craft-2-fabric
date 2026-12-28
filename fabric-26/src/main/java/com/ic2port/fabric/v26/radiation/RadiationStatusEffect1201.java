package com.ic2port.fabric.v26.radiation;

import com.ic2port.fabric.v26.Ic2DamageTypes1201;
import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.item.ContainmentBoxItem1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/** IC2 Radiation status effect and server-side inventory/hazmat evaluation. */
public final class RadiationStatusEffect1201 extends MobEffect {
    public static final RadiationStatusEffect1201 INSTANCE = new RadiationStatusEffect1201();
    public static net.minecraft.core.Holder<MobEffect> RADIATION;

    private RadiationStatusEffect1201() {
        super(MobEffectCategory.HARMFUL, 0x66BB22);
    }

    public static void initialize() {
        RADIATION = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "radiation"), INSTANCE);
    }

    @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override public boolean applyEffectTick(ServerLevel world, LivingEntity entity, int amplifier) {
        entity.hurtServer(world, Ic2DamageTypes1201.source(world,
                Ic2DamageTypes1201.RADIATION, entity.damageSources().magic()),
                1.0f * (amplifier + 1));
        return true;
    }

    public static boolean hasFullHazmatOnly(LivingEntity entity) {
        String head = itemPath(entity.getItemBySlot(EquipmentSlot.HEAD));
        String chest = itemPath(entity.getItemBySlot(EquipmentSlot.CHEST));
        String legs = itemPath(entity.getItemBySlot(EquipmentSlot.LEGS));
        String feet = itemPath(entity.getItemBySlot(EquipmentSlot.FEET));
        return ("scuba_helmet".equals(head) || "hazmat_helmet".equals(head))
                && ("hazmat_chestplate".equals(chest) || "hazmat_suit_piece".equals(chest))
                && "hazmat_leggings".equals(legs)
                && ("rubber_boots".equals(feet) || "hazmat_boots".equals(feet));
    }

    public static boolean hasHazmatProtection(LivingEntity entity) {
        ItemStack headStack = entity.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack chestStack = entity.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack legsStack = entity.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack feetStack = entity.getItemBySlot(EquipmentSlot.FEET);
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
        if (!"ic2port".equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())) return null;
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

    public static void tickWorldRadiation(ServerLevel world) {
        if (!Ic2Config1201.get().enableRadiation() || world.getGameTime() % 20 != 0) return;
        for (ServerPlayer player : world.players()) {
            if (player.isCreative() || player.isSpectator() || hasHazmatProtection(player)) continue;
            int[] strongest = strongestCarriedRadiation(player);
            if (strongest != null) {
                player.addEffect(new MobEffectInstance(
                        RADIATION, strongest[0], strongest[1], false, true, true));
            }
        }
    }

    public static boolean carriesRadioactive(LivingEntity entity) {
        return strongestCarriedRadiation(entity) != null;
    }

    private static int[] strongestCarriedRadiation(LivingEntity entity) {
        int[] best = null;
        if (entity instanceof Player player) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                best = strongerProfile(best, profileOrToolbox(player.getInventory().getItem(i)));
            }
            if (player.containerMenu != null) {
                best = strongerProfile(best, profileOrToolbox(player.containerMenu.getCarried()));
            }
            return best;
        }
        best = strongerProfile(best, profileOrToolbox(entity.getMainHandItem()));
        best = strongerProfile(best, profileOrToolbox(entity.getOffhandItem()));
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
        net.minecraft.nbt.CompoundTag customData = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
        if (stack.getItem() instanceof UtilityToolItem1201 tool
                && tool.kind() == UtilityToolItem1201.Kind.TOOLBOX
                && customData != null && customData.contains("toolbox")) {
            ListTag list = com.ic2port.fabric.v26.util.Nbt121.getList(customData, "toolbox", 10);
            int limit = Math.min(list.size(), 9);
            int[] best = null;
            for (int i = 0; i < limit; i++) {
                net.minecraft.nbt.CompoundTag entry = com.ic2port.fabric.v26.util.Nbt121.listCompound(list, i);
                if (!entry.isEmpty()) {
                    best = strongerProfile(best, profileRecursive(com.ic2port.fabric.v26.util.ItemNbt1206.decodeItem(entry), depth + 1));
                }
            }
            return best;
        }
        String p = itemPath(stack);
        boolean isSafeOrShulker = "personal_safe".equals(p) || "personal_chest".equals(p)
                || (stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock);
        if (isSafeOrShulker) {
            net.minecraft.world.item.component.ItemContainerContents container = stack.get(net.minecraft.core.component.DataComponents.CONTAINER);
            if (container != null) {
                int[] best = null;
                for (net.minecraft.world.item.ItemStackTemplate tpl : container.nonEmptyItems()) {
                    best = strongerProfile(best, profileRecursive(tpl.create(), depth + 1));
                }
                if (best != null) return best;
            }
            net.minecraft.world.item.component.TypedEntityData<net.minecraft.world.level.block.entity.BlockEntityType<?>> beComp = stack.get(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA);
            if (beComp != null) {
                net.minecraft.nbt.CompoundTag beTag = beComp.copyTagWithoutId();
                if (beTag.contains("Items")) {
                    ListTag list = com.ic2port.fabric.v26.util.Nbt121.getList(beTag, "Items", 10);
                    int limit = Math.min(list.size(), 64);
                    int[] best = null;
                    for (int i = 0; i < limit; i++) {
                        net.minecraft.nbt.CompoundTag entry = com.ic2port.fabric.v26.util.Nbt121.listCompound(list, i);
                        if (!entry.isEmpty()) {
                            best = strongerProfile(best, profileRecursive(com.ic2port.fabric.v26.util.ItemNbt1206.decodeItem(entry), depth + 1));
                        }
                    }
                    if (best != null) return best;
                }
            }
            if (customData != null && customData.contains("BlockEntityTag")) {
                var beTag = com.ic2port.fabric.v26.util.Nbt121.getCompound(customData, "BlockEntityTag");
                if (beTag.contains("Items")) {
                    ListTag list = com.ic2port.fabric.v26.util.Nbt121.getList(beTag, "Items", 10);
                    int limit = Math.min(list.size(), 64);
                    int[] best = null;
                    for (int i = 0; i < limit; i++) {
                        net.minecraft.nbt.CompoundTag entry = com.ic2port.fabric.v26.util.Nbt121.listCompound(list, i);
                        if (!entry.isEmpty()) {
                            best = strongerProfile(best, profileRecursive(com.ic2port.fabric.v26.util.ItemNbt1206.decodeItem(entry), depth + 1));
                        }
                    }
                    return best;
                }
            }
        }
        if (stack.is(net.minecraft.tags.ItemTags.BUNDLES) || stack.has(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS)) {
            net.minecraft.world.item.component.BundleContents bundle = stack.get(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS);
            if (bundle != null) {
                int[] best = null;
                for (net.minecraft.world.item.ItemStackTemplate tpl : bundle.items()) {
                    best = strongerProfile(best, profileRecursive(tpl.create(), depth + 1));
                }
                return best;
            }
            if (customData != null && customData.contains("Items")) {
                ListTag list = com.ic2port.fabric.v26.util.Nbt121.getList(customData, "Items", 10);
                int limit = Math.min(list.size(), 64);
                int[] best = null;
                for (int i = 0; i < limit; i++) {
                    net.minecraft.nbt.CompoundTag entry = com.ic2port.fabric.v26.util.Nbt121.listCompound(list, i);
                    if (!entry.isEmpty()) {
                        best = strongerProfile(best, profileRecursive(com.ic2port.fabric.v26.util.ItemNbt1206.decodeItem(entry), depth + 1));
                    }
                }
                return best;
            }
        }
        return null;
    }

    private static String itemPath(ItemStack stack) {
        return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }
}
