package com.ic2port.fabric.v114;

import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.core.content.ItemCatalog;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.core.tool.ToolCatalog;
import com.ic2port.fabric.v114.item.ChargeableItem1201;
import com.ic2port.fabric.v114.item.ElectricArmorItem1201;
import com.ic2port.fabric.v114.item.ElectricToolItem1201;
import com.ic2port.fabric.v114.item.ElectricWrenchItem1201;
import com.ic2port.fabric.v114.item.Ic2ArmorMaterials;
import com.ic2port.fabric.v114.item.UpgradeItem1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import net.minecraft.item.ArmorItem;
//? if >=1.19.3 {
/*import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
*///?}
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.ic2port.core.energy.RotorSpec;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.fabric.v114.crop.DrinkableMugItem1201;
import com.ic2port.fabric.v114.energy.CableBlock1201;
import com.ic2port.fabric.v114.energy.StorageBlock1201;
import com.ic2port.fabric.v114.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v114.item.CFSprayerItem1201;
import com.ic2port.fabric.v114.item.ChainsawItem1201;
import com.ic2port.fabric.v114.item.ContainmentBoxItem1201;
import com.ic2port.fabric.v114.item.CraftingToolItem1201;
import com.ic2port.fabric.v114.item.CropSticksItem1201;
import com.ic2port.fabric.v114.item.CropnalyzerItem1201;
import com.ic2port.fabric.v114.item.DiagnosticMeterItem1201;
import com.ic2port.fabric.v114.item.ElectricHoeItem1201;
import com.ic2port.fabric.v114.item.FluidCellItem1201;
import com.ic2port.fabric.v114.item.FuelCanItem1201;
import com.ic2port.fabric.v114.item.GuideBookItem1201;
import com.ic2port.fabric.v114.item.Ic2BoatItem1201;
import com.ic2port.fabric.v114.item.MilkWartItem1201;
import com.ic2port.fabric.v114.item.MiningLaserItem1201;
import com.ic2port.fabric.v114.item.NanoSaberItem1201;
import com.ic2port.fabric.v114.item.TerraWartItem1201;
import com.ic2port.fabric.v114.item.TreetapItem1201;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v114.special.AccessCardItem1201;
import com.ic2port.fabric.v114.special.CableDecorationItem1201;
import com.ic2port.fabric.v114.special.DynamiteItem1201;
import com.ic2port.fabric.v114.special.FrequencyTransmitterItem1201;
import com.ic2port.fabric.v114.special.ScrapBoxItem1201;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.BlockItem;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.ToolMaterials;
import net.minecraft.nbt.CompoundTag;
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
    public static final Item UU_MATTER = new Item(new Item.Settings().maxCount(64));
    public static final Item MEMORY_CRYSTAL = new Item(new Item.Settings().maxCount(1));
    public static final Item PATTERN_STORAGE = Reg119.ITEM.get(
            new Identifier(Ic2PortFabric1201.MOD_ID, "pattern_storage"));

    public static final ToolMaterial BRONZE_TOOL_MATERIAL = new ToolMaterial() {
        @Override public int getDurability() { return 350; }
        @Override public float getMiningSpeed() { return 6.0f; }
        @Override public float getAttackDamage() { return 2.0f; }
        @Override public int getMiningLevel() { return 2; }
        @Override public int getEnchantability() { return 13; }
        @Override public Ingredient getRepairIngredient() {
            return Ingredient.ofItems(
                    Reg119.ITEM.get(new Identifier(Ic2PortFabric1201.MOD_ID, "bronze_ingot")));
        }
    };

    public static final Item WRENCH = register("wrench",
            new WrenchItem1201(new Item.Settings().maxCount(1).maxDamage(250)));
    public static final Item BATTERY = register("battery",
            new ChargeableItem1201(new Item.Settings().maxCount(1), 10_000));
    public static final Item ENERGY_CRYSTAL = register("energy_crystal",
            new ChargeableItem1201(new Item.Settings().maxCount(1), 1_000_000));
    public static final Item LAPOTRON_CRYSTAL = register("lapotron_crystal",
            new ChargeableItem1201(new Item.Settings().maxCount(1), 10_000_000));

    static {
        for (java.util.Map.Entry<String, String> alias : ContentAliases1201.blocks().entrySet()) {
            net.minecraft.util.Identifier blockId = new Identifier(Ic2PortFabric1201.MOD_ID, alias.getValue());
            if (!com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.BLOCK, blockId)) throw new IllegalStateException("Missing alias block: " + blockId);
            register(alias.getKey(), new BlockItem(Reg119.BLOCK.get(blockId), new Item.Settings()) {
                @Override
                public void appendBlocks(Map<Block, Item> map, Item item) {
                    // Aliases must not replace the canonical pick-block/drop item.
                }
            });
        }
        register("frequency_transmitter", new FrequencyTransmitterItem1201());
        register("te_frequency_transmitter", new FrequencyTransmitterItem1201());
        register("scrap_box", new ScrapBoxItem1201());
        register("sticky_dynamite", new DynamiteItem1201(true));
        register("obscurator", new CableDecorationItem1201(true, 0xffffff));
        register("painter", new CableDecorationItem1201(false, 0xffffff));
        for (DyeColor color : DyeColor.values())
            register("painter_" + color.getName(), new CableDecorationItem1201(false, color.getFireworkColor()));
        register("treetap", new TreetapItem1201(false));
        register("electric_treetap", new TreetapItem1201(true));
        register("crop_sticks", new CropSticksItem1201(new Item.Settings(), ModBlocks1201.CROP));
        register("cropnalyzer", new CropnalyzerItem1201(new Item.Settings().maxCount(1)));
        register("containment_box", new ContainmentBoxItem1201(new Item.Settings().maxCount(1)));
        register("rubber_boat", new Ic2BoatItem1201("rubber", new Item.Settings().maxCount(1)));
        register("carbon_boat", new Ic2BoatItem1201("carbon", new Item.Settings().maxCount(1)));
        register("electric_boat", new Ic2BoatItem1201("electric", new Item.Settings().maxCount(1)));
        register("wind_meter", new DiagnosticMeterItem1201(
                DiagnosticMeterItem1201.Kind.WIND_METER, new Item.Settings()));
        register("thermometer", new DiagnosticMeterItem1201(
                DiagnosticMeterItem1201.Kind.THERMOMETER, new Item.Settings()));
        register("meter", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.EU_READER, new Item.Settings(), 0));
        register("terra_wart", new TerraWartItem1201(new Item.Settings()));
        register("milk_wart", new MilkWartItem1201(new Item.Settings()));
        register("personal_safe_card", new AccessCardItem1201(new Item.Settings()));
        register("trade_o_mat_card", new AccessCardItem1201(new Item.Settings()));
        int emptyCanMax = ItemCatalog.find("fuel_can_empty") != null ? ItemCatalog.find("fuel_can_empty").maxStack() : 16;
        Item fuelCanEmpty = register("fuel_can_empty", new Item(new Item.Settings().maxCount(emptyCanMax)));
        register("fuel_can_full", new FuelCanItem1201(
                new Item.Settings().maxCount(1).recipeRemainder(fuelCanEmpty)));
        register("filled_fuel_can", new FuelCanItem1201(
                new Item.Settings().maxCount(1).recipeRemainder(fuelCanEmpty)));
        register("bronze_wrench", new WrenchItem1201(new Item.Settings().maxCount(1).maxDamage(160)));
        register("wrench_maintenance", new WrenchItem1201(new Item.Settings().maxCount(1).maxDamage(500)));
        register("universal_wrench", new WrenchItem1201(new Item.Settings().maxCount(1).maxDamage(500)));
        register("bronze_hoe", new HoeItem(BRONZE_TOOL_MATERIAL, -1.0f, new Item.Settings()) {});
        register("bronze_pickaxe", new PickaxeItem(BRONZE_TOOL_MATERIAL, 1, -2.8f, new Item.Settings()) {});
        register("bronze_axe", new AxeItem(BRONZE_TOOL_MATERIAL, 6.0f, -3.1f, new Item.Settings()) {});
        register("bronze_shovel", new ShovelItem(BRONZE_TOOL_MATERIAL, 1.5f, -3.0f, new Item.Settings()));
        register("bronze_sword", new SwordItem(BRONZE_TOOL_MATERIAL, 3, -2.4f, new Item.Settings()));
        register("crowbar", new PickaxeItem(BRONZE_TOOL_MATERIAL, 2, -2.6f, new Item.Settings()) {});
        register("advanced_mining_laser", new MiningLaserItem1201(new Item.Settings()));
        register("quantum_saber", new NanoSaberItem1201(new Item.Settings()));
        register("upgrade_kit_mfsu", new Item(new Item.Settings().maxCount(16)) {
            @Override
            public ActionResult useOnBlock(ItemUsageContext context) {
                net.minecraft.world.World world = context.getWorld();
                net.minecraft.util.math.BlockPos pos = context.getBlockPos();
                net.minecraft.entity.player.PlayerEntity player = context.getPlayer();
                net.minecraft.block.BlockState state = world.getBlockState(pos);
                String blockPath = Reg119.BLOCK.getId(state.getBlock()).getPath();
                String targetPath = "mfe".equals(blockPath) ? "mfsu"
                        : ("chargepad_mfe".equals(blockPath) ? "chargepad_mfsu" : null);
                if (targetPath == null) return ActionResult.PASS;
                if (player != null && !Ic2PortFabric1201.canModifyWorld(
                        world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
                    return ActionResult.FAIL;
                }
                if (world.isClient) return ActionResult.SUCCESS;
                if (world.getBlockEntity(pos) instanceof StorageBlockEntity1201) { StorageBlockEntity1201 oldStorage = (StorageBlockEntity1201) (world.getBlockEntity(pos)); 
                    CompoundTag saved = oldStorage.toTag(new CompoundTag());
                    net.minecraft.block.Block mfsuBlock = Reg119.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, targetPath));
                    if (mfsuBlock != Blocks.AIR) {
                        net.minecraft.util.math.Direction facing = state.contains(StorageBlock1201.FACING)
                                ? state.get(StorageBlock1201.FACING)
                                : Direction.NORTH;
                        oldStorage.clear();
                        oldStorage.clearLegacyArmor();
                        world.setBlockState(pos, mfsuBlock.getDefaultState()
                                .with(StorageBlock1201.FACING, facing));
                        if (world.getBlockEntity(pos) instanceof StorageBlockEntity1201) { StorageBlockEntity1201 newStorage = (StorageBlockEntity1201) (world.getBlockEntity(pos)); 
                            saved.remove("storage");
                            com.ic2port.fabric.v114.util.Misc116.readBe(newStorage, saved);
                            newStorage.markDirty();
                        }
                        if (player == null || !player.isCreative()) context.getStack().decrement(1);
                        return ActionResult.SUCCESS;
                    }
                }
                return ActionResult.PASS;
            }
        });
        register("iodine_tablet", new Item(new Item.Settings()) {
            @Override
            public TypedActionResult<ItemStack> use(
                    World world,
                    PlayerEntity user,
                    Hand hand) {
                ItemStack stack = user.getStackInHand(hand);
                net.minecraft.entity.effect.StatusEffectInstance effect = user.getStatusEffect(RadiationStatusEffect1201.RADIATION);
                if (effect == null) {
                    return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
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
                    if (!user.abilities.creativeMode) {
                        stack.decrement(needed);
                    }
                }
                return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
            }
        });
        register("hydration_cell", new Item(new Item.Settings().maxCount(1).maxDamage(10)));
        register("filled_tin_can", new Item(new Item.Settings()) {
            @Override
            public TypedActionResult<ItemStack> use(
                    World world,
                    PlayerEntity user,
                    Hand hand) {
                ItemStack stack = user.getStackInHand(hand);
                if (!user.canConsume(false)) {
                    return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
                }
                if (!world.isClient) {
                    int missing = Math.max(0, 20 - user.getHungerManager().getFoodLevel());
                    int eat = Math.min(stack.getCount(), (missing + 1) / 2);
                    if (eat <= 0) return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
                    user.getHungerManager().add(eat * 2, 0.6f);
                    if (!user.abilities.creativeMode) {
                        stack.decrement(eat);
                        Item tinCan = byId("tin_can");
                        if (tinCan != null) {
                            int rem = eat;
                            while (rem > 0) {
                                int chunk = Math.min(rem, tinCan.getMaxCount());
                                com.ic2port.fabric.v114.util.Misc116.offerOrDrop(user.inventory, new ItemStack(tinCan, chunk));
                                rem -= chunk;
                            }
                        }
                    }
                }
                return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
            }
        });
        register("forge_hammer", new CraftingToolItem1201(80));
        register("cutter", new CraftingToolItem1201(60));
        register("wire_cutter", new CraftingToolItem1201(60));
        register("cutting_blade_iron", new Item(new Item.Settings().maxDamage(1000)));
        register("cutting_blade_steel", new Item(new Item.Settings().maxDamage(2500)));
        register("cutting_blade_refined_iron", new Item(new Item.Settings().maxDamage(2500)));
        register("cutting_blade_diamond", new Item(new Item.Settings().maxDamage(10000)));
        register("diamond_block_cutting_blade", new Item(new Item.Settings().maxDamage(10000)));
        register("nano_saber", new NanoSaberItem1201(new Item.Settings()));
        register("od_scanner", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.OD_SCANNER, new Item.Settings(), 10_000));
        register("advanced_scanner", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.OV_SCANNER, new Item.Settings(), 10_000));
        register("eu_reader", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.EU_READER, new Item.Settings(), 0));
        register("tool_box", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.TOOLBOX, new Item.Settings(), 0));
        register("remote", new UtilityToolItem1201(
                UtilityToolItem1201.Kind.DYNAMITE_REMOTE, new Item.Settings(), 0));
        register("single_use_battery", new ChargeableItem1201.SingleUseBatteryItem1201(new Item.Settings().maxCount(16), 1_200));
        register("re_battery", new ChargeableItem1201(new Item.Settings().maxCount(1), 10_000));
        register("advanced_battery", new ChargeableItem1201(new Item.Settings().maxCount(1), 100_000));
        register("advanced_re_battery", new ChargeableItem1201(new Item.Settings().maxCount(1), 100_000));
        register("charging_re_battery", new ChargeableItem1201.ChargingBatteryItem1201(
                new Item.Settings().maxCount(1), 40_000, 128));
        register("advanced_charging_re_battery", new ChargeableItem1201.ChargingBatteryItem1201(
                new Item.Settings().maxCount(1), 400_000, 1_024));
        register("charging_energy_crystal", new ChargeableItem1201.ChargingBatteryItem1201(
                new Item.Settings().maxCount(1), 4_000_000, 8_192));
        register("charging_lapotron_crystal", new ChargeableItem1201.ChargingBatteryItem1201(
                new Item.Settings().maxCount(1), 40_000_000, 32_768));
        // Register UU-Matter system items with proper references
        ALL_ITEMS.add(UU_MATTER);
        BY_ID.put("uu_matter", UU_MATTER);
        Registry.register(Reg119.ITEM, new Identifier(Ic2PortFabric1201.MOD_ID, "uu_matter"), UU_MATTER);

        ALL_ITEMS.add(MEMORY_CRYSTAL);
        BY_ID.put("crystal_memory", MEMORY_CRYSTAL);
        Registry.register(Reg119.ITEM, new Identifier(Ic2PortFabric1201.MOD_ID, "crystal_memory"), MEMORY_CRYSTAL);

        BY_ID.put("pattern_storage", PATTERN_STORAGE);

        // Register armor first (to avoid conflicts with ItemCatalog)
        for (ArmorCatalog.ArmorSpec spec : ArmorCatalog.all()) {
            Ic2ArmorMaterials material = getMaterial(spec);
            //? if >=1.19.4 {
            /*ArmorItem.Type type = getArmorType(spec.type());
            register(spec.id(), new ElectricArmorItem1201(
                    new Item.Settings().maxCount(1), material, type, spec));
            *///?} else {
            net.minecraft.entity.EquipmentSlot slot = com.ic2port.fabric.v114.util.Armor119.toSlot(spec.type());
            register(spec.id(), new ElectricArmorItem1201(
                    new Item.Settings().maxCount(1), material, slot, spec));
            //?}
        }

        for (ToolCatalog.ToolSpec spec : ToolCatalog.all()) {
            switch (spec.id()) {
                case "electric_wrench":
                    register(spec.id(), new ElectricWrenchItem1201(
                            new Item.Settings().maxCount(1), spec.capacity(), spec.energyPerUse()));
                    break;
                case "mining_laser":
                    register(spec.id(), new MiningLaserItem1201(
                            new Item.Settings()));
                    break;
                case "chainsaw":
                    register(spec.id(), new ChainsawItem1201(
                            ToolMaterials.IRON, 2, -2.4f, new Item.Settings(), spec));
                    break;
                case "electric_hoe":
                    register(spec.id(), new ElectricHoeItem1201(
                            ToolMaterials.IRON, -2, -1.0f, new Item.Settings()));
                    break;
                default:
                    if (spec.id().contains("chainsaw")) {
                        int atkDmg = spec.id().startsWith("iridium_") ? 6 : spec.id().startsWith("diamond_") ? 4 : 2;
                        register(spec.id(), new ChainsawItem1201(
                                ToolMaterials.IRON, atkDmg, -2.4f,
                                new Item.Settings(), spec));
                    } else register(spec.id(), new ElectricToolItem1201(
                            new Item.Settings().maxCount(1), spec));
                    break;
            }
        }
        for (UpgradeCatalog.UpgradeSpec spec : UpgradeCatalog.all()) {
            register(spec.id(), new UpgradeItem1201(new Item.Settings().maxCount(16), spec));
        }

        // Functional items and block items take precedence over plain catalog
        // entries. Never replace a BlockItem or an electric tool with an Item.
        if (!BY_ID.containsKey("copper_ingot")) {
            register("copper_ingot", new Item(new Item.Settings()));
        }
        for (ItemCatalog.ItemDef def : ItemCatalog.all()) {
            if (def.id().contains("deepslate_") || com.ic2port.fabric.v114.util.Misc116.is117RawMetal(def.id())) continue;
            if (BY_ID.containsKey(def.id())) continue;
            Identifier id = new Identifier(Ic2PortFabric1201.MOD_ID, def.id());
            if (com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, id)) {
                Item item = Reg119.ITEM.get(id);
                BY_ID.put(def.id(), item);
                if (!ALL_ITEMS.contains(item)) ALL_ITEMS.add(item);
            }
            else if (def.id().equals("foam_sprayer")) {
                register(def.id(), new CFSprayerItem1201(new Item.Settings()));
            } else if (def.id().equals("guide_book")) {
                register(def.id(), new GuideBookItem1201(new Item.Settings().maxCount(1)));
            } else if (def.id().equals("rubber")) {
                register(def.id(), new Item(new Item.Settings().maxCount(def.maxStack())) {
                    @Override
                    public ActionResult useOnBlock(ItemUsageContext context) {
                        net.minecraft.world.World world = context.getWorld();
                        net.minecraft.util.math.BlockPos pos = context.getBlockPos();
                        net.minecraft.block.BlockState state = world.getBlockState(pos);
                        if (!(state.getBlock() instanceof CableBlock1201)) {
                            return ActionResult.PASS;
                        }
                        String nextPath = CraftingToolItem1201.addInsulationPath(
                                Reg119.BLOCK.getId(state.getBlock()).getPath());
                        if (nextPath == null) return ActionResult.PASS;
                        net.minecraft.entity.player.PlayerEntity player = context.getPlayer();
                        if (player != null && !Ic2PortFabric1201.canModifyWorld(
                                world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
                            return ActionResult.FAIL;
                        }
                        if (world.isClient) return ActionResult.SUCCESS;
                        if (world.getBlockEntity(pos) instanceof com.ic2port.fabric.v114.special.CableAppearance1201) {
                            com.ic2port.fabric.v114.special.CableAppearance1201 app = (com.ic2port.fabric.v114.special.CableAppearance1201) world.getBlockEntity(pos);
                            if (app.foamed || app.cover != null) return ActionResult.PASS;
                        }
                        if (!CraftingToolItem1201.swapCableVariant(world, pos, nextPath)) {
                            return ActionResult.PASS;
                        }
                        if (player == null || !player.abilities.creativeMode) {
                            context.getStack().decrement(1);
                        }
                        world.playSound(null, pos, SoundEvents.BLOCK_WOOL_PLACE,
                                SoundCategory.BLOCKS, 0.7f, 1.0f);
                        return ActionResult.SUCCESS;
                    }
                });
            } else if (def.id().equals("weeding_trowel")) {
                register(def.id(), new Item(new Item.Settings().maxCount(1).maxDamage(128)));
            } else if (def.id().equals("mug_coffee") || def.id().equals("mug_dark_coffee")
                    || def.id().equals("mug_cold_coffee") || def.id().startsWith("booze_mug_")) {
                boolean isCoffee = def.id().contains("coffee");
                net.minecraft.item.FoodComponent.Builder builder = new FoodComponent.Builder().alwaysEdible()
                        .hunger(isCoffee ? 0 : 1).saturationModifier(isCoffee ? 0.0f : 0.2f);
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
                register(def.id(), new DrinkableMugItem1201(builder.build()));
            }
            else if (def.id().equals("empty_cell") || def.id().equals("fluid_cell")
                    || def.id().equals("universal_fluid_cell") || def.id().endsWith("_cell")) {
                int maxStack = ReactorComponents.find(def.id()) != null ? 1 : def.maxStack();
                register(def.id(), new FluidCellItem1201(maxStack));
            } else {
                com.ic2port.core.reactor.ReactorComponents.Component rc = ReactorComponents.find(def.id());
                com.ic2port.core.energy.RotorSpec rs = RotorSpec.find(def.id());
                if (rc != null) {
                    final int maxDmg = Math.max(rc.durability(), rc.maxDamage());
                    final boolean isHeatCap = rc.kind() == ReactorComponents.Kind.VENT
                            || rc.kind() == ReactorComponents.Kind.EXCHANGER
                            || rc.kind() == ReactorComponents.Kind.COOLANT
                            || rc.kind() == ReactorComponents.Kind.CONDENSATOR;
                    register(def.id(), new Item(new Item.Settings().maxCount(1)) {
                        public boolean isItemBarVisible(ItemStack stack) {
                            net.minecraft.nbt.CompoundTag nbt = stack.getTag();
                            if (nbt == null) return false;
                            return (maxDmg > 0 && nbt.getInt("reactorDamage") > 0)
                                    || (isHeatCap && nbt.getLong("reactorHeat") > 0);
                        }
                        public int getItemBarStep(ItemStack stack) {
                            net.minecraft.nbt.CompoundTag nbt = stack.getTag();
                            if (nbt == null) return 13;
                            if (maxDmg > 0 && nbt.getInt("reactorDamage") > 0) {
                                int rem = Math.max(0, maxDmg - nbt.getInt("reactorDamage"));
                                return Math.round(13.0f * rem / (float) maxDmg);
                            }
                            long h = Math.max(0L, nbt.getLong("reactorHeat"));
                            if (maxDmg <= 0) return 0;
                            return Math.min(13, Math.round(13.0f * h / (float) maxDmg));
                        }
                        public int getItemBarColor(ItemStack stack) {
                            net.minecraft.nbt.CompoundTag nbt = stack.getTag();
                            if (nbt != null && maxDmg > 0 && nbt.getInt("reactorDamage") > 0) {
                                float ratio = Math.max(0.0f, 1.0f - nbt.getInt("reactorDamage") / (float) maxDmg);
                                return ratio > 0.5f ? 0x4CE04C : (ratio > 0.25f ? 0xE8C030 : 0xE04040);
                            }
                            return 0xFF7020;
                        }
                    });
                } else if (rs != null) {
                    final int maxDmg = rs.maxDamage();
                    register(def.id(), new Item(new Item.Settings().maxCount(1)) {
                        public boolean isItemBarVisible(ItemStack stack) {
                            return maxDmg > 0 && stack.getTag() != null && stack.getTag().getInt("rotorDamage") > 0;
                        }
                        public int getItemBarStep(ItemStack stack) {
                            int dmg = stack.getTag() == null ? 0 : stack.getTag().getInt("rotorDamage");
                            return Math.round(13.0f * Math.max(0, maxDmg - dmg) / (float) maxDmg);
                        }
                        public int getItemBarColor(ItemStack stack) {
                            int dmg = stack.getTag() == null ? 0 : stack.getTag().getInt("rotorDamage");
                            float ratio = Math.max(0.0f, 1.0f - dmg / (float) maxDmg);
                            return ratio > 0.5f ? 0x4CE04C : (ratio > 0.25f ? 0xE8C030 : 0xE04040);
                        }
                    });
                } else {
                    register(def.id(), new Item(new Item.Settings().maxCount(def.maxStack())));
                }
            }
        }
    }

    private static Ic2ArmorMaterials getMaterial(ArmorCatalog.ArmorSpec spec) {
        String id = spec.id();
        if (id.startsWith("rubber_") || id.equals("static_boots")) return Ic2ArmorMaterials.RUBBER;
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

    //? if >=1.19.4 {
    /*private static ArmorItem.Type getArmorType(ArmorCatalog.ArmorType type) {
        switch (type) {
            case HELMET: return ArmorItem.Type.HELMET;
            case CHESTPLATE: return ArmorItem.Type.CHESTPLATE;
            case LEGGINGS: return ArmorItem.Type.LEGGINGS;
            case BOOTS: return ArmorItem.Type.BOOTS;
            default: return ArmorItem.Type.HELMET;
        }
    }
    *///?}

    private static boolean isArmorItem(String id) {
        return id.endsWith("_helmet") || id.endsWith("_chestplate")
            || id.endsWith("_leggings") || id.endsWith("_boots")
            || id.equals("composite_vest");
    }

    private static boolean isUuMatterSystemItem(String id) {
        return id.equals("uu_matter") || id.equals("crystal_memory") || id.equals("pattern_storage");
    }

    private ModItems1201() { }

    private static Item register(String path, Item item) {
        Registry.register(Reg119.ITEM, new Identifier(Ic2PortFabric1201.MOD_ID, path), item);
        ALL_ITEMS.add(item);
        BY_ID.put(path, item);
        return item;
    }

    public static Item byId(String id) { return BY_ID.get(id); }

    //? if >=1.19.3 {
    /*static void addToGroup(ItemGroup.Entries entries) {
        for (Item item : ALL_ITEMS) {
            if (item instanceof BlockItem) continue;
            String path = Reg119.ITEM.getId(item).getPath();
            if (CreativeTabFilter1201.isHiddenItem(path)) continue;
            entries.add(item);
        }
    }
    *///?} else {
    static void addToGroupLegacy(List<ItemStack> stacks) {
        for (Item item : ALL_ITEMS) {
            if (item instanceof BlockItem) continue;
            String path = Reg119.ITEM.getId(item).getPath();
            if (CreativeTabFilter1201.isHiddenItem(path)) continue;
            stacks.add(new ItemStack(item));
        }
    }
    //?}

    public static void initialize() { }
}
