package com.ic2port.fabric.v26.client;

import com.ic2port.fabric.v26.CreativeTabFilter1201;
import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.fluid.ModFluids1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.item.NanoSaberItem1201;
import com.ic2port.fabric.v26.screen.*;
import com.ic2port.fabric.v26.special.SpecialScreen1201;
import com.ic2port.fabric.v26.special.SpecialScreenHandler1201;
import com.ic2port.fabric.v26.util.Draw121;
import com.ic2port.fabric.v26.util.ItemNbt1206;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import com.ic2port.fabric.v26.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v26.energy.TransformerBlockEntity1201;
import com.ic2port.fabric.v26.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v26.fluid.TankBlockEntity1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v26.special.CableAppearance1201;
import com.ic2port.fabric.v26.special.CfWallBlockEntity1201;
import com.ic2port.fabric.v26.special.ExplosiveEntity1201;
import com.ic2port.fabric.v26.world.RubberSaplingGenerator1201;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Live-client verification executed inside real Minecraft 26.x via -Pic2portClientSelfTest=true.
 * Verifies resource files, armor equipment assets, fluid/block models & sprites, dynamic item
 * properties/tints, tooltips across all visible items, and renders all 21 GUI screens through
 * Minecraft's real GuiGraphicsExtractor pipeline.
 */
public final class ClientSelfTest1201 {
    private static final Logger LOGGER = LoggerFactory.getLogger(Ic2PortFabric1201.MOD_ID);
    private static final String[] ARMOR_MATS = {
            "bronze", "composite", "hazmat", "rubber", "batpack", "advbatpack",
            "lappack", "energypack", "jetpack", "solar", "nightvision", "nano", "quantum"
    };
    private static final String[] REQUIRED_TEXTURES = {
            "textures/block/ic2/resource/reinforced_stone.png",
            "textures/gui/original/common.png",
            "textures/gui/original/guielectricblock.png",
            "textures/gui/original/guimatter.png",
            "textures/gui/original/guitradeomatopen.png",
            "textures/gui/original/guilathe.png",
            "textures/gui/original/guinuke.png",
            "textures/gui/original/overlay/induction_furnace_input.png",
            "textures/gui/original/overlay/induction_furnace_output.png",
            "textures/gui/original/overlay/pump_arrow.png",
            "textures/entity/laser.png",
            "textures/entity/beam.png",
            "textures/entity/boat_rubber.png",
            "textures/entity/boat_carbon.png",
            "textures/entity/boat_electric.png",
            "textures/entity/rotor/wood_rotor_model.png",
            "textures/entity/rotor/iron_rotor_model.png",
            "textures/entity/rotor/steel_rotor_model.png",
            "textures/entity/rotor/carbon_rotor_model.png",
            "textures/block/ic2/personal/personal_chest_front.png",
            "textures/block/ic2/personal/personal_chest_leftrightback.png",
    };

    private static final Set<String> SCAN_SCREENS = Set.of(
            "storage_mfe", "machine_ore_washer", "gen_geothermal_generator",
            "reactor", "matter_mass_fabricator", "nuke", "guide_book"
    );
    private static final Set<String> HOVER_SCREENS = Set.of(
            "storage_mfe", "machine_ore_washer", "gen_geothermal_generator",
            "matter_mass_fabricator", "matter_replicator", "pump", "nuke", "guide_book"
    );

    private static boolean enabled;
    private static boolean finished;
    private static boolean resourceChecksDone;
    private static boolean worldCreateRequested;
    private static boolean worldChecksDone;
    private static boolean showcaseSpawned;
    private static int showcaseTicks;
    private static boolean showcaseScanStarted;
    private static boolean showcaseScanDone;
    private static int checkedAdvancements;
    private static int checkedPlacedFeatures;
    private static BlockPos mfePos;
    private static BlockPos xfPos;
    private static volatile boolean worldgenDone;
    private static volatile String worldgenErr;
    private static volatile boolean mfeCheckOk;
    private static volatile boolean xfCheckOk;
    private static volatile String netErr;
    private static volatile boolean scanPending;
    private static volatile String scanErr;
    private static final AtomicInteger scannedFrames = new AtomicInteger();
    private static int scanWaitTicks;
    private static int netStage;
    private static int netWait;
    private static int advStage;
    private static int advWait;
    private static int screenIndex = -1;
    private static int screenTick;
    private static boolean screenScanStarted;
    private static boolean screenScanDone;
    private static int hoverIndex;
    private static int waitTicks;
    private static int worldWaitTicks;
    private static List<ScreenCase> screens;
    private static final AtomicInteger fittedTextCount = new AtomicInteger();
    private static final AtomicInteger layoutWarnings = new AtomicInteger();
    private static final List<String> rawKeyErrors = new ArrayList<>();
    private static String currentScreenId = "";

    private record ScreenCase(String id, Screen screen) { }

    private ClientSelfTest1201() { }

    public static void install() {
        enabled = Boolean.parseBoolean(System.getProperty("ic2port.clientselftest", "false"));
        if (!enabled) return;
        ClientTickEvents.END_CLIENT_TICK.register(ClientSelfTest1201::onTick);
    }

    private static boolean hasOverlay(Minecraft client) {
        //? if <26.2 {
        return client.getOverlay() != null;
        //? } else {
        /*return client.gui.overlay() != null;*///? }
    }

    private static void setScreenCompat(Minecraft client, Screen screen) {
        //? if <26.2 {
        client.setScreen(screen);
        //? } else {
        /*client.gui.setScreen(screen);*///? }
    }

    private static Screen currentScreenCompat(Minecraft client) {
        //? if <26.2 {
        return client.screen;
        //? } else {
        /*return client.gui.screen();*///? }
    }

    private static void stopClient(Minecraft client) {
        client.stop();
    }

    private static void fail(Minecraft client, Throwable t) {
        finished = true;
        OriginalGui1201.FITTED_TEXT_OBSERVER = null;
        LOGGER.error("ic2port client selftest: FAIL (screen={})", currentScreenId, t);
        String resultPath = System.getProperty("ic2port.clientselftest.result", "result.txt");
        try {
            Files.writeString(Path.of(resultPath), "FAIL: " + t.getClass().getSimpleName() + ": " + t.getMessage() + "\n");
        } catch (Exception e) {
            LOGGER.warn("ic2port client selftest: failed to write result file {}", resultPath, e);
        }
        stopClient(client);
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new IllegalStateException(msg);
    }

    private static void onTick(Minecraft client) {
        if (!enabled || finished || hasOverlay(client)) return;
        if (waitTicks < 5) {
            waitTicks++;
            return;
        }
        try {
            if (scanPending) {
                check(++scanWaitTicks < 60, "timed out waiting for GPU framebuffer scan");
                return;
            }
            if (scanErr != null) {
                throw new IllegalStateException(scanErr);
            }
            if (!resourceChecksDone) {
                resourceChecksDone = true;
                runResourceAndModelChecks(client);
                return;
            }
            if (client.player == null || client.level == null) {
                if (!worldCreateRequested) {
                    worldCreateRequested = true;
                    String worldName = "ic2port_selftest_" + System.currentTimeMillis();
                    client.createWorldOpenFlows().createFreshLevel(
                            worldName,
                            new net.minecraft.world.level.LevelSettings(
                                    worldName,
                                    net.minecraft.world.level.GameType.CREATIVE,
                                    new net.minecraft.world.level.LevelSettings.DifficultySettings(
                                            net.minecraft.world.Difficulty.PEACEFUL, false, false),
                                    true,
                                    net.minecraft.world.level.WorldDataConfiguration.DEFAULT),
                            new net.minecraft.world.level.levelgen.WorldOptions(1L, false, false),
                            //? if <26.2 {
                            net.minecraft.world.level.levelgen.presets.WorldPresets::createFlatWorldDimensions,
                            //? } else {
                            /*net.minecraft.world.level.levelgen.presets.WorldPresets::createTestWorldDimensions,*///? }
                            null);
                }
                return;
            }
            if (!worldChecksDone) {
                if (worldWaitTicks < 5) {
                    worldWaitTicks++;
                    return;
                }
                if (!showcaseSpawned) {
                    showcaseSpawned = true;
                    runServerRegistryAndAdvancementChecks(client);
                    runInWorldItemAndTooltipChecks();
                    spawn3DShowcase(client);
                    showcaseTicks = 0;
                    return;
                }
                if (showcaseTicks < 10) {
                    showcaseTicks++;
                    return;
                }
                if (!showcaseScanStarted) {
                    showcaseScanStarted = true;
                    startFramebufferScan(client, "showcase_3d");
                    return;
                }
                if (!showcaseScanDone) {
                    showcaseScanDone = true;
                }
                if (netStage < 6) {
                    tickLiveNetworkAndWorldgen(client);
                    return;
                }
                if (advStage < 3) {
                    tickAdvancementsScreen(client);
                    return;
                }
                worldChecksDone = true;
                screens = buildScreens(client);
                OriginalGui1201.FITTED_TEXT_OBSERVER = (raw, fitted, x, y, w, h, truncated) -> {
                    fittedTextCount.incrementAndGet();
                    if (truncated) {
                        layoutWarnings.incrementAndGet();
                        LOGGER.warn("ic2port client selftest: truncated label on {}: '{}' -> '{}'",
                                currentScreenId, raw, fitted);
                    }
                    if (raw != null && (raw.startsWith("tooltip.ic2port.")
                            || raw.startsWith("screen.ic2port.")
                            || raw.startsWith("block.ic2port.")
                            || raw.startsWith("item.ic2port.")
                            || raw.startsWith("guide.ic2port.")
                            || raw.startsWith("config.ic2port."))) {
                        synchronized (rawKeyErrors) {
                            rawKeyErrors.add(currentScreenId + ": " + raw);
                        }
                    }
                };
                screenIndex = 0;
                screenTick = 0;
                screenScanStarted = false;
                screenScanDone = false;
                hoverIndex = 0;
                currentScreenId = screens.get(0).id();
                setScreenCompat(client, screens.get(0).screen());
                return;
            }
            ScreenCase cur = screens.get(screenIndex);
            screenTick++;
            if (HOVER_SCREENS.contains(cur.id()) && hoverIndex < 3) {
                int cx = client.getWindow().getGuiScaledWidth() / 2;
                int cy = client.getWindow().getGuiScaledHeight() / 2;
                int[] ox = {-55, 0, 55};
                int[] oy = {-20, -15, -45};
                moveMouseForHover(client, cx + ox[hoverIndex], cy + oy[hoverIndex]);
                hoverIndex++;
                return;
            }
            if (SCAN_SCREENS.contains(cur.id())) {
                if (screenTick < 2) return;
                if (!screenScanStarted) {
                    screenScanStarted = true;
                    startFramebufferScan(client, cur.id());
                    return;
                }
                if (!screenScanDone) {
                    screenScanDone = true;
                }
            }
            if ("guide_book".equals(cur.id()) || "config".equals(cur.id())) {
                cur.screen().mouseScrolled(100.0, 100.0, 0.0, -2.0);
            }
            screenIndex++;
            screenTick = 0;
            screenScanStarted = false;
            screenScanDone = false;
            hoverIndex = 0;
            if (screenIndex < screens.size()) {
                ScreenCase next = screens.get(screenIndex);
                currentScreenId = next.id();
                setScreenCompat(client, next.screen());
                return;
            }
            // Done rendering all screens
            finished = true;
            OriginalGui1201.FITTED_TEXT_OBSERVER = null;
            setScreenCompat(client, null);
            check(fittedTextCount.get() > 10, "expected fitted GUI text labels > 10, got " + fittedTextCount.get());
            check(scannedFrames.get() >= 9, "expected >= 9 GPU framebuffer scans, got " + scannedFrames.get());
            check(rawKeyErrors.isEmpty(), "raw translation keys in GUI labels: " + rawKeyErrors);
            String resultPath = System.getProperty("ic2port.clientselftest.result", "result.txt");
            Files.writeString(Path.of(resultPath), "PASS\n");
            LOGGER.info("ic2port client selftest: ALL CHECKS PASS (screens={}, scannedFrames={}, fittedLabels={}, layoutWarnings={}, showcaseFrames={}, advs={}, placedFeatures={})",
                    screens.size(), scannedFrames.get(), fittedTextCount.get(), layoutWarnings.get(), showcaseTicks, checkedAdvancements, checkedPlacedFeatures);
            stopClient(client);
        } catch (Throwable t) {
            fail(client, t);
        }
    }

    private static void runResourceAndModelChecks(Minecraft client) {
        check("Industrial Craft 2".equals(I18n.get("category.ic2port")),
                "bad category.ic2port translation: " + I18n.get("category.ic2port"));
        check("Industrial Craft 2".equals(I18n.get("key.category.ic2port.keys")),
                "bad key.category.ic2port.keys translation: " + I18n.get("key.category.ic2port.keys"));

        ResourceManager rm = client.getResourceManager();
        for (String mat : ARMOR_MATS) {
            check(rm.getResource(id("equipment/" + mat + ".json")).isPresent(),
                    "missing equipment json for " + mat);
            check(rm.getResource(id("textures/entity/equipment/humanoid/" + mat + ".png")).isPresent(),
                    "missing humanoid armor texture for " + mat);
            check(rm.getResource(id("textures/entity/equipment/humanoid_leggings/" + mat + ".png")).isPresent(),
                    "missing humanoid_leggings armor texture for " + mat);
        }
        for (String rel : REQUIRED_TEXTURES) {
            check(rm.getResource(id(rel)).isPresent(), "missing required texture: " + rel);
        }

        // Check block models
        var blockModels = client.getModelManager().getBlockStateModelSet();
        var missingBlock = blockModels.missingModel();
        int checkedStates = 0;
        for (Block block : ModBlocks1201.ALL_BLOCKS) {
            for (BlockState st : block.getStateDefinition().getPossibleStates()) {
                var m = blockModels.get(st);
                check(m != null && m != missingBlock,
                        "missing block model for " + BuiltInRegistries.BLOCK.getKey(block) + " " + st);
                checkedStates++;
            }
        }

        // Check fluid sprites & models (both still and flowing)
        Identifier missingSprite = MissingTextureAtlasSprite.getLocation();
        var fluidModels = client.getModelManager().getFluidStateModelSet();
        int checkedFluids = 0;
        for (var entry : ModFluids1201.ALL_FLUIDS.entrySet()) {
            Fluid f = entry.getValue();
            TextureAtlasSprite sp = Draw121.fluidSprite(f);
            check(sp != null && !missingSprite.equals(sp.contents().name()),
                    "missing fluid atlas sprite for " + entry.getKey());
            FluidModel fm = fluidModels.get(f.defaultFluidState());
            check(fm != null, "missing FluidModel for " + entry.getKey());
            check(fm.stillMaterial() != null && !missingSprite.equals(fm.stillMaterial().sprite().contents().name()),
                    "missing still sprite in FluidModel for " + entry.getKey());
            check(fm.flowingMaterial() != null && !missingSprite.equals(fm.flowingMaterial().sprite().contents().name()),
                    "missing flowing sprite in FluidModel for " + entry.getKey());
            checkedFluids++;
        }

        check(checkedFluids >= 20, "expected >= 20 registered IC2 fluids, got " + checkedFluids);

        // Check item models are loaded (not missing item model)
        var missingItem = client.getModelManager().getItemModel(id("__nonexistent_missing_check__"));
        int checkedItems = 0;
        for (Item item : ModItems1201.ALL_ITEMS) {
            if (item == null || item == Items.AIR) continue;
            var key = BuiltInRegistries.ITEM.getKey(item);
            if (!Ic2PortFabric1201.MOD_ID.equals(key.getNamespace())) continue;
            var im = client.getModelManager().getItemModel(key);
            check(im != null && im != missingItem, "missing item model for " + key);
            checkedItems++;
        }

        LOGGER.info("ic2port client selftest: checked {} block states, {} fluids, {} item models OK",
                checkedStates, checkedFluids, checkedItems);
    }

    private static void runInWorldItemAndTooltipChecks() {
        // Test dynamic item properties & tints directly (components are bound once a world is loaded)
        ItemStack bat = new ItemStack(ModItems1201.byId("battery"));
        check(Ic2ItemProperties26.evalCharge(bat) == 0.0f, "empty battery charge should be 0");
        ChargeableItem1201.insert(bat, ChargeableItem1201.capacityOf(bat));
        check(Ic2ItemProperties26.evalCharge(bat) >= 0.99f, "full battery charge should be ~1");

        ItemStack saber = new ItemStack(ModItems1201.byId("nano_saber"));
        check(!Ic2ItemProperties26.evalActive(saber), "default nano_saber should be inactive");
        NanoSaberItem1201.setActive(saber, true);
        check(Ic2ItemProperties26.evalActive(saber), "active nano_saber property should be true");

        ItemStack crystal = new ItemStack(ModItems1201.MEMORY_CRYSTAL);
        check(!Ic2ItemProperties26.evalEncoded(crystal), "blank crystal_memory should not be encoded");
        ItemNbt1206.update(crystal, nbt -> nbt.putString("scanned", "minecraft:diamond"));
        check(Ic2ItemProperties26.evalEncoded(crystal), "scanned crystal_memory should be encoded");

        ItemStack uCell = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
        check(!Ic2ItemProperties26.evalFilled(uCell), "empty universal_fluid_cell should not be filled");
        FluidCellItem1201.setFluid(uCell, FluidVariant.of(Fluids.WATER), 1000);
        check(Ic2ItemProperties26.evalFilled(uCell), "filled universal_fluid_cell should be filled");
        check(Ic2ItemProperties26.evalFluidCellTint(uCell) == 0xFF3F76E4, "water universal_fluid_cell tint mismatch");
        FluidCellItem1201.setFluid(uCell, FluidVariant.of(Fluids.LAVA), 1000);
        check(Ic2ItemProperties26.evalFluidCellTint(uCell) == 0xFFE86A17, "lava universal_fluid_cell tint mismatch");

        // Check tooltips on all visible items (no exceptions, no raw ic2port keys)
        List<String> tooltipErrors = new ArrayList<>();
        int checkedTooltips = 0;
        for (Item item : ModItems1201.ALL_ITEMS) {
            if (item == null || item == Items.AIR) continue;
            var key = BuiltInRegistries.ITEM.getKey(item);
            if (!Ic2PortFabric1201.MOD_ID.equals(key.getNamespace())) continue;
            if (CreativeTabFilter1201.isHiddenItem(key.getPath())) continue;
            ItemStack st = new ItemStack(item);
            List<Component> lines = st.getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.NORMAL);
            for (Component c : lines) {
                String s = c.getString();
                if (s.startsWith("tooltip.ic2port.") || s.startsWith("item.ic2port.")
                        || s.startsWith("block.ic2port.") || s.startsWith("screen.ic2port.")) {
                    tooltipErrors.add(key + ": " + s);
                }
            }
            checkedTooltips++;
        }
        check(tooltipErrors.isEmpty(), "raw translation keys in tooltips: " + tooltipErrors);
        LOGGER.info("ic2port client selftest: checked {} visible tooltips & dynamic props OK", checkedTooltips);
    }

    private static void runServerRegistryAndAdvancementChecks(Minecraft client) {
        MinecraftServer server = client.getSingleplayerServer();
        check(server != null, "singleplayer integrated server should be running");
        var placedReg = server.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        String[] features = {
                "tin_ore", "lead_ore", "silver_ore", "uranium_ore",
                "copper_ore", "iridium_ore", "rubber_tree"
        };
        for (String name : features) {
            var key = ResourceKey.create(Registries.PLACED_FEATURE, id(name));
            check(placedReg.get(key).isPresent(), "missing placed_feature: " + key);
            checkedPlacedFeatures++;
        }
        var advs = server.getAdvancements();
        check(advs.get(id("root")) != null, "missing advancement ic2port:root");
        int ic2Advs = 0;
        for (var holder : advs.getAllAdvancements()) {
            if (Ic2PortFabric1201.MOD_ID.equals(holder.id().getNamespace())) {
                ic2Advs++;
            }
        }
        check(ic2Advs >= 37, "expected >= 37 IC2 advancements loaded, got " + ic2Advs);
        checkedAdvancements = ic2Advs;
        LOGGER.info("ic2port client selftest: server checks OK (placedFeatures={}, advancements={})",
                checkedPlacedFeatures, checkedAdvancements);
    }

    private static void spawn3DShowcase(Minecraft client) {
        MinecraftServer server = client.getSingleplayerServer();
        check(server != null && client.player != null, "world/player required for 3D showcase");
        BlockPos origin = client.player.blockPosition().north(4);
        client.player.setYRot(180.0f);
        client.player.setXRot(10.0f);
        Vec3 pEye = client.player.getEyePosition();
        Ic2ClientPackets1201.addTestBeam(
                pEye.add(-1.5, 0.2, -3.5), pEye.add(1.5, 1.2, -4.5), 0xE8FF2020, 5000L);
        Ic2ClientPackets1201.addTestBeam(
                pEye.add(-1.5, 1.2, -3.5), pEye.add(1.5, 0.2, -4.5), 0xE830B0FF, 5000L);

        server.execute(() -> {
            ServerLevel level = server.overworld();
            // Clear a small flat showcase stage
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = 0; dy <= 3; dy++) {
                        level.setBlock(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                    level.setBlock(origin.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
            Block safe = BuiltInRegistries.BLOCK.getValue(id("personal_safe"));
            level.setBlock(origin.offset(-3, 0, 0), safe.defaultBlockState(), Block.UPDATE_ALL);

            Block windGen = BuiltInRegistries.BLOCK.getValue(id("wind_kinetic_generator"));
            BlockPos windPos = origin.offset(-2, 0, 0);
            level.setBlock(windPos, windGen.defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(windPos) instanceof GeneratorBlockEntity1201 gbe) {
                gbe.setItem(0, new ItemStack(ModItems1201.byId("rotor_carbon")));
            }

            Block ironTank = BuiltInRegistries.BLOCK.getValue(id("iron_tank"));
            BlockPos uuTankPos = origin.offset(-1, 0, 0);
            level.setBlock(uuTankPos, ironTank.defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(uuTankPos) instanceof TankBlockEntity1201 tbe) {
                Fluid uu = BuiltInRegistries.FLUID.getValue(id("uu_matter"));
                tbe.tank.variant = FluidVariant.of(uu);
                tbe.tank.amount = FluidConstants.BUCKET * 4;
                tbe.setChanged();
                level.sendBlockUpdated(uuTankPos, tbe.getBlockState(), tbe.getBlockState(), Block.UPDATE_CLIENTS);
            }

            Block steelTank = BuiltInRegistries.BLOCK.getValue(id("steel_tank"));
            BlockPos waterTankPos = origin.offset(0, 0, 0);
            level.setBlock(waterTankPos, steelTank.defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(waterTankPos) instanceof TankBlockEntity1201 tbe) {
                tbe.tank.variant = FluidVariant.of(Fluids.WATER);
                tbe.tank.amount = FluidConstants.BUCKET * 6;
                tbe.setChanged();
                level.sendBlockUpdated(waterTankPos, tbe.getBlockState(), tbe.getBlockState(), Block.UPDATE_CLIENTS);
            }

            Block cable = BuiltInRegistries.BLOCK.getValue(id("insulated_copper_cable"));
            BlockPos cablePos = origin.offset(1, 0, 0);
            level.setBlock(cablePos, cable.defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(cablePos) instanceof CableAppearance1201 ca) {
                ca.foamed = true;
                ca.setChanged();
                level.sendBlockUpdated(cablePos, ca.getBlockState(), ca.getBlockState(), Block.UPDATE_CLIENTS);
            }

            Block cfWall = BuiltInRegistries.BLOCK.getValue(id("construction_foam_wall"));
            BlockPos cfPos = origin.offset(2, 0, 0);
            level.setBlock(cfPos, cfWall.defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(cfPos) instanceof CfWallBlockEntity1201 cfe) {
                cfe.cover = Blocks.IRON_BLOCK.defaultBlockState();
                cfe.setChanged();
                level.sendBlockUpdated(cfPos, cfe.getBlockState(), cfe.getBlockState(), Block.UPDATE_CLIENTS);
            }

            level.setBlock(origin.offset(3, 0, 0), BuiltInRegistries.BLOCK.getValue(id("rubber_leaves")).defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(origin.offset(3, 1, 0), BuiltInRegistries.BLOCK.getValue(id("rubber_sapling")).defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(origin.offset(-3, 1, 0), BuiltInRegistries.BLOCK.getValue(id("reinforced_glass")).defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(origin.offset(0, 1, 0), BuiltInRegistries.BLOCK.getValue(id("crop")).defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(origin.offset(1, 1, 0), BuiltInRegistries.BLOCK.getValue(id("dynamite")).defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(origin.offset(2, 1, 0), BuiltInRegistries.BLOCK.getValue(id("fluid_dynamite")).defaultBlockState(), Block.UPDATE_ALL);

            // Spawn 3 IC2 boats (exercises Ic2BoatRenderer1201 + waterPatchModel)
            String[] boatKinds = {Ic2BoatEntity1201.KIND_RUBBER, Ic2BoatEntity1201.KIND_CARBON, Ic2BoatEntity1201.KIND_ELECTRIC};
            for (int i = 0; i < boatKinds.length; i++) {
                Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, level);
                boat.setBoatKind(boatKinds[i]);
                boat.setPos(origin.getX() - 2.0 + i * 2.0, origin.getY() + 0.2, origin.getZ() + 1.5);
                level.addFreshEntity(boat);
            }

            // Spawn 2 primed IC2 explosives (exercises ExplosiveEntityRenderer1201)
            for (int i = 0; i < 2; i++) {
                ExplosiveEntity1201 exp = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, level);
                exp.setBlockKind(i == 0 ? ExplosiveEntity1201.KIND_ITNT : ExplosiveEntity1201.KIND_NUKE);
                exp.setFuse(200);
                exp.setPos(origin.getX() - 1.0 + i * 2.0, origin.getY() + 0.2, origin.getZ() - 1.5);
                level.addFreshEntity(exp);
            }

            // Place real MFE and MV Transformer for live C2S <-> S2C round-trip test
            mfePos = origin.offset(-1, 0, 2);
            xfPos = origin.offset(1, 0, 2);
            level.setBlock(mfePos, BuiltInRegistries.BLOCK.getValue(id("mfe")).defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(xfPos, BuiltInRegistries.BLOCK.getValue(id("mv_transformer")).defaultBlockState(), Block.UPDATE_ALL);

            // Live JSON-deserialized worldgen & RubberSaplingGenerator checks
            try {
                runLiveWorldgenChecks(level, origin);
                worldgenDone = true;
            } catch (Throwable t) {
                worldgenErr = t.getClass().getSimpleName() + ": " + t.getMessage();
            }

            // Equip charged Quantum armor on player (exercises 3D equipment armor + Ic2HudOverlay1201)
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                ItemStack helm = new ItemStack(ModItems1201.byId("quantum_helmet"));
                ItemStack chest = new ItemStack(ModItems1201.byId("quantum_chestplate"));
                ItemStack legs = new ItemStack(ModItems1201.byId("quantum_leggings"));
                ItemStack boots = new ItemStack(ModItems1201.byId("quantum_boots"));
                for (ItemStack arm : new ItemStack[]{helm, chest, legs, boots}) {
                    ChargeableItem1201.insert(arm, ChargeableItem1201.capacityOf(arm));
                }
                ElectricArmorItem1201.setHoverMode(chest, true);
                sp.setItemSlot(EquipmentSlot.HEAD, helm);
                sp.setItemSlot(EquipmentSlot.CHEST, chest);
                sp.setItemSlot(EquipmentSlot.LEGS, legs);
                sp.setItemSlot(EquipmentSlot.FEET, boots);
                ItemStack hotbarSaber = new ItemStack(ModItems1201.byId("nano_saber"));
                NanoSaberItem1201.setCharge(hotbarSaber, 50_000L);
                NanoSaberItem1201.setActive(hotbarSaber, true);
                sp.getInventory().setItem(3, hotbarSaber);
                for (String advName : new String[]{"root", "mine_tin", "craft_generator"}) {
                    var holder = server.getAdvancements().get(id(advName));
                    if (holder != null) {
                        for (String crit : holder.value().criteria().keySet()) {
                            sp.getAdvancements().award(holder, crit);
                        }
                    }
                }
            }
        });
    }

    private static void startFramebufferScan(Minecraft client, String label) {
        //? if <26.2 {
        com.mojang.blaze3d.pipeline.RenderTarget rt = client.getMainRenderTarget();
        //? } else {
        /*com.mojang.blaze3d.pipeline.RenderTarget rt = client.gameRenderer.mainRenderTarget();*///? }
        scanWaitTicks = 0;
        scanPending = true;
        net.minecraft.client.Screenshot.takeScreenshot(rt, img -> {
            try {
                scanImage(img, label);
            } catch (Throwable t) {
                scanErr = t.getClass().getSimpleName() + ": " + t.getMessage();
            } finally {
                img.close();
                scanPending = false;
            }
        });
    }

    private static void scanImage(com.mojang.blaze3d.platform.NativeImage img, String label) {
        int w = img.getWidth();
        int h = img.getHeight();
        int nonBlack = 0;
        int magentaChecker = 0;
        for (int y = 0; y < h; y += 2) {
            for (int x = 0; x < w; x += 2) {
                int c = img.getPixel(x, y);
                int r = (c >>> 16) & 0xFF;
                int g = (c >>> 8) & 0xFF;
                int b = c & 0xFF;
                if (r > 12 || g > 12 || b > 12) nonBlack++;
                if (r >= 244 && g <= 8 && b >= 244) {
                    boolean nearBlack = false;
                    for (int dy = -8; dy <= 8 && !nearBlack; dy += 2) {
                        int ny = y + dy;
                        if (ny < 0 || ny >= h) continue;
                        for (int dx = -8; dx <= 8; dx += 2) {
                            int nx = x + dx;
                            if (nx < 0 || nx >= w) continue;
                            int nc = img.getPixel(nx, ny);
                            int nr = (nc >>> 16) & 0xFF;
                            int ng = (nc >>> 8) & 0xFF;
                            int nb = nc & 0xFF;
                            if (nr <= 8 && ng <= 8 && nb <= 8) {
                                nearBlack = true;
                                break;
                            }
                        }
                    }
                    if (nearBlack) magentaChecker++;
                }
            }
        }
        check(nonBlack > 100, "blank framebuffer on " + label + " (nonBlack=" + nonBlack + ")");
        check(magentaChecker == 0, "missing-texture magenta checkerboard detected on " + label
                + " (magentaCheckerPixels=" + magentaChecker + ")");
        scannedFrames.incrementAndGet();
        LOGGER.info("ic2port client selftest: framebuffer scan OK ({}: {}x{}, nonBlack={}, magentaChecker={})",
                label, w, h, nonBlack, magentaChecker);
    }

    private static void moveMouseForHover(Minecraft client, double guiX, double guiY) {
        var win = client.getWindow();
        double sx = guiX * win.getScreenWidth() / Math.max(1.0, win.getGuiScaledWidth());
        double sy = guiY * win.getScreenHeight() / Math.max(1.0, win.getGuiScaledHeight());
        //? if <26.3 {
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(win.handle(), sx, sy);
        //? } else {
        /*client.mouseHandler.onMove(win.handle(), sx, sy, 0.0, 0.0);*///? }
    }

    private static void tickAdvancementsScreen(Minecraft client) {
        currentScreenId = "advancements_ic2";
        var advs = client.player.connection.getAdvancements();
        switch (advStage) {
            case 0 -> {
                var rootHolder = advs.get(id("root"));
                if (rootHolder == null) {
                    check(++advWait < 40, "timed out waiting for client advancement ic2port:root");
                    return;
                }
                setScreenCompat(client, new net.minecraft.client.gui.screens.advancements.AdvancementsScreen(advs));
                advs.setSelectedTab(rootHolder, false);
                advStage = 1;
                advWait = 0;
            }
            case 1 -> {
                if (++advWait < 3) return;
                advStage = 2;
                startFramebufferScan(client, "advancements_ic2");
            }
            case 2 -> {
                advStage = 3;
                LOGGER.info("ic2port client selftest: live AdvancementsScreen (IC2 tab) OK");
            }
            default -> { }
        }
    }

    private static void runLiveWorldgenChecks(ServerLevel level, BlockPos origin) {
        Block plainLog = BuiltInRegistries.BLOCK.getValue(id("rubber_log"));
        Block wetLog = BuiltInRegistries.BLOCK.getValue(id("rubber_log_wet"));
        Block sapling = BuiltInRegistries.BLOCK.getValue(id("rubber_sapling"));

        // 1. Sapling grower (uses live datapack rubber_tree key)
        BlockPos sapPos = origin.offset(12, 0, 0);
        clearGrassPlatform(level, sapPos);
        level.setBlock(sapPos, sapling.defaultBlockState(), Block.UPDATE_ALL);
        boolean grew = RubberSaplingGenerator1201.INSTANCE.growTree(
                level, level.getChunkSource().getGenerator(), sapPos,
                sapling.defaultBlockState(), level.getRandom());
        check(grew, "RubberSaplingGenerator1201.growTree returned false");
        Block grownBlk = level.getBlockState(sapPos).getBlock();
        check(grownBlk == plainLog || grownBlk == wetLog,
                "expected rubber_log at sapling pos, got " + BuiltInRegistries.BLOCK.getKey(grownBlk));

        // 2. Direct JSON-deserialized rubber_tree & tin_ore features from live registry
        BlockPos treePos = origin.offset(24, 0, 0);
        clearGrassPlatform(level, treePos);
        BlockPos oreCenter = origin.offset(18, 2, 0);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    level.setBlock(oreCenter.offset(dx, dy, dz), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        //? if <26.3 {
        var featReg = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE);
        var treeOpt = featReg.get(ResourceKey.create(Registries.CONFIGURED_FEATURE, id("rubber_tree")));
        check(treeOpt.isPresent(), "missing configured_feature ic2port:rubber_tree");
        boolean placedTree = treeOpt.get().value().place(level, level.getChunkSource().getGenerator(), level.getRandom(), treePos);
        var oreOpt = featReg.get(ResourceKey.create(Registries.CONFIGURED_FEATURE, id("tin_ore")));
        check(oreOpt.isPresent(), "missing configured_feature ic2port:tin_ore");
        oreOpt.get().value().place(level, level.getChunkSource().getGenerator(), level.getRandom(), oreCenter);
        //? } else {
        /*var featReg = level.registryAccess().lookupOrThrow(Registries.FEATURE);
        var treeOpt = featReg.get(ResourceKey.create(Registries.FEATURE, id("rubber_tree")));
        check(treeOpt.isPresent(), "missing feature ic2port:rubber_tree");
        boolean placedTree = treeOpt.get().value().place(level, level.getChunkSource().getGenerator(), level.getRandom(), treePos);
        var oreOpt = featReg.get(ResourceKey.create(Registries.FEATURE, id("tin_ore")));
        check(oreOpt.isPresent(), "missing feature ic2port:tin_ore");
        oreOpt.get().value().place(level, level.getChunkSource().getGenerator(), level.getRandom(), oreCenter);*///? }
        check(placedTree, "JSON-deserialized ic2port:rubber_tree failed to place");
        Block placedBlk = level.getBlockState(treePos).getBlock();
        check(placedBlk == plainLog || placedBlk == wetLog,
                "expected rubber_log at JSON rubber_tree pos, got " + BuiltInRegistries.BLOCK.getKey(placedBlk));

        // 3. Fuel121 live lookup checks (IC2 custom fuels + vanilla coal)
        check(Integer.valueOf(3200).equals(com.ic2port.fabric.v26.util.Fuel121.get(ModItems1201.byId("coke"))),
                "Fuel121 coke burn time mismatch");
        check(Integer.valueOf(350).equals(com.ic2port.fabric.v26.util.Fuel121.get(ModItems1201.byId("scrap"))),
                "Fuel121 scrap burn time mismatch");
        check(Integer.valueOf(1600).equals(com.ic2port.fabric.v26.util.Fuel121.get(ModItems1201.byId("coal_ball"))),
                "Fuel121 coal_ball burn time mismatch");
        check(Integer.valueOf(1600).equals(com.ic2port.fabric.v26.util.Fuel121.get(Items.COAL)),
                "Fuel121 vanilla coal burn time mismatch");

        // 4. IC2 Fluid placement, bucket emptyContents, and FluidCellItem1201 round-trip
        Fluid uuFluid = BuiltInRegistries.FLUID.getValue(id("uu_matter"));
        Fluid coolantFluid = BuiltInRegistries.FLUID.getValue(id("coolant"));
        BlockPos basin1 = origin.offset(6, 0, -4);
        BlockPos basin2 = origin.offset(8, 0, -4);
        BlockPos basin3 = origin.offset(10, 0, -4);
        for (BlockPos bp : new BlockPos[]{basin1, basin2, basin3}) {
            level.setBlock(bp.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(basin1, uuFluid.defaultFluidState().createLegacyBlock(), Block.UPDATE_ALL);
        check(level.getFluidState(basin1).isSource(), "placed uu_matter fluid should be source");
        level.setBlock(basin2, coolantFluid.defaultFluidState().createLegacyBlock(), Block.UPDATE_ALL);
        check(level.getFluidState(basin2).isSource(), "placed coolant fluid should be source");
        Item uuBucket = ModFluids1201.BUCKETS.get("uu_matter");
        check(uuBucket instanceof net.minecraft.world.item.DispensibleContainerItem,
                "uu_matter bucket must be DispensibleContainerItem");
        boolean emptied = ((net.minecraft.world.item.DispensibleContainerItem) uuBucket)
                .emptyContents(null, level, basin3, null);
        check(emptied && level.getFluidState(basin3).isSource(),
                "uu_matter bucket emptyContents failed to place source fluid");
        ItemStack uuCell = FluidCellItem1201.filledCell(FluidVariant.of(uuFluid));
        check(!uuCell.isEmpty() && FluidCellItem1201.fluid(uuCell).equals(FluidVariant.of(uuFluid)),
                "FluidCellItem1201.filledCell round-trip failed for uu_matter");

        // 5. MC 26.3+ Compostable component check
        //? if >=26.3 {
        /*var comp = new ItemStack(ModItems1201.byId("rubber_sapling"))
                .get(net.minecraft.core.component.DataComponents.COMPOSTABLE);
        check(comp != null, "rubber_sapling missing COMPOSTABLE component");
        if (comp.layers() instanceof net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Reference ref) {
            var cipReg = level.getServer().reloadableRegistries().lookup().lookupOrThrow(Registries.CONTEXT_INT_PROVIDER);
            check(cipReg.get(ref.key()).isPresent(), "missing ContextIntProvider for compostable: " + ref.key());
        }*///? }

        // 6. MC 26.4+ Dispenser DispenseBehavior component & live dispense check
        //? if >=26.4 {
        /*var dynBeh = new ItemStack(ModItems1201.byId("dynamite"))
                .get(net.minecraft.core.component.DataComponents.DISPENSE_BEHAVIOR);
        var boatBeh = new ItemStack(ModItems1201.byId("rubber_boat"))
                .get(net.minecraft.core.component.DataComponents.DISPENSE_BEHAVIOR);
        var bktBeh = new ItemStack(uuBucket)
                .get(net.minecraft.core.component.DataComponents.DISPENSE_BEHAVIOR);
        check(dynBeh != null, "dynamite missing DISPENSE_BEHAVIOR");
        check(boatBeh != null, "rubber_boat missing DISPENSE_BEHAVIOR");
        check(bktBeh != null, "uu_matter_bucket missing DISPENSE_BEHAVIOR");
        BlockPos dispPos = origin.offset(12, 0, -4);
        BlockPos dispTarget = dispPos.north();
        level.setBlock(dispPos.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(dispTarget.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(dispTarget, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        BlockState dispState = Blocks.DISPENSER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DispenserBlock.FACING, net.minecraft.core.Direction.NORTH);
        level.setBlock(dispPos, dispState, Block.UPDATE_ALL);
        var dispBe = (net.minecraft.world.level.block.entity.DispenserBlockEntity) level.getBlockEntity(dispPos);
        check(dispBe != null, "missing DispenserBlockEntity at " + dispPos);
        var bSrc = new net.minecraft.core.dispenser.BlockSource(level, dispPos, dispState, dispBe);
        ItemStack dispensed = net.minecraft.core.dispenser.DispenseBehavior.dispense(
                bktBeh.value(), bSrc, new ItemStack(uuBucket));
        check(dispensed.is(Items.BUCKET), "expected empty bucket after dispensing uu_matter_bucket, got " + dispensed);
        check(level.getFluidState(dispTarget).isSource(),
                "dispenser did not place uu_matter source fluid at " + dispTarget);*///? }

        // 7. Regression checks: Boat drops/picks, Chainsaw/ElectricHoe non-damageable, Bronze/Armor repair tags
        var cBoat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, level);
        cBoat.setBoatKind(Ic2BoatEntity1201.KIND_CARBON);
        check(cBoat.getPickResult().is(ModItems1201.byId("carbon_boat")),
                "carbon boat pick/drop mismatch: " + cBoat.getPickResult());
        var eBoat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, level);
        eBoat.setBoatKind(Ic2BoatEntity1201.KIND_ELECTRIC);
        check(eBoat.getPickResult().is(ModItems1201.byId("electric_boat")),
                "electric boat pick/drop mismatch: " + eBoat.getPickResult());

        ItemStack cs = new ItemStack(ModItems1201.byId("chainsaw"));
        ItemStack ics = new ItemStack(ModItems1201.byId("iridium_chainsaw"));
        ItemStack ehoe = new ItemStack(ModItems1201.byId("electric_hoe"));
        check(!cs.isDamageableItem() && !ics.isDamageableItem() && !ehoe.isDamageableItem(),
                "electric tools must not have vanilla durability");
        var csModsEmpty = cs.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
        double csDmgEmpty = csModsEmpty == null ? 0.0 : csModsEmpty.modifiers().stream()
                .filter(e -> e.attribute().is(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE))
                .mapToDouble(e -> e.modifier().amount()).sum();
        check(csDmgEmpty == 0.0, "uncharged chainsaw attack damage should be 0.0, got " + csDmgEmpty);
        com.ic2port.fabric.v26.item.ChainsawItem1201.setCharge(cs, 10_000L);
        var csModsFull = cs.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
        double csDmgFull = csModsFull == null ? 0.0 : csModsFull.modifiers().stream()
                .filter(e -> e.attribute().is(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE))
                .mapToDouble(e -> e.modifier().amount()).sum();
        check(csDmgFull >= 9.0, "charged chainsaw attack damage should be >= 9.0, got " + csDmgFull);

        //? if <26.3 {
        check(ModItems1201.byId("bronze_hoe") instanceof net.minecraft.world.item.HoeItem,
                "bronze_hoe must be HoeItem on <26.3");
        check(ModItems1201.byId("bronze_axe") instanceof net.minecraft.world.item.AxeItem,
                "bronze_axe must be AxeItem on <26.3");
        check(ModItems1201.byId("bronze_shovel") instanceof net.minecraft.world.item.ShovelItem,
                "bronze_shovel must be ShovelItem on <26.3");
        //? }

        ItemStack bronzeIngot = new ItemStack(ModItems1201.byId("bronze_ingot"));
        ItemStack ironIngot = new ItemStack(Items.IRON_INGOT);
        ItemStack rubberItem = new ItemStack(ModItems1201.byId("rubber"));
        var pickRep = new ItemStack(ModItems1201.byId("bronze_pickaxe"))
                .get(net.minecraft.core.component.DataComponents.REPAIRABLE);
        var helmRep = new ItemStack(ModItems1201.byId("bronze_helmet"))
                .get(net.minecraft.core.component.DataComponents.REPAIRABLE);
        var hazRep = new ItemStack(ModItems1201.byId("hazmat_chestplate"))
                .get(net.minecraft.core.component.DataComponents.REPAIRABLE);
        check(pickRep != null && pickRep.isValidRepairItem(bronzeIngot) && !pickRep.isValidRepairItem(ironIngot),
                "bronze_pickaxe repair tag must accept bronze_ingot and reject iron_ingot");
        check(helmRep != null && helmRep.isValidRepairItem(bronzeIngot) && !helmRep.isValidRepairItem(ironIngot),
                "bronze_helmet repair tag must accept bronze_ingot and reject iron_ingot");
        check(hazRep != null && hazRep.isValidRepairItem(rubberItem) && !hazRep.isValidRepairItem(ironIngot),
                "hazmat_chestplate repair tag must accept rubber and reject iron_ingot");
        verifyDropAndInteractionIntegrity(level, origin);
        LOGGER.info("ic2port client selftest: live worldgen, Fuel121, fluid, dispenser & drop-integrity checks OK");
    }

    private static void verifyDropAndInteractionIntegrity(ServerLevel level, BlockPos origin) {
        var players = level.getServer().getPlayerList().getPlayers();
        check(!players.isEmpty(), "expected server player for drop integrity checks");
        var player = players.get(0);
        BlockPos base = origin.offset(10, 8, 10);
        var box = new net.minecraft.world.phys.AABB(base).inflate(6.0);
        java.lang.Runnable clearDrops = () -> {
            for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box)) {
                e.discard();
            }
        };

        // 1. No 2x break duplication on 5 IC2 containers
        String[][] cases = {
                {"wooden_storage_box", "minecraft:copper_ingot"},
                {"mfe", "ic2port:re_battery"},
                {"nuke", "ic2port:industrial_tnt"},
                {"lathe", "ic2port:turning_blank"},
                {"rci_rsh", "minecraft:redstone"}
        };
        for (int i = 0; i < cases.length; i++) {
            String blockId = cases[i][0];
            String itemId = cases[i][1];
            BlockPos p = base.offset(i * 2 - 4, 0, 0);
            Block blk = BuiltInRegistries.BLOCK.getValue(id(blockId));
            ItemStack payload = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId)), 1);
            check(blk != Blocks.AIR && !payload.isEmpty(), "missing drop test block/item: " + blockId + "/" + itemId);
            clearDrops.run();
            level.setBlock(p, blk.defaultBlockState(), Block.UPDATE_ALL);
            var be = level.getBlockEntity(p);
            check(be instanceof net.minecraft.world.Container, "expected Container BE for " + blockId + ", got " + be);
            ((net.minecraft.world.Container) be).setItem(0, payload.copy());
            level.destroyBlock(p, false);
            int dropped = 0;
            for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box)) {
                if (e.getItem().is(payload.getItem())) dropped += e.getItem().getCount();
            }
            clearDrops.run();
            check(dropped == 1, "break drop count mismatch for " + blockId + ": expected 1 " + itemId + ", got " + dropped);
        }

        // 2. No reactor chamber / access hatch proxy container spill/dupe
        BlockPos rp = base.offset(0, 0, 2);
        var fuelItem = ModItems1201.byId("uranium_fuel_rod");
        clearDrops.run();
        level.setBlock(rp, BuiltInRegistries.BLOCK.getValue(id("nuclear_reactor")).defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(rp.east(), BuiltInRegistries.BLOCK.getValue(id("reactor_chamber")).defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(rp.west(), BuiltInRegistries.BLOCK.getValue(id("reactor_access_hatch")).defaultBlockState(), Block.UPDATE_ALL);
        var rbe = (net.minecraft.world.Container) level.getBlockEntity(rp);
        rbe.setItem(0, new ItemStack(fuelItem, 1));
        level.destroyBlock(rp.east(), false);
        level.destroyBlock(rp.west(), false);
        int leakedRods = 0;
        for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box)) {
            if (e.getItem().is(fuelItem)) leakedRods += e.getItem().getCount();
        }
        check(leakedRods == 0, "breaking reactor chamber/hatch leaked " + leakedRods + " fuel rod(s)");
        check(rbe.getItem(0).is(fuelItem), "breaking reactor chamber/hatch emptied core reactor slot 0");
        rbe.clearContent();
        level.destroyBlock(rp, false);
        clearDrops.run();

        // 3. No sorting_machine ghost-filter drop
        BlockPos sp = base.offset(2, 0, 2);
        clearDrops.run();
        level.setBlock(sp, BuiltInRegistries.BLOCK.getValue(id("sorting_machine")).defaultBlockState(), Block.UPDATE_ALL);
        var sbe = (net.minecraft.world.Container) level.getBlockEntity(sp);
        sbe.setItem(0, new ItemStack(Items.COPPER_INGOT, 1));
        sbe.setItem(18, new ItemStack(Items.DIAMOND, 1));
        level.destroyBlock(sp, false);
        int copperDropped = 0;
        int diamondDropped = 0;
        for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box)) {
            if (e.getItem().is(Items.COPPER_INGOT)) copperDropped += e.getItem().getCount();
            if (e.getItem().is(Items.DIAMOND)) diamondDropped += e.getItem().getCount();
        }
        clearDrops.run();
        check(copperDropped == 1 && diamondDropped == 0,
                "sorting_machine break mismatch: copper=" + copperDropped + ", diamond=" + diamondDropped);

        // 4. No wrench-dismantle double drop on macerator
        BlockPos mp = base.offset(-2, 0, 2);
        Block macBlk = BuiltInRegistries.BLOCK.getValue(id("macerator"));
        clearDrops.run();
        level.setBlock(mp, macBlk.defaultBlockState(), Block.UPDATE_ALL);
        ((net.minecraft.world.Container) level.getBlockEntity(mp)).setItem(0, new ItemStack(Items.RAW_IRON, 1));
        boolean prevShift = player.isShiftKeyDown();
        try {
            player.setShiftKeyDown(true);
            com.ic2port.fabric.v26.item.WrenchItem1201.wrench(
                    level, mp, player, new ItemStack(ModItems1201.byId("wrench")), net.minecraft.core.Direction.UP);
        } finally {
            player.setShiftKeyDown(prevShift);
        }
        int rawDropped = 0;
        int macDropped = 0;
        for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box)) {
            if (e.getItem().is(Items.RAW_IRON)) rawDropped += e.getItem().getCount();
            if (e.getItem().is(macBlk.asItem())) macDropped += e.getItem().getCount();
        }
        clearDrops.run();
        check(rawDropped == 1 && macDropped == 1,
                "wrench dismantle macerator mismatch: raw_iron=" + rawDropped + ", macerator=" + macDropped);

        // 5. FrequencyTransmitterItem1201 clears selected/dimension after linking two teleporters
        BlockPos t1 = base.offset(-4, 0, 2);
        BlockPos t2 = base.offset(-4, 0, 4);
        Block tpBlk = BuiltInRegistries.BLOCK.getValue(id("teleporter"));
        level.setBlock(t1, tpBlk.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(t2, tpBlk.defaultBlockState(), Block.UPDATE_ALL);
        ItemStack tx = new ItemStack(ModItems1201.byId("frequency_transmitter"));
        ItemStack prevMain = player.getMainHandItem();
        try {
            player.setShiftKeyDown(false);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tx);
            var h1 = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(t1), net.minecraft.core.Direction.UP, t1, false);
            var h2 = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(t2), net.minecraft.core.Direction.UP, t2, false);
            tx.getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, h1));
            var nbtMid = com.ic2port.fabric.v26.util.ItemNbt1206.get(tx);
            check(nbtMid != null && nbtMid.contains("selected"), "frequency_transmitter must store selected on first click");
            tx.getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, h2));
            var tp1 = (com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201) level.getBlockEntity(t1);
            var tp2 = (com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201) level.getBlockEntity(t2);
            check(t2.equals(tp1.target()) && t1.equals(tp2.target()), "teleporters were not reciprocally linked");
            var nbtAfter = com.ic2port.fabric.v26.util.ItemNbt1206.get(tx);
            check(nbtAfter == null || (!nbtAfter.contains("selected") && !nbtAfter.contains("dimension")),
                    "frequency_transmitter must clear selected/dimension after linking: " + nbtAfter);
        } finally {
            player.setShiftKeyDown(prevShift);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, prevMain);
            level.destroyBlock(t1, false);
            level.destroyBlock(t2, false);
            clearDrops.run();
        }

        // 6. Electric/diagnostic items must not carry negative durability / MAX_DAMAGE
        String[] noDmgIds = {
                "mining_drill", "diamond_drill", "iridium_drill",
                "mining_laser", "cropnalyzer", "wind_meter", "thermometer"
        };
        for (String idStr : noDmgIds) {
            ItemStack st = new ItemStack(ModItems1201.byId(idStr));
            check(!st.isDamageableItem() && st.get(net.minecraft.core.component.DataComponents.MAX_DAMAGE) == null,
                    "item must not have MAX_DAMAGE/durability: " + idStr);
        }
    }

    private static void clearGrassPlatform(ServerLevel level, BlockPos center) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                level.setBlock(center.offset(dx, -1, dz), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
                for (int dy = 0; dy <= 12; dy++) {
                    level.setBlock(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }

    private static void tickLiveNetworkAndWorldgen(Minecraft client) {
        if (worldgenErr != null) throw new IllegalStateException("worldgen failed: " + worldgenErr);
        if (netErr != null) throw new IllegalStateException("net round-trip failed: " + netErr);
        MinecraftServer server = client.getSingleplayerServer();
        check(server != null, "server null during live network check");

        switch (netStage) {
            case 0 -> {
                if (!worldgenDone) {
                    check(++netWait < 60, "timed out waiting for live worldgen checks");
                    return;
                }
                netStage = 1;
                netWait = 0;
                server.execute(() -> {
                    ServerLevel lvl = server.overworld();
                    if (!(lvl.getBlockEntity(mfePos) instanceof StorageBlockEntity1201 storage)) {
                        netErr = "missing StorageBlockEntity1201 at " + mfePos;
                        return;
                    }
                    for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                        sp.openMenu(new net.minecraft.world.SimpleMenuProvider(
                                (syncId, inventory, ignored) -> new StorageScreenHandler1201(
                                        syncId, inventory, storage, storage.properties(),
                                        ContainerLevelAccess.create(lvl, mfePos),
                                        storage.spec().capacity(), false),
                                Component.translatable("block.ic2port.mfe")));
                    }
                });
            }
            case 1 -> {
                if (currentScreenCompat(client) instanceof MachineStatusScreen1201) {
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, 1, 0);
                    netStage = 2;
                    netWait = 0;
                } else {
                    check(++netWait < 40, "timed out waiting for live MFE screen");
                }
            }
            case 2 -> {
                if (mfeCheckOk) {
                    netStage = 3;
                    netWait = 0;
                    return;
                }
                if (netWait >= 40) {
                    check(++netWait < 80, "timed out waiting for MFE C2S verification");
                    return;
                }
                final boolean isFinalAttempt = ++netWait >= 40;
                server.execute(() -> {
                    if (mfeCheckOk || netErr != null) return;
                    ServerLevel lvl = server.overworld();
                    if (!(lvl.getBlockEntity(mfePos) instanceof StorageBlockEntity1201 storage)) {
                        netErr = "MFE disappeared";
                        return;
                    }
                    if (storage.redstoneMode().ordinal() != 1) {
                        if (isFinalAttempt) {
                            netErr = "expected MFE redstoneMode=1 after C2S action, got " + storage.redstoneMode().ordinal();
                        }
                        return;
                    }
                    mfeCheckOk = true;
                    if (!(lvl.getBlockEntity(xfPos) instanceof TransformerBlockEntity1201 xf)) {
                        netErr = "missing TransformerBlockEntity1201 at " + xfPos;
                        return;
                    }
                    for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                        sp.openMenu(new net.minecraft.world.SimpleMenuProvider(
                                (syncId, inventory, ignored) -> new TransformerScreenHandler1201(
                                        syncId, inventory, xf.properties(),
                                        ContainerLevelAccess.create(lvl, xfPos),
                                        xf, xf.spec()),
                                Component.translatable("block.ic2port.mv_transformer")));
                    }
                });
            }
            case 3 -> {
                if (mfeCheckOk && currentScreenCompat(client) instanceof TransformerScreen1201) {
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, 1, 1);
                    netStage = 4;
                    netWait = 0;
                } else {
                    check(++netWait < 40, "timed out waiting for live MV Transformer screen");
                }
            }
            case 4 -> {
                if (xfCheckOk) {
                    netStage = 5;
                    netWait = 0;
                    return;
                }
                if (netWait >= 40) {
                    check(++netWait < 80, "timed out waiting for MV Transformer C2S verification");
                    return;
                }
                final boolean isFinalAttempt = ++netWait >= 40;
                server.execute(() -> {
                    if (xfCheckOk || netErr != null) return;
                    ServerLevel lvl = server.overworld();
                    if (!(lvl.getBlockEntity(xfPos) instanceof TransformerBlockEntity1201 xf)) {
                        netErr = "MV Transformer disappeared";
                        return;
                    }
                    if (xf.mode().ordinal() != 1) {
                        if (isFinalAttempt) {
                            netErr = "expected MV Transformer mode=1 after C2S action, got " + xf.mode().ordinal();
                        }
                        return;
                    }
                    for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                        ItemStack hs = sp.getInventory().getItem(3);
                        if (!(hs.getItem() instanceof NanoSaberItem1201)) {
                            netErr = "missing hotbar nano_saber in slot 3";
                            return;
                        }
                        long rem = NanoSaberItem1201.charge(hs);
                        if (rem >= 50_000L) {
                            if (isFinalAttempt) {
                                netErr = "expected unselected hotbar nano_saber to drain 64 EU/tick16 from 50000, got " + rem;
                            }
                            return;
                        }
                        if ((50_000L - rem) % 64L != 0L) {
                            netErr = "expected unselected hotbar nano_saber to drain 64 EU/tick16 from 50000, got " + rem;
                            return;
                        }
                        sp.getInventory().setItem(3, ItemStack.EMPTY);
                    }
                    xfCheckOk = true;
                });
            }
            case 5 -> {
                if (!xfCheckOk) {
                    check(++netWait < 40, "timed out waiting for MV Transformer C2S verification");
                    return;
                }
                netStage = 6;
                LOGGER.info("ic2port client selftest: live worldgen & C2S/S2C packet round-trip OK");
            }
            default -> { }
        }
    }

    private static List<ScreenCase> buildScreens(Minecraft client) {
        Inventory inv = client.player != null ? client.player.getInventory() : new Inventory(null, new EntityEquipment());
        List<ScreenCase> out = new ArrayList<>();
        int waterId = BuiltInRegistries.FLUID.getId(Fluids.WATER);
        int lavaId = BuiltInRegistries.FLUID.getId(Fluids.LAVA);
        int uuId = BuiltInRegistries.FLUID.getId(BuiltInRegistries.FLUID.getValue(id("uu_matter")));
        int coolantId = BuiltInRegistries.FLUID.getId(BuiltInRegistries.FLUID.getValue(id("coolant")));

        // Processing machines (populated with energy, progress, heat, and fluids)
        for (String mid : new String[]{
                "macerator", "compressor", "extractor", "ore_washer",
                "thermal_centrifuge", "metal_former", "canner", "electrolyzer",
                "fermenter", "induction_furnace"
        }) {
            var props = new SimpleContainerData(17);
            props.set(0, 1200);
            props.set(1, 75);
            props.set(2, 150);
            props.set(4, 3500);
            props.set(6, 4000);
            props.set(7, 2000);
            props.set(12, 5000);
            props.set(13, "fermenter".equals(mid) ? coolantId : waterId);
            props.set(14, "electrolyzer".equals(mid) ? coolantId : uuId);
            var handler = new OreProcessorScreenHandler1201(0, inv, new SimpleContainer(12), props, mid);
            out.add(new ScreenCase("machine_" + mid, new OreProcessorScreen1201<>(handler, inv,
                    Component.translatable("block.ic2port." + mid))));
        }
        // Storage (MFE)
        var storageProps = new SimpleContainerData(10);
        writeEnergy(storageProps, 0, 1_234_567L);
        writeEnergy(storageProps, 4, 4_000_000L);
        out.add(new ScreenCase("storage_mfe", new MachineStatusScreen1201(
                new StorageScreenHandler1201(0, inv, storageProps, ContainerLevelAccess.NULL, 4_000_000L), inv,
                Component.translatable("block.ic2port.mfe"))));
        // Generators (populated burn, heat, kinetic, and fluid levels)
        for (String gid : new String[]{"generator", "geothermal_generator", "solar_generator", "wind_kinetic_generator", "creative_generator"}) {
            var gp = new SimpleContainerData(22);
            gp.set(0, 50);
            gp.set(1, 100);
            gp.set(2, 500);
            gp.set(3, 120);
            gp.set(4, 80);
            gp.set(6, 4000);
            gp.set(7, 2000);
            gp.set(13, 1);
            gp.set(19, "geothermal_generator".equals(gid) ? lavaId : waterId);
            gp.set(20, coolantId);
            gp.set(21, 7);
            var gh = new GeneratorScreenHandler1201(0, inv, new SimpleContainer(3), gp, ContainerLevelAccess.NULL, gid);
            out.add(new ScreenCase("gen_" + gid, new GeneratorStatusScreen1201(gh, inv,
                    Component.translatable("block.ic2port." + gid))));
        }
        // Reactor, Matter (populated UU/progress/energy), Miner, Pump (populated fluid/energy)
        out.add(new ScreenCase("reactor", new ReactorScreen1201(
                new ReactorScreenHandler1201(0, inv), inv,
                Component.translatable("block.ic2port.nuclear_reactor"))));
        var mfProps = new SimpleContainerData(12);
        mfProps.set(0, 50000);
        mfProps.set(2, 40);
        mfProps.set(3, 100);
        mfProps.set(4, 250);
        mfProps.set(6, 0);
        out.add(new ScreenCase("matter_mass_fabricator", new MatterScreen1201(
                new MatterScreenHandler1201(0, inv, new SimpleContainer(7), mfProps, 0), inv,
                Component.translatable("block.ic2port.mass_fabricator"))));
        var repProps = new SimpleContainerData(12);
        repProps.set(0, 50000);
        repProps.set(2, 60);
        repProps.set(3, 100);
        repProps.set(4, 500);
        repProps.set(6, 2);
        out.add(new ScreenCase("matter_replicator", new MatterScreen1201(
                new MatterScreenHandler1201(0, inv, new SimpleContainer(7), repProps, 2), inv,
                Component.translatable("block.ic2port.replicator"))));
        out.add(new ScreenCase("miner", new MinerScreen1201(
                new MinerScreenHandler1201(0, inv, false), inv,
                Component.translatable("block.ic2port.miner"))));
        var pumpProps = new SimpleContainerData(8);
        pumpProps.set(0, 400);
        pumpProps.set(1, 5000);
        pumpProps.set(2, 8000);
        pumpProps.set(6, 1);
        pumpProps.set(7, waterId);
        out.add(new ScreenCase("pump", new PumpScreen1201(
                new PumpScreenHandler1201(0, inv, new SimpleContainer(PumpScreenHandler1201.SLOTS), pumpProps), inv,
                Component.translatable("block.ic2port.pump"))));
        out.add(new ScreenCase("crop_harvester", new CropMachineScreen1201(
                new CropMachineScreenHandler1201(0, inv, false), inv,
                Component.translatable("block.ic2port.crop_harvester"))));
        out.add(new ScreenCase("pattern_storage", new PatternStorageScreen1201(
                new PatternStorageScreenHandler1201(0, inv), inv,
                Component.translatable("block.ic2port.pattern_storage"))));
        out.add(new ScreenCase("logistics", new LogisticsScreen1201(
                new LogisticsScreenHandler1201(0, inv, "item_buffer"), inv,
                Component.translatable("block.ic2port.item_buffer"))));
        out.add(new ScreenCase("workbench", new IndustrialWorkbenchScreen1201(
                new IndustrialWorkbenchScreenHandler1201(0, inv), inv,
                Component.translatable("block.ic2port.industrial_workbench"))));
        out.add(new ScreenCase("cropnalyzer", new CropnalyzerScreen1201(
                new CropnalyzerScreenHandler1201(0, inv), inv,
                Component.translatable("item.ic2port.cropnalyzer"))));
        out.add(new ScreenCase("lathe", new LatheScreen1201(
                new LatheScreenHandler1201(0, inv), inv,
                Component.translatable("block.ic2port.lathe"))));
        out.add(new ScreenCase("containment_box", new ContainmentBoxScreen1201(
                new ContainmentBoxScreenHandler1201(0, inv), inv,
                Component.translatable("item.ic2port.containment_box"))));
        out.add(new ScreenCase("nuke", new NukeScreen1201(
                new NukeScreenHandler1201(0, inv), inv,
                Component.translatable("block.ic2port.nuke"))));
        out.add(new ScreenCase("storage_box", new StorageBoxScreen1201(
                new StorageBoxScreenHandler1201(0, inv), inv,
                Component.translatable("block.ic2port.wooden_storage_box"))));
        out.add(new ScreenCase("transformer", new TransformerScreen1201(
                new TransformerScreenHandler1201(0, inv), inv,
                Component.translatable("block.ic2port.mv_transformer"))));
        out.add(new ScreenCase("rci", new CondensatorInjectorScreen1201(
                new CondensatorInjectorScreenHandler1201(0, inv), inv,
                Component.translatable("block.ic2port.rci_lzh"))));
        out.add(new ScreenCase("special_safe", new SpecialScreen1201(
                new SpecialScreenHandler1201(0, inv, 0), inv,
                Component.translatable("block.ic2port.personal_safe"))));
        out.add(new ScreenCase("guide_book", new GuideBookScreen1201()));
        out.add(new ScreenCase("config", new Ic2ConfigScreen1201(null)));
        return out;
    }

    private static void writeEnergy(SimpleContainerData props, int offset, long value) {
        for (int w = 0; w < 4; w++) {
            props.set(offset + w, (int) ((value >>> (w * 16)) & 0xffffL));
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, path);
    }
}
