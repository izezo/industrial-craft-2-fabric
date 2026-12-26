package com.ic2port.fabric.v116;

import com.ic2port.fabric.v116.screen.OreProcessorScreen1201;
import com.ic2port.fabric.v116.screen.MachineStatusScreen1201;
import com.ic2port.fabric.v116.screen.GeneratorStatusScreen1201;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.core.energy.GeneratorCatalog;
import com.ic2port.core.energy.RotorSpec;
import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.fabric.v116.client.ClientSelfTest1201;
import com.ic2port.fabric.v116.client.ExplosiveEntityRenderer1201;
import com.ic2port.fabric.v116.client.Ic2BoatRenderer1201;
import com.ic2port.fabric.v116.client.Ic2HudOverlay1201;
import com.ic2port.fabric.v116.client.Ic2Keybinds1201;
import com.ic2port.fabric.v116.client.Ic2SoundLoops1201;
import com.ic2port.fabric.v116.client.MiningLaserRenderer1201;
import com.ic2port.fabric.v116.client.PersonalSafeRenderer1201;
import com.ic2port.fabric.v116.client.RotorBlockEntityRenderer1201;
import com.ic2port.fabric.v116.client.TankFluidRenderer1201;
import com.ic2port.fabric.v116.crop.CropBlockEntity1201;
import com.ic2port.fabric.v116.energy.CableBlock1201;
import com.ic2port.fabric.v116.fluid.Ic2FluidType1201;
import com.ic2port.fabric.v116.fluid.ModFluids1201;
import com.ic2port.fabric.v116.item.ChargeableItem1201;
import com.ic2port.fabric.v116.item.ElectricArmorItem1201;
import com.ic2port.fabric.v116.item.ElectricHoeItem1201;
import com.ic2port.fabric.v116.item.ElectricToolItem1201;
import com.ic2port.fabric.v116.item.FluidCellItem1201;
import com.ic2port.fabric.v116.item.GuideBookItem1201;
import com.ic2port.fabric.v116.item.MiningLaserItem1201;
import com.ic2port.fabric.v116.item.NanoSaberItem1201;
import com.ic2port.fabric.v116.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v116.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v116.screen.CondensatorInjectorScreen1201;
import com.ic2port.fabric.v116.screen.ContainmentBoxScreen1201;
import com.ic2port.fabric.v116.screen.CropMachineScreen1201;
import com.ic2port.fabric.v116.screen.CropnalyzerScreen1201;
import com.ic2port.fabric.v116.screen.GuideBookScreen1201;
import com.ic2port.fabric.v116.screen.IndustrialWorkbenchScreen1201;
import com.ic2port.fabric.v116.screen.LatheScreen1201;
import com.ic2port.fabric.v116.screen.LogisticsScreen1201;
import com.ic2port.fabric.v116.screen.MatterScreen1201;
import com.ic2port.fabric.v116.screen.MinerScreen1201;
import com.ic2port.fabric.v116.screen.MultiOutputScreenHandler1201;
import com.ic2port.fabric.v116.screen.NukeScreen1201;
import com.ic2port.fabric.v116.screen.OreProcessorScreenHandler1201;
import com.ic2port.fabric.v116.screen.PatternStorageScreen1201;
import com.ic2port.fabric.v116.screen.PumpScreen1201;
import com.ic2port.fabric.v116.screen.ReactorScreen1201;
import com.ic2port.fabric.v116.screen.StorageBoxScreen1201;
import com.ic2port.fabric.v116.screen.TransformerScreen1201;
import com.ic2port.fabric.v116.special.CableAppearance1201;
import com.ic2port.fabric.v116.special.CableCoverRenderer1201;
import com.ic2port.fabric.v116.special.CfWallRenderer1201;
import com.ic2port.fabric.v116.special.SpecialScreen1201;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.color.world.FoliageColors;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.render.RenderLayer;

import net.minecraft.client.resource.language.I18n;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import com.ic2port.fabric.v116.util.Reg119;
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
                MinecraftClient.getInstance().openScreen(
                        new GuideBookScreen1201());
        registerFluidRenderers();
        registerTooltips();
        ScreenRegistry.register(ModBlocks1201.SPECIAL_SCREEN, SpecialScreen1201::new);
        //? if >=1.19 {
        /*BlockEntityRendererFactories.register(ModBlocks1201.CABLE_APPEARANCE_ENTITY,
                CableCoverRenderer1201::new);
        BlockEntityRendererFactories.register(ModBlocks1201.CF_WALL_ENTITY,
                CfWallRenderer1201::new);
        BlockEntityRendererFactories.register(ModBlocks1201.TANK_ENTITY,
                TankFluidRenderer1201::new);
        BlockEntityRendererFactories.register(ModBlocks1201.GENERATOR_ENTITY,
                RotorBlockEntityRenderer1201::new);
        BlockEntityRendererFactories.register(ModBlocks1201.SPECIAL_ENTITY,
                PersonalSafeRenderer1201::new);
        *///?} else {
        net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry.INSTANCE.register(
                ModBlocks1201.CABLE_APPEARANCE_ENTITY, CableCoverRenderer1201::new);
        net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry.INSTANCE.register(
                ModBlocks1201.CF_WALL_ENTITY, CfWallRenderer1201::new);
        net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry.INSTANCE.register(
                ModBlocks1201.TANK_ENTITY, TankFluidRenderer1201::new);
        net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry.INSTANCE.register(
                ModBlocks1201.GENERATOR_ENTITY, RotorBlockEntityRenderer1201::new);
        net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry.INSTANCE.register(
                ModBlocks1201.SPECIAL_ENTITY, PersonalSafeRenderer1201::new);
        //?}
        EntityRendererRegistry.INSTANCE.register(ModBlocks1201.EXPLOSIVE_ENTITY, (d, c) -> new ExplosiveEntityRenderer1201(d));
        EntityRendererRegistry.INSTANCE.register(ModBlocks1201.IC2_BOAT_ENTITY, (d, c) -> new Ic2BoatRenderer1201(d));
        for (Block block : ModBlocks1201.ALL_BLOCKS) if (block instanceof CableBlock1201)
            { CableBlock1201 cableBlock = (CableBlock1201) (block); ColorProviderRegistry.BLOCK.register((state, view, pos, tint) -> {
                net.minecraft.block.entity.BlockEntity _be = view != null && pos != null ? view.getBlockEntity(pos) : null;
                int raw = _be instanceof CableAppearance1201 ? ((CableAppearance1201) _be).color : 0xffffff;
                if (raw == 0xffffff) {
                    com.ic2port.core.energy.CableSpec cs = cableBlock.spec();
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
            }, block); }
        ColorProviderRegistry.BLOCK.register((state, view, pos, tint) -> {
            if (view != null && pos != null && view.getBlockEntity(pos) instanceof CropBlockEntity1201
                    && ((CropBlockEntity1201) (view.getBlockEntity(pos))).hasCrop()) { CropBlockEntity1201 crop = (CropBlockEntity1201) (view.getBlockEntity(pos)); 
                return cropSpeciesTint(crop.state().cropId(), crop.state().isWeed());
            }
            return 0xFFFFFF;
        }, ModBlocks1201.CROP);
        ScreenRegistry.<OreProcessorScreenHandler1201,
                OreProcessorScreen1201<OreProcessorScreenHandler1201>>register(ModBlocks1201.ORE_PROCESSOR_SCREEN,
                (handler, inventory, title) -> new OreProcessorScreen1201<>(handler, inventory, title));
        ScreenRegistry.<MultiOutputScreenHandler1201,
                OreProcessorScreen1201<MultiOutputScreenHandler1201>>register(ModBlocks1201.MULTI_OUTPUT_SCREEN,
                (handler, inventory, title) -> new OreProcessorScreen1201<>(handler, inventory, title));
        ScreenRegistry.register(ModBlocks1201.STORAGE_SCREEN, MachineStatusScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.GENERATOR_SCREEN, GeneratorStatusScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.REACTOR_SCREEN,
                ReactorScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.MATTER_SCREEN,
                MatterScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.MINER_SCREEN,
                MinerScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.PUMP_SCREEN,
                PumpScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.CROP_MACHINE_SCREEN,
                CropMachineScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.PATTERN_STORAGE_SCREEN,
                PatternStorageScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.LOGISTICS_SCREEN,
                LogisticsScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.INDUSTRIAL_WORKBENCH_SCREEN,
                IndustrialWorkbenchScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.CROPNALYZER_SCREEN,
                CropnalyzerScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.LATHE_SCREEN,
                LatheScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.CONTAINMENT_BOX_SCREEN,
                ContainmentBoxScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.NUKE_SCREEN,
                NukeScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.STORAGE_BOX_SCREEN,
                StorageBoxScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.RCI_SCREEN,
                CondensatorInjectorScreen1201::new);
        ScreenRegistry.register(ModBlocks1201.TRANSFORMER_SCREEN,
                TransformerScreen1201::new);
        registerRenderLayers();
        registerColorProviders();
        registerModelPredicates();
    }

    private static void registerRenderLayers() {
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap blockMap = BlockRenderLayerMap.INSTANCE;
        net.minecraft.client.render.RenderLayer cutout = RenderLayer.getCutout();
        net.minecraft.client.render.RenderLayer cutoutMipped = RenderLayer.getCutoutMipped();
        net.minecraft.client.render.RenderLayer translucent = RenderLayer.getTranslucent();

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
    }

    private static void registerColorProviders() {
        net.minecraft.block.Block leaves = blockById("rubber_leaves");
        ColorProviderRegistry.BLOCK.register(
                (state, world, pos, tintIndex) -> FoliageColors.getBirchColor(),
                leaves);
        ColorProviderRegistry.ITEM.register(
                (stack, tintIndex) -> FoliageColors.getBirchColor(),
                leaves.asItem());
        net.minecraft.item.Item uCell = ModItems1201.byId("universal_fluid_cell");
        if (uCell != null) {
            ColorProviderRegistry.ITEM.register((stack, tintIndex) -> {
                if (tintIndex != 1) return 0xFFFFFF;
                com.ic2port.fabric.v116.fluid.compat.FluidVariant fv = FluidCellItem1201.fluid(stack);
                if (fv.isBlank()) return 0xFFFFFF;
                if (fv.isOf(Fluids.WATER)) return 0x3F76E4;
                if (fv.isOf(Fluids.LAVA)) return 0xE86A17;
                if (fv.getFluid() instanceof Ic2FluidType1201) { Ic2FluidType1201 type = (Ic2FluidType1201) (fv.getFluid()); 
                    return type.getColor();
                }
                return 0xFFFFFF;
            }, uCell);
        }
    }

    private static void registerModelPredicates() {
        for (String saberId : new String[]{"nano_saber", "quantum_saber"}) {
            net.minecraft.item.Item saber = ModItems1201.byId(saberId);
            if (saber != null) {
                net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry.register(saber,
                        new Identifier(Ic2PortFabric1201.MOD_ID, "active"),
                        (stack, world, entity) -> NanoSaberItem1201.isActive(stack) ? 1.0f : 0.0f);
            }
        }
        net.minecraft.util.Identifier chargePredId = new Identifier(Ic2PortFabric1201.MOD_ID, "charge");
        for (String batId : new String[]{
                "battery", "re_battery", "advanced_battery", "advanced_re_battery",
                "charging_re_battery", "advanced_charging_re_battery",
                "energy_crystal", "lapotron_crystal",
                "charging_energy_crystal", "charging_lapotron_crystal"
        }) {
            net.minecraft.item.Item bat = ModItems1201.byId(batId);
            if (bat != null) {
                net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry.register(bat, chargePredId, (stack, world, entity) -> {
                    long cap = ChargeableItem1201.capacityOf(stack);
                    long ch = ChargeableItem1201.charge(stack);
                    if (cap <= 0 || ch <= 0) return 0.0f;
                    if (ch >= cap) return 1.0f;
                    int step = Math.max(1, Math.min(3, (int) ((ch * 4L) / cap)));
                    return step * 0.25f;
                });
            }
        }
        net.minecraft.item.Item uCell = ModItems1201.byId("universal_fluid_cell");
        if (uCell != null) {
            net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry.register(uCell,
                    new Identifier(Ic2PortFabric1201.MOD_ID, "filled"),
                    (stack, world, entity) -> FluidCellItem1201.fluid(stack).isBlank() ? 0.0f : 1.0f);
        }
        net.minecraft.item.Item crystal = ModItems1201.MEMORY_CRYSTAL;
        if (crystal != null) {
            net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry.register(crystal,
                    new Identifier(Ic2PortFabric1201.MOD_ID, "encoded"),
                    (stack, world, entity) -> (stack.getTag() != null && stack.getTag().contains("scanned")) ? 1.0f : 0.0f);
        }
    }

    private static Block blockById(String id) {
        return Reg119.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, id));
    }

    private static final Set<String> FLOWING_TEXTURES = com.ic2port.fabric.v116.util.Col116.setOf(
            "biomass", "construction_foam", "coolant", "creosote",
            "distilled_water", "heavy_water", "hot_coolant", "hot_water", "milk", "uu_matter");
    private static final Set<String> STILL_ONLY_TEXTURES = com.ic2port.fabric.v116.util.Col116.setOf(
            "air", "biogas", "hydrogen", "oxygen", "pahoehoe_lava", "steam", "superheated_steam", "weed_ex");

    private static int cropSpeciesTint(String cropId, boolean isWeed) {
        if (isWeed) return 0x6D7B3B;
        if (cropId == null) return 0xFFFFFF;
        switch (cropId) {
    case "ferru":
return 0xD8D0C8;
    case "aurel":
return 0xFFE14D;
    case "cyprium":
return 0xE88D48;
    case "stannum":
return 0xC8D8E0;
    case "plumbum":
return 0x8F8FA8;
    case "argentum":
return 0xE8F0FF;
    case "red_wheat":
return 0xD9483B;
    case "oil_berry":
return 0x30363C;
    case "venomilia":
return 0x9B4DCA;
    case "bobs_yer_uncle_ranks_berry":
return 0x4CE07A;
    case "coffee":
return 0x8C5E3C;
    case "hops":
return 0x8AD64A;
    case "milk_wart":
return 0xF7F2E2;
    case "terra_wart":
return 0x4FD8E8;
    case "stickreed":
return 0xA8B84A;
    case "nether_wart":
return 0xC83C3C;
    default:
return 0xFFFFFF;
}
    }

    private static void registerFluidRenderers() {
        Identifier vanillaStill = new Identifier("minecraft", "block/water_still");
        Identifier vanillaFlow = new Identifier("minecraft", "block/water_flow");
        Identifier overlay = new Identifier("minecraft", "block/water_overlay");
        for (java.util.Map.Entry<String, net.minecraft.fluid.Fluid> entry : ModFluids1201.ALL_FLUIDS.entrySet()) {
            String path = entry.getKey();
            Fluid fluid = entry.getValue();
            if (!(fluid instanceof Ic2FluidType1201) || !((Ic2FluidType1201) (fluid)).isStillFluid()) continue; Ic2FluidType1201 type = (Ic2FluidType1201) (fluid); 
            Identifier still;
            Identifier flowing;
            int tint;
            if (FLOWING_TEXTURES.contains(path)) {
                still = new Identifier(Ic2PortFabric1201.MOD_ID, "block/fluid/" + path + "_still");
                flowing = new Identifier(Ic2PortFabric1201.MOD_ID, "block/fluid/" + path + "_flow");
                tint = 0xFFFFFFFF;
            } else if (STILL_ONLY_TEXTURES.contains(path)) {
                still = new Identifier(Ic2PortFabric1201.MOD_ID, "block/fluid/" + path + "_still");
                flowing = still;
                tint = 0xFFFFFFFF;
            } else {
                still = vanillaStill;
                flowing = vanillaFlow;
                tint = 0xFF000000 | type.getColor();
            }
            final Identifier sIdFinal = still;
            final Identifier fIdFinal = flowing;
            final int tintFinal = tint;
            net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler handler = new net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler() {
                @Override
                public net.minecraft.client.texture.Sprite[] getFluidSprites(net.minecraft.world.BlockRenderView view, net.minecraft.util.math.BlockPos pos, net.minecraft.fluid.FluidState state) {
                    java.util.function.Function<Identifier, net.minecraft.client.texture.Sprite> atlas =
                            MinecraftClient.getInstance().getSpriteAtlas(net.minecraft.screen.PlayerScreenHandler.BLOCK_ATLAS_TEXTURE);
                    return new net.minecraft.client.texture.Sprite[] { atlas.apply(sIdFinal), atlas.apply(fIdFinal) };
                }
                @Override
                public int getFluidColor(net.minecraft.world.BlockRenderView view, net.minecraft.util.math.BlockPos pos, net.minecraft.fluid.FluidState state) {
                    return tintFinal;
                }
            };
            FluidRenderHandlerRegistry.INSTANCE.register(type.getStill(), handler);
            FluidRenderHandlerRegistry.INSTANCE.register(type.getFlowing(), handler);
            //? if <1.19.3 {
            if (still.getNamespace().equals(Ic2PortFabric1201.MOD_ID)) {
                final Identifier sId = still;
                final Identifier fId = flowing;
                net.fabricmc.fabric.api.event.client.ClientSpriteRegistryCallback.event(
                        net.minecraft.screen.PlayerScreenHandler.BLOCK_ATLAS_TEXTURE)
                        .register((atlasTexture, registry) -> {
                            registry.register(sId);
                            if (!fId.equals(sId)) registry.register(fId);
                        });
            }
            //?}
        }
    }

    private static void registerTooltips() {
        ItemTooltipCallback.EVENT.register((stack, context, lines) -> {
            Item item = stack.getItem();
            if (item instanceof ElectricHoeItem1201) {
                long cap = ChargeableItem1201.capacityOf(stack);
                if (cap > 0) {
                    lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.charge",
                            ChargeableItem1201.charge(stack), cap));
                    lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.tier", "LV"));
                }
            } else if (!(item instanceof ElectricArmorItem1201)
                    && ElectricArmorItem1201.isJetpackAttached(stack)) {
                lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.jetpack_attached"));
                if (ElectricArmorItem1201.isAttachedElectricJetpack(stack)) {
                    lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.charge",
                            ChargeableItem1201.charge(stack), 30_000L));
                    lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.tier", "LV"));
                } else {
                    lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.fuel",
                            ElectricArmorItem1201.getFuel(stack), 30_000));
                }
                lines.add(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.hover_mode",
                        com.ic2port.fabric.v116.util.Text119.translatable(
                                ElectricArmorItem1201.isHoverMode(stack)
                                        ? "message.ic2port.on" : "message.ic2port.off")));
            }
            if (item instanceof MiningLaserItem1201) {
                com.ic2port.fabric.v116.item.MiningLaserItem1201.LaserMode mode = MiningLaserItem1201.getMode(stack);
                lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.laser_mode",
                        com.ic2port.fabric.v116.util.Text119.translatable(mode.translationKey()), mode.energyCost));
            } else if (item instanceof ElectricToolItem1201
                    && "iridium_drill".equals(((ElectricToolItem1201) (item)).spec().id())) { ElectricToolItem1201 tool = (ElectricToolItem1201) (item); 
                boolean silk = ElectricToolItem1201.isSilkMode(stack);
                lines.add(com.ic2port.fabric.v116.util.Text119.translatable(silk
                        ? "message.ic2port.drill_silk" : "message.ic2port.drill_fortune"));
            }
            if (item instanceof BlockItem) { BlockItem blockItem = (BlockItem) (item); 
                net.minecraft.block.BlockState defState = blockItem.getBlock().getDefaultState();
                com.ic2port.core.energy.CableSpec cableSpec = ModBlocks1201.cableSpec(defState);
                if (cableSpec != null) {
                    double lossEu = cableSpec.lossPerBlockMilliEu() / 1000.0;
                    String lossText = cableSpec.lossPerBlockMilliEu() % 10 == 0
                            ? String.format(Locale.ROOT, "%.2f", lossEu)
                            : String.format(Locale.ROOT, "%.3f", lossEu);
                    lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.cable_stats",
                                    cableSpec.tier().label(), cableSpec.packetSize(), lossText)
                            .formatted(Formatting.GRAY));
                    if (!cableSpec.insulated()) {
                        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.cable_uninsulated")
                                .formatted(Formatting.GOLD));
                    }
                }
                String mId = ModBlocks1201.machineId(defState);
                if (mId != null && !isNonEuMachineTooltipId(mId)) {
                    com.ic2port.core.machine.MachineSpec ms = MachineCatalog.find(mId);
                    if (ms != null) {
                        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.machine_tier",
                                        ms.tier().label(), ms.tier().packetLimit(), ms.energyCapacity())
                                .formatted(Formatting.GRAY));
                    }
                }
                String gId = ModBlocks1201.generatorId(defState);
                if (gId != null) {
                    com.ic2port.core.energy.GeneratorCatalog.GeneratorSpec gs = GeneratorCatalog.find(gId);
                    if (gs != null && ("electric_heat_generator".equals(gId) || "electric_kinetic_generator".equals(gId))) {
                        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.machine_tier",
                                        com.ic2port.core.energy.VoltageTier.HV.label(),
                                        com.ic2port.core.energy.VoltageTier.HV.packetLimit(), 10_000L)
                                .formatted(Formatting.GRAY));
                    } else if (gs != null && !isNonEuGeneratorTooltipId(gId)) {
                        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.generator_stats",
                                        gs.tier().label(), gs.euPerTick(), gs.buffer())
                                .formatted(Formatting.GRAY));
                    }
                }
                String sId = ModBlocks1201.storageId(defState);
                if (sId != null) {
                    com.ic2port.core.energy.StorageCatalog.StorageSpec ss = StorageCatalog.find(sId);
                    if (ss != null) {
                        if (stack.hasTag() && stack.getTag().contains("stored")) {
                            lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy",
                                            stack.getTag().getLong("stored"), ss.capacity())
                                    .formatted(Formatting.AQUA));
                        }
                        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.storage_stats",
                                        ss.tier().label(), ss.tier().packetLimit(), ss.capacity())
                                .formatted(Formatting.GRAY));
                    }
                }
                String tId = ModBlocks1201.transformerId(defState);
                if (tId != null) {
                    com.ic2port.core.energy.TransformerCatalog.TransformerSpec ts = TransformerCatalog.find(tId);
                    if (ts != null) {
                        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.transformer_stats",
                                        ts.inputTier().label(), ts.inputTier().packetLimit(),
                                        ts.outputTier().label(), ts.outputTier().packetLimit())
                                .formatted(Formatting.GRAY));
                    }
                }
                if (blockItem.getBlock() instanceof com.ic2port.fabric.v116.fluid.TankBlock1201) { com.ic2port.fabric.v116.fluid.TankBlock1201 tankBlock = (com.ic2port.fabric.v116.fluid.TankBlock1201) (blockItem.getBlock()); 
                    int capMb = (int) (tankBlock.buckets() * 1000L);
                    boolean showedFluid = false;
                    if (stack.hasTag() && stack.getTag().contains("tank")) {
                        com.ic2port.fabric.v116.fluid.compat.SingleFluidStorage tmp = /*fq*/com.ic2port.fabric.v116.fluid.compat.SingleFluidStorage.withFixedCapacity(
                                tankBlock.buckets() * com.ic2port.fabric.v116.fluid.compat.FluidConstants.BUCKET,
                                () -> { });
                        tmp.readNbt(stack.getTag().getCompound("tank"));
                        if (!tmp.isResourceBlank() && tmp.getAmount() > 0L) {
                            int mb = (int) (tmp.getAmount() * 1000L
                                    / com.ic2port.fabric.v116.fluid.compat.FluidConstants.BUCKET);
                            lines.add(com.ic2port.fabric.v116.screen.GuiWidgets1201.fluidAmountTooltip(
                                    tmp.getResource().getFluid(), mb, capMb).copy().formatted(Formatting.AQUA));
                            showedFluid = true;
                        }
                    }
                    if (!showedFluid) {
                        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.fluid_amount", 0, capMb)
                                .formatted(Formatting.GRAY));
                    }
                }
            }
            String itemPath = Reg119.ITEM.getId(item).getPath();
            net.minecraft.nbt.NbtCompound nbt = stack.getTag();
            if ("crop_seed_bag".equals(itemPath) && nbt != null && nbt.contains("crop")) {
                int scan = nbt.getInt("scan");
                if (scan <= 0) {
                    lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.seed_unscanned"));
                } else {
                    String cropId = nbt.getString("crop");
                    String cropKey = "crop.ic2port." + cropId;
                    Text cropName = I18n.hasTranslation(cropKey)
                            ? com.ic2port.fabric.v116.util.Text119.translatable(cropKey)
                            : com.ic2port.fabric.v116.util.Text119.literal(cropId);
                    lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.seed_species", cropName));
                    if (scan >= 4) {
                        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.seed_stats",
                                nbt.getInt("growth"), nbt.getInt("gain"), nbt.getInt("resistance")));
                    }
                }
            } else if ("crystal_memory".equals(itemPath) && nbt != null && nbt.contains("scanned")) {
                String scanned = nbt.getString("scanned");
                Identifier sid = Identifier.tryParse(scanned);
                Item sItem = sid == null ? Items.AIR
                        : Reg119.ITEM.get(sid);
                Text sName = sItem != Items.AIR
                        ? sItem.getName() : com.ic2port.fabric.v116.util.Text119.literal(scanned);
                lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.scanned_pattern", sName));
            }
            com.ic2port.core.reactor.ReactorComponents.Component comp = ReactorComponents.find(itemPath);
            if (comp != null) {
                switch (comp.kind()) {
    case FUEL:
        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.reactor_fuel_stats",
                            comp.euPerTick(), comp.heatPerTick(), comp.durability())
                            .formatted(Formatting.GRAY));
        break;
    case VENT:
        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.reactor_cooling_stats",
                            comp.coolingPerTick())
                            .formatted(Formatting.GRAY));
        break;
    case EXCHANGER:
        {
            int sideRate = ((java.util.function.Supplier<Integer>) (() -> { switch (itemPath) {
            case "component_heat_exchanger":
                return 36;
            case "advanced_heat_exchanger":
                return 24;
            case "reactor_heat_exchanger":
                return 0;
            default:
                return 12;
        } })).get();
                        int hullRate = ((java.util.function.Supplier<Integer>) (() -> { switch (itemPath) {
            case "reactor_heat_exchanger":
                return 72;
            case "advanced_heat_exchanger":
                return 8;
            case "component_heat_exchanger":
                return 0;
            default:
                return 4;
        } })).get();
                        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.reactor_exchanger_stats", sideRate, hullRate)
                                .formatted(Formatting.GRAY));
        }
        break;
    case PLATING:
        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.reactor_plating_stats",
                            comp.maxHeatBonus())
                            .formatted(Formatting.GRAY));
        break;
    case REFLECTOR:
        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.reactor_reflector_stats",
                            comp.maxDamage() > 0 ? String.valueOf(comp.maxDamage()) : "∞")
                            .formatted(Formatting.GRAY));
        break;
    case CONDENSATOR:
        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.reactor_condensator_stats",
                            comp.maxDamage())
                            .formatted(Formatting.GRAY));
        break;
    case COOLANT:
        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.reactor_coolant_stats",
                            comp.maxDamage())
                            .formatted(Formatting.GRAY));
        break;
    default:
        {
            
        }
        break;
}
                if (nbt != null) {
                    int max = Math.max(comp.durability(), comp.maxDamage());
                    if (max > 0 && nbt.getInt("reactorDamage") > 0) {
                        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.reactor_damage",
                                nbt.getInt("reactorDamage"), max));
                    }
                    if (nbt.getLong("reactorHeat") > 0) {
                        lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.reactor_heat", nbt.getLong("reactorHeat")));
                    }
                }
            }
            com.ic2port.core.energy.RotorSpec rotorSpec = RotorSpec.find(itemPath);
            if (rotorSpec != null) {
                int dmg = nbt != null ? nbt.getInt("rotorDamage") : 0;
                lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.rotor_stats",
                                rotorSpec.radius() * 2,
                                (int) Math.round(rotorSpec.minWind()),
                                (int) Math.round(rotorSpec.maxWind()),
                                (int) Math.round(rotorSpec.efficiency() * 100.0))
                        .formatted(Formatting.GRAY));
                lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.rotor_durability",
                                Math.max(0, rotorSpec.maxDamage() - dmg), rotorSpec.maxDamage())
                        .formatted(Formatting.GRAY));
            }
            if (RadiationStatusEffect1201.isRadioactiveItem(stack)) {
                lines.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.radioactive")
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
