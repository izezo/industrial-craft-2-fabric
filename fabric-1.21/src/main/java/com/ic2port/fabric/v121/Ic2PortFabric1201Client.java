package com.ic2port.fabric.v121;

import com.ic2port.fabric.v121.screen.OreProcessorScreen1201;
import com.ic2port.fabric.v121.screen.MachineStatusScreen1201;
import com.ic2port.fabric.v121.screen.GeneratorStatusScreen1201;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.core.energy.GeneratorCatalog;
import com.ic2port.core.energy.RotorSpec;
import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.fabric.v121.client.ClientSelfTest1201;
import com.ic2port.fabric.v121.client.ExplosiveEntityRenderer1201;
import com.ic2port.fabric.v121.client.Ic2BoatRenderer1201;
import com.ic2port.fabric.v121.client.Ic2HudOverlay1201;
import com.ic2port.fabric.v121.client.Ic2Keybinds1201;
import com.ic2port.fabric.v121.client.Ic2SoundLoops1201;
import com.ic2port.fabric.v121.client.MiningLaserRenderer1201;
import com.ic2port.fabric.v121.client.PersonalSafeRenderer1201;
import com.ic2port.fabric.v121.client.RotorBlockEntityRenderer1201;
import com.ic2port.fabric.v121.client.TankFluidRenderer1201;
import com.ic2port.fabric.v121.crop.CropBlockEntity1201;
import com.ic2port.fabric.v121.energy.CableBlock1201;
import com.ic2port.fabric.v121.fluid.Ic2FluidType1201;
import com.ic2port.fabric.v121.fluid.ModFluids1201;
import com.ic2port.fabric.v121.item.ChargeableItem1201;
import com.ic2port.fabric.v121.item.ElectricArmorItem1201;
import com.ic2port.fabric.v121.item.ElectricHoeItem1201;
import com.ic2port.fabric.v121.item.ElectricToolItem1201;
import com.ic2port.fabric.v121.item.FluidCellItem1201;
import com.ic2port.fabric.v121.item.GuideBookItem1201;
import com.ic2port.fabric.v121.item.MiningLaserItem1201;
import com.ic2port.fabric.v121.item.NanoSaberItem1201;
import com.ic2port.fabric.v121.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v121.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v121.screen.CondensatorInjectorScreen1201;
import com.ic2port.fabric.v121.screen.ContainmentBoxScreen1201;
import com.ic2port.fabric.v121.screen.CropMachineScreen1201;
import com.ic2port.fabric.v121.screen.CropnalyzerScreen1201;
import com.ic2port.fabric.v121.screen.GuideBookScreen1201;
import com.ic2port.fabric.v121.screen.IndustrialWorkbenchScreen1201;
import com.ic2port.fabric.v121.screen.LatheScreen1201;
import com.ic2port.fabric.v121.screen.LogisticsScreen1201;
import com.ic2port.fabric.v121.screen.MatterScreen1201;
import com.ic2port.fabric.v121.screen.MinerScreen1201;
import com.ic2port.fabric.v121.screen.MultiOutputScreenHandler1201;
import com.ic2port.fabric.v121.screen.NukeScreen1201;
import com.ic2port.fabric.v121.screen.OreProcessorScreenHandler1201;
import com.ic2port.fabric.v121.screen.PatternStorageScreen1201;
import com.ic2port.fabric.v121.screen.PumpScreen1201;
import com.ic2port.fabric.v121.screen.ReactorScreen1201;
import com.ic2port.fabric.v121.screen.StorageBoxScreen1201;
import com.ic2port.fabric.v121.screen.TransformerScreen1201;
import com.ic2port.fabric.v121.special.CableAppearance1201;
import com.ic2port.fabric.v121.special.CableCoverRenderer1201;
import com.ic2port.fabric.v121.special.CfWallRenderer1201;
import com.ic2port.fabric.v121.special.SpecialScreen1201;
//? if <1.21.6 {
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
//? } else {
/*import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.render.BlockRenderLayer;*/
//? }
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.world.biome.FoliageColors;
//? if <1.21.4 {
import net.minecraft.client.item.ModelPredicateProviderRegistry;
//? }
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import java.util.Locale;
import java.util.Set;

public final class Ic2PortFabric1201Client implements ClientModInitializer {
    @Override public void onInitializeClient() {
        Ic2ClientPackets1201.registerClientReceivers();
        Ic2Keybinds1201.register();
        MiningLaserRenderer1201.register();
        Ic2SoundLoops1201.register();
        Ic2HudOverlay1201.register();
        ClientSelfTest1201.install();
        GuideBookItem1201.clientOpener = () ->
                MinecraftClient.getInstance().setScreen(
                        new GuideBookScreen1201());
        registerFluidRenderers();
        registerTooltips();
        HandledScreens.register(ModBlocks1201.SPECIAL_SCREEN, SpecialScreen1201::new);
        BlockEntityRendererFactories.register(ModBlocks1201.CABLE_APPEARANCE_ENTITY,
                CableCoverRenderer1201::new);
        BlockEntityRendererFactories.register(ModBlocks1201.CF_WALL_ENTITY,
                CfWallRenderer1201::new);
        BlockEntityRendererFactories.register(ModBlocks1201.TANK_ENTITY,
                TankFluidRenderer1201::new);
        BlockEntityRendererFactories.register(ModBlocks1201.GENERATOR_ENTITY,
                RotorBlockEntityRenderer1201::new);
        BlockEntityRendererFactories.register(ModBlocks1201.SPECIAL_ENTITY,
                PersonalSafeRenderer1201::new);
        EntityRendererRegistry.register(ModBlocks1201.EXPLOSIVE_ENTITY,
                ExplosiveEntityRenderer1201::new);
        EntityRendererRegistry.register(ModBlocks1201.IC2_BOAT_ENTITY,
                Ic2BoatRenderer1201::new);
        for (Block block : ModBlocks1201.ALL_BLOCKS) if (block instanceof CableBlock1201 cableBlock)
            ColorProviderRegistry.BLOCK.register((state, view, pos, tint) -> {
                int raw = view != null && pos != null && view.getBlockEntity(pos) instanceof CableAppearance1201 cable
                        ? cable.color : 0xffffff;
                if (raw == 0xffffff) {
                    var cs = cableBlock.spec();
                    if (cs == CableTypes.INSULATED_TIN
                            || cs == CableTypes.INSULATED_COPPER
                            || cs == CableTypes.INSULATED_GOLD
                            || cs == CableTypes.DOUBLE_INSULATED_GOLD
                            || cs == CableTypes.INSULATED_HV
                            || cs == CableTypes.DOUBLE_INSULATED_IRON
                            || cs == CableTypes.TRIPLE_INSULATED_IRON) {
                        return 0x2E2E2E;
                    }
                }
                return raw;
            }, block);
        ColorProviderRegistry.BLOCK.register((state, view, pos, tint) -> {
            if (view != null && pos != null && view.getBlockEntity(pos) instanceof CropBlockEntity1201 crop
                    && crop.hasCrop()) {
                return cropSpeciesTint(crop.state().cropId(), crop.state().isWeed());
            }
            return 0xFFFFFF;
        }, ModBlocks1201.CROP);
        HandledScreens.<OreProcessorScreenHandler1201,
                OreProcessorScreen1201<OreProcessorScreenHandler1201>>register(ModBlocks1201.ORE_PROCESSOR_SCREEN,
                (handler, inventory, title) -> new OreProcessorScreen1201<>(handler, inventory, title));
        HandledScreens.<MultiOutputScreenHandler1201,
                OreProcessorScreen1201<MultiOutputScreenHandler1201>>register(ModBlocks1201.MULTI_OUTPUT_SCREEN,
                (handler, inventory, title) -> new OreProcessorScreen1201<>(handler, inventory, title));
        HandledScreens.register(ModBlocks1201.STORAGE_SCREEN, MachineStatusScreen1201::new);
        HandledScreens.register(ModBlocks1201.GENERATOR_SCREEN, GeneratorStatusScreen1201::new);
        HandledScreens.register(ModBlocks1201.REACTOR_SCREEN,
                ReactorScreen1201::new);
        HandledScreens.register(ModBlocks1201.MATTER_SCREEN,
                MatterScreen1201::new);
        HandledScreens.register(ModBlocks1201.MINER_SCREEN,
                MinerScreen1201::new);
        HandledScreens.register(ModBlocks1201.PUMP_SCREEN,
                PumpScreen1201::new);
        HandledScreens.register(ModBlocks1201.CROP_MACHINE_SCREEN,
                CropMachineScreen1201::new);
        HandledScreens.register(ModBlocks1201.PATTERN_STORAGE_SCREEN,
                PatternStorageScreen1201::new);
        HandledScreens.register(ModBlocks1201.LOGISTICS_SCREEN,
                LogisticsScreen1201::new);
        HandledScreens.register(ModBlocks1201.INDUSTRIAL_WORKBENCH_SCREEN,
                IndustrialWorkbenchScreen1201::new);
        HandledScreens.register(ModBlocks1201.CROPNALYZER_SCREEN,
                CropnalyzerScreen1201::new);
        HandledScreens.register(ModBlocks1201.LATHE_SCREEN,
                LatheScreen1201::new);
        HandledScreens.register(ModBlocks1201.CONTAINMENT_BOX_SCREEN,
                ContainmentBoxScreen1201::new);
        HandledScreens.register(ModBlocks1201.NUKE_SCREEN,
                NukeScreen1201::new);
        HandledScreens.register(ModBlocks1201.STORAGE_BOX_SCREEN,
                StorageBoxScreen1201::new);
        HandledScreens.register(ModBlocks1201.RCI_SCREEN,
                CondensatorInjectorScreen1201::new);
        HandledScreens.register(ModBlocks1201.TRANSFORMER_SCREEN,
                TransformerScreen1201::new);
        registerRenderLayers();
        registerColorProviders();
        registerModelPredicates();
    }

    private static void registerRenderLayers() {
        //? if <1.21.6 {
        var blockMap = BlockRenderLayerMap.INSTANCE;
        var cutout = RenderLayer.getCutout();
        var cutoutMipped = RenderLayer.getCutoutMipped();
        var translucent = RenderLayer.getTranslucent();

        blockMap.putBlock(blockById("rubber_leaves"), cutoutMipped);
        for (String id : new String[]{
                "rubber_sapling", "crop", "reinforced_door",
                "personal_chest", "personal_safe",
                "scaffold_wood", "scaffold_iron", "scaffold_reinforced_wood", "scaffold_reinforced_iron",
                "iron_fence", "bronze_fence", "iron_post", "wooden_post",
                "mining_pipe", "fluid_pipe", "sheet_rubber", "sheet_resin", "sheet_wool",
                "luminator_flat", "dynamite", "fluid_dynamite",
                "bronze_tank", "iron_tank", "steel_tank", "iridium_tank", "steam_tank",
                "reinforced_construction_foam"
        }) {
            blockMap.putBlock(blockById(id), cutout);
        }
        for (Block b : ModBlocks1201.ALL_BLOCKS) {
            if (b instanceof CableBlock1201) {
                blockMap.putBlock(b, cutout);
            }
        }
        for (Fluid f : ModFluids1201.ALL_FLUIDS.values()) {
            blockMap.putFluids(translucent, f);
        }
        for (String id : new String[]{
                "reinforced_glass", "reinforced_glass_pane",
                "construction_foam"
        }) {
            blockMap.putBlock(blockById(id), translucent);
        }
        //? } else {
        /*BlockRenderLayerMap.putBlock(blockById("rubber_leaves"), BlockRenderLayer.CUTOUT);
        for (String id : new String[]{
                "rubber_sapling", "crop", "reinforced_door",
                "personal_chest", "personal_safe",
                "scaffold_wood", "scaffold_iron", "scaffold_reinforced_wood", "scaffold_reinforced_iron",
                "iron_fence", "bronze_fence", "iron_post", "wooden_post",
                "mining_pipe", "fluid_pipe", "sheet_rubber", "sheet_resin", "sheet_wool",
                "luminator_flat", "dynamite", "fluid_dynamite",
                "bronze_tank", "iron_tank", "steel_tank", "iridium_tank", "steam_tank",
                "reinforced_construction_foam"
        }) {
            BlockRenderLayerMap.putBlock(blockById(id), BlockRenderLayer.CUTOUT);
        }
        for (Block b : ModBlocks1201.ALL_BLOCKS) {
            if (b instanceof CableBlock1201) {
                BlockRenderLayerMap.putBlock(b, BlockRenderLayer.CUTOUT);
            }
        }
        for (Fluid f : ModFluids1201.ALL_FLUIDS.values()) {
            BlockRenderLayerMap.putFluids(BlockRenderLayer.TRANSLUCENT, f);
        }
        for (String id : new String[]{
                "reinforced_glass", "reinforced_glass_pane",
                "construction_foam"
        }) {
            BlockRenderLayerMap.putBlock(blockById(id), BlockRenderLayer.TRANSLUCENT);
        }*/
        //? }
    }

    private static void registerColorProviders() {
        var leaves = blockById("rubber_leaves");
        ColorProviderRegistry.BLOCK.register(
                (state, world, pos, tintIndex) -> FoliageColors.getBirchColor(),
                leaves);
        //? if <1.21.4 {
        ColorProviderRegistry.ITEM.register(
                (stack, tintIndex) -> FoliageColors.getBirchColor(),
                leaves.asItem());
        var uCell = ModItems1201.byId("universal_fluid_cell");
        if (uCell != null) {
            ColorProviderRegistry.ITEM.register((stack, tintIndex) -> {
                if (tintIndex != 1) return 0xFFFFFF;
                var fv = FluidCellItem1201.fluid(stack);
                if (fv.isBlank()) return 0xFFFFFF;
                if (fv.isOf(Fluids.WATER)) return 0x3F76E4;
                if (fv.isOf(Fluids.LAVA)) return 0xE86A17;
                if (fv.getFluid() instanceof Ic2FluidType1201 type) {
                    return type.getColor();
                }
                return 0xFFFFFF;
            }, uCell);
        }
        //? }
    }

    private static void registerModelPredicates() {
        //? if >=1.21.4 {
        /*com.ic2port.fabric.v121.client.Ic2ItemProperties121.register();*/
        //? } else {
        for (String saberId : new String[]{"nano_saber", "quantum_saber"}) {
            var saber = ModItems1201.byId(saberId);
            if (saber != null) {
                ModelPredicateProviderRegistry.register(saber,
                        Identifier.of(Ic2PortFabric1201.MOD_ID, "active"),
                        (stack, world, entity, seed) -> NanoSaberItem1201.isActive(stack) ? 1.0f : 0.0f);
            }
        }
        var chargePredId = Identifier.of(Ic2PortFabric1201.MOD_ID, "charge");
        for (String batId : new String[]{
                "battery", "re_battery", "advanced_battery", "advanced_re_battery",
                "charging_re_battery", "advanced_charging_re_battery",
                "energy_crystal", "lapotron_crystal",
                "charging_energy_crystal", "charging_lapotron_crystal"
        }) {
            var bat = ModItems1201.byId(batId);
            if (bat != null) {
                ModelPredicateProviderRegistry.register(bat, chargePredId, (stack, world, entity, seed) -> {
                    long cap = ChargeableItem1201.capacityOf(stack);
                    long ch = ChargeableItem1201.charge(stack);
                    if (cap <= 0 || ch <= 0) return 0.0f;
                    if (ch >= cap) return 1.0f;
                    int step = Math.max(1, Math.min(3, (int) ((ch * 4L) / cap)));
                    return step * 0.25f;
                });
            }
        }
        var uCell = ModItems1201.byId("universal_fluid_cell");
        if (uCell != null) {
            ModelPredicateProviderRegistry.register(uCell,
                    Identifier.of(Ic2PortFabric1201.MOD_ID, "filled"),
                    (stack, world, entity, seed) -> FluidCellItem1201.fluid(stack).isBlank() ? 0.0f : 1.0f);
        }
        var crystal = ModItems1201.MEMORY_CRYSTAL;
        if (crystal != null) {
            ModelPredicateProviderRegistry.register(crystal,
                    Identifier.of(Ic2PortFabric1201.MOD_ID, "encoded"),
                    (stack, world, entity, seed) -> (com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains("scanned")) ? 1.0f : 0.0f);
        }
        //? }
    }

    private static Block blockById(String id) {
        return Registries.BLOCK.get(Identifier.of(Ic2PortFabric1201.MOD_ID, id));
    }

    private static final Set<String> FLOWING_TEXTURES = Set.of(
            "biomass", "construction_foam", "coolant", "creosote",
            "distilled_water", "heavy_water", "hot_coolant", "hot_water", "milk", "uu_matter");
    private static final Set<String> STILL_ONLY_TEXTURES = Set.of(
            "air", "biogas", "hydrogen", "oxygen", "pahoehoe_lava", "steam", "superheated_steam", "weed_ex");

    private static int cropSpeciesTint(String cropId, boolean isWeed) {
        if (isWeed) return 0x6D7B3B;
        if (cropId == null) return 0xFFFFFF;
        return switch (cropId) {
            case "ferru" -> 0xD8D0C8;
            case "aurel" -> 0xFFE14D;
            case "cyprium" -> 0xE88D48;
            case "stannum" -> 0xC8D8E0;
            case "plumbum" -> 0x8F8FA8;
            case "argentum" -> 0xE8F0FF;
            case "red_wheat" -> 0xD9483B;
            case "oil_berry" -> 0x30363C;
            case "venomilia" -> 0x9B4DCA;
            case "bobs_yer_uncle_ranks_berry" -> 0x4CE07A;
            case "coffee" -> 0x8C5E3C;
            case "hops" -> 0x8AD64A;
            case "milk_wart" -> 0xF7F2E2;
            case "terra_wart" -> 0x4FD8E8;
            case "stickreed" -> 0xA8B84A;
            case "nether_wart" -> 0xC83C3C;
            default -> 0xFFFFFF;
        };
    }

    private static void registerFluidRenderers() {
        Identifier vanillaStill = Identifier.of("minecraft", "block/water_still");
        Identifier vanillaFlow = Identifier.of("minecraft", "block/water_flow");
        Identifier overlay = Identifier.of("minecraft", "block/water_overlay");
        for (var entry : ModFluids1201.ALL_FLUIDS.entrySet()) {
            String path = entry.getKey();
            Fluid fluid = entry.getValue();
            if (!(fluid instanceof Ic2FluidType1201 type) || !type.isStillFluid()) continue;
            Identifier still;
            Identifier flowing;
            int tint;
            if (FLOWING_TEXTURES.contains(path)) {
                still = Identifier.of(Ic2PortFabric1201.MOD_ID, "block/fluid/" + path + "_still");
                flowing = Identifier.of(Ic2PortFabric1201.MOD_ID, "block/fluid/" + path + "_flow");
                tint = 0xFFFFFFFF;
            } else if (STILL_ONLY_TEXTURES.contains(path)) {
                still = Identifier.of(Ic2PortFabric1201.MOD_ID, "block/fluid/" + path + "_still");
                flowing = still;
                tint = 0xFFFFFFFF;
            } else {
                still = vanillaStill;
                flowing = vanillaFlow;
                tint = 0xFF000000 | type.getColor();
            }
            var handler = new SimpleFluidRenderHandler(
                    still, flowing, overlay, tint);
            FluidRenderHandlerRegistry.INSTANCE
                    .register(type.getStill(), type.getFlowing(), handler);
        }
    }

    private static void registerTooltips() {
        ItemTooltipCallback.EVENT.register((stack, context, tooltipType, lines) -> {
            Item item = stack.getItem();
            if (item instanceof ElectricHoeItem1201) {
                long cap = ChargeableItem1201.capacityOf(stack);
                if (cap > 0) {
                    lines.add(Text.translatable("tooltip.ic2port.charge",
                            ChargeableItem1201.charge(stack), cap));
                    lines.add(Text.translatable("tooltip.ic2port.tier", "LV"));
                }
            } else if (!(item instanceof ElectricArmorItem1201)
                    && ElectricArmorItem1201.isJetpackAttached(stack)) {
                lines.add(Text.translatable("tooltip.ic2port.jetpack_attached"));
                if (ElectricArmorItem1201.isAttachedElectricJetpack(stack)) {
                    lines.add(Text.translatable("tooltip.ic2port.charge",
                            ChargeableItem1201.charge(stack), 30_000L));
                    lines.add(Text.translatable("tooltip.ic2port.tier", "LV"));
                } else {
                    lines.add(Text.translatable("tooltip.ic2port.fuel",
                            ElectricArmorItem1201.getFuel(stack), 30_000));
                }
                lines.add(Text.translatable("message.ic2port.hover_mode",
                        Text.translatable(
                                ElectricArmorItem1201.isHoverMode(stack)
                                        ? "message.ic2port.on" : "message.ic2port.off")));
            }
            if (item instanceof MiningLaserItem1201) {
                var mode = MiningLaserItem1201.getMode(stack);
                lines.add(Text.translatable("tooltip.ic2port.laser_mode",
                        Text.translatable(mode.translationKey()), mode.energyCost));
            } else if (item instanceof ElectricToolItem1201 tool
                    && "iridium_drill".equals(tool.spec().id())) {
                boolean silk = ElectricToolItem1201.isSilkMode(stack);
                lines.add(Text.translatable(silk
                        ? "message.ic2port.drill_silk" : "message.ic2port.drill_fortune"));
            }
            if (item instanceof BlockItem blockItem) {
                var defState = blockItem.getBlock().getDefaultState();
                var cableSpec = ModBlocks1201.cableSpec(defState);
                if (cableSpec != null) {
                    double lossEu = cableSpec.lossPerBlockMilliEu() / 1000.0;
                    String lossText = cableSpec.lossPerBlockMilliEu() % 10 == 0
                            ? String.format(Locale.ROOT, "%.2f", lossEu)
                            : String.format(Locale.ROOT, "%.3f", lossEu);
                    lines.add(Text.translatable("tooltip.ic2port.cable_stats",
                                    cableSpec.tier().label(), cableSpec.packetSize(), lossText)
                            .formatted(Formatting.GRAY));
                    if (!cableSpec.insulated()) {
                        lines.add(Text.translatable("tooltip.ic2port.cable_uninsulated")
                                .formatted(Formatting.GOLD));
                    }
                }
                String mId = ModBlocks1201.machineId(defState);
                if (mId != null && !isNonEuMachineTooltipId(mId)) {
                    var ms = MachineCatalog.find(mId);
                    if (ms != null) {
                        lines.add(Text.translatable("tooltip.ic2port.machine_tier",
                                        ms.tier().label(), ms.tier().packetLimit(), ms.energyCapacity())
                                .formatted(Formatting.GRAY));
                    }
                }
                String gId = ModBlocks1201.generatorId(defState);
                if (gId != null) {
                    var gs = GeneratorCatalog.find(gId);
                    if (gs != null && ("electric_heat_generator".equals(gId) || "electric_kinetic_generator".equals(gId))) {
                        lines.add(Text.translatable("tooltip.ic2port.machine_tier",
                                        com.ic2port.core.energy.VoltageTier.HV.label(),
                                        com.ic2port.core.energy.VoltageTier.HV.packetLimit(), 10_000L)
                                .formatted(Formatting.GRAY));
                    } else if (gs != null && !isNonEuGeneratorTooltipId(gId)) {
                        lines.add(Text.translatable("tooltip.ic2port.generator_stats",
                                        gs.tier().label(), gs.euPerTick(), gs.buffer())
                                .formatted(Formatting.GRAY));
                    }
                }
                String sId = ModBlocks1201.storageId(defState);
                if (sId != null) {
                    var ss = StorageCatalog.find(sId);
                    if (ss != null) {
                        if (com.ic2port.fabric.v121.util.ItemNbt1206.hasNbt(stack) && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains("stored")) {
                            lines.add(Text.translatable("tooltip.ic2port.energy",
                                            com.ic2port.fabric.v121.util.Nbt121.getLong(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "stored"), ss.capacity())
                                    .formatted(Formatting.AQUA));
                        }
                        lines.add(Text.translatable("tooltip.ic2port.storage_stats",
                                        ss.tier().label(), ss.tier().packetLimit(), ss.capacity())
                                .formatted(Formatting.GRAY));
                    }
                }
                String tId = ModBlocks1201.transformerId(defState);
                if (tId != null) {
                    var ts = TransformerCatalog.find(tId);
                    if (ts != null) {
                        lines.add(Text.translatable("tooltip.ic2port.transformer_stats",
                                        ts.inputTier().label(), ts.inputTier().packetLimit(),
                                        ts.outputTier().label(), ts.outputTier().packetLimit())
                                .formatted(Formatting.GRAY));
                    }
                }
                if (blockItem.getBlock() instanceof com.ic2port.fabric.v121.fluid.TankBlock1201 tankBlock) {
                    int capMb = (int) (tankBlock.buckets() * 1000L);
                    boolean showedFluid = false;
                    if (com.ic2port.fabric.v121.util.ItemNbt1206.hasNbt(stack) && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains("tank")) {
                        var tmp = net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage.withFixedCapacity(
                                tankBlock.buckets() * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET,
                                () -> { });
                        com.ic2port.fabric.v121.util.View121.readTank(tmp, com.ic2port.fabric.v121.util.Nbt121.getCompound(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "tank"), com.ic2port.fabric.v121.util.ItemNbt1206.registries());
                        if (!tmp.isResourceBlank() && tmp.getAmount() > 0L) {
                            int mb = (int) (tmp.getAmount() * 1000L
                                    / net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET);
                            lines.add(com.ic2port.fabric.v121.screen.GuiWidgets1201.fluidAmountTooltip(
                                    tmp.getResource().getFluid(), mb, capMb).copy().formatted(Formatting.AQUA));
                            showedFluid = true;
                        }
                    }
                    if (!showedFluid) {
                        lines.add(Text.translatable("tooltip.ic2port.fluid_amount", 0, capMb)
                                .formatted(Formatting.GRAY));
                    }
                }
            }
            String itemPath = Registries.ITEM.getId(item).getPath();
            var nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack);
            if ("crop_seed_bag".equals(itemPath) && nbt != null && nbt.contains("crop")) {
                int scan = com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "scan");
                if (scan <= 0) {
                    lines.add(Text.translatable("tooltip.ic2port.seed_unscanned"));
                } else {
                    String cropId = com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "crop");
                    String cropKey = "crop.ic2port." + cropId;
                    Text cropName = I18n.hasTranslation(cropKey)
                            ? Text.translatable(cropKey)
                            : Text.literal(cropId);
                    lines.add(Text.translatable("tooltip.ic2port.seed_species", cropName));
                    if (scan >= 4) {
                        lines.add(Text.translatable("tooltip.ic2port.seed_stats",
                                com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "growth"), com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "gain"), com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "resistance")));
                    }
                }
            } else if ("crystal_memory".equals(itemPath) && nbt != null && nbt.contains("scanned")) {
                String scanned = com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "scanned");
                Identifier sid = Identifier.tryParse(scanned);
                Item sItem = sid == null ? Items.AIR
                        : Registries.ITEM.get(sid);
                Text sName = sItem != Items.AIR
                        ? sItem.getName() : Text.literal(scanned);
                lines.add(Text.translatable("tooltip.ic2port.scanned_pattern", sName));
            }
            var comp = ReactorComponents.find(itemPath);
            if (comp != null) {
                switch (comp.kind()) {
                    case FUEL -> lines.add(Text.translatable("tooltip.ic2port.reactor_fuel_stats",
                            comp.euPerTick(), comp.heatPerTick(), comp.durability())
                            .formatted(Formatting.GRAY));
                    case VENT -> lines.add(Text.translatable("tooltip.ic2port.reactor_cooling_stats",
                            comp.coolingPerTick())
                            .formatted(Formatting.GRAY));
                    case EXCHANGER -> {
                        int sideRate = switch (itemPath) {
                            case "component_heat_exchanger" -> 36;
                            case "advanced_heat_exchanger" -> 24;
                            case "reactor_heat_exchanger" -> 0;
                            default -> 12;
                        };
                        int hullRate = switch (itemPath) {
                            case "reactor_heat_exchanger" -> 72;
                            case "advanced_heat_exchanger" -> 8;
                            case "component_heat_exchanger" -> 0;
                            default -> 4;
                        };
                        lines.add(Text.translatable("tooltip.ic2port.reactor_exchanger_stats", sideRate, hullRate)
                                .formatted(Formatting.GRAY));
                    }
                    case PLATING -> lines.add(Text.translatable("tooltip.ic2port.reactor_plating_stats",
                            comp.maxHeatBonus())
                            .formatted(Formatting.GRAY));
                    case REFLECTOR -> lines.add(Text.translatable("tooltip.ic2port.reactor_reflector_stats",
                            comp.maxDamage() > 0 ? String.valueOf(comp.maxDamage()) : "∞")
                            .formatted(Formatting.GRAY));
                    case CONDENSATOR -> lines.add(Text.translatable("tooltip.ic2port.reactor_condensator_stats",
                            comp.maxDamage())
                            .formatted(Formatting.GRAY));
                    case COOLANT -> lines.add(Text.translatable("tooltip.ic2port.reactor_coolant_stats",
                            comp.maxDamage())
                            .formatted(Formatting.GRAY));
                    default -> { }
                }
                if (nbt != null) {
                    int max = Math.max(comp.durability(), comp.maxDamage());
                    if (max > 0 && com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "reactorDamage") > 0) {
                        lines.add(Text.translatable("tooltip.ic2port.reactor_damage",
                                com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "reactorDamage"), max));
                    }
                    if (com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "reactorHeat") > 0) {
                        lines.add(Text.translatable("tooltip.ic2port.reactor_heat", com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "reactorHeat")));
                    }
                }
            }
            var rotorSpec = RotorSpec.find(itemPath);
            if (rotorSpec != null) {
                int dmg = nbt != null ? com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "rotorDamage") : 0;
                lines.add(Text.translatable("tooltip.ic2port.rotor_stats",
                                rotorSpec.radius() * 2,
                                (int) Math.round(rotorSpec.minWind()),
                                (int) Math.round(rotorSpec.maxWind()),
                                (int) Math.round(rotorSpec.efficiency() * 100.0))
                        .formatted(Formatting.GRAY));
                lines.add(Text.translatable("tooltip.ic2port.rotor_durability",
                                Math.max(0, rotorSpec.maxDamage() - dmg), rotorSpec.maxDamage())
                        .formatted(Formatting.GRAY));
            }
            if (RadiationStatusEffect1201.isRadioactiveItem(stack)) {
                lines.add(Text.translatable("tooltip.ic2port.radioactive")
                        .formatted(Formatting.RED));
            }
        });
    }

    private static boolean isNonEuMachineTooltipId(String id) {
        return "blast_furnace".equals(id) || "fermenter".equals(id) || "coke_kiln".equals(id)
                || "crucible".equals(id) || "burning_box".equals(id)
                || "liquid_heat_exchanger".equals(id) || "solar_distiller".equals(id)
                || "steam_repressurizer".equals(id);
    }

    private static boolean isNonEuGeneratorTooltipId(String id) {
        return id.endsWith("_heat_generator") || id.endsWith("_kinetic_generator")
                || "steam_generator".equals(id) || "steam_repressurizer".equals(id)
                || "steam_engine".equals(id);
    }
}
