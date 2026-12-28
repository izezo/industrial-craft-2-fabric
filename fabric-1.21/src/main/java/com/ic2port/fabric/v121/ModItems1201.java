package com.ic2port.fabric.v121;

import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.core.content.ItemCatalog;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.core.tool.ToolCatalog;
import com.ic2port.fabric.v121.item.ChargeableItem1201;
import com.ic2port.fabric.v121.item.ElectricArmorItem1201;
import com.ic2port.fabric.v121.item.ElectricToolItem1201;
import com.ic2port.fabric.v121.item.ElectricWrenchItem1201;
import com.ic2port.fabric.v121.item.Ic2ArmorMaterials;
import com.ic2port.fabric.v121.item.UpgradeItem1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import net.minecraft.item.ArmorItem;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.ic2port.core.energy.RotorSpec;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.fabric.v121.crop.DrinkableMugItem1201;
import com.ic2port.fabric.v121.energy.CableBlock1201;
import com.ic2port.fabric.v121.energy.StorageBlock1201;
import com.ic2port.fabric.v121.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v121.item.CFSprayerItem1201;
import com.ic2port.fabric.v121.item.ChainsawItem1201;
import com.ic2port.fabric.v121.item.ContainmentBoxItem1201;
import com.ic2port.fabric.v121.item.CraftingToolItem1201;
import com.ic2port.fabric.v121.item.CropSticksItem1201;
import com.ic2port.fabric.v121.item.CropnalyzerItem1201;
import com.ic2port.fabric.v121.item.DiagnosticMeterItem1201;
import com.ic2port.fabric.v121.item.ElectricHoeItem1201;
import com.ic2port.fabric.v121.item.FluidCellItem1201;
import com.ic2port.fabric.v121.item.FuelCanItem1201;
import com.ic2port.fabric.v121.item.GuideBookItem1201;
import com.ic2port.fabric.v121.item.Ic2BoatItem1201;
import com.ic2port.fabric.v121.item.MilkWartItem1201;
import com.ic2port.fabric.v121.item.MiningLaserItem1201;
import com.ic2port.fabric.v121.item.NanoSaberItem1201;
import com.ic2port.fabric.v121.item.TerraWartItem1201;
import com.ic2port.fabric.v121.item.TreetapItem1201;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import com.ic2port.fabric.v121.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v121.special.AccessCardItem1201;
import com.ic2port.fabric.v121.special.CableDecorationItem1201;
import com.ic2port.fabric.v121.special.DynamiteItem1201;
import com.ic2port.fabric.v121.special.FrequencyTransmitterItem1201;
import com.ic2port.fabric.v121.special.ScrapBoxItem1201;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.BlockItem;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
//? if <1.21.2 {
import net.minecraft.item.ToolMaterials;
//? }
import net.minecraft.nbt.NbtCompound;
import net.minecraft.recipe.Ingredient;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** Material, component, tool and upgrade item registrations for 1.20.1. */
public final class ModItems1201 {
    public static final List<Item> ALL_ITEMS = new ArrayList<Item>();
    public static final Map<String, Item> BY_ID = new LinkedHashMap<String, Item>();

    // Special references for UU-Matter system
    public static final Item UU_MATTER = new Item(com.ic2port.fabric.v121.util.Reg121.item(Ic2PortFabric1201.MOD_ID, "uu_matter", new Item.Settings().maxCount(64)));
    public static final Item MEMORY_CRYSTAL = new Item(com.ic2port.fabric.v121.util.Reg121.item(Ic2PortFabric1201.MOD_ID, "crystal_memory", new Item.Settings().maxCount(1)));
    public static final Item PATTERN_STORAGE = Registries.ITEM.get(
            Identifier.of(Ic2PortFabric1201.MOD_ID, "pattern_storage"));

    //? if <1.21.2 {
    public static final ToolMaterial BRONZE_TOOL_MATERIAL = new ToolMaterial() {
        @Override public int getDurability() { return 350; }
        @Override public float getMiningSpeedMultiplier() { return 6.0f; }
        @Override public float getAttackDamage() { return 2.0f; }
        @Override public net.minecraft.registry.tag.TagKey<net.minecraft.block.Block> getInverseTag() {
            return net.minecraft.registry.tag.BlockTags.INCORRECT_FOR_IRON_TOOL;
        }
        @Override public int getEnchantability() { return 13; }
        @Override public Ingredient getRepairIngredient() {
            return Ingredient.ofItems(
                    Registries.ITEM.get(Identifier.of(Ic2PortFabric1201.MOD_ID, "bronze_ingot")));
        }
    };
    //? } else {
    /*public static final ToolMaterial BRONZE_TOOL_MATERIAL = new ToolMaterial(
            net.minecraft.registry.tag.BlockTags.INCORRECT_FOR_IRON_TOOL,
            350, 6.0f, 2.0f, 13,
            net.minecraft.registry.tag.TagKey.of(net.minecraft.registry.RegistryKeys.ITEM,
                    Identifier.of("c", "ingots/bronze")));*/
    //? }

    public static final Item WRENCH = register("wrench",
            new WrenchItem1201(iSet("wrench", new Item.Settings().maxCount(1).maxDamage(250))));
    public static final Item BATTERY = register("battery",
            new ChargeableItem1201(iSet("battery", new Item.Settings().maxCount(1)), 10_000));
    public static final Item ENERGY_CRYSTAL = register("energy_crystal",
            new ChargeableItem1201(iSet("energy_crystal", new Item.Settings().maxCount(1)), 1_000_000));
    public static final Item LAPOTRON_CRYSTAL = register("lapotron_crystal",
            new ChargeableItem1201(iSet("lapotron_crystal", new Item.Settings().maxCount(1)), 10_000_000));

    static {
        for (var alias : ContentAliases1201.blocks().entrySet()) {
            var blockId = Identifier.of(Ic2PortFabric1201.MOD_ID, alias.getValue());
            if (!Registries.BLOCK.containsId(blockId)) throw new IllegalStateException("Missing alias block: " + blockId);
            register(alias.getKey(), new BlockItem(Registries.BLOCK.get(blockId), com.ic2port.fabric.v121.util.Reg121.blockItem(Ic2PortFabric1201.MOD_ID, alias.getKey(), new Item.Settings())) {
                @Override
                public void appendBlocks(Map<Block, Item> map, Item item) {
                    // Aliases must not replace the canonical pick-block/drop item.
                }
            });
        }
        register("frequency_transmitter", new FrequencyTransmitterItem1201(iSet("frequency_transmitter", new Item.Settings().maxCount(1))));
        register("te_frequency_transmitter", new FrequencyTransmitterItem1201(iSet("te_frequency_transmitter", new Item.Settings().maxCount(1))));
        register("scrap_box", new ScrapBoxItem1201(iSet("scrap_box", new Item.Settings())));
        register("sticky_dynamite", new DynamiteItem1201(true, iSet("sticky_dynamite", new Item.Settings())));
        register("obscurator", new CableDecorationItem1201(true, 0xffffff, iSet("obscurator", new Item.Settings().maxCount(1))));
        register("painter", new CableDecorationItem1201(false, 0xffffff, iSet("painter", new Item.Settings().maxCount(1))));
        for (DyeColor color : DyeColor.values())
            register("painter_" + color.asString(), new CableDecorationItem1201(false, color.getFireworkColor(), iSet("painter_" + color.asString(), new Item.Settings().maxCount(1).maxDamage(32))));
        register("treetap", new TreetapItem1201(false, iSet("treetap", new Item.Settings().maxDamage(16))));
        register("electric_treetap", new TreetapItem1201(true, iSet("electric_treetap", new Item.Settings().maxCount(1))));
        register("crop_sticks", new CropSticksItem1201(iSet("crop_sticks", new Item.Settings()), ModBlocks1201.CROP));
        register("cropnalyzer", new CropnalyzerItem1201(iSet("cropnalyzer", new Item.Settings().maxCount(1))));
        register("containment_box", new ContainmentBoxItem1201(iSet("containment_box", new Item.Settings().maxCount(1))));
        register("rubber_boat", new Ic2BoatItem1201("rubber", iSet("rubber_boat", new Item.Settings().maxCount(1))));
        register("carbon_boat", new Ic2BoatItem1201("carbon", iSet("carbon_boat", new Item.Settings().maxCount(1))));
        register("electric_boat", new Ic2BoatItem1201("electric", iSet("electric_boat", new Item.Settings().maxCount(1).fireproof())));
        register("wind_meter", new DiagnosticMeterItem1201(
                DiagnosticMeterItem1201.Kind.WIND_METER, iSet("wind_meter", new Item.Settings())));
        register("thermometer", new DiagnosticMeterItem1201(
                DiagnosticMeterItem1201.Kind.THERMOMETER, iSet("thermometer", new Item.Settings())));
        register("meter", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.EU_READER, iSet("meter", new Item.Settings()), 0));
        register("terra_wart", new TerraWartItem1201(iSet("terra_wart", new Item.Settings())));
        register("milk_wart", new MilkWartItem1201(iSet("milk_wart", new Item.Settings())));
        register("personal_safe_card", new AccessCardItem1201(iSet("personal_safe_card", new Item.Settings())));
        register("trade_o_mat_card", new AccessCardItem1201(iSet("trade_o_mat_card", new Item.Settings())));
        int emptyCanMax = ItemCatalog.find("fuel_can_empty") != null ? ItemCatalog.find("fuel_can_empty").maxStack() : 16;
        Item fuelCanEmpty = register("fuel_can_empty", new Item(iSet("fuel_can_empty", new Item.Settings().maxCount(emptyCanMax))));
        register("fuel_can_full", new FuelCanItem1201(
                iSet("fuel_can_full", new Item.Settings().maxCount(1).recipeRemainder(fuelCanEmpty))));
        register("filled_fuel_can", new FuelCanItem1201(
                iSet("filled_fuel_can", new Item.Settings().maxCount(1).recipeRemainder(fuelCanEmpty))));
        register("bronze_wrench", new WrenchItem1201(iSet("bronze_wrench", new Item.Settings().maxCount(1).maxDamage(160))));
        register("wrench_maintenance", new WrenchItem1201(iSet("wrench_maintenance", new Item.Settings().maxCount(1).maxDamage(500))));
        register("universal_wrench", new WrenchItem1201(iSet("universal_wrench", new Item.Settings().maxCount(1).maxDamage(500))));
        //? if <1.21.2 {
        register("bronze_hoe", new HoeItem(BRONZE_TOOL_MATERIAL, iSet("bronze_hoe", new Item.Settings()).attributeModifiers(HoeItem.createAttributeModifiers(BRONZE_TOOL_MATERIAL, -2, -1.0f))));
        register("bronze_pickaxe", new PickaxeItem(BRONZE_TOOL_MATERIAL, iSet("bronze_pickaxe", new Item.Settings()).attributeModifiers(PickaxeItem.createAttributeModifiers(BRONZE_TOOL_MATERIAL, 1, -2.8f))));
        register("bronze_axe", new AxeItem(BRONZE_TOOL_MATERIAL, iSet("bronze_axe", new Item.Settings()).attributeModifiers(AxeItem.createAttributeModifiers(BRONZE_TOOL_MATERIAL, 6.0f, -3.1f))));
        register("bronze_shovel", new ShovelItem(BRONZE_TOOL_MATERIAL, iSet("bronze_shovel", new Item.Settings()).attributeModifiers(ShovelItem.createAttributeModifiers(BRONZE_TOOL_MATERIAL, 1.5f, -3.0f))));
        register("bronze_sword", new SwordItem(BRONZE_TOOL_MATERIAL, iSet("bronze_sword", new Item.Settings()).attributeModifiers(SwordItem.createAttributeModifiers(BRONZE_TOOL_MATERIAL, 3, -2.4f))));
        register("crowbar", new PickaxeItem(BRONZE_TOOL_MATERIAL, iSet("crowbar", new Item.Settings()).attributeModifiers(PickaxeItem.createAttributeModifiers(BRONZE_TOOL_MATERIAL, 2, -2.6f))));
        //? } else if <1.21.5 {
        /*register("bronze_hoe", new HoeItem(BRONZE_TOOL_MATERIAL, -2.0f, -1.0f, iSet("bronze_hoe", new Item.Settings())));
        register("bronze_pickaxe", new PickaxeItem(BRONZE_TOOL_MATERIAL, 1.0f, -2.8f, iSet("bronze_pickaxe", new Item.Settings())));
        register("bronze_axe", new AxeItem(BRONZE_TOOL_MATERIAL, 6.0f, -3.1f, iSet("bronze_axe", new Item.Settings())));
        register("bronze_shovel", new ShovelItem(BRONZE_TOOL_MATERIAL, 1.5f, -3.0f, iSet("bronze_shovel", new Item.Settings())));
        register("bronze_sword", new SwordItem(BRONZE_TOOL_MATERIAL, 3.0f, -2.4f, iSet("bronze_sword", new Item.Settings())));
        register("crowbar", new PickaxeItem(BRONZE_TOOL_MATERIAL, 2.0f, -2.6f, iSet("crowbar", new Item.Settings())));*/
        //? } else {
        /*register("bronze_hoe", new HoeItem(BRONZE_TOOL_MATERIAL, -2.0f, -1.0f, iSet("bronze_hoe", new Item.Settings())));
        register("bronze_pickaxe", new Item(iSet("bronze_pickaxe", new Item.Settings()).pickaxe(BRONZE_TOOL_MATERIAL, 1.0f, -2.8f)));
        register("bronze_axe", new AxeItem(BRONZE_TOOL_MATERIAL, 6.0f, -3.1f, iSet("bronze_axe", new Item.Settings())));
        register("bronze_shovel", new ShovelItem(BRONZE_TOOL_MATERIAL, 1.5f, -3.0f, iSet("bronze_shovel", new Item.Settings())));
        register("bronze_sword", new Item(iSet("bronze_sword", new Item.Settings()).sword(BRONZE_TOOL_MATERIAL, 3.0f, -2.4f)));
        register("crowbar", new Item(iSet("crowbar", new Item.Settings()).pickaxe(BRONZE_TOOL_MATERIAL, 2.0f, -2.6f)));*/
        //? }
        register("advanced_mining_laser", new MiningLaserItem1201(iSet("advanced_mining_laser", new Item.Settings())));
        register("quantum_saber", new NanoSaberItem1201(iSet("quantum_saber", new Item.Settings())));
        register("upgrade_kit_mfsu", new Item(iSet("upgrade_kit_mfsu", new Item.Settings().maxCount(16))) {
            @Override
            public ActionResult useOnBlock(ItemUsageContext context) {
                var world = context.getWorld();
                var pos = context.getBlockPos();
                var player = context.getPlayer();
                var state = world.getBlockState(pos);
                String blockPath = Registries.BLOCK.getId(state.getBlock()).getPath();
                String targetPath = "mfe".equals(blockPath) ? "mfsu"
                        : ("chargepad_mfe".equals(blockPath) ? "chargepad_mfsu" : null);
                if (targetPath == null) return ActionResult.PASS;
                if (player != null && !Ic2PortFabric1201.canModifyWorld(
                        world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
                    return ActionResult.FAIL;
                }
                if (world.isClient) return ActionResult.SUCCESS;
                if (world.getBlockEntity(pos) instanceof StorageBlockEntity1201 oldStorage) {
                    NbtCompound saved = oldStorage.createNbt(world.getRegistryManager());
                    var mfsuBlock = Registries.BLOCK.get(Identifier.of(Ic2PortFabric1201.MOD_ID, targetPath));
                    if (mfsuBlock != Blocks.AIR) {
                        var facing = state.contains(StorageBlock1201.FACING)
                                ? state.get(StorageBlock1201.FACING)
                                : Direction.NORTH;
                        oldStorage.clear();
                        oldStorage.clearLegacyArmor();
                        world.setBlockState(pos, mfsuBlock.getDefaultState()
                                .with(StorageBlock1201.FACING, facing));
                        if (world.getBlockEntity(pos) instanceof StorageBlockEntity1201 newStorage) {
                            saved.remove("storage");
                            com.ic2port.fabric.v121.util.View121.readBlockEntity(newStorage, saved, world.getRegistryManager());
                            newStorage.markDirty();
                        }
                        if (player == null || !player.isCreative()) context.getStack().decrement(1);
                        return ActionResult.CONSUME;
                    }
                }
                return ActionResult.PASS;
            }
        });
        register("iodine_tablet", new Item(iSet("iodine_tablet", new Item.Settings())) {
            @Override
            public TypedActionResult<ItemStack> use(
                    World world,
                    PlayerEntity user,
                    Hand hand) {
                ItemStack stack = user.getStackInHand(hand);
                var effect = user.getStatusEffect(RadiationStatusEffect1201.RADIATION);
                if (effect == null) {
                    return TypedActionResult.pass(stack);
                }
                if (!world.isClient) {
                    int dur = effect.getDuration();
                    int amp = effect.getAmplifier();
                    int needed = Math.min(stack.getCount(), Math.max(1, (dur + 19) / 20));
                    int remaining = dur - needed * 20;
                    user.removeStatusEffect(RadiationStatusEffect1201.RADIATION);
                    if (remaining > 0) {
                        user.addStatusEffect(new StatusEffectInstance(
                                RadiationStatusEffect1201.RADIATION,
                                remaining, amp, false, true, true));
                    }
                    if (!user.getAbilities().creativeMode) {
                        stack.decrement(needed);
                    }
                }
                return TypedActionResult.success(stack, world.isClient);
            }
        });
        register("hydration_cell", new Item(iSet("hydration_cell", new Item.Settings().maxCount(1).maxDamage(10))));
        register("filled_tin_can", new Item(iSet("filled_tin_can", new Item.Settings())) {
            @Override
            public TypedActionResult<ItemStack> use(
                    World world,
                    PlayerEntity user,
                    Hand hand) {
                ItemStack stack = user.getStackInHand(hand);
                if (!user.canConsume(false)) {
                    return TypedActionResult.pass(stack);
                }
                if (!world.isClient) {
                    int missing = Math.max(0, 20 - user.getHungerManager().getFoodLevel());
                    int eat = Math.min(stack.getCount(), (missing + 1) / 2);
                    if (eat <= 0) return TypedActionResult.pass(stack);
                    user.getHungerManager().add(eat * 2, 0.6f);
                    if (!user.getAbilities().creativeMode) {
                        stack.decrement(eat);
                        Item tinCan = byId("tin_can");
                        if (tinCan != null) {
                            int rem = eat;
                            while (rem > 0) {
                                int chunk = Math.min(rem, tinCan.getMaxCount());
                                user.getInventory().offerOrDrop(new ItemStack(tinCan, chunk));
                                rem -= chunk;
                            }
                        }
                    }
                }
                return TypedActionResult.success(stack, world.isClient);
            }
        });
        register("forge_hammer", new CraftingToolItem1201(80, iSet("forge_hammer", new Item.Settings().maxDamage(80))));
        register("cutter", new CraftingToolItem1201(60, iSet("cutter", new Item.Settings().maxDamage(60))));
        register("wire_cutter", new CraftingToolItem1201(60, iSet("wire_cutter", new Item.Settings().maxDamage(60))));
        register("cutting_blade_iron", new Item(iSet("cutting_blade_iron", new Item.Settings().maxDamage(1000))));
        register("cutting_blade_steel", new Item(iSet("cutting_blade_steel", new Item.Settings().maxDamage(2500))));
        register("cutting_blade_refined_iron", new Item(iSet("cutting_blade_refined_iron", new Item.Settings().maxDamage(2500))));
        register("cutting_blade_diamond", new Item(iSet("cutting_blade_diamond", new Item.Settings().maxDamage(10000))));
        register("diamond_block_cutting_blade", new Item(iSet("diamond_block_cutting_blade", new Item.Settings().maxDamage(10000))));
        register("nano_saber", new NanoSaberItem1201(iSet("nano_saber", new Item.Settings())));
        register("od_scanner", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.OD_SCANNER, iSet("od_scanner", new Item.Settings()), 10_000));
        register("advanced_scanner", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.OV_SCANNER, iSet("advanced_scanner", new Item.Settings()), 10_000));
        register("eu_reader", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.EU_READER, iSet("eu_reader", new Item.Settings()), 0));
        register("tool_box", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.TOOLBOX, iSet("tool_box", new Item.Settings()), 0));
        register("remote", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.DYNAMITE_REMOTE, iSet("remote", new Item.Settings()), 0));
        register("single_use_battery", new ChargeableItem1201.SingleUseBatteryItem1201(iSet("single_use_battery", new Item.Settings().maxCount(16)), 1_200));
        register("re_battery", new ChargeableItem1201(iSet("re_battery", new Item.Settings().maxCount(1)), 10_000));
        register("advanced_battery", new ChargeableItem1201(iSet("advanced_battery", new Item.Settings().maxCount(1)), 100_000));
        register("advanced_re_battery", new ChargeableItem1201(iSet("advanced_re_battery", new Item.Settings().maxCount(1)), 100_000));
        register("charging_re_battery", new ChargeableItem1201.ChargingBatteryItem1201(
                iSet("charging_re_battery", new Item.Settings().maxCount(1)), 40_000, 128));
        register("advanced_charging_re_battery", new ChargeableItem1201.ChargingBatteryItem1201(
                iSet("advanced_charging_re_battery", new Item.Settings().maxCount(1)), 400_000, 1_024));
        register("charging_energy_crystal", new ChargeableItem1201.ChargingBatteryItem1201(
                iSet("charging_energy_crystal", new Item.Settings().maxCount(1)), 4_000_000, 8_192));
        register("charging_lapotron_crystal", new ChargeableItem1201.ChargingBatteryItem1201(
                iSet("charging_lapotron_crystal", new Item.Settings().maxCount(1)), 40_000_000, 32_768));
        // Register UU-Matter system items with proper references
        ALL_ITEMS.add(UU_MATTER);
        BY_ID.put("uu_matter", UU_MATTER);
        Registry.register(Registries.ITEM, Identifier.of(Ic2PortFabric1201.MOD_ID, "uu_matter"), UU_MATTER);

        ALL_ITEMS.add(MEMORY_CRYSTAL);
        BY_ID.put("crystal_memory", MEMORY_CRYSTAL);
        Registry.register(Registries.ITEM, Identifier.of(Ic2PortFabric1201.MOD_ID, "crystal_memory"), MEMORY_CRYSTAL);

        BY_ID.put("pattern_storage", PATTERN_STORAGE);

        // Register armor first (to avoid conflicts with ItemCatalog)
        for (ArmorCatalog.ArmorSpec spec : ArmorCatalog.all()) {
            Ic2ArmorMaterials material = getMaterial(spec);
            //? if <1.21.2 {
            ArmorItem.Type type = getArmorType(spec.type());
            //? } else {
            /*net.minecraft.item.equipment.EquipmentType type = getArmorType(spec.type());*/
            //? }
            int maxDmg = material.getDurability(type);
            Item.Settings armorSettings = iSet(spec.id(), new Item.Settings().maxCount(1));
            if (maxDmg > 0) armorSettings.maxDamage(maxDmg);
            register(spec.id(), new ElectricArmorItem1201(
                    armorSettings, material.entry(), type, spec));
        }

        for (ToolCatalog.ToolSpec spec : ToolCatalog.all()) {
            switch (spec.id()) {
                case "electric_wrench":
                    register(spec.id(), new ElectricWrenchItem1201(
                            iSet(spec.id(), new Item.Settings().maxCount(1)), spec.capacity(), spec.energyPerUse()));
                    break;
                case "mining_laser":
                    register(spec.id(), new MiningLaserItem1201(
                            iSet(spec.id(), new Item.Settings())));
                    break;
                case "chainsaw":
                    //? if <1.21.2 {
                    register(spec.id(), new ChainsawItem1201(
                            ToolMaterials.IRON, 2, -2.4f, iSet(spec.id(), new Item.Settings()), spec));
                    //? } else {
                    /*register(spec.id(), new ChainsawItem1201(
                            ToolMaterial.IRON, 2, -2.4f, iSet(spec.id(), new Item.Settings()), spec));*/
                    //? }
                    break;
                case "electric_hoe":
                    //? if <1.21.2 {
                    register(spec.id(), new ElectricHoeItem1201(
                            ToolMaterials.IRON, -2, -1.0f, iSet(spec.id(), new Item.Settings())));
                    //? } else {
                    /*register(spec.id(), new ElectricHoeItem1201(
                            ToolMaterial.IRON, -2, -1.0f, iSet(spec.id(), new Item.Settings())));*/
                    //? }
                    break;
                default:
                    if (spec.id().contains("chainsaw")) {
                        int atkDmg = spec.id().startsWith("iridium_") ? 6 : spec.id().startsWith("diamond_") ? 4 : 2;
                        //? if <1.21.2 {
                        register(spec.id(), new ChainsawItem1201(
                                ToolMaterials.IRON, atkDmg, -2.4f,
                                iSet(spec.id(), new Item.Settings()), spec));
                        //? } else {
                        /*register(spec.id(), new ChainsawItem1201(
                                ToolMaterial.IRON, atkDmg, -2.4f,
                                iSet(spec.id(), new Item.Settings()), spec));*/
                        //? }
                    } else register(spec.id(), new ElectricToolItem1201(
                            iSet(spec.id(), new Item.Settings().maxCount(1)), spec));
                    break;
            }
        }
        for (UpgradeCatalog.UpgradeSpec spec : UpgradeCatalog.all()) {
            register(spec.id(), new UpgradeItem1201(iSet(spec.id(), new Item.Settings().maxCount(16)), spec));
        }

        // Functional items and block items take precedence over plain catalog
        // entries. Never replace a BlockItem or an electric tool with an Item.
        for (ItemCatalog.ItemDef def : ItemCatalog.all()) {
            if (BY_ID.containsKey(def.id())) continue;
            Identifier id = Identifier.of(Ic2PortFabric1201.MOD_ID, def.id());
            if (Registries.ITEM.containsId(id)) {
                Item item = Registries.ITEM.get(id);
                BY_ID.put(def.id(), item);
                if (!ALL_ITEMS.contains(item)) ALL_ITEMS.add(item);
            }
            else if (def.id().equals("foam_sprayer")) {
                register(def.id(), new CFSprayerItem1201(iSet(def.id(), new Item.Settings())));
            } else if (def.id().equals("guide_book")) {
                register(def.id(), new GuideBookItem1201(iSet(def.id(), new Item.Settings().maxCount(1))));
            } else if (def.id().equals("rubber")) {
                register(def.id(), new Item(iSet(def.id(), new Item.Settings()).maxCount(def.maxStack())) {
                    @Override
                    public ActionResult useOnBlock(ItemUsageContext context) {
                        var world = context.getWorld();
                        var pos = context.getBlockPos();
                        var state = world.getBlockState(pos);
                        if (!(state.getBlock() instanceof CableBlock1201)) {
                            return ActionResult.PASS;
                        }
                        String nextPath = CraftingToolItem1201.addInsulationPath(
                                Registries.BLOCK.getId(state.getBlock()).getPath());
                        if (nextPath == null) return ActionResult.PASS;
                        var player = context.getPlayer();
                        if (player != null && !Ic2PortFabric1201.canModifyWorld(
                                world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
                            return ActionResult.FAIL;
                        }
                        if (world.isClient) return ActionResult.SUCCESS;
                        if (world.getBlockEntity(pos) instanceof com.ic2port.fabric.v121.special.CableAppearance1201 app
                                && (app.foamed || app.cover != null)) {
                            return ActionResult.PASS;
                        }
                        if (!CraftingToolItem1201.swapCableVariant(world, pos, nextPath)) {
                            return ActionResult.PASS;
                        }
                        if (player == null || !player.getAbilities().creativeMode) {
                            context.getStack().decrement(1);
                        }
                        world.playSound(null, pos, SoundEvents.BLOCK_WOOL_PLACE,
                                SoundCategory.BLOCKS, 0.7f, 1.0f);
                        return ActionResult.CONSUME;
                    }
                });
            } else if (def.id().equals("weeding_trowel")) {
                register(def.id(), new Item(iSet(def.id(), new Item.Settings().maxCount(1).maxDamage(128))));
            } else if (def.id().equals("mug_coffee") || def.id().equals("mug_dark_coffee")
                    || def.id().equals("mug_cold_coffee") || def.id().startsWith("booze_mug_")) {
                boolean isCoffee = def.id().contains("coffee");
                var builder = new com.ic2port.fabric.v121.util.Food121.DrinkSpec(
                        isCoffee ? 0 : 1, isCoffee ? 0.0f : 0.2f);
                if (def.id().equals("mug_cold_coffee")) {
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.SPEED, 200, 0), 1.0f);
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.HASTE, 200, 0), 1.0f);
                } else if (def.id().equals("mug_coffee")) {
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.SPEED, 600, 1), 1.0f);
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.HASTE, 600, 1), 1.0f);
                } else if (def.id().equals("mug_dark_coffee")) {
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.SPEED, 1200, 2), 1.0f);
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.HASTE, 1200, 2), 1.0f);
                } else if (def.id().equals("booze_mug_rum")) {
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.RESISTANCE, 400, 0), 1.0f);
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.FIRE_RESISTANCE, 400, 0), 1.0f);
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.NAUSEA, 300, 0), 0.7f);
                } else if (def.id().contains("dragon_blood")) {
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.STRENGTH, 1200, 1), 1.0f);
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.RESISTANCE, 1200, 1), 1.0f);
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.NAUSEA, 400, 1), 0.8f);
                } else if (def.id().contains("black_stuff")) {
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.NAUSEA, 1200, 0), 1.0f);
                } else if (def.id().contains("brew")) {
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.STRENGTH, 600, 0), 1.0f);
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.HASTE, 600, 0), 1.0f);
                } else if (def.id().contains("youngster")) {
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.SPEED, 300, 0), 1.0f);
                } else if (def.id().contains("ale")) {
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.STRENGTH, 500, 0), 1.0f);
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.SATURATION, 40, 0), 1.0f);
                } else {
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.STRENGTH, 400, 0), 1.0f);
                    builder.statusEffect(new StatusEffectInstance(
                            StatusEffects.NAUSEA, 300, 0), 0.5f);
                }
                register(def.id(), new DrinkableMugItem1201(builder, iSet(def.id(), new Item.Settings().maxCount(1))));
            }
            else if (def.id().equals("empty_cell") || def.id().equals("fluid_cell")
                    || def.id().equals("universal_fluid_cell") || def.id().endsWith("_cell")) {
                int maxStack = ReactorComponents.find(def.id()) != null ? 1 : def.maxStack();
                register(def.id(), new FluidCellItem1201(maxStack, iSet(def.id(), new Item.Settings().maxCount(maxStack))));
            } else {
                var rc = ReactorComponents.find(def.id());
                var rs = RotorSpec.find(def.id());
                if (rc != null) {
                    final int maxDmg = Math.max(rc.durability(), rc.maxDamage());
                    final boolean isHeatCap = rc.kind() == ReactorComponents.Kind.VENT
                            || rc.kind() == ReactorComponents.Kind.EXCHANGER
                            || rc.kind() == ReactorComponents.Kind.COOLANT
                            || rc.kind() == ReactorComponents.Kind.CONDENSATOR;
                    register(def.id(), new Item(iSet(def.id(), new Item.Settings().maxCount(1))) {
                        @Override public boolean isItemBarVisible(ItemStack stack) {
                            var nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack);
                            if (nbt == null) return false;
                            return (maxDmg > 0 && com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "reactorDamage") > 0)
                                    || (isHeatCap && com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "reactorHeat") > 0);
                        }
                        @Override public int getItemBarStep(ItemStack stack) {
                            var nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack);
                            if (nbt == null) return 13;
                            if (maxDmg > 0 && com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "reactorDamage") > 0) {
                                int rem = Math.max(0, maxDmg - com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "reactorDamage"));
                                return Math.round(13.0f * rem / (float) maxDmg);
                            }
                            long h = Math.max(0L, com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "reactorHeat"));
                            if (maxDmg <= 0) return 0;
                            return Math.min(13, Math.round(13.0f * h / (float) maxDmg));
                        }
                        @Override public int getItemBarColor(ItemStack stack) {
                            var nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack);
                            if (nbt != null && maxDmg > 0 && com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "reactorDamage") > 0) {
                                float ratio = Math.max(0.0f, 1.0f - com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "reactorDamage") / (float) maxDmg);
                                return ratio > 0.5f ? 0x4CE04C : (ratio > 0.25f ? 0xE8C030 : 0xE04040);
                            }
                            return 0xFF7020;
                        }
                    });
                } else if (rs != null) {
                    final int maxDmg = rs.maxDamage();
                    register(def.id(), new Item(iSet(def.id(), new Item.Settings().maxCount(1))) {
                        @Override public boolean isItemBarVisible(ItemStack stack) {
                            return maxDmg > 0 && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.Nbt121.getInt(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "rotorDamage") > 0;
                        }
                        @Override public int getItemBarStep(ItemStack stack) {
                            int dmg = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null ? 0 : com.ic2port.fabric.v121.util.Nbt121.getInt(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "rotorDamage");
                            return Math.round(13.0f * Math.max(0, maxDmg - dmg) / (float) maxDmg);
                        }
                        @Override public int getItemBarColor(ItemStack stack) {
                            int dmg = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null ? 0 : com.ic2port.fabric.v121.util.Nbt121.getInt(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "rotorDamage");
                            float ratio = Math.max(0.0f, 1.0f - dmg / (float) maxDmg);
                            return ratio > 0.5f ? 0x4CE04C : (ratio > 0.25f ? 0xE8C030 : 0xE04040);
                        }
                    });
                } else {
                    register(def.id(), new Item(iSet(def.id(), new Item.Settings()).maxCount(def.maxStack())));
                }
            }
        }
    }

    private static Ic2ArmorMaterials getMaterial(ArmorCatalog.ArmorSpec spec) {
        String id = spec.id();
        if (id.equals("static_boots")) return Ic2ArmorMaterials.STATIC;
        if (id.startsWith("rubber_")) return Ic2ArmorMaterials.RUBBER;
        if (id.startsWith("hazmat_") || id.startsWith("scuba_")) return Ic2ArmorMaterials.HAZMAT;
        if (id.equals("solar_helmet")) return Ic2ArmorMaterials.SOLAR;
        if (id.equals("nightvision_goggles")) return Ic2ArmorMaterials.NIGHTVISION;
        if (id.equals("batpack")) return Ic2ArmorMaterials.BATPACK;
        if (id.equals("advanced_batpack") || id.equals("batpack_advanced")) return Ic2ArmorMaterials.ADV_BATPACK;
        if (id.equals("lappack")) return Ic2ArmorMaterials.LAPPACK;
        if (id.equals("energy_pack") || id.equals("lappack_advanced") || id.equals("cf_pack")) return Ic2ArmorMaterials.ENERGYPACK;
        if (id.contains("jetpack")) return Ic2ArmorMaterials.JETPACK;
        if (id.startsWith("nano_")) return Ic2ArmorMaterials.NANO;
        if (id.startsWith("quantum_")) return Ic2ArmorMaterials.QUANTUM;
        if (id.startsWith("composite_") || id.equals("alloy_chestplate")) return Ic2ArmorMaterials.COMPOSITE;
        return Ic2ArmorMaterials.BRONZE;
    }

    //? if <1.21.2 {
    private static ArmorItem.Type getArmorType(ArmorCatalog.ArmorType type) {
        switch (type) {
            case HELMET: return ArmorItem.Type.HELMET;
            case CHESTPLATE: return ArmorItem.Type.CHESTPLATE;
            case LEGGINGS: return ArmorItem.Type.LEGGINGS;
            case BOOTS: return ArmorItem.Type.BOOTS;
            default: return ArmorItem.Type.HELMET;
        }
    }
    //? } else {
    /*private static net.minecraft.item.equipment.EquipmentType getArmorType(ArmorCatalog.ArmorType type) {
        return switch (type) {
            case HELMET -> net.minecraft.item.equipment.EquipmentType.HELMET;
            case CHESTPLATE -> net.minecraft.item.equipment.EquipmentType.CHESTPLATE;
            case LEGGINGS -> net.minecraft.item.equipment.EquipmentType.LEGGINGS;
            case BOOTS -> net.minecraft.item.equipment.EquipmentType.BOOTS;
        };
    }*/
    //? }

    private static boolean isArmorItem(String id) {
        return id.endsWith("_helmet") || id.endsWith("_chestplate")
            || id.endsWith("_leggings") || id.endsWith("_boots")
            || id.equals("composite_vest");
    }

    private static boolean isUuMatterSystemItem(String id) {
        return id.equals("uu_matter") || id.equals("crystal_memory") || id.equals("pattern_storage");
    }

    private ModItems1201() { }

    private static Item.Settings iSet(String path, Item.Settings s) {
        return com.ic2port.fabric.v121.util.Reg121.item(Ic2PortFabric1201.MOD_ID, path, s);
    }
    private static Item register(String path, Item item) {
        Registry.register(Registries.ITEM, Identifier.of(Ic2PortFabric1201.MOD_ID, path), item);
        ALL_ITEMS.add(item);
        BY_ID.put(path, item);
        return item;
    }

    public static Item byId(String id) { return BY_ID.get(id); }

    static void addToGroup(ItemGroup.Entries entries) {
        for (Item item : ALL_ITEMS) {
            if (item instanceof BlockItem) continue;
            String path = Registries.ITEM.getId(item).getPath();
            if (CreativeTabFilter1201.isHiddenItem(path)) continue;
            entries.add(item);
        }
    }

    public static void initialize() { }
}
