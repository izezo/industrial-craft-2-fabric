package com.ic2port.fabric.v121.fluid;

import com.ic2port.core.fluid.FluidCatalog;
import com.ic2port.fabric.v121.Ic2PortFabric1201;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.Fluid;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

import java.util.LinkedHashMap;
import java.util.Map;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.item.ElectricArmorItem1201;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Registered fluid pairs, world blocks and buckets for every core fluid. */
public final class ModFluids1201 {
    public static final Map<String, Fluid> ALL_FLUIDS = new LinkedHashMap<>();
    public static final Map<String, FluidBlock> FLUID_BLOCKS = new LinkedHashMap<>();
    public static final Map<String, Item> BUCKETS = new LinkedHashMap<>();
    private static boolean initialized;

    private ModFluids1201() { }

    public static synchronized void initialize() {
        if (initialized) return;
        initialized = true;
        for (FluidCatalog.FluidDef def : FluidCatalog.all()) {
            Identifier fluidId = Identifier.of(Ic2PortFabric1201.MOD_ID, def.id());
            if (!def.source()) continue;
            String path = def.id();
            int color = color(path);
            int viscosity = viscosity(path);
            Ic2FluidType1201 still = Ic2FluidType1201.createStill(color, viscosity);
            Ic2FluidType1201 flowing = Ic2FluidType1201.createFlowing(color, viscosity);
            still.setPair(still, flowing);
            flowing.setPair(still, flowing);
            Registry.register(Registries.FLUID, fluidId, still);
            Registry.register(Registries.FLUID, id(path + "_flowing"), flowing);
            ALL_FLUIDS.put(path, still);
            ALL_FLUIDS.put(path + "_flowing", flowing);

            int lum = switch (path) {
                case "pahoehoe_lava" -> 12;
                case "hot_coolant" -> 8;
                case "uu_matter" -> 7;
                default -> 0;
            };
            AbstractBlock.Settings blockSettings = AbstractBlock.Settings.copy(Blocks.WATER)
                    .noCollision().dropsNothing().luminance(s -> lum);
            if ("pahoehoe_lava".equals(path)) blockSettings = blockSettings.ticksRandomly();
            String blockPath = path.equals("construction_foam") ? "construction_foam_fluid" : path;
            FluidBlock block = new Ic2FluidBlock1201(path, still,
                    com.ic2port.fabric.v121.util.Reg121.block(Ic2PortFabric1201.MOD_ID, blockPath, blockSettings));
            Registry.register(Registries.BLOCK, id(blockPath), block);
            FLUID_BLOCKS.put(path, block);

            Item.Settings bucketSettings = com.ic2port.fabric.v121.util.Reg121.item(
                    Ic2PortFabric1201.MOD_ID, path + "_bucket",
                    new Item.Settings().recipeRemainder(Items.BUCKET).maxCount(1));
            Item bucket = "biogas".equals(path)
                    ? new BucketItem(still, bucketSettings) {
                        @Override
                        public TypedActionResult<ItemStack> use(
                                World world,
                                PlayerEntity user,
                                Hand hand) {
                            ItemStack st = user.getStackInHand(hand);
                            if (user.isSneaking()) {
                                Item jetpackItem = ModItems1201.byId("jetpack");
                                if (jetpackItem != null) {
                                ItemStack chest = user.getEquippedStack(EquipmentSlot.CHEST);
                                boolean chestValid = (chest.isOf(jetpackItem)
                                        || (ElectricArmorItem1201.isJetpackAttached(chest)
                                        && !ElectricArmorItem1201.isAttachedElectricJetpack(chest)))
                                        && ElectricArmorItem1201.getFuel(chest) <= 30_000 - 500;
                                ItemStack target = chestValid ? chest : ItemStack.EMPTY;
                                if (target.isEmpty()) {
                                    ItemStack other = user.getStackInHand(hand == Hand.MAIN_HAND
                                            ? Hand.OFF_HAND : Hand.MAIN_HAND);
                                    boolean otherValid = (other.isOf(jetpackItem)
                                            || (ElectricArmorItem1201.isJetpackAttached(other)
                                            && !ElectricArmorItem1201.isAttachedElectricJetpack(other)))
                                            && ElectricArmorItem1201.getFuel(other) <= 30_000 - 500;
                                    if (otherValid) {
                                        target = other;
                                    }
                                }
                                    if (!target.isEmpty()) {
                                        if (!world.isClient) {
                                            ElectricArmorItem1201.addFuel(target, 1000);
                                            if (!user.getAbilities().creativeMode) {
                                                ItemStack emptyBucket = new ItemStack(Items.BUCKET);
                                                st.decrement(1);
                                                if (st.isEmpty()) {
                                                    user.setStackInHand(hand, emptyBucket);
                                                } else if (!user.getInventory().insertStack(emptyBucket)) {
                                                    user.dropItem(emptyBucket, false);
                                                }
                                                return TypedActionResult.success(user.getStackInHand(hand), false);
                                            }
                                        }
                                        return TypedActionResult.success(st, world.isClient);
                                    }
                                }
                            }
                            return super.use(world, user, hand);
                        }
                    }
                    : new BucketItem(still, bucketSettings);
            Registry.register(Registries.ITEM, id(path + "_bucket"), bucket);
            BUCKETS.put(path, bucket);
        }
    }

    public static FluidBlock blockFor(Fluid fluid) {
        String path = Registries.FLUID.getId(fluid).getPath();
        if (path.endsWith("_flowing")) path = path.substring(0, path.length() - 8);
        return FLUID_BLOCKS.get(path);
    }

    public static Item bucketFor(Fluid fluid) {
        String path = Registries.FLUID.getId(fluid).getPath();
        if (path.endsWith("_flowing")) path = path.substring(0, path.length() - 8);
        return BUCKETS.getOrDefault(path, Items.BUCKET);
    }

    private static Identifier id(String path) { return Identifier.of(Ic2PortFabric1201.MOD_ID, path); }

    private static int viscosity(String path) {
        if (path.contains("steam") || path.equals("air") || path.contains("hydrogen")
                || path.contains("oxygen") || path.contains("methane")) return 200;
        if (path.contains("lava") || path.contains("cryotheum")) return 3000;
        return 1000;
    }

    private static int color(String path) {
        if (path.contains("foam")) return 0xEEEEEE;
        if (path.equals("hot_water")) return 0x33B5E5;
        if (path.contains("hot") || path.contains("lava")) return 0xFF6600;
        if (path.contains("uu")) return 0x9933FF;
        if (path.contains("biogas") || path.contains("biomass")) return 0x66AA33;
        if (path.contains("hydrogen")) return 0x66FFFF;
        if (path.contains("oxygen") || path.equals("air")) return 0xAADDFF;
        if (path.contains("steam")) return 0xEEEEEE;
        if (path.contains("cryotheum")) return 0x66CCFF;
        if (path.contains("heavy_water")) return 0x2255AA;
        return 0x4499DD;
    }
}
