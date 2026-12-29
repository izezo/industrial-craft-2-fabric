package com.ic2port.fabric.v26.fluid;

import com.ic2port.core.fluid.FluidCatalog;
import com.ic2port.fabric.v26.Ic2PortFabric1201;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;

/** Registered fluid pairs, world blocks and buckets for every core fluid. */
public final class ModFluids1201 {
    public static final Map<String, Fluid> ALL_FLUIDS = new LinkedHashMap<>();
    public static final Map<String, LiquidBlock> FLUID_BLOCKS = new LinkedHashMap<>();
    public static final Map<String, Item> BUCKETS = new LinkedHashMap<>();
    private static boolean initialized;

    private ModFluids1201() { }

    public static synchronized void initialize() {
        if (initialized) return;
        initialized = true;
        for (FluidCatalog.FluidDef def : FluidCatalog.all()) {
            Identifier fluidId = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, def.id());
            if (!def.source()) continue;
            String path = def.id();
            int color = color(path);
            int viscosity = viscosity(path);
            //? if <26.4 {
            Ic2FluidType1201 still = Ic2FluidType1201.createStill(color, viscosity);
            Ic2FluidType1201 flowing = Ic2FluidType1201.createFlowing(color, viscosity);
            still.setPair(still, flowing);
            flowing.setPair(still, flowing);
            Registry.register(BuiltInRegistries.FLUID, fluidId, still);
            Registry.register(BuiltInRegistries.FLUID, id(path + "_flowing"), flowing);
            ALL_FLUIDS.put(path, still);
            ALL_FLUIDS.put(path + "_flowing", flowing);
            //? } else {
            /*Ic2FluidType1201 still = Ic2FluidType1201.createUnified(path, color, viscosity);
            Registry.register(BuiltInRegistries.FLUID, fluidId, still);
            ALL_FLUIDS.put(path, still);*///? }

            int lum = switch (path) {
                case "pahoehoe_lava" -> 12;
                case "hot_coolant" -> 8;
                case "uu_matter" -> 7;
                default -> 0;
            };
            BlockBehaviour.Properties blockSettings = BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
                    .noCollision().noLootTable().lightLevel(s -> lum);
            if ("pahoehoe_lava".equals(path)) blockSettings = blockSettings.randomTicks();
            String blockPath = path.equals("construction_foam") ? "construction_foam_fluid" : path;
            LiquidBlock block = new Ic2FluidBlock1201(path, still,
                    com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, blockPath, blockSettings));
            Registry.register(BuiltInRegistries.BLOCK, id(blockPath), block);
            FLUID_BLOCKS.put(path, block);

            Item.Properties bucketSettings = com.ic2port.fabric.v26.util.Reg121.item(
                    Ic2PortFabric1201.MOD_ID, path + "_bucket",
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1));
            Item bucket = "biogas".equals(path)
                    ? new BucketItem(still, bucketSettings) {
                        @Override
                        public net.minecraft.world.InteractionResult use(
                                Level world,
                                Player user,
                                InteractionHand hand) {
                            ItemStack st = user.getItemInHand(hand);
                            if (user.isShiftKeyDown()) {
                                Item jetpackItem = ModItems1201.byId("jetpack");
                                if (jetpackItem != null) {
                                ItemStack chest = user.getItemBySlot(EquipmentSlot.CHEST);
                                boolean chestValid = (chest.is(jetpackItem)
                                        || (ElectricArmorItem1201.isJetpackAttached(chest)
                                        && !ElectricArmorItem1201.isAttachedElectricJetpack(chest)))
                                        && ElectricArmorItem1201.getFuel(chest) <= 30_000 - 500;
                                ItemStack target = chestValid ? chest : ItemStack.EMPTY;
                                if (target.isEmpty()) {
                                    ItemStack other = user.getItemInHand(hand == InteractionHand.MAIN_HAND
                                            ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
                                    boolean otherValid = (other.is(jetpackItem)
                                            || (ElectricArmorItem1201.isJetpackAttached(other)
                                            && !ElectricArmorItem1201.isAttachedElectricJetpack(other)))
                                            && ElectricArmorItem1201.getFuel(other) <= 30_000 - 500;
                                    if (otherValid) {
                                        target = other;
                                    }
                                }
                                    if (!target.isEmpty()) {
                                        if (!world.isClientSide()) {
                                            ElectricArmorItem1201.addFuel(target, 1000);
                                            if (!user.getAbilities().instabuild) {
                                                ItemStack emptyBucket = new ItemStack(Items.BUCKET);
                                                st.shrink(1);
                                                if (st.isEmpty()) {
                                                    user.setItemInHand(hand, emptyBucket);
                                                } else if (!user.getInventory().add(emptyBucket)) {
                                                    com.ic2port.fabric.v26.util.World121.dropItem(user, emptyBucket, false);
                                                }
                                                return com.ic2port.fabric.v26.util.Res121.success(user.getItemInHand(hand), false);
                                            }
                                        }
                                        return com.ic2port.fabric.v26.util.Res121.success(st, world.isClientSide());
                                    }
                                }
                            }
                            return super.use(world, user, hand);
                        }
                    }
                    : new BucketItem(still, bucketSettings);
            Registry.register(BuiltInRegistries.ITEM, id(path + "_bucket"), bucket);
            BUCKETS.put(path, bucket);
        }
    }

    public static LiquidBlock blockFor(Fluid fluid) {
        String path = BuiltInRegistries.FLUID.getKey(fluid).getPath();
        if (path.endsWith("_flowing")) path = path.substring(0, path.length() - 8);
        return FLUID_BLOCKS.get(path);
    }

    public static Item bucketFor(Fluid fluid) {
        String path = BuiltInRegistries.FLUID.getKey(fluid).getPath();
        if (path.endsWith("_flowing")) path = path.substring(0, path.length() - 8);
        return BUCKETS.getOrDefault(path, Items.BUCKET);
    }

    public static net.minecraft.resources.ResourceKey<Item> bucketKeyFor(String path) {
        return net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, id(path + "_bucket"));
    }

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, path); }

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
