package com.ic2port.fabric.v1201;

import com.ic2port.fabric.v1201.screen.OreProcessorScreen1201;
import com.ic2port.fabric.v1201.screen.MachineStatusScreen1201;
import com.ic2port.fabric.v1201.screen.GeneratorStatusScreen1201;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screen.ingame.HandledScreens;

public final class Ic2PortFabric1201Client implements ClientModInitializer {
    @Override public void onInitializeClient() {
        com.ic2port.fabric.v1201.network.Ic2ClientPackets1201.registerClientReceivers();
        com.ic2port.fabric.v1201.client.Ic2Keybinds1201.register();
        com.ic2port.fabric.v1201.client.MiningLaserRenderer1201.register();
        com.ic2port.fabric.v1201.client.Ic2SoundLoops1201.register();
        com.ic2port.fabric.v1201.client.Ic2HudOverlay1201.register();
        com.ic2port.fabric.v1201.client.ClientSelfTest1201.install();
        com.ic2port.fabric.v1201.item.GuideBookItem1201.clientOpener = () ->
                net.minecraft.client.MinecraftClient.getInstance().setScreen(
                        new com.ic2port.fabric.v1201.screen.GuideBookScreen1201());
        registerFluidRenderers();
        registerTooltips();
        HandledScreens.register(ModBlocks1201.SPECIAL_SCREEN, com.ic2port.fabric.v1201.special.SpecialScreen1201::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(ModBlocks1201.CABLE_APPEARANCE_ENTITY,
                com.ic2port.fabric.v1201.special.CableCoverRenderer1201::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(ModBlocks1201.CF_WALL_ENTITY,
                com.ic2port.fabric.v1201.special.CfWallRenderer1201::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(ModBlocks1201.TANK_ENTITY,
                com.ic2port.fabric.v1201.client.TankFluidRenderer1201::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(ModBlocks1201.GENERATOR_ENTITY,
                com.ic2port.fabric.v1201.client.RotorBlockEntityRenderer1201::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(ModBlocks1201.SPECIAL_ENTITY,
                com.ic2port.fabric.v1201.client.PersonalSafeRenderer1201::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(ModBlocks1201.EXPLOSIVE_ENTITY,
                com.ic2port.fabric.v1201.client.ExplosiveEntityRenderer1201::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(ModBlocks1201.IC2_BOAT_ENTITY,
                com.ic2port.fabric.v1201.client.Ic2BoatRenderer1201::new);
        for (net.minecraft.block.Block block : ModBlocks1201.ALL_BLOCKS) if (block instanceof com.ic2port.fabric.v1201.energy.CableBlock1201)
            net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register((state, view, pos, tint) ->
                    view != null && pos != null && view.getBlockEntity(pos) instanceof com.ic2port.fabric.v1201.special.CableAppearance1201 cable
                            ? cable.color : 0xffffff, block);
        HandledScreens.<com.ic2port.fabric.v1201.screen.OreProcessorScreenHandler1201,
                OreProcessorScreen1201<com.ic2port.fabric.v1201.screen.OreProcessorScreenHandler1201>>register(ModBlocks1201.ORE_PROCESSOR_SCREEN,
                (handler, inventory, title) -> new OreProcessorScreen1201<>(handler, inventory, title));
        HandledScreens.<com.ic2port.fabric.v1201.screen.MultiOutputScreenHandler1201,
                OreProcessorScreen1201<com.ic2port.fabric.v1201.screen.MultiOutputScreenHandler1201>>register(ModBlocks1201.MULTI_OUTPUT_SCREEN,
                (handler, inventory, title) -> new OreProcessorScreen1201<>(handler, inventory, title));
        HandledScreens.register(ModBlocks1201.STORAGE_SCREEN, MachineStatusScreen1201::new);
        HandledScreens.register(ModBlocks1201.GENERATOR_SCREEN, GeneratorStatusScreen1201::new);
        HandledScreens.register(ModBlocks1201.REACTOR_SCREEN,
                com.ic2port.fabric.v1201.screen.ReactorScreen1201::new);
        HandledScreens.register(ModBlocks1201.MATTER_SCREEN,
                com.ic2port.fabric.v1201.screen.MatterScreen1201::new);
        HandledScreens.register(ModBlocks1201.MINER_SCREEN,
                com.ic2port.fabric.v1201.screen.MinerScreen1201::new);
        HandledScreens.register(ModBlocks1201.PUMP_SCREEN,
                com.ic2port.fabric.v1201.screen.PumpScreen1201::new);
        HandledScreens.register(ModBlocks1201.CROP_MACHINE_SCREEN,
                com.ic2port.fabric.v1201.screen.CropMachineScreen1201::new);
        HandledScreens.register(ModBlocks1201.PATTERN_STORAGE_SCREEN,
                com.ic2port.fabric.v1201.screen.PatternStorageScreen1201::new);
        HandledScreens.register(ModBlocks1201.LOGISTICS_SCREEN,
                com.ic2port.fabric.v1201.screen.LogisticsScreen1201::new);
        HandledScreens.register(ModBlocks1201.INDUSTRIAL_WORKBENCH_SCREEN,
                com.ic2port.fabric.v1201.screen.IndustrialWorkbenchScreen1201::new);
        HandledScreens.register(ModBlocks1201.CROPNALYZER_SCREEN,
                com.ic2port.fabric.v1201.screen.CropnalyzerScreen1201::new);
        HandledScreens.register(ModBlocks1201.LATHE_SCREEN,
                com.ic2port.fabric.v1201.screen.LatheScreen1201::new);
        HandledScreens.register(ModBlocks1201.CONTAINMENT_BOX_SCREEN,
                com.ic2port.fabric.v1201.screen.ContainmentBoxScreen1201::new);
        HandledScreens.register(ModBlocks1201.NUKE_SCREEN,
                com.ic2port.fabric.v1201.screen.NukeScreen1201::new);
        HandledScreens.register(ModBlocks1201.STORAGE_BOX_SCREEN,
                com.ic2port.fabric.v1201.screen.StorageBoxScreen1201::new);
        HandledScreens.register(ModBlocks1201.RCI_SCREEN,
                com.ic2port.fabric.v1201.screen.CondensatorInjectorScreen1201::new);
        HandledScreens.register(ModBlocks1201.TRANSFORMER_SCREEN,
                com.ic2port.fabric.v1201.screen.TransformerScreen1201::new);
        registerRenderLayers();
        registerColorProviders();
        registerModelPredicates();
    }

    private static void registerRenderLayers() {
        var blockMap = net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE;
        var cutout = net.minecraft.client.render.RenderLayer.getCutout();
        var cutoutMipped = net.minecraft.client.render.RenderLayer.getCutoutMipped();
        var translucent = net.minecraft.client.render.RenderLayer.getTranslucent();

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
        for (net.minecraft.block.Block b : ModBlocks1201.ALL_BLOCKS) {
            if (b instanceof com.ic2port.fabric.v1201.energy.CableBlock1201) {
                blockMap.putBlock(b, cutout);
            }
        }
        for (net.minecraft.fluid.Fluid f : com.ic2port.fabric.v1201.fluid.ModFluids1201.ALL_FLUIDS.values()) {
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
        var leaves = blockById("rubber_leaves");
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register(
                (state, world, pos, tintIndex) -> net.minecraft.client.color.world.FoliageColors.getBirchColor(),
                leaves);
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.ITEM.register(
                (stack, tintIndex) -> net.minecraft.client.color.world.FoliageColors.getBirchColor(),
                leaves.asItem());
        var uCell = ModItems1201.byId("universal_fluid_cell");
        if (uCell != null) {
            net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.ITEM.register((stack, tintIndex) -> {
                if (tintIndex != 1) return 0xFFFFFF;
                var fv = com.ic2port.fabric.v1201.item.FluidCellItem1201.fluid(stack);
                if (fv.isBlank()) return 0xFFFFFF;
                if (fv.isOf(net.minecraft.fluid.Fluids.WATER)) return 0x3F76E4;
                if (fv.isOf(net.minecraft.fluid.Fluids.LAVA)) return 0xE86A17;
                if (fv.getFluid() instanceof com.ic2port.fabric.v1201.fluid.Ic2FluidType1201 type) {
                    return type.getColor();
                }
                return 0xFFFFFF;
            }, uCell);
        }
    }

    private static void registerModelPredicates() {
        for (String saberId : new String[]{"nano_saber", "quantum_saber"}) {
            var saber = ModItems1201.byId(saberId);
            if (saber != null) {
                net.minecraft.client.item.ModelPredicateProviderRegistry.register(saber,
                        new net.minecraft.util.Identifier(Ic2PortFabric1201.MOD_ID, "active"),
                        (stack, world, entity, seed) -> com.ic2port.fabric.v1201.item.NanoSaberItem1201.isActive(stack) ? 1.0f : 0.0f);
            }
        }
        var chargePredId = new net.minecraft.util.Identifier(Ic2PortFabric1201.MOD_ID, "charge");
        for (String batId : new String[]{
                "battery", "re_battery", "advanced_battery", "advanced_re_battery",
                "charging_re_battery", "advanced_charging_re_battery",
                "energy_crystal", "lapotron_crystal",
                "charging_energy_crystal", "charging_lapotron_crystal"
        }) {
            var bat = ModItems1201.byId(batId);
            if (bat != null) {
                net.minecraft.client.item.ModelPredicateProviderRegistry.register(bat, chargePredId, (stack, world, entity, seed) -> {
                    long cap = com.ic2port.fabric.v1201.item.ChargeableItem1201.capacityOf(stack);
                    long ch = com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(stack);
                    if (cap <= 0 || ch <= 0) return 0.0f;
                    if (ch >= cap) return 1.0f;
                    int step = Math.max(1, Math.min(3, (int) ((ch * 4L) / cap)));
                    return step * 0.25f;
                });
            }
        }
        var uCell = ModItems1201.byId("universal_fluid_cell");
        if (uCell != null) {
            net.minecraft.client.item.ModelPredicateProviderRegistry.register(uCell,
                    new net.minecraft.util.Identifier(Ic2PortFabric1201.MOD_ID, "filled"),
                    (stack, world, entity, seed) -> com.ic2port.fabric.v1201.item.FluidCellItem1201.fluid(stack).isBlank() ? 0.0f : 1.0f);
        }
    }

    private static net.minecraft.block.Block blockById(String id) {
        return net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier(Ic2PortFabric1201.MOD_ID, id));
    }

    private static final java.util.Set<String> FLOWING_TEXTURES = java.util.Set.of(
            "biomass", "construction_foam", "coolant", "creosote",
            "distilled_water", "heavy_water", "hot_coolant", "hot_water", "milk", "uu_matter");
    private static final java.util.Set<String> STILL_ONLY_TEXTURES = java.util.Set.of(
            "air", "biogas", "hydrogen", "oxygen", "pahoehoe_lava", "steam", "superheated_steam", "weed_ex");

    private static void registerFluidRenderers() {
        net.minecraft.util.Identifier vanillaStill = new net.minecraft.util.Identifier("minecraft", "block/water_still");
        net.minecraft.util.Identifier vanillaFlow = new net.minecraft.util.Identifier("minecraft", "block/water_flow");
        net.minecraft.util.Identifier overlay = new net.minecraft.util.Identifier("minecraft", "block/water_overlay");
        for (var entry : com.ic2port.fabric.v1201.fluid.ModFluids1201.ALL_FLUIDS.entrySet()) {
            String path = entry.getKey();
            net.minecraft.fluid.Fluid fluid = entry.getValue();
            if (!(fluid instanceof com.ic2port.fabric.v1201.fluid.Ic2FluidType1201 type) || !type.isStillFluid()) continue;
            net.minecraft.util.Identifier still;
            net.minecraft.util.Identifier flowing;
            int tint;
            if (FLOWING_TEXTURES.contains(path)) {
                still = new net.minecraft.util.Identifier(Ic2PortFabric1201.MOD_ID, "block/fluid/" + path + "_still");
                flowing = new net.minecraft.util.Identifier(Ic2PortFabric1201.MOD_ID, "block/fluid/" + path + "_flow");
                tint = 0xFFFFFFFF;
            } else if (STILL_ONLY_TEXTURES.contains(path)) {
                still = new net.minecraft.util.Identifier(Ic2PortFabric1201.MOD_ID, "block/fluid/" + path + "_still");
                flowing = still;
                tint = 0xFFFFFFFF;
            } else {
                still = vanillaStill;
                flowing = vanillaFlow;
                tint = 0xFF000000 | type.getColor();
            }
            var handler = new net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler(
                    still, flowing, overlay, tint);
            net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry.INSTANCE
                    .register(type.getStill(), type.getFlowing(), handler);
        }
    }

    private static void registerTooltips() {
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, lines) -> {
            net.minecraft.item.Item item = stack.getItem();
            if (item instanceof com.ic2port.fabric.v1201.item.ElectricHoeItem1201) {
                long cap = com.ic2port.fabric.v1201.item.ChargeableItem1201.capacityOf(stack);
                if (cap > 0) {
                    lines.add(net.minecraft.text.Text.translatable("tooltip.ic2port.energy",
                            com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(stack), cap));
                }
            } else if (!(item instanceof com.ic2port.fabric.v1201.item.ElectricArmorItem1201)
                    && com.ic2port.fabric.v1201.item.ElectricArmorItem1201.isJetpackAttached(stack)) {
                lines.add(net.minecraft.text.Text.translatable("tooltip.ic2port.jetpack_attached"));
                if (com.ic2port.fabric.v1201.item.ElectricArmorItem1201.isAttachedElectricJetpack(stack)) {
                    lines.add(net.minecraft.text.Text.translatable("tooltip.ic2port.charge",
                            com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(stack), 30_000L));
                    lines.add(net.minecraft.text.Text.translatable("tooltip.ic2port.tier", "LV"));
                }
                lines.add(net.minecraft.text.Text.translatable("message.ic2port.hover_mode",
                        net.minecraft.text.Text.translatable(
                                com.ic2port.fabric.v1201.item.ElectricArmorItem1201.isHoverMode(stack)
                                        ? "message.ic2port.on" : "message.ic2port.off")));
            }
            if (item instanceof com.ic2port.fabric.v1201.item.MiningLaserItem1201) {
                var mode = com.ic2port.fabric.v1201.item.MiningLaserItem1201.getMode(stack);
                lines.add(net.minecraft.text.Text.translatable("tooltip.ic2port.laser_mode", mode.name, mode.energyCost));
            } else if (item instanceof com.ic2port.fabric.v1201.item.ElectricToolItem1201 tool
                    && "iridium_drill".equals(tool.spec().id())) {
                boolean silk = com.ic2port.fabric.v1201.item.ElectricToolItem1201.isSilkMode(stack);
                lines.add(net.minecraft.text.Text.translatable(silk
                        ? "message.ic2port.drill_silk" : "message.ic2port.drill_fortune"));
            }
            String itemPath = net.minecraft.registry.Registries.ITEM.getId(item).getPath();
            var nbt = stack.getNbt();
            if ("crop_seed_bag".equals(itemPath) && nbt != null && nbt.contains("crop")) {
                int scan = nbt.getInt("scan");
                if (scan <= 0) {
                    lines.add(net.minecraft.text.Text.translatable("tooltip.ic2port.seed_unscanned"));
                } else {
                    lines.add(net.minecraft.text.Text.translatable("tooltip.ic2port.seed_species", nbt.getString("crop")));
                    if (scan >= 4) {
                        lines.add(net.minecraft.text.Text.translatable("tooltip.ic2port.seed_stats",
                                nbt.getInt("growth"), nbt.getInt("gain"), nbt.getInt("resistance")));
                    }
                }
            } else if ("crystal_memory".equals(itemPath) && nbt != null && nbt.contains("scanned")) {
                lines.add(net.minecraft.text.Text.translatable("tooltip.ic2port.scanned_pattern", nbt.getString("scanned")));
            }
            var comp = com.ic2port.core.reactor.ReactorComponents.find(itemPath);
            if (comp != null && nbt != null) {
                int max = Math.max(comp.durability(), comp.maxDamage());
                if (max > 0 && nbt.getInt("reactorDamage") > 0) {
                    lines.add(net.minecraft.text.Text.translatable("tooltip.ic2port.reactor_damage",
                            nbt.getInt("reactorDamage"), max));
                }
                if (nbt.getLong("reactorHeat") > 0) {
                    lines.add(net.minecraft.text.Text.translatable("tooltip.ic2port.reactor_heat", nbt.getLong("reactorHeat")));
                }
            }
            var rotorSpec = com.ic2port.core.energy.RotorSpec.find(itemPath);
            if (rotorSpec != null && nbt != null && nbt.getInt("rotorDamage") > 0) {
                lines.add(net.minecraft.text.Text.translatable("tooltip.ic2port.reactor_damage",
                        nbt.getInt("rotorDamage"), rotorSpec.maxDamage()));
            }
            if (com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.isRadioactiveItem(stack)) {
                lines.add(net.minecraft.text.Text.translatable("tooltip.ic2port.radioactive")
                        .formatted(net.minecraft.util.Formatting.RED));
            }
        });
    }
}
