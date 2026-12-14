package com.ic2port.fabric.v1201;

import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.core.content.ItemCatalog;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.core.tool.ToolCatalog;
import com.ic2port.fabric.v1201.item.ChargeableItem1201;
import com.ic2port.fabric.v1201.item.ElectricArmorItem1201;
import com.ic2port.fabric.v1201.item.ElectricToolItem1201;
import com.ic2port.fabric.v1201.item.ElectricWrenchItem1201;
import com.ic2port.fabric.v1201.item.Ic2ArmorMaterials;
import com.ic2port.fabric.v1201.item.UpgradeItem1201;
import com.ic2port.fabric.v1201.item.WrenchItem1201;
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

/** Material, component, tool and upgrade item registrations for 1.20.1. */
public final class ModItems1201 {
    public static final List<Item> ALL_ITEMS = new ArrayList<Item>();
    public static final Map<String, Item> BY_ID = new LinkedHashMap<String, Item>();

    // Special references for UU-Matter system
    public static final Item UU_MATTER = new Item(new Item.Settings().maxCount(64));
    public static final Item MEMORY_CRYSTAL = new Item(new Item.Settings().maxCount(1));
    public static final Item PATTERN_STORAGE = Registries.ITEM.get(
            new Identifier(Ic2PortFabric1201.MOD_ID, "pattern_storage"));

    public static final net.minecraft.item.ToolMaterial BRONZE_TOOL_MATERIAL = new net.minecraft.item.ToolMaterial() {
        @Override public int getDurability() { return 350; }
        @Override public float getMiningSpeedMultiplier() { return 6.0f; }
        @Override public float getAttackDamage() { return 2.0f; }
        @Override public int getMiningLevel() { return 2; }
        @Override public int getEnchantability() { return 13; }
        @Override public net.minecraft.recipe.Ingredient getRepairIngredient() {
            return net.minecraft.recipe.Ingredient.ofItems(
                    Registries.ITEM.get(new Identifier(Ic2PortFabric1201.MOD_ID, "bronze_ingot")));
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
        for (var alias : ContentAliases1201.blocks().entrySet()) {
            var blockId = new Identifier(Ic2PortFabric1201.MOD_ID, alias.getValue());
            if (!Registries.BLOCK.containsId(blockId)) throw new IllegalStateException("Missing alias block: " + blockId);
            register(alias.getKey(), new net.minecraft.item.BlockItem(Registries.BLOCK.get(blockId), new Item.Settings()) {
                @Override
                public void appendBlocks(Map<net.minecraft.block.Block, Item> map, Item item) {
                    // Aliases must not replace the canonical pick-block/drop item.
                }
            });
        }
        register("frequency_transmitter", new com.ic2port.fabric.v1201.special.FrequencyTransmitterItem1201());
        register("te_frequency_transmitter", new com.ic2port.fabric.v1201.special.FrequencyTransmitterItem1201());
        register("scrap_box", new com.ic2port.fabric.v1201.special.ScrapBoxItem1201());
        register("sticky_dynamite", new com.ic2port.fabric.v1201.special.DynamiteItem1201(true));
        register("obscurator", new com.ic2port.fabric.v1201.special.CableDecorationItem1201(true, 0xffffff));
        register("painter", new com.ic2port.fabric.v1201.special.CableDecorationItem1201(false, 0xffffff));
        for (net.minecraft.util.DyeColor color : net.minecraft.util.DyeColor.values())
            register("painter_" + color.getName(), new com.ic2port.fabric.v1201.special.CableDecorationItem1201(false, color.getFireworkColor()));
        register("treetap", new com.ic2port.fabric.v1201.item.TreetapItem1201(false));
        register("electric_treetap", new com.ic2port.fabric.v1201.item.TreetapItem1201(true));
        register("crop_sticks", new com.ic2port.fabric.v1201.item.CropSticksItem1201(new Item.Settings(), ModBlocks1201.CROP));
        register("cropnalyzer", new com.ic2port.fabric.v1201.item.CropnalyzerItem1201(new Item.Settings().maxCount(1)));
        register("containment_box", new com.ic2port.fabric.v1201.item.ContainmentBoxItem1201(new Item.Settings().maxCount(1)));
        register("rubber_boat", new com.ic2port.fabric.v1201.item.Ic2BoatItem1201("rubber", new Item.Settings().maxCount(1)));
        register("carbon_boat", new com.ic2port.fabric.v1201.item.Ic2BoatItem1201("carbon", new Item.Settings().maxCount(1)));
        register("electric_boat", new com.ic2port.fabric.v1201.item.Ic2BoatItem1201("electric", new Item.Settings().maxCount(1).fireproof()));
        register("wind_meter", new com.ic2port.fabric.v1201.item.DiagnosticMeterItem1201(
                com.ic2port.fabric.v1201.item.DiagnosticMeterItem1201.Kind.WIND_METER, new Item.Settings()));
        register("thermometer", new com.ic2port.fabric.v1201.item.DiagnosticMeterItem1201(
                com.ic2port.fabric.v1201.item.DiagnosticMeterItem1201.Kind.THERMOMETER, new Item.Settings()));
        register("meter", new com.ic2port.fabric.v1201.item.UtilityToolItem1201(
                com.ic2port.fabric.v1201.item.UtilityToolItem1201.Kind.EU_READER, new Item.Settings(), 0));
        register("terra_wart", new com.ic2port.fabric.v1201.item.TerraWartItem1201(new Item.Settings()));
        register("personal_safe_card", new com.ic2port.fabric.v1201.special.AccessCardItem1201(new Item.Settings()));
        register("trade_o_mat_card", new com.ic2port.fabric.v1201.special.AccessCardItem1201(new Item.Settings()));
        int emptyCanMax = ItemCatalog.find("fuel_can_empty") != null ? ItemCatalog.find("fuel_can_empty").maxStack() : 16;
        Item fuelCanEmpty = register("fuel_can_empty", new Item(new Item.Settings().maxCount(emptyCanMax)));
        register("fuel_can_full", new com.ic2port.fabric.v1201.item.FuelCanItem1201(
                new Item.Settings().maxCount(1).recipeRemainder(fuelCanEmpty)));
        register("filled_fuel_can", new com.ic2port.fabric.v1201.item.FuelCanItem1201(
                new Item.Settings().maxCount(1).recipeRemainder(fuelCanEmpty)));
        register("bronze_wrench", new WrenchItem1201(new Item.Settings().maxCount(1).maxDamage(160)));
        register("wrench_maintenance", new WrenchItem1201(new Item.Settings().maxCount(1).maxDamage(500)));
        register("universal_wrench", new WrenchItem1201(new Item.Settings().maxCount(1).maxDamage(500)));
        register("bronze_hoe", new net.minecraft.item.HoeItem(BRONZE_TOOL_MATERIAL, -2, -1.0f, new Item.Settings()));
        register("bronze_pickaxe", new net.minecraft.item.PickaxeItem(BRONZE_TOOL_MATERIAL, 1, -2.8f, new Item.Settings()));
        register("bronze_axe", new net.minecraft.item.AxeItem(BRONZE_TOOL_MATERIAL, 6.0f, -3.1f, new Item.Settings()));
        register("bronze_shovel", new net.minecraft.item.ShovelItem(BRONZE_TOOL_MATERIAL, 1.5f, -3.0f, new Item.Settings()));
        register("bronze_sword", new net.minecraft.item.SwordItem(BRONZE_TOOL_MATERIAL, 3, -2.4f, new Item.Settings()));
        register("crowbar", new net.minecraft.item.PickaxeItem(BRONZE_TOOL_MATERIAL, 2, -2.6f, new Item.Settings()));
        register("advanced_mining_laser", new com.ic2port.fabric.v1201.item.MiningLaserItem1201(new Item.Settings()));
        register("quantum_saber", new com.ic2port.fabric.v1201.item.NanoSaberItem1201(new Item.Settings()));
        register("upgrade_kit_mfsu", new Item(new Item.Settings().maxCount(16)) {
            @Override
            public net.minecraft.util.ActionResult useOnBlock(net.minecraft.item.ItemUsageContext context) {
                var world = context.getWorld();
                var pos = context.getBlockPos();
                var player = context.getPlayer();
                var state = world.getBlockState(pos);
                String blockPath = Registries.BLOCK.getId(state.getBlock()).getPath();
                if (!"mfe".equals(blockPath)) return net.minecraft.util.ActionResult.PASS;
                if (world.isClient) return net.minecraft.util.ActionResult.SUCCESS;
                if (player != null && (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos))) {
                    return net.minecraft.util.ActionResult.FAIL;
                }
                if (world.getBlockEntity(pos) instanceof com.ic2port.fabric.v1201.energy.StorageBlockEntity1201 oldStorage) {
                    net.minecraft.nbt.NbtCompound saved = oldStorage.createNbt();
                    var mfsuBlock = Registries.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, "mfsu"));
                    if (mfsuBlock != net.minecraft.block.Blocks.AIR) {
                        var facing = state.contains(com.ic2port.fabric.v1201.energy.StorageBlock1201.FACING)
                                ? state.get(com.ic2port.fabric.v1201.energy.StorageBlock1201.FACING)
                                : net.minecraft.util.math.Direction.NORTH;
                        oldStorage.clear();
                        world.setBlockState(pos, mfsuBlock.getDefaultState()
                                .with(com.ic2port.fabric.v1201.energy.StorageBlock1201.FACING, facing));
                        if (world.getBlockEntity(pos) instanceof com.ic2port.fabric.v1201.energy.StorageBlockEntity1201 newStorage) {
                            saved.remove("storage");
                            newStorage.readNbt(saved);
                            newStorage.markDirty();
                        }
                        if (player == null || !player.isCreative()) context.getStack().decrement(1);
                        return net.minecraft.util.ActionResult.CONSUME;
                    }
                }
                return net.minecraft.util.ActionResult.PASS;
            }
        });
        register("iodine_tablet", new Item(new Item.Settings()) {
            @Override
            public net.minecraft.util.TypedActionResult<ItemStack> use(
                    net.minecraft.world.World world,
                    net.minecraft.entity.player.PlayerEntity user,
                    net.minecraft.util.Hand hand) {
                ItemStack stack = user.getStackInHand(hand);
                var effect = user.getStatusEffect(com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.RADIATION);
                if (effect == null) {
                    return net.minecraft.util.TypedActionResult.pass(stack);
                }
                if (!world.isClient) {
                    int dur = effect.getDuration();
                    int amp = effect.getAmplifier();
                    int needed = Math.min(stack.getCount(), Math.max(1, (dur + 19) / 20));
                    int remaining = dur - needed * 20;
                    user.removeStatusEffect(com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.RADIATION);
                    if (remaining > 0) {
                        user.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                                com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.RADIATION,
                                remaining, amp, false, true, true));
                    }
                    if (!user.getAbilities().creativeMode) {
                        stack.decrement(needed);
                    }
                }
                return net.minecraft.util.TypedActionResult.success(stack, world.isClient);
            }
        });
        register("hydration_cell", new Item(new Item.Settings().maxCount(1).maxDamage(10)));
        register("filled_tin_can", new Item(new Item.Settings()) {
            @Override
            public net.minecraft.util.TypedActionResult<ItemStack> use(
                    net.minecraft.world.World world,
                    net.minecraft.entity.player.PlayerEntity user,
                    net.minecraft.util.Hand hand) {
                ItemStack stack = user.getStackInHand(hand);
                if (!user.canConsume(false)) {
                    return net.minecraft.util.TypedActionResult.pass(stack);
                }
                if (!world.isClient) {
                    int missing = Math.max(0, 20 - user.getHungerManager().getFoodLevel());
                    int eat = Math.min(stack.getCount(), missing);
                    if (eat <= 0) return net.minecraft.util.TypedActionResult.pass(stack);
                    user.getHungerManager().add(eat, 0.5f);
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
                return net.minecraft.util.TypedActionResult.success(stack, world.isClient);
            }
        });
        register("forge_hammer", new com.ic2port.fabric.v1201.item.CraftingToolItem1201(80));
        register("cutter", new com.ic2port.fabric.v1201.item.CraftingToolItem1201(60));
        register("wire_cutter", new com.ic2port.fabric.v1201.item.CraftingToolItem1201(60));
        register("cutting_blade_iron", new Item(new Item.Settings().maxDamage(1000)));
        register("cutting_blade_steel", new Item(new Item.Settings().maxDamage(2500)));
        register("cutting_blade_refined_iron", new Item(new Item.Settings().maxDamage(2500)));
        register("cutting_blade_diamond", new Item(new Item.Settings().maxDamage(10000)));
        register("diamond_block_cutting_blade", new Item(new Item.Settings().maxDamage(10000)));
        register("nano_saber", new com.ic2port.fabric.v1201.item.NanoSaberItem1201(new Item.Settings()));
        register("od_scanner", new com.ic2port.fabric.v1201.item.UtilityToolItem1201(
                com.ic2port.fabric.v1201.item.UtilityToolItem1201.Kind.OD_SCANNER, new Item.Settings(), 100_000));
        register("advanced_scanner", new com.ic2port.fabric.v1201.item.UtilityToolItem1201(
                com.ic2port.fabric.v1201.item.UtilityToolItem1201.Kind.OV_SCANNER, new Item.Settings(), 500_000));
        register("eu_reader", new com.ic2port.fabric.v1201.item.UtilityToolItem1201(
                com.ic2port.fabric.v1201.item.UtilityToolItem1201.Kind.EU_READER, new Item.Settings(), 0));
        register("tool_box", new com.ic2port.fabric.v1201.item.UtilityToolItem1201(
                com.ic2port.fabric.v1201.item.UtilityToolItem1201.Kind.TOOLBOX, new Item.Settings(), 0));
        register("remote", new com.ic2port.fabric.v1201.item.UtilityToolItem1201(
                com.ic2port.fabric.v1201.item.UtilityToolItem1201.Kind.DYNAMITE_REMOTE, new Item.Settings(), 0));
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
        Registry.register(Registries.ITEM, new Identifier(Ic2PortFabric1201.MOD_ID, "uu_matter"), UU_MATTER);

        ALL_ITEMS.add(MEMORY_CRYSTAL);
        BY_ID.put("crystal_memory", MEMORY_CRYSTAL);
        Registry.register(Registries.ITEM, new Identifier(Ic2PortFabric1201.MOD_ID, "crystal_memory"), MEMORY_CRYSTAL);

        BY_ID.put("pattern_storage", PATTERN_STORAGE);

        // Register armor first (to avoid conflicts with ItemCatalog)
        for (ArmorCatalog.ArmorSpec spec : ArmorCatalog.all()) {
            Ic2ArmorMaterials material = getMaterial(spec);
            ArmorItem.Type type = getArmorType(spec.type());
            register(spec.id(), new ElectricArmorItem1201(
                    new Item.Settings().maxCount(1), material, type, spec));
        }

        for (ToolCatalog.ToolSpec spec : ToolCatalog.all()) {
            switch (spec.id()) {
                case "electric_wrench":
                    register(spec.id(), new ElectricWrenchItem1201(
                            new Item.Settings().maxCount(1), spec.capacity(), spec.energyPerUse()));
                    break;
                case "mining_laser":
                    register(spec.id(), new com.ic2port.fabric.v1201.item.MiningLaserItem1201(
                            new Item.Settings()));
                    break;
                case "chainsaw":
                    register(spec.id(), new com.ic2port.fabric.v1201.item.ChainsawItem1201(
                            net.minecraft.item.ToolMaterials.IRON, 2, -2.4f, new Item.Settings(), spec));
                    break;
                case "electric_hoe":
                    register(spec.id(), new com.ic2port.fabric.v1201.item.ElectricHoeItem1201(
                            net.minecraft.item.ToolMaterials.IRON, 0, -3.0f, new Item.Settings()));
                    break;
                default:
                    if (spec.id().contains("chainsaw")) {
                        int atkDmg = spec.id().startsWith("iridium_") ? 6 : spec.id().startsWith("diamond_") ? 4 : 2;
                        register(spec.id(), new com.ic2port.fabric.v1201.item.ChainsawItem1201(
                                net.minecraft.item.ToolMaterials.IRON, atkDmg, -2.4f,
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
        for (ItemCatalog.ItemDef def : ItemCatalog.all()) {
            if (BY_ID.containsKey(def.id())) continue;
            Identifier id = new Identifier(Ic2PortFabric1201.MOD_ID, def.id());
            if (Registries.ITEM.containsId(id)) {
                Item item = Registries.ITEM.get(id);
                BY_ID.put(def.id(), item);
                if (!ALL_ITEMS.contains(item)) ALL_ITEMS.add(item);
            }
            else if (def.id().equals("foam_sprayer")) {
                register(def.id(), new com.ic2port.fabric.v1201.item.CFSprayerItem1201(new Item.Settings()));
            } else if (def.id().equals("guide_book")) {
                register(def.id(), new com.ic2port.fabric.v1201.item.GuideBookItem1201(new Item.Settings().maxCount(1)));
            } else if (def.id().equals("rubber")) {
                register(def.id(), new Item(new Item.Settings().maxCount(def.maxStack())) {
                    @Override
                    public net.minecraft.util.ActionResult useOnBlock(net.minecraft.item.ItemUsageContext context) {
                        var world = context.getWorld();
                        var pos = context.getBlockPos();
                        var state = world.getBlockState(pos);
                        if (!(state.getBlock() instanceof com.ic2port.fabric.v1201.energy.CableBlock1201)) {
                            return net.minecraft.util.ActionResult.PASS;
                        }
                        String nextPath = com.ic2port.fabric.v1201.item.CraftingToolItem1201.addInsulationPath(
                                Registries.BLOCK.getId(state.getBlock()).getPath());
                        if (nextPath == null) return net.minecraft.util.ActionResult.PASS;
                        var player = context.getPlayer();
                        if (player != null && (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos))) {
                            return net.minecraft.util.ActionResult.FAIL;
                        }
                        if (world.isClient) return net.minecraft.util.ActionResult.SUCCESS;
                        if (!com.ic2port.fabric.v1201.item.CraftingToolItem1201.swapCableVariant(world, pos, nextPath)) {
                            return net.minecraft.util.ActionResult.PASS;
                        }
                        if (player == null || !player.getAbilities().creativeMode) {
                            context.getStack().decrement(1);
                        }
                        world.playSound(null, pos, net.minecraft.sound.SoundEvents.BLOCK_WOOL_PLACE,
                                net.minecraft.sound.SoundCategory.BLOCKS, 0.7f, 1.0f);
                        return net.minecraft.util.ActionResult.CONSUME;
                    }
                });
            } else if (def.id().equals("weeding_trowel")) {
                register(def.id(), new Item(new Item.Settings().maxCount(1).maxDamage(128)));
            } else if (def.id().equals("mug_coffee") || def.id().equals("mug_dark_coffee")
                    || def.id().equals("mug_cold_coffee") || def.id().startsWith("booze_mug_")) {
                boolean isCoffee = def.id().contains("coffee");
                var builder = new net.minecraft.item.FoodComponent.Builder().alwaysEdible()
                        .hunger(isCoffee ? 0 : 1).saturationModifier(isCoffee ? 0.0f : 0.2f);
                if (def.id().equals("mug_cold_coffee")) {
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.SPEED, 200, 0), 1.0f);
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.HASTE, 200, 0), 1.0f);
                } else if (def.id().equals("mug_dark_coffee")) {
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.SPEED, 600, 1), 1.0f);
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.HASTE, 600, 1), 1.0f);
                } else if (def.id().equals("mug_coffee")) {
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.SPEED, 1200, 2), 1.0f);
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.HASTE, 1200, 2), 1.0f);
                } else if (def.id().equals("booze_mug_rum")) {
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.RESISTANCE, 400, 0), 1.0f);
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.FIRE_RESISTANCE, 400, 0), 1.0f);
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.NAUSEA, 300, 0), 0.7f);
                } else if (def.id().contains("dragon_blood")) {
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.STRENGTH, 1200, 1), 1.0f);
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.RESISTANCE, 1200, 1), 1.0f);
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.NAUSEA, 400, 1), 0.8f);
                } else if (def.id().contains("black_stuff")) {
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.NAUSEA, 1200, 0), 1.0f);
                } else if (def.id().contains("brew")) {
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.STRENGTH, 600, 0), 1.0f);
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.HASTE, 600, 0), 1.0f);
                } else if (def.id().contains("youngster")) {
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.SPEED, 300, 0), 1.0f);
                } else if (def.id().contains("ale")) {
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.STRENGTH, 500, 0), 1.0f);
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.SATURATION, 40, 0), 1.0f);
                } else {
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.STRENGTH, 400, 0), 1.0f);
                    builder.statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.NAUSEA, 300, 0), 0.5f);
                }
                register(def.id(), new com.ic2port.fabric.v1201.crop.DrinkableMugItem1201(builder.build()));
            }
            else if (def.id().equals("empty_cell") || def.id().equals("fluid_cell")
                    || def.id().equals("universal_fluid_cell") || def.id().endsWith("_cell")) {
                int maxStack = com.ic2port.core.reactor.ReactorComponents.find(def.id()) != null ? 1 : def.maxStack();
                register(def.id(), new com.ic2port.fabric.v1201.item.FluidCellItem1201(maxStack));
            } else {
                int maxStack = com.ic2port.core.reactor.ReactorComponents.find(def.id()) != null ? 1 : def.maxStack();
                register(def.id(), new Item(new Item.Settings().maxCount(maxStack)));
            }
        }
    }

    private static Ic2ArmorMaterials getMaterial(ArmorCatalog.ArmorSpec spec) {
        String id = spec.id();
        if (id.startsWith("rubber_") || id.equals("static_boots")) return Ic2ArmorMaterials.RUBBER;
        if (id.startsWith("hazmat_") || id.startsWith("scuba_")) return Ic2ArmorMaterials.HAZMAT;
        if (id.equals("solar_helmet")) return Ic2ArmorMaterials.SOLAR;
        if (id.equals("nightvision_goggles")) return Ic2ArmorMaterials.NIGHTVISION;
        if (id.equals("batpack") || id.equals("cf_pack")) return Ic2ArmorMaterials.BATPACK;
        if (id.equals("advanced_batpack") || id.equals("batpack_advanced")) return Ic2ArmorMaterials.ADV_BATPACK;
        if (id.equals("lappack")) return Ic2ArmorMaterials.LAPPACK;
        if (id.equals("energy_pack") || id.equals("lappack_advanced")) return Ic2ArmorMaterials.ENERGYPACK;
        if (id.contains("jetpack")) return Ic2ArmorMaterials.JETPACK;
        if (id.startsWith("nano_")) return Ic2ArmorMaterials.NANO;
        if (id.startsWith("quantum_")) return Ic2ArmorMaterials.QUANTUM;
        if (id.startsWith("composite_") || id.equals("alloy_chestplate")) return Ic2ArmorMaterials.COMPOSITE;
        return Ic2ArmorMaterials.BRONZE;
    }

    private static ArmorItem.Type getArmorType(ArmorCatalog.ArmorType type) {
        switch (type) {
            case HELMET: return ArmorItem.Type.HELMET;
            case CHESTPLATE: return ArmorItem.Type.CHESTPLATE;
            case LEGGINGS: return ArmorItem.Type.LEGGINGS;
            case BOOTS: return ArmorItem.Type.BOOTS;
            default: return ArmorItem.Type.HELMET;
        }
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

    private static Item register(String path, Item item) {
        Registry.register(Registries.ITEM, new Identifier(Ic2PortFabric1201.MOD_ID, path), item);
        ALL_ITEMS.add(item);
        BY_ID.put(path, item);
        return item;
    }

    public static Item byId(String id) { return BY_ID.get(id); }

    static void addToGroup(ItemGroup.Entries entries) {
        for (Item item : ALL_ITEMS) {
            if (item instanceof net.minecraft.item.BlockItem) continue;
            String path = net.minecraft.registry.Registries.ITEM.getId(item).getPath();
            if (CreativeTabFilter1201.isHiddenItem(path)) continue;
            entries.add(item);
        }
    }

    public static void initialize() { }
}
