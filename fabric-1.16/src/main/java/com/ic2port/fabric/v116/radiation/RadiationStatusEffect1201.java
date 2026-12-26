package com.ic2port.fabric.v116.radiation;

import com.ic2port.fabric.v116.Ic2DamageTypes1201;
import com.ic2port.fabric.v116.Ic2PortFabric1201;
import com.ic2port.fabric.v116.config.Ic2Config1201;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import com.ic2port.fabric.v116.util.Reg119;
import net.minecraft.util.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import com.ic2port.fabric.v116.item.ContainmentBoxItem1201;
import com.ic2port.fabric.v116.item.ElectricArmorItem1201;
import com.ic2port.fabric.v116.item.UtilityToolItem1201;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtList;

/** IC2 Radiation status effect and server-side inventory/hazmat evaluation. */
public final class RadiationStatusEffect1201 extends StatusEffect {
    public static final RadiationStatusEffect1201 RADIATION = new RadiationStatusEffect1201();

    private RadiationStatusEffect1201() {
        super(StatusEffectType.HARMFUL, 0x66BB22);
    }

    public static void initialize() {
        Registry.register(Reg119.STATUS_EFFECT, new Identifier(Ic2PortFabric1201.MOD_ID, "radiation"), RADIATION);
    }

    @Override public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override public void applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (!entity.world.isClient) {
            entity.damage(Ic2DamageTypes1201.source(entity.world,
                    Ic2DamageTypes1201.RADIATION, com.ic2port.fabric.v116.util.Damage119.magic(entity.world)),
                    1.0f * (amplifier + 1));
        }
    }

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
        if (!"ic2port".equals(/*fq*/com.ic2port.fabric.v116.util.Reg119.ITEM.getId(stack.getItem()).getNamespace())) return null;
        String path = itemPath(stack);
        switch (path) {
    case "rtg_pellet":
    case "radioisotope_heat_generator_pellet":
return new int[]{40, 0};
    case "uranium_238":
    case "small_uranium_238":
    case "tiny_uranium_238":
    case "tiny_pile_of_uranium_238":
    case "small_uranium_238_dust":
return new int[]{200, 0};
    case "uranium_fuel_rod":
    case "dual_uranium_fuel_rod":
    case "quad_uranium_fuel_rod":
    case "mox_fuel_rod":
    case "dual_mox_fuel_rod":
    case "quad_mox_fuel_rod":
    case "dual_uranium":
    case "quad_uranium":
    case "dual_mox":
    case "quad_mox":
return new int[]{200, 1};
    case "near_depleted_uranium_fuel_rod":
    case "near_depleted_dual_uranium_fuel_rod":
    case "near_depleted_quad_uranium_fuel_rod":
    case "near_depleted_mox_fuel_rod":
    case "near_depleted_dual_mox_fuel_rod":
    case "near_depleted_quad_mox_fuel_rod":
return new int[]{300, 1};
    case "re_enriched_uranium_fuel_rod":
    case "re_enriched_dual_uranium_fuel_rod":
    case "re_enriched_quad_uranium_fuel_rod":
    case "re_enriched_mox_fuel_rod":
    case "re_enriched_dual_mox_fuel_rod":
    case "re_enriched_quad_mox_fuel_rod":
return new int[]{600, 1};
    case "uranium":
    case "uranium_pellet":
    case "uranium_ingot":
    case "uranium_fuel_ingot":
    case "enriched_uranium_nuclear_fuel":
return new int[]{1200, 1};
    case "uranium_235":
    case "small_uranium_235":
    case "tiny_uranium_235":
    case "small_uranium_235_dust":
    case "plutonium":
    case "small_plutonium":
    case "tiny_plutonium":
    case "small_plutonium_dust":
    case "uranium_drop":
    case "plutonium_drop":
    case "uranium_block":
return new int[]{3000, 1};
    case "mox":
    case "mox_pellet":
    case "mox_fuel":
    case "mox_fuel_ingot":
    case "mox_nuclear_fuel":
return new int[]{6000, 1};
    default:
if (path.startsWith("depleted_")) return new int[]{200, 1};
if (path.startsWith("near_depleted_")) return new int[]{300, 1};
if (path.startsWith("re_enriched_")) return new int[]{600, 1};
return null;
}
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
        if (entity instanceof PlayerEntity) { PlayerEntity player = (PlayerEntity) (entity); 
            for (int i = 0; i < player.inventory.size(); i++) {
                best = strongerProfile(best, profileOrToolbox(player.inventory.getStack(i)));
            }
            if (player.currentScreenHandler != null) {
                best = strongerProfile(best, profileOrToolbox(player.inventory.getCursorStack()));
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
        if (stack.getItem() instanceof UtilityToolItem1201
                && ((UtilityToolItem1201) (stack.getItem())).kind() == UtilityToolItem1201.Kind.TOOLBOX
                && stack.getTag() != null && stack.getTag().contains("toolbox")) { UtilityToolItem1201 tool = (UtilityToolItem1201) (stack.getItem()); 
            NbtList list = stack.getTag().getList("toolbox", 10);
            int[] best = null;
            for (int i = 0; i < list.size(); i++) {
                if (!list.getCompound(i).isEmpty()) {
                    best = strongerProfile(best, profileRecursive(ItemStack.fromNbt(list.getCompound(i)), depth + 1));
                }
            }
            return best;
        }
        String p = itemPath(stack);
        boolean isSafeOrShulker = "personal_safe".equals(p) || "personal_chest".equals(p)
                || (stack.getItem() instanceof BlockItem && ((BlockItem) stack.getItem()).getBlock() instanceof ShulkerBoxBlock);
        if (isSafeOrShulker && stack.getTag() != null && stack.getTag().contains("BlockEntityTag")) {
            net.minecraft.nbt.NbtCompound beTag = stack.getTag().getCompound("BlockEntityTag");
            if (beTag.contains("Items")) {
                NbtList list = beTag.getList("Items", 10);
                int[] best = null;
                for (int i = 0; i < list.size(); i++) {
                    if (!list.getCompound(i).isEmpty()) {
                        best = strongerProfile(best, profileRecursive(ItemStack.fromNbt(list.getCompound(i)), depth + 1));
                    }
                }
                return best;
            }
        }
        if (com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.AIR) && stack.getTag() != null && stack.getTag().contains("Items")) {
            NbtList list = stack.getTag().getList("Items", 10);
            int[] best = null;
            for (int i = 0; i < list.size(); i++) {
                if (!list.getCompound(i).isEmpty()) {
                    best = strongerProfile(best, profileRecursive(ItemStack.fromNbt(list.getCompound(i)), depth + 1));
                }
            }
            return best;
        }
        return null;
    }

    private static String itemPath(ItemStack stack) {
        return stack.isEmpty() ? "" : Reg119.ITEM.getId(stack.getItem()).getPath();
    }
}
