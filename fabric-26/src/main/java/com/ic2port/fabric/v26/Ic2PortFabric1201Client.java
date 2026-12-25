package com.ic2port.fabric.v26;

import com.ic2port.fabric.v26.screen.OreProcessorScreen1201;
import com.ic2port.fabric.v26.screen.MachineStatusScreen1201;
import com.ic2port.fabric.v26.screen.GeneratorStatusScreen1201;
import net.fabricmc.api.ClientModInitializer;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.core.energy.GeneratorCatalog;
import com.ic2port.core.energy.RotorSpec;
import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.fabric.v26.client.ClientSelfTest1201;
import com.ic2port.fabric.v26.client.ExplosiveEntityRenderer1201;
import com.ic2port.fabric.v26.client.Ic2BoatRenderer1201;
import com.ic2port.fabric.v26.client.Ic2HudOverlay1201;
import com.ic2port.fabric.v26.client.Ic2Keybinds1201;
import com.ic2port.fabric.v26.client.Ic2SoundLoops1201;
import com.ic2port.fabric.v26.client.MiningLaserRenderer1201;
import com.ic2port.fabric.v26.client.PersonalSafeRenderer1201;
import com.ic2port.fabric.v26.client.RotorBlockEntityRenderer1201;
import com.ic2port.fabric.v26.client.TankFluidRenderer1201;
import com.ic2port.fabric.v26.crop.CropBlockEntity1201;
import com.ic2port.fabric.v26.energy.CableBlock1201;
import com.ic2port.fabric.v26.fluid.Ic2FluidType1201;
import com.ic2port.fabric.v26.fluid.ModFluids1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.item.ElectricHoeItem1201;
import com.ic2port.fabric.v26.item.ElectricToolItem1201;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.item.GuideBookItem1201;
import com.ic2port.fabric.v26.item.MiningLaserItem1201;
import com.ic2port.fabric.v26.item.NanoSaberItem1201;
import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v26.screen.CondensatorInjectorScreen1201;
import com.ic2port.fabric.v26.screen.ContainmentBoxScreen1201;
import com.ic2port.fabric.v26.screen.CropMachineScreen1201;
import com.ic2port.fabric.v26.screen.CropnalyzerScreen1201;
import com.ic2port.fabric.v26.screen.GuideBookScreen1201;
import com.ic2port.fabric.v26.screen.IndustrialWorkbenchScreen1201;
import com.ic2port.fabric.v26.screen.LatheScreen1201;
import com.ic2port.fabric.v26.screen.LogisticsScreen1201;
import com.ic2port.fabric.v26.screen.MatterScreen1201;
import com.ic2port.fabric.v26.screen.MinerScreen1201;
import com.ic2port.fabric.v26.screen.MultiOutputScreenHandler1201;
import com.ic2port.fabric.v26.screen.NukeScreen1201;
import com.ic2port.fabric.v26.screen.OreProcessorScreenHandler1201;
import com.ic2port.fabric.v26.screen.PatternStorageScreen1201;
import com.ic2port.fabric.v26.screen.PumpScreen1201;
import com.ic2port.fabric.v26.screen.ReactorScreen1201;
import com.ic2port.fabric.v26.screen.StorageBoxScreen1201;
import com.ic2port.fabric.v26.screen.TransformerScreen1201;
import com.ic2port.fabric.v26.special.CableAppearance1201;
import com.ic2port.fabric.v26.special.CableCoverRenderer1201;
import com.ic2port.fabric.v26.special.CfWallRenderer1201;
import com.ic2port.fabric.v26.special.SpecialScreen1201;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;
//? if <26.4 {
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
//? }
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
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
        //? if <26.2 {
        GuideBookItem1201.clientOpener = () ->
                Minecraft.getInstance().setScreen(
                        new GuideBookScreen1201());
        //? } else {
        /*GuideBookItem1201.clientOpener = () ->
                Minecraft.getInstance().gui.setScreen(
                        new GuideBookScreen1201());*///? }
        registerFluidRenderers();
        registerTooltips();
        regScreen(ModBlocks1201.SPECIAL_SCREEN, SpecialScreen1201::new);
        regBer(ModBlocks1201.CABLE_APPEARANCE_ENTITY,
                CableCoverRenderer1201::new);
        regBer(ModBlocks1201.CF_WALL_ENTITY,
                CfWallRenderer1201::new);
        regBer(ModBlocks1201.TANK_ENTITY,
                TankFluidRenderer1201::new);
        regBer(ModBlocks1201.GENERATOR_ENTITY,
                RotorBlockEntityRenderer1201::new);
        regBer(ModBlocks1201.SPECIAL_ENTITY,
                PersonalSafeRenderer1201::new);
        regEntity(ModBlocks1201.EXPLOSIVE_ENTITY,
                ExplosiveEntityRenderer1201::new);
        regEntity(ModBlocks1201.IC2_BOAT_ENTITY,
                Ic2BoatRenderer1201::new);
        for (Block block : ModBlocks1201.ALL_BLOCKS) if (block instanceof CableBlock1201 cableBlock) {
            var cs = cableBlock.spec();
            int defaultColor = (cs == CableTypes.INSULATED_TIN
                    || cs == CableTypes.INSULATED_COPPER
                    || cs == CableTypes.INSULATED_GOLD
                    || cs == CableTypes.DOUBLE_INSULATED_GOLD
                    || cs == CableTypes.INSULATED_HV
                    || cs == CableTypes.DOUBLE_INSULATED_IRON
                    || cs == CableTypes.TRIPLE_INSULATED_IRON) ? 0xFF2E2E2E : 0xFFFFFFFF;
            BlockColorRegistry.register(List.of(new BlockTintSource() {
                @Override public int color(BlockState state) { return defaultColor; }
                @Override public int colorInWorld(BlockState state, BlockAndTintGetter view, BlockPos pos) {
                    int raw = view != null && pos != null && view.getBlockEntity(pos) instanceof CableAppearance1201 cable
                            ? cable.color : 0xFFFFFF;
                    return (raw & 0xFFFFFF) == 0xFFFFFF ? defaultColor : (0xFF000000 | (raw & 0xFFFFFF));
                }
            }), block);
        }
        BlockColorRegistry.register(List.of(new BlockTintSource() {
            @Override public int color(BlockState state) { return 0xFFFFFFFF; }
            @Override public int colorInWorld(BlockState state, BlockAndTintGetter view, BlockPos pos) {
                if (view != null && pos != null && view.getBlockEntity(pos) instanceof CropBlockEntity1201 crop
                        && crop.hasCrop()) {
                    return 0xFF000000 | (cropSpeciesTint(crop.state().cropId(), crop.state().isWeed()) & 0xFFFFFF);
                }
                return 0xFFFFFFFF;
            }
        }), ModBlocks1201.CROP);
        Ic2PortFabric1201Client.<OreProcessorScreenHandler1201,
                OreProcessorScreen1201<OreProcessorScreenHandler1201>>regScreen(ModBlocks1201.ORE_PROCESSOR_SCREEN,
                (handler, inventory, title) -> new OreProcessorScreen1201<>(handler, inventory, title));
        Ic2PortFabric1201Client.<MultiOutputScreenHandler1201,
                OreProcessorScreen1201<MultiOutputScreenHandler1201>>regScreen(ModBlocks1201.MULTI_OUTPUT_SCREEN,
                (handler, inventory, title) -> new OreProcessorScreen1201<>(handler, inventory, title));
        regScreen(ModBlocks1201.STORAGE_SCREEN, MachineStatusScreen1201::new);
        regScreen(ModBlocks1201.GENERATOR_SCREEN, GeneratorStatusScreen1201::new);
        regScreen(ModBlocks1201.REACTOR_SCREEN,
                ReactorScreen1201::new);
        regScreen(ModBlocks1201.MATTER_SCREEN,
                MatterScreen1201::new);
        regScreen(ModBlocks1201.MINER_SCREEN,
                MinerScreen1201::new);
        regScreen(ModBlocks1201.PUMP_SCREEN,
                PumpScreen1201::new);
        regScreen(ModBlocks1201.CROP_MACHINE_SCREEN,
                CropMachineScreen1201::new);
        regScreen(ModBlocks1201.PATTERN_STORAGE_SCREEN,
                PatternStorageScreen1201::new);
        regScreen(ModBlocks1201.LOGISTICS_SCREEN,
                LogisticsScreen1201::new);
        regScreen(ModBlocks1201.INDUSTRIAL_WORKBENCH_SCREEN,
                IndustrialWorkbenchScreen1201::new);
        regScreen(ModBlocks1201.CROPNALYZER_SCREEN,
                CropnalyzerScreen1201::new);
        regScreen(ModBlocks1201.LATHE_SCREEN,
                LatheScreen1201::new);
        regScreen(ModBlocks1201.CONTAINMENT_BOX_SCREEN,
                ContainmentBoxScreen1201::new);
        regScreen(ModBlocks1201.NUKE_SCREEN,
                NukeScreen1201::new);
        regScreen(ModBlocks1201.STORAGE_BOX_SCREEN,
                StorageBoxScreen1201::new);
        regScreen(ModBlocks1201.RCI_SCREEN,
                CondensatorInjectorScreen1201::new);
        regScreen(ModBlocks1201.TRANSFORMER_SCREEN,
                TransformerScreen1201::new);
        registerRenderLayers();
        registerColorProviders();
        registerModelPredicates();
    }

    private static void registerRenderLayers() {
        // MC 26.1+ infers block chunk section layers automatically from models and fluid models.
    }

    private static void registerColorProviders() {
        var leaves = blockById("rubber_leaves");
        BlockColorRegistry.register(List.of(BlockTintSources.constant(FoliageColor.FOLIAGE_BIRCH)), leaves);
    }

    private static void registerModelPredicates() {
        com.ic2port.fabric.v26.client.Ic2ItemProperties26.register();
    }

    private static Block blockById(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, id));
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
        Identifier vanillaStill = Identifier.fromNamespaceAndPath("minecraft", "block/water_still");
        Identifier vanillaFlow = Identifier.fromNamespaceAndPath("minecraft", "block/water_flow");
        Identifier overlay = Identifier.fromNamespaceAndPath("minecraft", "block/water_overlay");
        for (var entry : ModFluids1201.ALL_FLUIDS.entrySet()) {
            String path = entry.getKey();
            Fluid fluid = entry.getValue();
            if (!(fluid instanceof Ic2FluidType1201 type) || !type.isStillFluid()) continue;
            Identifier still;
            Identifier flowing;
            int tint;
            if (FLOWING_TEXTURES.contains(path)) {
                still = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "block/fluid/" + path + "_still");
                flowing = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "block/fluid/" + path + "_flow");
                tint = 0xFFFFFFFF;
            } else if (STILL_ONLY_TEXTURES.contains(path)) {
                still = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "block/fluid/" + path + "_still");
                flowing = still;
                tint = 0xFFFFFFFF;
            } else {
                still = vanillaStill;
                flowing = vanillaFlow;
                tint = 0xFF000000 | type.getColor();
            }
            //? if <26.4 {
            FluidRenderingRegistry.register(type.getSource(), type.getFlowing(),
                    new FluidModel.Unbaked(
                            new Material(still),
                            new Material(flowing),
                            new Material(overlay),
                            BlockTintSources.constant(tint)));
            //? } else {
            /*FluidRenderingRegistry.register(type,
                    new FluidModel.Unbaked(
                            new Material(still),
                            new Material(flowing),
                            new Material(overlay),
                            BlockTintSources.constant(tint)));*///? }
        }
    }

    private static void registerTooltips() {
        ItemTooltipCallback.EVENT.register((stack, context, tooltipType, lines) -> {
            Item item = stack.getItem();
            if (item instanceof ElectricHoeItem1201) {
                long cap = ChargeableItem1201.capacityOf(stack);
                if (cap > 0) {
                    lines.add(Component.translatable("tooltip.ic2port.charge",
                            ChargeableItem1201.charge(stack), cap));
                    lines.add(Component.translatable("tooltip.ic2port.tier", "LV"));
                }
            } else if (!(item instanceof ElectricArmorItem1201)
                    && ElectricArmorItem1201.isJetpackAttached(stack)) {
                lines.add(Component.translatable("tooltip.ic2port.jetpack_attached"));
                if (ElectricArmorItem1201.isAttachedElectricJetpack(stack)) {
                    lines.add(Component.translatable("tooltip.ic2port.charge",
                            ChargeableItem1201.charge(stack), 30_000L));
                    lines.add(Component.translatable("tooltip.ic2port.tier", "LV"));
                } else {
                    lines.add(Component.translatable("tooltip.ic2port.fuel",
                            ElectricArmorItem1201.getFuel(stack), 30_000));
                }
                lines.add(Component.translatable("message.ic2port.hover_mode",
                        Component.translatable(
                                ElectricArmorItem1201.isHoverMode(stack)
                                        ? "message.ic2port.on" : "message.ic2port.off")));
            }
            if (item instanceof MiningLaserItem1201) {
                var mode = MiningLaserItem1201.getMode(stack);
                lines.add(Component.translatable("tooltip.ic2port.laser_mode",
                        Component.translatable(mode.translationKey()), mode.energyCost));
            } else if (item instanceof ElectricToolItem1201 tool
                    && "iridium_drill".equals(tool.spec().id())) {
                boolean silk = ElectricToolItem1201.isSilkMode(stack);
                lines.add(Component.translatable(silk
                        ? "message.ic2port.drill_silk" : "message.ic2port.drill_fortune"));
            }
            if (item instanceof BlockItem blockItem) {
                var defState = blockItem.getBlock().defaultBlockState();
                var cableSpec = ModBlocks1201.cableSpec(defState);
                if (cableSpec != null) {
                    double lossEu = cableSpec.lossPerBlockMilliEu() / 1000.0;
                    String lossText = cableSpec.lossPerBlockMilliEu() % 10 == 0
                            ? String.format(Locale.ROOT, "%.2f", lossEu)
                            : String.format(Locale.ROOT, "%.3f", lossEu);
                    lines.add(Component.translatable("tooltip.ic2port.cable_stats",
                                    cableSpec.tier().label(), cableSpec.packetSize(), lossText)
                            .withStyle(ChatFormatting.GRAY));
                    if (!cableSpec.insulated()) {
                        lines.add(Component.translatable("tooltip.ic2port.cable_uninsulated")
                                .withStyle(ChatFormatting.GOLD));
                    }
                }
                String mId = ModBlocks1201.machineId(defState);
                if (mId != null && !isNonEuMachineTooltipId(mId)) {
                    var ms = MachineCatalog.find(mId);
                    if (ms != null) {
                        lines.add(Component.translatable("tooltip.ic2port.machine_tier",
                                        ms.tier().label(), ms.tier().packetLimit(), ms.energyCapacity())
                                .withStyle(ChatFormatting.GRAY));
                    }
                }
                String gId = ModBlocks1201.generatorId(defState);
                if (gId != null) {
                    var gs = GeneratorCatalog.find(gId);
                    if (gs != null && ("electric_heat_generator".equals(gId) || "electric_kinetic_generator".equals(gId))) {
                        lines.add(Component.translatable("tooltip.ic2port.machine_tier",
                                        com.ic2port.core.energy.VoltageTier.HV.label(),
                                        com.ic2port.core.energy.VoltageTier.HV.packetLimit(), 10_000L)
                                .withStyle(ChatFormatting.GRAY));
                    } else if (gs != null && !isNonEuGeneratorTooltipId(gId)) {
                        lines.add(Component.translatable("tooltip.ic2port.generator_stats",
                                        gs.tier().label(), gs.euPerTick(), gs.buffer())
                                .withStyle(ChatFormatting.GRAY));
                    }
                }
                String sId = ModBlocks1201.storageId(defState);
                if (sId != null) {
                    var ss = StorageCatalog.find(sId);
                    if (ss != null) {
                        if (com.ic2port.fabric.v26.util.ItemNbt1206.hasNbt(stack) && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("stored")) {
                            lines.add(Component.translatable("tooltip.ic2port.energy",
                                            com.ic2port.fabric.v26.util.Nbt121.getLong(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "stored"), ss.capacity())
                                    .withStyle(ChatFormatting.AQUA));
                        }
                        lines.add(Component.translatable("tooltip.ic2port.storage_stats",
                                        ss.tier().label(), ss.tier().packetLimit(), ss.capacity())
                                .withStyle(ChatFormatting.GRAY));
                    }
                }
                String tId = ModBlocks1201.transformerId(defState);
                if (tId != null) {
                    var ts = TransformerCatalog.find(tId);
                    if (ts != null) {
                        lines.add(Component.translatable("tooltip.ic2port.transformer_stats",
                                        ts.inputTier().label(), ts.inputTier().packetLimit(),
                                        ts.outputTier().label(), ts.outputTier().packetLimit())
                                .withStyle(ChatFormatting.GRAY));
                    }
                }
                if (blockItem.getBlock() instanceof com.ic2port.fabric.v26.fluid.TankBlock1201 tankBlock) {
                    int capMb = (int) (tankBlock.buckets() * 1000L);
                    boolean showedFluid = false;
                    if (com.ic2port.fabric.v26.util.ItemNbt1206.hasNbt(stack) && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("tank")) {
                        var tmp = net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage.withFixedCapacity(
                                tankBlock.buckets() * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET,
                                () -> { });
                        com.ic2port.fabric.v26.util.View121.readTank(tmp, com.ic2port.fabric.v26.util.Nbt121.getCompound(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "tank"), com.ic2port.fabric.v26.util.ItemNbt1206.registries());
                        if (!tmp.isResourceBlank() && tmp.getAmount() > 0L) {
                            int mb = (int) (tmp.getAmount() * 1000L
                                    / net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET);
                            lines.add(com.ic2port.fabric.v26.screen.GuiWidgets1201.fluidAmountTooltip(
                                    tmp.getResource().getFluid(), mb, capMb).copy().withStyle(ChatFormatting.AQUA));
                            showedFluid = true;
                        }
                    }
                    if (!showedFluid) {
                        lines.add(Component.translatable("tooltip.ic2port.fluid_amount", 0, capMb)
                                .withStyle(ChatFormatting.GRAY));
                    }
                }
            }
            String itemPath = BuiltInRegistries.ITEM.getKey(item).getPath();
            var nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
            if ("crop_seed_bag".equals(itemPath) && nbt != null && nbt.contains("crop")) {
                int scan = com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "scan");
                if (scan <= 0) {
                    lines.add(Component.translatable("tooltip.ic2port.seed_unscanned"));
                } else {
                    String cropId = com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "crop");
                    String cropKey = "crop.ic2port." + cropId;
                    Component cropName = net.minecraft.locale.Language.getInstance().has(cropKey)
                            ? Component.translatable(cropKey)
                            : Component.literal(cropId);
                    lines.add(Component.translatable("tooltip.ic2port.seed_species", cropName));
                    if (scan >= 4) {
                        lines.add(Component.translatable("tooltip.ic2port.seed_stats",
                                com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "growth"), com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "gain"), com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "resistance")));
                    }
                }
            } else if ("crystal_memory".equals(itemPath) && nbt != null && nbt.contains("scanned")) {
                String scanned = com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "scanned");
                Identifier sid = Identifier.tryParse(scanned);
                Item sItem = sid == null ? Items.AIR
                        : BuiltInRegistries.ITEM.getValue(sid);
                Component sName = sItem != Items.AIR
                        ? sItem.getName(new ItemStack(sItem)) : Component.literal(scanned);
                lines.add(Component.translatable("tooltip.ic2port.scanned_pattern", sName));
            }
            var comp = ReactorComponents.find(itemPath);
            if (comp != null) {
                switch (comp.kind()) {
                    case FUEL -> lines.add(Component.translatable("tooltip.ic2port.reactor_fuel_stats",
                            comp.euPerTick(), comp.heatPerTick(), comp.durability())
                            .withStyle(ChatFormatting.GRAY));
                    case VENT -> lines.add(Component.translatable("tooltip.ic2port.reactor_cooling_stats",
                            comp.coolingPerTick())
                            .withStyle(ChatFormatting.GRAY));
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
                        lines.add(Component.translatable("tooltip.ic2port.reactor_exchanger_stats", sideRate, hullRate)
                                .withStyle(ChatFormatting.GRAY));
                    }
                    case PLATING -> lines.add(Component.translatable("tooltip.ic2port.reactor_plating_stats",
                            comp.maxHeatBonus())
                            .withStyle(ChatFormatting.GRAY));
                    case REFLECTOR -> lines.add(Component.translatable("tooltip.ic2port.reactor_reflector_stats",
                            comp.maxDamage() > 0 ? String.valueOf(comp.maxDamage()) : "∞")
                            .withStyle(ChatFormatting.GRAY));
                    case CONDENSATOR -> lines.add(Component.translatable("tooltip.ic2port.reactor_condensator_stats",
                            comp.maxDamage())
                            .withStyle(ChatFormatting.GRAY));
                    case COOLANT -> lines.add(Component.translatable("tooltip.ic2port.reactor_coolant_stats",
                            comp.maxDamage())
                            .withStyle(ChatFormatting.GRAY));
                    default -> { }
                }
                if (nbt != null) {
                    int max = Math.max(comp.durability(), comp.maxDamage());
                    if (max > 0 && com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "reactorDamage") > 0) {
                        lines.add(Component.translatable("tooltip.ic2port.reactor_damage",
                                com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "reactorDamage"), max));
                    }
                    if (com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "reactorHeat") > 0) {
                        lines.add(Component.translatable("tooltip.ic2port.reactor_heat", com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "reactorHeat")));
                    }
                }
            }
            var rotorSpec = RotorSpec.find(itemPath);
            if (rotorSpec != null) {
                int dmg = nbt != null ? com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "rotorDamage") : 0;
                lines.add(Component.translatable("tooltip.ic2port.rotor_stats",
                                rotorSpec.radius() * 2,
                                (int) Math.round(rotorSpec.minWind()),
                                (int) Math.round(rotorSpec.maxWind()),
                                (int) Math.round(rotorSpec.efficiency() * 100.0))
                        .withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable("tooltip.ic2port.rotor_durability",
                                Math.max(0, rotorSpec.maxDamage() - dmg), rotorSpec.maxDamage())
                        .withStyle(ChatFormatting.GRAY));
            }
            if (RadiationStatusEffect1201.isRadioactiveItem(stack)) {
                lines.add(Component.translatable("tooltip.ic2port.radioactive")
                        .withStyle(ChatFormatting.RED));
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

    @SuppressWarnings("unchecked")
    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
    void regScreen(net.minecraft.world.inventory.MenuType<? extends M> type,
            net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> ctor) {
        //? if <26.4 {
        MenuScreens.register(type, ctor);
        //? } else {
        /*MenuScreens.register(
                (net.minecraft.core.WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                type, ctor);*///? }
    }

    @SuppressWarnings("unchecked")
    private static <T extends net.minecraft.world.level.block.entity.BlockEntity,
            S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState>
    void regBer(net.minecraft.world.level.block.entity.BlockEntityType<? extends T> type,
            net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
        //? if <26.4 {
        BlockEntityRenderers.register(type, provider);
        //? } else {
        /*BlockEntityRenderers.register(
                (net.minecraft.core.WritableRegistry<net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                type, provider);*///? }
    }

    private static <T extends net.minecraft.world.entity.Entity>
    void regEntity(net.minecraft.world.entity.EntityType<? extends T> type,
            net.minecraft.client.renderer.entity.EntityRendererProvider<T> provider) {
        //? if <26.4 {
        EntityRendererRegistry.register(type, provider);
        //? } else {
        /*net.minecraft.client.renderer.entity.EntityRenderers.register(
                net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                type, provider);*///? }
    }
}
