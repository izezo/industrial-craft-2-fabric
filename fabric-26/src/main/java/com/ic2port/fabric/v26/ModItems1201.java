package com.ic2port.fabric.v26;

import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.core.content.ItemCatalog;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.core.tool.ToolCatalog;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.item.ElectricToolItem1201;
import com.ic2port.fabric.v26.item.ElectricWrenchItem1201;
import com.ic2port.fabric.v26.item.Ic2ArmorMaterials;
import com.ic2port.fabric.v26.item.UpgradeItem1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.ic2port.core.energy.RotorSpec;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.fabric.v26.crop.DrinkableMugItem1201;
import com.ic2port.fabric.v26.energy.CableBlock1201;
import com.ic2port.fabric.v26.energy.StorageBlock1201;
import com.ic2port.fabric.v26.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v26.item.CFSprayerItem1201;
import com.ic2port.fabric.v26.item.ChainsawItem1201;
import com.ic2port.fabric.v26.item.ContainmentBoxItem1201;
import com.ic2port.fabric.v26.item.CraftingToolItem1201;
import com.ic2port.fabric.v26.item.CropSticksItem1201;
import com.ic2port.fabric.v26.item.CropnalyzerItem1201;
import com.ic2port.fabric.v26.item.DiagnosticMeterItem1201;
import com.ic2port.fabric.v26.item.ElectricHoeItem1201;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.item.FuelCanItem1201;
import com.ic2port.fabric.v26.item.GuideBookItem1201;
import com.ic2port.fabric.v26.item.Ic2BoatItem1201;
import com.ic2port.fabric.v26.item.MilkWartItem1201;
import com.ic2port.fabric.v26.item.MiningLaserItem1201;
import com.ic2port.fabric.v26.item.NanoSaberItem1201;
import com.ic2port.fabric.v26.item.TerraWartItem1201;
import com.ic2port.fabric.v26.item.TreetapItem1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v26.special.AccessCardItem1201;
import com.ic2port.fabric.v26.special.CableDecorationItem1201;
import com.ic2port.fabric.v26.special.DynamiteItem1201;
import com.ic2port.fabric.v26.special.FrequencyTransmitterItem1201;
import com.ic2port.fabric.v26.special.ScrapBoxItem1201;

/** Material, component, tool and upgrade item registrations for 1.20.1. */
public final class ModItems1201 {
    public static final List<Item> ALL_ITEMS = new ArrayList<Item>();
    public static final Map<String, Item> BY_ID = new LinkedHashMap<String, Item>();

    // Special references for UU-Matter system
    public static final Item UU_MATTER = new Item(com.ic2port.fabric.v26.util.Reg121.item(Ic2PortFabric1201.MOD_ID, "uu_matter", new Item.Properties().stacksTo(64)));
    public static final Item MEMORY_CRYSTAL = new Item(com.ic2port.fabric.v26.util.Reg121.item(Ic2PortFabric1201.MOD_ID, "crystal_memory", new Item.Properties().stacksTo(1)));
    public static final Item PATTERN_STORAGE = BuiltInRegistries.ITEM.getValue(
            Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "pattern_storage"));

    public static final ToolMaterial BRONZE_TOOL_MATERIAL = new ToolMaterial(
            net.minecraft.tags.BlockTags.INCORRECT_FOR_IRON_TOOL,
            350, 6.0f, 2.0f, 13,
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                    Identifier.fromNamespaceAndPath("c", "ingots/bronze")));

    public static final Item WRENCH = register("wrench",
            new WrenchItem1201(iSet("wrench", new Item.Properties().stacksTo(1).durability(250))));
    public static final Item BATTERY = register("battery",
            new ChargeableItem1201(iSet("battery", new Item.Properties().stacksTo(1)), 10_000));
    public static final Item ENERGY_CRYSTAL = register("energy_crystal",
            new ChargeableItem1201(iSet("energy_crystal", new Item.Properties().stacksTo(1)), 1_000_000));
    public static final Item LAPOTRON_CRYSTAL = register("lapotron_crystal",
            new ChargeableItem1201(iSet("lapotron_crystal", new Item.Properties().stacksTo(1)), 10_000_000));

    static {
        for (var alias : ContentAliases1201.blocks().entrySet()) {
            var blockId = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, alias.getValue());
            if (!BuiltInRegistries.BLOCK.containsKey(blockId)) throw new IllegalStateException("Missing alias block: " + blockId);
            register(alias.getKey(), new BlockItem(BuiltInRegistries.BLOCK.getValue(blockId), com.ic2port.fabric.v26.util.Reg121.blockItem(Ic2PortFabric1201.MOD_ID, alias.getKey(), new Item.Properties())) {
                @Override
                public void registerBlocks(Map<Block, Item> map, Item item) {
                    // Aliases must not replace the canonical pick-block/drop item.
                }
            });
        }
        register("frequency_transmitter", new FrequencyTransmitterItem1201(iSet("frequency_transmitter", new Item.Properties().stacksTo(1))));
        register("te_frequency_transmitter", new FrequencyTransmitterItem1201(iSet("te_frequency_transmitter", new Item.Properties().stacksTo(1))));
        register("scrap_box", new ScrapBoxItem1201(iSet("scrap_box", new Item.Properties())));
        register("sticky_dynamite", new DynamiteItem1201(true, iSet("sticky_dynamite", new Item.Properties())));
        register("obscurator", new CableDecorationItem1201(true, 0xffffff, iSet("obscurator", new Item.Properties().stacksTo(1))));
        register("painter", new CableDecorationItem1201(false, 0xffffff, iSet("painter", new Item.Properties().stacksTo(1))));
        for (DyeColor color : DyeColor.values())
            register("painter_" + color.getSerializedName(), new CableDecorationItem1201(false, com.ic2port.fabric.v26.util.World121.dyeColorRgb(color), iSet("painter_" + color.getSerializedName(), new Item.Properties().stacksTo(1).durability(32))));
        register("treetap", new TreetapItem1201(false, iSet("treetap", new Item.Properties().durability(16))));
        register("electric_treetap", new TreetapItem1201(true, iSet("electric_treetap", new Item.Properties().stacksTo(1))));
        register("crop_sticks", new CropSticksItem1201(iSet("crop_sticks", new Item.Properties()), ModBlocks1201.CROP));
        register("cropnalyzer", new CropnalyzerItem1201(iSet("cropnalyzer", new Item.Properties().stacksTo(1))));
        register("containment_box", new ContainmentBoxItem1201(iSet("containment_box", new Item.Properties().stacksTo(1))));
        register("rubber_boat", new Ic2BoatItem1201("rubber", iSet("rubber_boat", new Item.Properties().stacksTo(1))));
        register("carbon_boat", new Ic2BoatItem1201("carbon", iSet("carbon_boat", new Item.Properties().stacksTo(1))));
        register("electric_boat", new Ic2BoatItem1201("electric", iSet("electric_boat", new Item.Properties().stacksTo(1).fireResistant())));
        register("wind_meter", new DiagnosticMeterItem1201(
                DiagnosticMeterItem1201.Kind.WIND_METER, iSet("wind_meter", new Item.Properties())));
        register("thermometer", new DiagnosticMeterItem1201(
                DiagnosticMeterItem1201.Kind.THERMOMETER, iSet("thermometer", new Item.Properties())));
        register("meter", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.EU_READER, iSet("meter", new Item.Properties()), 0));
        register("terra_wart", new TerraWartItem1201(iSet("terra_wart", new Item.Properties())));
        register("milk_wart", new MilkWartItem1201(iSet("milk_wart", new Item.Properties())));
        register("personal_safe_card", new AccessCardItem1201(iSet("personal_safe_card", new Item.Properties())));
        register("trade_o_mat_card", new AccessCardItem1201(iSet("trade_o_mat_card", new Item.Properties())));
        int emptyCanMax = ItemCatalog.find("fuel_can_empty") != null ? ItemCatalog.find("fuel_can_empty").maxStack() : 16;
        Item fuelCanEmpty = register("fuel_can_empty", new Item(iSet("fuel_can_empty", new Item.Properties().stacksTo(emptyCanMax))));
        register("fuel_can_full", new FuelCanItem1201(
                iSet("fuel_can_full", new Item.Properties().stacksTo(1).craftRemainder(fuelCanEmpty))));
        register("filled_fuel_can", new FuelCanItem1201(
                iSet("filled_fuel_can", new Item.Properties().stacksTo(1).craftRemainder(fuelCanEmpty))));
        register("bronze_wrench", new WrenchItem1201(iSet("bronze_wrench", new Item.Properties().stacksTo(1).durability(160))));
        register("wrench_maintenance", new WrenchItem1201(iSet("wrench_maintenance", new Item.Properties().stacksTo(1).durability(500))));
        register("universal_wrench", new WrenchItem1201(iSet("universal_wrench", new Item.Properties().stacksTo(1).durability(500))));
        /*register("bronze_hoe", new HoeItem(BRONZE_TOOL_MATERIAL, -2.0f, -1.0f, iSet("bronze_hoe", new Item.Settings())));
        register("bronze_pickaxe", new PickaxeItem(BRONZE_TOOL_MATERIAL, 1.0f, -2.8f, iSet("bronze_pickaxe", new Item.Settings())));
        register("bronze_axe", new AxeItem(BRONZE_TOOL_MATERIAL, 6.0f, -3.1f, iSet("bronze_axe", new Item.Settings())));
        register("bronze_shovel", new ShovelItem(BRONZE_TOOL_MATERIAL, 1.5f, -3.0f, iSet("bronze_shovel", new Item.Settings())));
        register("bronze_sword", new SwordItem(BRONZE_TOOL_MATERIAL, 3.0f, -2.4f, iSet("bronze_sword", new Item.Settings())));
        register("crowbar", new PickaxeItem(BRONZE_TOOL_MATERIAL, 2.0f, -2.6f, iSet("crowbar", new Item.Settings())));*/
        //? if <26.3 {
        register("bronze_hoe", new net.minecraft.world.item.HoeItem(BRONZE_TOOL_MATERIAL, -2.0f, -1.0f, iSet("bronze_hoe", new Item.Properties())));
        register("bronze_axe", new net.minecraft.world.item.AxeItem(BRONZE_TOOL_MATERIAL, 6.0f, -3.1f, iSet("bronze_axe", new Item.Properties())));
        register("bronze_shovel", new net.minecraft.world.item.ShovelItem(BRONZE_TOOL_MATERIAL, 1.5f, -3.0f, iSet("bronze_shovel", new Item.Properties())));
        //? } else {
        /*register("bronze_hoe", new Item(iSet("bronze_hoe", new Item.Properties()).hoe(BRONZE_TOOL_MATERIAL, -2.0f, -1.0f)));
        register("bronze_axe", new Item(iSet("bronze_axe", new Item.Properties()).axe(BRONZE_TOOL_MATERIAL, 6.0f, -3.1f)));
        register("bronze_shovel", new Item(iSet("bronze_shovel", new Item.Properties()).shovel(BRONZE_TOOL_MATERIAL, 1.5f, -3.0f)));*///? }
        register("bronze_pickaxe", new Item(iSet("bronze_pickaxe", new Item.Properties()).pickaxe(BRONZE_TOOL_MATERIAL, 1.0f, -2.8f)));
        register("bronze_sword", new Item(iSet("bronze_sword", new Item.Properties()).sword(BRONZE_TOOL_MATERIAL, 3.0f, -2.4f)));
        register("crowbar", new Item(iSet("crowbar", new Item.Properties()).pickaxe(BRONZE_TOOL_MATERIAL, 2.0f, -2.6f)));
        register("advanced_mining_laser", new MiningLaserItem1201(iSet("advanced_mining_laser", new Item.Properties())));
        register("quantum_saber", new NanoSaberItem1201(iSet("quantum_saber", new Item.Properties())));
        register("upgrade_kit_mfsu", new Item(iSet("upgrade_kit_mfsu", new Item.Properties().stacksTo(16))) {
            @Override
            public InteractionResult useOn(UseOnContext context) {
                var world = context.getLevel();
                var pos = context.getClickedPos();
                var player = context.getPlayer();
                var state = world.getBlockState(pos);
                String blockPath = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                String targetPath = "mfe".equals(blockPath) ? "mfsu"
                        : ("chargepad_mfe".equals(blockPath) ? "chargepad_mfsu" : null);
                if (targetPath == null) return InteractionResult.PASS;
                if (player != null && !Ic2PortFabric1201.canModifyWorld(
                        world, player, pos, state, world.isClientSide() ? null : world.getBlockEntity(pos))) {
                    return InteractionResult.FAIL;
                }
                if (world.isClientSide()) return InteractionResult.SUCCESS;
                if (world.getBlockEntity(pos) instanceof StorageBlockEntity1201 oldStorage) {
                    CompoundTag saved = oldStorage.saveWithoutMetadata(world.registryAccess());
                    var mfsuBlock = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, targetPath));
                    if (mfsuBlock != Blocks.AIR) {
                        var facing = state.hasProperty(StorageBlock1201.FACING)
                                ? state.getValue(StorageBlock1201.FACING)
                                : Direction.NORTH;
                        oldStorage.clearContent();
                        oldStorage.clearLegacyArmor();
                        world.setBlockAndUpdate(pos, mfsuBlock.defaultBlockState()
                                .setValue(StorageBlock1201.FACING, facing));
                        if (world.getBlockEntity(pos) instanceof StorageBlockEntity1201 newStorage) {
                            saved.remove("storage");
                            com.ic2port.fabric.v26.util.View121.readBlockEntity(newStorage, saved, world.registryAccess());
                            newStorage.setChanged();
                        }
                        if (player == null || !player.isCreative()) context.getItemInHand().shrink(1);
                        return InteractionResult.CONSUME;
                    }
                }
                return InteractionResult.PASS;
            }
        });
        register("iodine_tablet", new Item(iSet("iodine_tablet", new Item.Properties())) {
            @Override
            public net.minecraft.world.InteractionResult use(
                    Level world,
                    Player user,
                    InteractionHand hand) {
                ItemStack stack = user.getItemInHand(hand);
                var effect = user.getEffect(RadiationStatusEffect1201.RADIATION);
                if (effect == null) {
                    return com.ic2port.fabric.v26.util.Res121.pass(stack);
                }
                if (!world.isClientSide()) {
                    int dur = effect.getDuration();
                    int amp = effect.getAmplifier();
                    int needed = Math.min(stack.getCount(), Math.max(1, (dur + 19) / 20));
                    int remaining = dur - needed * 20;
                    user.removeEffect(RadiationStatusEffect1201.RADIATION);
                    if (remaining > 0) {
                        user.addEffect(new MobEffectInstance(
                                RadiationStatusEffect1201.RADIATION,
                                remaining, amp, false, true, true));
                    }
                    if (!user.getAbilities().instabuild) {
                        stack.shrink(needed);
                    }
                }
                return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
            }
        });
        register("hydration_cell", new Item(iSet("hydration_cell", new Item.Properties().stacksTo(1).durability(10))));
        register("filled_tin_can", new Item(iSet("filled_tin_can", new Item.Properties())) {
            @Override
            public net.minecraft.world.InteractionResult use(
                    Level world,
                    Player user,
                    InteractionHand hand) {
                ItemStack stack = user.getItemInHand(hand);
                if (!user.canEat(false)) {
                    return com.ic2port.fabric.v26.util.Res121.pass(stack);
                }
                if (!world.isClientSide()) {
                    int missing = Math.max(0, 20 - user.getFoodData().getFoodLevel());
                    int eat = Math.min(stack.getCount(), (missing + 1) / 2);
                    if (eat <= 0) return com.ic2port.fabric.v26.util.Res121.pass(stack);
                    user.getFoodData().eat(eat * 2, 0.6f);
                    if (!user.getAbilities().instabuild) {
                        stack.shrink(eat);
                        Item tinCan = ModItems1201.byId("tin_can");
                        if (tinCan != null) {
                            int rem = eat;
                            while (rem > 0) {
                                int chunk = Math.min(rem, tinCan.getDefaultMaxStackSize());
                                com.ic2port.fabric.v26.util.World121.giveBack(user, new ItemStack(tinCan, chunk));
                                rem -= chunk;
                            }
                        }
                    }
                }
                return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
            }
        });
        register("forge_hammer", new CraftingToolItem1201(80, iSet("forge_hammer", new Item.Properties().durability(80))));
        register("cutter", new CraftingToolItem1201(60, iSet("cutter", new Item.Properties().durability(60))));
        register("wire_cutter", new CraftingToolItem1201(60, iSet("wire_cutter", new Item.Properties().durability(60))));
        register("cutting_blade_iron", new Item(iSet("cutting_blade_iron", new Item.Properties().durability(1000))));
        register("cutting_blade_steel", new Item(iSet("cutting_blade_steel", new Item.Properties().durability(2500))));
        register("cutting_blade_refined_iron", new Item(iSet("cutting_blade_refined_iron", new Item.Properties().durability(2500))));
        register("cutting_blade_diamond", new Item(iSet("cutting_blade_diamond", new Item.Properties().durability(10000))));
        register("diamond_block_cutting_blade", new Item(iSet("diamond_block_cutting_blade", new Item.Properties().durability(10000))));
        register("nano_saber", new NanoSaberItem1201(iSet("nano_saber", new Item.Properties())));
        register("od_scanner", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.OD_SCANNER, iSet("od_scanner", new Item.Properties()), 10_000));
        register("advanced_scanner", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.OV_SCANNER, iSet("advanced_scanner", new Item.Properties()), 10_000));
        register("eu_reader", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.EU_READER, iSet("eu_reader", new Item.Properties()), 0));
        register("tool_box", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.TOOLBOX, iSet("tool_box", new Item.Properties()), 0));
        register("remote", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.DYNAMITE_REMOTE, iSet("remote", new Item.Properties()), 0));
        register("single_use_battery", new ChargeableItem1201.SingleUseBatteryItem1201(iSet("single_use_battery", new Item.Properties().stacksTo(16)), 1_200));
        register("re_battery", new ChargeableItem1201(iSet("re_battery", new Item.Properties().stacksTo(1)), 10_000));
        register("advanced_battery", new ChargeableItem1201(iSet("advanced_battery", new Item.Properties().stacksTo(1)), 100_000));
        register("advanced_re_battery", new ChargeableItem1201(iSet("advanced_re_battery", new Item.Properties().stacksTo(1)), 100_000));
        register("charging_re_battery", new ChargeableItem1201.ChargingBatteryItem1201(
                iSet("charging_re_battery", new Item.Properties().stacksTo(1)), 40_000, 128));
        register("advanced_charging_re_battery", new ChargeableItem1201.ChargingBatteryItem1201(
                iSet("advanced_charging_re_battery", new Item.Properties().stacksTo(1)), 400_000, 1_024));
        register("charging_energy_crystal", new ChargeableItem1201.ChargingBatteryItem1201(
                iSet("charging_energy_crystal", new Item.Properties().stacksTo(1)), 4_000_000, 8_192));
        register("charging_lapotron_crystal", new ChargeableItem1201.ChargingBatteryItem1201(
                iSet("charging_lapotron_crystal", new Item.Properties().stacksTo(1)), 40_000_000, 32_768));
        // Register UU-Matter system items with proper references
        ALL_ITEMS.add(UU_MATTER);
        BY_ID.put("uu_matter", UU_MATTER);
        Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "uu_matter"), UU_MATTER);

        ALL_ITEMS.add(MEMORY_CRYSTAL);
        BY_ID.put("crystal_memory", MEMORY_CRYSTAL);
        Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "crystal_memory"), MEMORY_CRYSTAL);

        BY_ID.put("pattern_storage", PATTERN_STORAGE);

        // Register armor first (to avoid conflicts with ItemCatalog)
        for (ArmorCatalog.ArmorSpec spec : ArmorCatalog.all()) {
            Ic2ArmorMaterials material = getMaterial(spec);
            net.minecraft.world.item.equipment.ArmorType type = getArmorType(spec.type());
            int maxDmg = material.getDurability(type);
            Item.Properties armorSettings = iSet(spec.id(), new Item.Properties().stacksTo(1));
            if (maxDmg > 0) armorSettings.durability(maxDmg);
            register(spec.id(), new ElectricArmorItem1201(
                    armorSettings, material.entry(), type, spec));
        }

        for (ToolCatalog.ToolSpec spec : ToolCatalog.all()) {
            switch (spec.id()) {
                case "electric_wrench":
                    register(spec.id(), new ElectricWrenchItem1201(
                            iSet(spec.id(), new Item.Properties().stacksTo(1)), spec.capacity(), spec.energyPerUse()));
                    break;
                case "mining_laser":
                    register(spec.id(), new MiningLaserItem1201(
                            iSet(spec.id(), new Item.Properties())));
                    break;
                case "chainsaw":
                    register(spec.id(), new ChainsawItem1201(
                            ToolMaterial.IRON, 2, -2.4f, iSet(spec.id(), new Item.Properties()), spec));
                    break;
                case "electric_hoe":
                    register(spec.id(), new ElectricHoeItem1201(
                            ToolMaterial.IRON, -2, -1.0f, iSet(spec.id(), new Item.Properties())));
                    break;
                default:
                    if (spec.id().contains("chainsaw")) {
                        int atkDmg = spec.id().startsWith("iridium_") ? 6 : spec.id().startsWith("diamond_") ? 4 : 2;
                        register(spec.id(), new ChainsawItem1201(
                                ToolMaterial.IRON, atkDmg, -2.4f,
                                iSet(spec.id(), new Item.Properties()), spec));
                    } else register(spec.id(), new ElectricToolItem1201(
                            iSet(spec.id(), new Item.Properties().stacksTo(1)), spec));
                    break;
            }
        }
        for (UpgradeCatalog.UpgradeSpec spec : UpgradeCatalog.all()) {
            register(spec.id(), new UpgradeItem1201(iSet(spec.id(), new Item.Properties().stacksTo(16)), spec));
        }

        // Functional items and block items take precedence over plain catalog
        // entries. Never replace a BlockItem or an electric tool with an Item.
        for (ItemCatalog.ItemDef def : ItemCatalog.all()) {
            if (BY_ID.containsKey(def.id())) continue;
            Identifier id = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, def.id());
            if (BuiltInRegistries.ITEM.containsKey(id)) {
                Item item = BuiltInRegistries.ITEM.getValue(id);
                BY_ID.put(def.id(), item);
                if (!ALL_ITEMS.contains(item)) ALL_ITEMS.add(item);
            }
            else if (def.id().equals("foam_sprayer")) {
                register(def.id(), new CFSprayerItem1201(iSet(def.id(), new Item.Properties())));
            } else if (def.id().equals("guide_book")) {
                register(def.id(), new GuideBookItem1201(iSet(def.id(), new Item.Properties().stacksTo(1))));
            } else if (def.id().equals("rubber")) {
                register(def.id(), new Item(iSet(def.id(), new Item.Properties()).stacksTo(def.maxStack())) {
                    @Override
                    public InteractionResult useOn(UseOnContext context) {
                        var world = context.getLevel();
                        var pos = context.getClickedPos();
                        var state = world.getBlockState(pos);
                        if (!(state.getBlock() instanceof CableBlock1201)) {
                            return InteractionResult.PASS;
                        }
                        String nextPath = CraftingToolItem1201.addInsulationPath(
                                BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
                        if (nextPath == null) return InteractionResult.PASS;
                        var player = context.getPlayer();
                        if (player != null && !Ic2PortFabric1201.canModifyWorld(
                                world, player, pos, state, world.isClientSide() ? null : world.getBlockEntity(pos))) {
                            return InteractionResult.FAIL;
                        }
                        if (world.isClientSide()) return InteractionResult.SUCCESS;
                        if (world.getBlockEntity(pos) instanceof com.ic2port.fabric.v26.special.CableAppearance1201 app
                                && (app.foamed || app.cover != null)) {
                            return InteractionResult.PASS;
                        }
                        if (!CraftingToolItem1201.swapCableVariant(world, pos, nextPath)) {
                            return InteractionResult.PASS;
                        }
                        if (player == null || !player.getAbilities().instabuild) {
                            context.getItemInHand().shrink(1);
                        }
                        //? if <26.4 {
                        world.playSound(null, pos, SoundEvents.WOOL_PLACE,
                        //? } else {
                        /*world.playSound(null, pos, net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.withDefaultNamespace("block.wool.place")),*///? }
                                SoundSource.BLOCKS, 0.7f, 1.0f);
                        return InteractionResult.CONSUME;
                    }
                });
            } else if (def.id().equals("weeding_trowel")) {
                register(def.id(), new Item(iSet(def.id(), new Item.Properties().stacksTo(1).durability(128))));
            } else if (def.id().equals("mug_coffee") || def.id().equals("mug_dark_coffee")
                    || def.id().equals("mug_cold_coffee") || def.id().startsWith("booze_mug_")) {
                boolean isCoffee = def.id().contains("coffee");
                var builder = new com.ic2port.fabric.v26.util.Food121.DrinkSpec(
                        isCoffee ? 0 : 1, isCoffee ? 0.0f : 0.2f);
                if (def.id().equals("mug_cold_coffee")) {
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.SPEED, 200, 0), 1.0f);
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.HASTE, 200, 0), 1.0f);
                } else if (def.id().equals("mug_coffee")) {
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.SPEED, 600, 1), 1.0f);
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.HASTE, 600, 1), 1.0f);
                } else if (def.id().equals("mug_dark_coffee")) {
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.SPEED, 1200, 2), 1.0f);
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.HASTE, 1200, 2), 1.0f);
                } else if (def.id().equals("booze_mug_rum")) {
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.RESISTANCE, 400, 0), 1.0f);
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.FIRE_RESISTANCE, 400, 0), 1.0f);
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.NAUSEA, 300, 0), 0.7f);
                } else if (def.id().contains("dragon_blood")) {
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.STRENGTH, 1200, 1), 1.0f);
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.RESISTANCE, 1200, 1), 1.0f);
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.NAUSEA, 400, 1), 0.8f);
                } else if (def.id().contains("black_stuff")) {
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.NAUSEA, 1200, 0), 1.0f);
                } else if (def.id().contains("brew")) {
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.STRENGTH, 600, 0), 1.0f);
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.HASTE, 600, 0), 1.0f);
                } else if (def.id().contains("youngster")) {
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.SPEED, 300, 0), 1.0f);
                } else if (def.id().contains("ale")) {
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.STRENGTH, 500, 0), 1.0f);
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.SATURATION, 40, 0), 1.0f);
                } else {
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.STRENGTH, 400, 0), 1.0f);
                    builder.statusEffect(new MobEffectInstance(
                            MobEffects.NAUSEA, 300, 0), 0.5f);
                }
                register(def.id(), new DrinkableMugItem1201(builder, iSet(def.id(), new Item.Properties().stacksTo(1))));
            }
            else if (def.id().equals("empty_cell") || def.id().equals("fluid_cell")
                    || def.id().equals("universal_fluid_cell") || def.id().endsWith("_cell")) {
                int maxStack = ReactorComponents.find(def.id()) != null ? 1 : def.maxStack();
                register(def.id(), new FluidCellItem1201(maxStack, iSet(def.id(), new Item.Properties().stacksTo(maxStack))));
            } else {
                var rc = ReactorComponents.find(def.id());
                var rs = RotorSpec.find(def.id());
                if (rc != null) {
                    final int maxDmg = Math.max(rc.durability(), rc.maxDamage());
                    final boolean isHeatCap = rc.kind() == ReactorComponents.Kind.VENT
                            || rc.kind() == ReactorComponents.Kind.EXCHANGER
                            || rc.kind() == ReactorComponents.Kind.COOLANT
                            || rc.kind() == ReactorComponents.Kind.CONDENSATOR;
                    register(def.id(), new Item(iSet(def.id(), new Item.Properties().stacksTo(1))) {
                        @Override public boolean isBarVisible(ItemStack stack) {
                            var nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
                            if (nbt == null) return false;
                            return (maxDmg > 0 && com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "reactorDamage") > 0)
                                    || (isHeatCap && com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "reactorHeat") > 0);
                        }
                        @Override public int getBarWidth(ItemStack stack) {
                            var nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
                            if (nbt == null) return 13;
                            if (maxDmg > 0 && com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "reactorDamage") > 0) {
                                int rem = Math.max(0, maxDmg - com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "reactorDamage"));
                                return Math.round(13.0f * rem / (float) maxDmg);
                            }
                            long h = Math.max(0L, com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "reactorHeat"));
                            if (maxDmg <= 0) return 0;
                            return Math.min(13, Math.round(13.0f * h / (float) maxDmg));
                        }
                        @Override public int getBarColor(ItemStack stack) {
                            var nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
                            if (nbt != null && maxDmg > 0 && com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "reactorDamage") > 0) {
                                float ratio = Math.max(0.0f, 1.0f - com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "reactorDamage") / (float) maxDmg);
                                return ratio > 0.5f ? 0x4CE04C : (ratio > 0.25f ? 0xE8C030 : 0xE04040);
                            }
                            return 0xFF7020;
                        }
                    });
                } else if (rs != null) {
                    final int maxDmg = rs.maxDamage();
                    register(def.id(), new Item(iSet(def.id(), new Item.Properties().stacksTo(1))) {
                        @Override public boolean isBarVisible(ItemStack stack) {
                            return maxDmg > 0 && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.Nbt121.getInt(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "rotorDamage") > 0;
                        }
                        @Override public int getBarWidth(ItemStack stack) {
                            int dmg = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null ? 0 : com.ic2port.fabric.v26.util.Nbt121.getInt(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "rotorDamage");
                            return Math.round(13.0f * Math.max(0, maxDmg - dmg) / (float) maxDmg);
                        }
                        @Override public int getBarColor(ItemStack stack) {
                            int dmg = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null ? 0 : com.ic2port.fabric.v26.util.Nbt121.getInt(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "rotorDamage");
                            float ratio = Math.max(0.0f, 1.0f - dmg / (float) maxDmg);
                            return ratio > 0.5f ? 0x4CE04C : (ratio > 0.25f ? 0xE8C030 : 0xE04040);
                        }
                    });
                } else {
                    register(def.id(), new Item(iSet(def.id(), new Item.Properties()).stacksTo(def.maxStack())));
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

    private static net.minecraft.world.item.equipment.ArmorType getArmorType(ArmorCatalog.ArmorType type) {
        return switch (type) {
            case HELMET -> net.minecraft.world.item.equipment.ArmorType.HELMET;
            case CHESTPLATE -> net.minecraft.world.item.equipment.ArmorType.CHESTPLATE;
            case LEGGINGS -> net.minecraft.world.item.equipment.ArmorType.LEGGINGS;
            case BOOTS -> net.minecraft.world.item.equipment.ArmorType.BOOTS;
        };
    }

    private static boolean isArmorItem(String id) {
        return id.endsWith("_helmet") || id.endsWith("_chestplate")
            || id.endsWith("_leggings") || id.endsWith("_boots")
            || id.equals("composite_vest");
    }

    private static boolean isUuMatterSystemItem(String id) {
        return id.equals("uu_matter") || id.equals("crystal_memory") || id.equals("pattern_storage");
    }

    private ModItems1201() { }

    private static Item.Properties iSet(String path, Item.Properties s) {
        return com.ic2port.fabric.v26.util.Reg121.item(Ic2PortFabric1201.MOD_ID, path, s);
    }
    private static Item register(String path, Item item) {
        Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, path), item);
        ALL_ITEMS.add(item);
        BY_ID.put(path, item);
        return item;
    }

    public static Item byId(String id) { return BY_ID.get(id); }

    static void addToGroup(CreativeModeTab.Output entries) {
        for (Item item : ALL_ITEMS) {
            if (item instanceof BlockItem) continue;
            String path = BuiltInRegistries.ITEM.getKey(item).getPath();
            if (CreativeTabFilter1201.isHiddenItem(path)) continue;
            entries.accept(item);
        }
    }

    public static void initialize() { }
}
