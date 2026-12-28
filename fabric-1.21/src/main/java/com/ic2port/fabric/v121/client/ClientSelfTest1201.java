package com.ic2port.fabric.v121.client;

import com.ic2port.fabric.v121.CreativeTabFilter1201;
import com.ic2port.fabric.v121.Ic2PortFabric1201;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.fluid.ModFluids1201;
import com.ic2port.fabric.v121.item.ChargeableItem1201;
import com.ic2port.fabric.v121.item.FluidCellItem1201;
import com.ic2port.fabric.v121.item.NanoSaberItem1201;
import com.ic2port.fabric.v121.screen.*;
import com.ic2port.fabric.v121.special.SpecialScreen1201;
import com.ic2port.fabric.v121.special.SpecialScreenHandler1201;
import com.ic2port.fabric.v121.util.ItemNbt1206;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.texture.MissingSprite;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import com.ic2port.fabric.v121.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v121.energy.TransformerBlockEntity1201;
import com.ic2port.fabric.v121.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v121.fluid.TankBlockEntity1201;
import com.ic2port.fabric.v121.item.ElectricArmorItem1201;
import com.ic2port.fabric.v121.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v121.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v121.special.CableAppearance1201;
import com.ic2port.fabric.v121.special.CfWallBlockEntity1201;
import com.ic2port.fabric.v121.special.ExplosiveEntity1201;
import com.ic2port.fabric.v121.world.RubberSaplingGenerator1201;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Unified live-client verification executed inside real Minecraft 1.21.1–1.21.11 via -Pic2portClientSelfTest=true.
 * Verifies resource files, armor equipment assets, fluid/block models & sprites, dynamic item
 * properties/tints (1.21.4+), tooltips across all visible items, and renders all 35 screen cases.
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
    private static int worldWaitTicks;
    private static int initWaitTicks;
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

    private static void check(boolean cond, String msg) {
        if (!cond) throw new IllegalStateException(msg);
    }

    private static void fail(MinecraftClient client, Throwable t) {
        finished = true;
        OriginalGui1201.FITTED_TEXT_OBSERVER = null;
        LOGGER.error("ic2port client selftest: FAIL (screen={})", currentScreenId, t);
        String resultPath = System.getProperty("ic2port.clientselftest.result", "result.txt");
        try {
            Files.writeString(Path.of(resultPath),
                    "FAIL: " + t.getClass().getSimpleName() + ": " + t.getMessage() + "\n");
        } catch (Exception e) {
            LOGGER.warn("ic2port client selftest: failed to write result file {}", resultPath, e);
        }
        client.scheduleStop();
    }

    private static void onTick(MinecraftClient client) {
        if (!enabled || finished || client.getOverlay() != null) return;
        if (initWaitTicks < 5) {
            initWaitTicks++;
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
            if (client.player == null || client.world == null) {
                if (!worldCreateRequested) {
                    worldCreateRequested = true;
                    String worldName = "ic2port_selftest_" + System.currentTimeMillis();
                    //? if <1.21.3 {
                    net.minecraft.world.GameRules rules = new net.minecraft.world.GameRules();
                    //? } else if <1.21.11 {
                    /*net.minecraft.world.GameRules rules = new net.minecraft.world.GameRules(
                            net.minecraft.resource.DataConfiguration.SAFE_MODE.enabledFeatures());*///? } else {
                    /*net.minecraft.world.rule.GameRules rules = new net.minecraft.world.rule.GameRules(
                            net.minecraft.resource.DataConfiguration.SAFE_MODE.enabledFeatures());*///? }
                    net.minecraft.world.level.LevelInfo levelInfo = new net.minecraft.world.level.LevelInfo(
                            worldName,
                            net.minecraft.world.GameMode.CREATIVE,
                            false,
                            net.minecraft.world.Difficulty.PEACEFUL,
                            true,
                            rules,
                            net.minecraft.resource.DataConfiguration.SAFE_MODE);
                    net.minecraft.world.gen.GeneratorOptions genOpts =
                            new net.minecraft.world.gen.GeneratorOptions(1L, false, false);
                    //? if <1.21.3 {
                    client.createIntegratedServerLoader().createAndStart(
                            worldName, levelInfo, genOpts,
                            net.minecraft.world.gen.WorldPresets::createDemoOptions, null);
                    //? } else {
                    /*client.createIntegratedServerLoader().createAndStart(
                            worldName, levelInfo, genOpts,
                            net.minecraft.world.gen.WorldPresets::createTestOptions, null);*///? }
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
                client.setScreen(screens.get(0).screen());
                return;
            }
            ScreenCase cur = screens.get(screenIndex);
            screenTick++;
            if (HOVER_SCREENS.contains(cur.id()) && hoverIndex < 3) {
                int cx = client.getWindow().getScaledWidth() / 2;
                int cy = client.getWindow().getScaledHeight() / 2;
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
                client.setScreen(next.screen());
                return;
            }
            finished = true;
            OriginalGui1201.FITTED_TEXT_OBSERVER = null;
            client.setScreen(null);
            check(fittedTextCount.get() > 10, "expected fitted GUI text labels > 10, got " + fittedTextCount.get());
            check(scannedFrames.get() >= 9, "expected >= 9 GPU framebuffer scans, got " + scannedFrames.get());
            check(rawKeyErrors.isEmpty(), "raw translation keys in GUI labels: " + rawKeyErrors);
            String resultPath = System.getProperty("ic2port.clientselftest.result", "result.txt");
            Files.writeString(Path.of(resultPath), "PASS\n");
            LOGGER.info("ic2port client selftest: ALL CHECKS PASS (screens={}, scannedFrames={}, fittedLabels={}, layoutWarnings={}, showcaseFrames={}, advs={}, placedFeatures={})",
                    screens.size(), scannedFrames.get(), fittedTextCount.get(), layoutWarnings.get(), showcaseTicks, checkedAdvancements, checkedPlacedFeatures);
            client.scheduleStop();
        } catch (Throwable t) {
            fail(client, t);
        }
    }

    private static Identifier id(String path) {
        return Identifier.of(Ic2PortFabric1201.MOD_ID, path);
    }

    private static void runResourceAndModelChecks(MinecraftClient client) {
        check("Industrial Craft 2".equals(I18n.translate("category.ic2port")),
                "bad category.ic2port translation: " + I18n.translate("category.ic2port"));
        check("Industrial Craft 2".equals(I18n.translate("key.category.ic2port.keys")),
                "bad key.category.ic2port.keys translation: " + I18n.translate("key.category.ic2port.keys"));

        var rm = client.getResourceManager();
        for (String mat : ARMOR_MATS) {
            //? if >=1.21.4 {
            /*check(rm.getResource(id("equipment/" + mat + ".json")).isPresent(),
                    "missing equipment json for " + mat);
            check(rm.getResource(id("textures/entity/equipment/humanoid/" + mat + ".png")).isPresent(),
                    "missing humanoid armor texture for " + mat);
            check(rm.getResource(id("textures/entity/equipment/humanoid_leggings/" + mat + ".png")).isPresent(),
                    "missing humanoid_leggings armor texture for " + mat);*/
            //? } else if >=1.21.2 {
            /*check(rm.getResource(id("models/equipment/" + mat + ".json")).isPresent(),
                    "missing models/equipment json for " + mat);
            check(rm.getResource(id("textures/entity/equipment/humanoid/" + mat + ".png")).isPresent(),
                    "missing humanoid armor texture for " + mat);
            check(rm.getResource(id("textures/entity/equipment/humanoid_leggings/" + mat + ".png")).isPresent(),
                    "missing humanoid_leggings armor texture for " + mat);*/
            //? } else {
            check(rm.getResource(id("textures/models/armor/" + mat + "_layer_1.png")).isPresent(),
                    "missing armor layer_1 texture for " + mat);
            check(rm.getResource(id("textures/models/armor/" + mat + "_layer_2.png")).isPresent(),
                    "missing armor layer_2 texture for " + mat);
            //? }
        }
        for (String rel : REQUIRED_TEXTURES) {
            check(rm.getResource(id(rel)).isPresent(), "missing required texture: " + rel);
        }

        // Check block models
        var blockModels = client.getBakedModelManager().getBlockModels();
        var missingModel = blockModels.getModel(Blocks.AIR.getDefaultState());
        int checkedStates = 0;
        for (var block : ModBlocks1201.ALL_BLOCKS) {
            for (var st : block.getStateManager().getStates()) {
                var bm = blockModels.getModel(st);
                check(bm != null && bm != missingModel,
                        "missing block model for " + Registries.BLOCK.getId(block) + " " + st);
                checkedStates++;
            }
        }

        // Check fluid render handlers and sprites (both still and flowing)
        Identifier missingSprite = MissingSprite.getMissingSpriteId();
        int checkedFluids = 0;
        for (var entry : ModFluids1201.ALL_FLUIDS.entrySet()) {
            var f = entry.getValue();
            var handler = FluidRenderHandlerRegistry.INSTANCE.get(f);
            check(handler != null, "missing FluidRenderHandler for " + entry.getKey());
            var sprites = handler.getFluidSprites(null, null, f.getDefaultState());
            check(sprites != null && sprites.length >= 2 && sprites[0] != null && sprites[1] != null,
                    "missing fluid sprites array for " + entry.getKey());
            check(!missingSprite.equals(sprites[0].getContents().getId()),
                    "missing still sprite for " + entry.getKey());
            check(!missingSprite.equals(sprites[1].getContents().getId()),
                    "missing flowing sprite for " + entry.getKey());
            checkedFluids++;
        }

        int checkedItems = 0;
        //? if >=1.21.4 {
        /*for (var item : ModItems1201.ALL_ITEMS) {
            if (item == null || item == Items.AIR) continue;
            var key = Registries.ITEM.getId(item);
            if (!Ic2PortFabric1201.MOD_ID.equals(key.getNamespace())) continue;
            check(rm.getResource(id("items/" + key.getPath() + ".json")).isPresent(),
                    "missing items/" + key.getPath() + ".json");
            checkedItems++;
        }*/
        //? }
        LOGGER.info("ic2port client selftest: checked {} block states, {} fluids, {} item defs OK",
                checkedStates, checkedFluids, checkedItems);
    }

    private static void runInWorldItemAndTooltipChecks() {
        //? if >=1.21.4 {
        /*// Test dynamic item properties & tints directly
        var bat = new ItemStack(ModItems1201.byId("battery"));
        check(Ic2ItemProperties121.evalCharge(bat) == 0.0f, "empty battery charge should be 0");
        ChargeableItem1201.insert(bat, ChargeableItem1201.capacityOf(bat));
        check(Ic2ItemProperties121.evalCharge(bat) >= 0.99f, "full battery charge should be ~1");

        var saber = new ItemStack(ModItems1201.byId("nano_saber"));
        check(!Ic2ItemProperties121.evalActive(saber), "default nano_saber should be inactive");
        NanoSaberItem1201.setActive(saber, true);
        check(Ic2ItemProperties121.evalActive(saber), "active nano_saber property should be true");

        var crystal = new ItemStack(ModItems1201.MEMORY_CRYSTAL);
        check(!Ic2ItemProperties121.evalEncoded(crystal), "blank crystal_memory should not be encoded");
        ItemNbt1206.update(crystal, nbt -> nbt.putString("scanned", "minecraft:diamond"));
        check(Ic2ItemProperties121.evalEncoded(crystal), "scanned crystal_memory should be encoded");

        var uCell = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
        check(!Ic2ItemProperties121.evalFilled(uCell), "empty universal_fluid_cell should not be filled");
        FluidCellItem1201.setFluid(uCell, FluidVariant.of(Fluids.WATER), 1000);
        check(Ic2ItemProperties121.evalFilled(uCell), "filled universal_fluid_cell should be filled");
        check(Ic2ItemProperties121.evalFluidCellTint(uCell) == 0xFF3F76E4, "water universal_fluid_cell tint mismatch");
        FluidCellItem1201.setFluid(uCell, FluidVariant.of(Fluids.LAVA), 1000);
        check(Ic2ItemProperties121.evalFluidCellTint(uCell) == 0xFFE86A17, "lava universal_fluid_cell tint mismatch");*/
        //? }

        // Check tooltips on all visible items
        List<String> tooltipErrors = new ArrayList<>();
        int checkedTooltips = 0;
        for (var item : ModItems1201.ALL_ITEMS) {
            if (item == null || item == Items.AIR) continue;
            var key = Registries.ITEM.getId(item);
            if (!Ic2PortFabric1201.MOD_ID.equals(key.getNamespace())) continue;
            if (CreativeTabFilter1201.isHiddenItem(key.getPath())) continue;
            var st = new ItemStack(item);
            var lines = st.getTooltip(Item.TooltipContext.DEFAULT, null, TooltipType.BASIC);
            for (var c : lines) {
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

    private static void runServerRegistryAndAdvancementChecks(MinecraftClient client) {
        MinecraftServer server = client.getServer();
        check(server != null, "singleplayer integrated server should be running");
        String[] features = {
                "tin_ore", "lead_ore", "silver_ore", "uranium_ore",
                "copper_ore", "iridium_ore", "rubber_tree"
        };
        for (String name : features) {
            var key = RegistryKey.of(RegistryKeys.PLACED_FEATURE, id(name));
            //? if <1.21.2 {
            check(server.getRegistryManager().get(RegistryKeys.PLACED_FEATURE).getEntry(key).isPresent(),
                    "missing placed_feature: " + key);
            //? } else {
            /*check(server.getRegistryManager().getOrThrow(RegistryKeys.PLACED_FEATURE).getOptional(key).isPresent(),
                    "missing placed_feature: " + key);*///? }
            checkedPlacedFeatures++;
        }
        var advLoader = server.getAdvancementLoader();
        check(advLoader.get(id("root")) != null, "missing advancement ic2port:root");
        int ic2Advs = 0;
        for (var entry : advLoader.getAdvancements()) {
            if (Ic2PortFabric1201.MOD_ID.equals(entry.id().getNamespace())) {
                ic2Advs++;
            }
        }
        check(ic2Advs >= 37, "expected >= 37 IC2 advancements loaded, got " + ic2Advs);
        checkedAdvancements = ic2Advs;
        LOGGER.info("ic2port client selftest: server checks OK (placedFeatures={}, advancements={})",
                checkedPlacedFeatures, checkedAdvancements);
    }

    private static void spawn3DShowcase(MinecraftClient client) {
        MinecraftServer server = client.getServer();
        check(server != null && client.player != null, "world/player required for 3D showcase");
        BlockPos origin = client.player.getBlockPos().north(4);
        client.player.setYaw(180.0f);
        client.player.setPitch(10.0f);
        Vec3d pEye = client.player.getEyePos();
        Ic2ClientPackets1201.addTestBeam(
                pEye.add(-1.5, 0.2, -3.5), pEye.add(1.5, 1.2, -4.5), 0xE8FF2020, 5000L);
        Ic2ClientPackets1201.addTestBeam(
                pEye.add(-1.5, 1.2, -3.5), pEye.add(1.5, 0.2, -4.5), 0xE830B0FF, 5000L);

        server.execute(() -> {
            ServerWorld level = server.getOverworld();
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = 0; dy <= 3; dy++) {
                        level.setBlockState(origin.add(dx, dy, dz), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                    }
                    level.setBlockState(origin.add(dx, -1, dz), Blocks.STONE.getDefaultState(), Block.NOTIFY_ALL);
                }
            }
            Block safe = Registries.BLOCK.get(id("personal_safe"));
            level.setBlockState(origin.add(-3, 0, 0), safe.getDefaultState(), Block.NOTIFY_ALL);

            Block windGen = Registries.BLOCK.get(id("wind_kinetic_generator"));
            BlockPos windPos = origin.add(-2, 0, 0);
            level.setBlockState(windPos, windGen.getDefaultState(), Block.NOTIFY_ALL);
            if (level.getBlockEntity(windPos) instanceof GeneratorBlockEntity1201 gbe) {
                gbe.setStack(0, new ItemStack(ModItems1201.byId("rotor_carbon")));
            }

            Block ironTank = Registries.BLOCK.get(id("iron_tank"));
            BlockPos uuTankPos = origin.add(-1, 0, 0);
            level.setBlockState(uuTankPos, ironTank.getDefaultState(), Block.NOTIFY_ALL);
            if (level.getBlockEntity(uuTankPos) instanceof TankBlockEntity1201 tbe) {
                Fluid uu = Registries.FLUID.get(id("uu_matter"));
                tbe.tank.variant = FluidVariant.of(uu);
                tbe.tank.amount = FluidConstants.BUCKET * 4;
                tbe.markDirty();
                level.updateListeners(uuTankPos, tbe.getCachedState(), tbe.getCachedState(), Block.NOTIFY_LISTENERS);
            }

            Block steelTank = Registries.BLOCK.get(id("steel_tank"));
            BlockPos waterTankPos = origin.add(0, 0, 0);
            level.setBlockState(waterTankPos, steelTank.getDefaultState(), Block.NOTIFY_ALL);
            if (level.getBlockEntity(waterTankPos) instanceof TankBlockEntity1201 tbe) {
                tbe.tank.variant = FluidVariant.of(Fluids.WATER);
                tbe.tank.amount = FluidConstants.BUCKET * 6;
                tbe.markDirty();
                level.updateListeners(waterTankPos, tbe.getCachedState(), tbe.getCachedState(), Block.NOTIFY_LISTENERS);
            }

            Block cable = Registries.BLOCK.get(id("insulated_copper_cable"));
            BlockPos cablePos = origin.add(1, 0, 0);
            level.setBlockState(cablePos, cable.getDefaultState(), Block.NOTIFY_ALL);
            if (level.getBlockEntity(cablePos) instanceof CableAppearance1201 ca) {
                ca.foamed = true;
                ca.markDirty();
                level.updateListeners(cablePos, ca.getCachedState(), ca.getCachedState(), Block.NOTIFY_LISTENERS);
            }

            Block cfWall = Registries.BLOCK.get(id("construction_foam_wall"));
            BlockPos cfPos = origin.add(2, 0, 0);
            level.setBlockState(cfPos, cfWall.getDefaultState(), Block.NOTIFY_ALL);
            if (level.getBlockEntity(cfPos) instanceof CfWallBlockEntity1201 cfe) {
                cfe.cover = Blocks.IRON_BLOCK.getDefaultState();
                cfe.markDirty();
                level.updateListeners(cfPos, cfe.getCachedState(), cfe.getCachedState(), Block.NOTIFY_LISTENERS);
            }

            level.setBlockState(origin.add(3, 0, 0), Registries.BLOCK.get(id("rubber_leaves")).getDefaultState(), Block.NOTIFY_ALL);
            level.setBlockState(origin.add(3, 1, 0), Registries.BLOCK.get(id("rubber_sapling")).getDefaultState(), Block.NOTIFY_ALL);
            level.setBlockState(origin.add(-3, 1, 0), Registries.BLOCK.get(id("reinforced_glass")).getDefaultState(), Block.NOTIFY_ALL);
            level.setBlockState(origin.add(0, 1, 0), Registries.BLOCK.get(id("crop")).getDefaultState(), Block.NOTIFY_ALL);
            level.setBlockState(origin.add(1, 1, 0), Registries.BLOCK.get(id("dynamite")).getDefaultState(), Block.NOTIFY_ALL);
            level.setBlockState(origin.add(2, 1, 0), Registries.BLOCK.get(id("fluid_dynamite")).getDefaultState(), Block.NOTIFY_ALL);

            String[] boatKinds = {Ic2BoatEntity1201.KIND_RUBBER, Ic2BoatEntity1201.KIND_CARBON, Ic2BoatEntity1201.KIND_ELECTRIC};
            for (int i = 0; i < boatKinds.length; i++) {
                Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, level);
                boat.setBoatKind(boatKinds[i]);
                boat.setPosition(origin.getX() - 2.0 + i * 2.0, origin.getY() + 0.2, origin.getZ() + 1.5);
                level.spawnEntity(boat);
            }

            for (int i = 0; i < 2; i++) {
                ExplosiveEntity1201 exp = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, level);
                exp.setBlockKind(i == 0 ? ExplosiveEntity1201.KIND_ITNT : ExplosiveEntity1201.KIND_NUKE);
                exp.setFuse(200);
                exp.setPosition(origin.getX() - 1.0 + i * 2.0, origin.getY() + 0.2, origin.getZ() - 1.5);
                level.spawnEntity(exp);
            }

            mfePos = origin.add(-1, 0, 2);
            xfPos = origin.add(1, 0, 2);
            level.setBlockState(mfePos, Registries.BLOCK.get(id("mfe")).getDefaultState(), Block.NOTIFY_ALL);
            level.setBlockState(xfPos, Registries.BLOCK.get(id("mv_transformer")).getDefaultState(), Block.NOTIFY_ALL);

            try {
                runLiveWorldgenChecks(level, origin);
                worldgenDone = true;
            } catch (Throwable t) {
                worldgenErr = t.getClass().getSimpleName() + ": " + t.getMessage();
            }

            for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                ItemStack helm = new ItemStack(ModItems1201.byId("quantum_helmet"));
                ItemStack chest = new ItemStack(ModItems1201.byId("quantum_chestplate"));
                ItemStack legs = new ItemStack(ModItems1201.byId("quantum_leggings"));
                ItemStack boots = new ItemStack(ModItems1201.byId("quantum_boots"));
                for (ItemStack arm : new ItemStack[]{helm, chest, legs, boots}) {
                    ChargeableItem1201.insert(arm, ChargeableItem1201.capacityOf(arm));
                }
                ElectricArmorItem1201.setHoverMode(chest, true);
                sp.equipStack(EquipmentSlot.HEAD, helm);
                sp.equipStack(EquipmentSlot.CHEST, chest);
                sp.equipStack(EquipmentSlot.LEGS, legs);
                sp.equipStack(EquipmentSlot.FEET, boots);
                ItemStack hotbarSaber = new ItemStack(ModItems1201.byId("nano_saber"));
                NanoSaberItem1201.setCharge(hotbarSaber, 50_000L);
                NanoSaberItem1201.setActive(hotbarSaber, true);
                sp.getInventory().setStack(3, hotbarSaber);
                for (String advName : new String[]{"root", "mine_tin", "craft_generator"}) {
                    var entry = server.getAdvancementLoader().get(id(advName));
                    if (entry != null) {
                        for (String crit : entry.value().criteria().keySet()) {
                            sp.getAdvancementTracker().grantCriterion(entry, crit);
                        }
                    }
                }
            }
        });
    }

    private static int pixelRgb(net.minecraft.client.texture.NativeImage img, int x, int y) {
        //? if <1.21.2 {
        int c = img.getColor(x, y);
        int r = c & 0xFF;
        int g = (c >>> 8) & 0xFF;
        int b = (c >>> 16) & 0xFF;
        return (r << 16) | (g << 8) | b;
        //? } else {
        /*return img.getColorArgb(x, y) & 0xFFFFFF;*///? }
    }

    private static void startFramebufferScan(MinecraftClient client, String label) {
        scanWaitTicks = 0;
        //? if <1.21.5 {
        net.minecraft.client.texture.NativeImage img =
                net.minecraft.client.util.ScreenshotRecorder.takeScreenshot(client.getFramebuffer());
        try {
            scanImage(img, label);
        } finally {
            img.close();
        }
        //? } else {
        /*scanPending = true;
        net.minecraft.client.util.ScreenshotRecorder.takeScreenshot(client.getFramebuffer(), img -> {
            try {
                scanImage(img, label);
            } catch (Throwable t) {
                scanErr = t.getClass().getSimpleName() + ": " + t.getMessage();
            } finally {
                img.close();
                scanPending = false;
            }
        });*///? }
    }

    private static void scanImage(net.minecraft.client.texture.NativeImage img, String label) {
        int w = img.getWidth();
        int h = img.getHeight();
        int nonBlack = 0;
        int magentaChecker = 0;
        for (int y = 0; y < h; y += 2) {
            for (int x = 0; x < w; x += 2) {
                int rgb = pixelRgb(img, x, y);
                int r = (rgb >>> 16) & 0xFF;
                int g = (rgb >>> 8) & 0xFF;
                int b = rgb & 0xFF;
                if (r > 12 || g > 12 || b > 12) nonBlack++;
                if (r >= 244 && g <= 8 && b >= 244) {
                    boolean nearBlack = false;
                    for (int dy = -8; dy <= 8 && !nearBlack; dy += 2) {
                        int ny = y + dy;
                        if (ny < 0 || ny >= h) continue;
                        for (int dx = -8; dx <= 8; dx += 2) {
                            int nx = x + dx;
                            if (nx < 0 || nx >= w) continue;
                            int nrgb = pixelRgb(img, nx, ny);
                            int nr = (nrgb >>> 16) & 0xFF;
                            int ng = (nrgb >>> 8) & 0xFF;
                            int nb = nrgb & 0xFF;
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

    private static void moveMouseForHover(MinecraftClient client, double guiX, double guiY) {
        var win = client.getWindow();
        double sx = guiX * win.getWidth() / Math.max(1.0, win.getScaledWidth());
        double sy = guiY * win.getHeight() / Math.max(1.0, win.getScaledHeight());
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(win.getHandle(), sx, sy);
    }

    private static void tickAdvancementsScreen(MinecraftClient client) {
        currentScreenId = "advancements_ic2";
        var advs = client.getNetworkHandler().getAdvancementHandler();
        switch (advStage) {
            case 0 -> {
                var rootEntry = advs.get(id("root"));
                if (rootEntry == null) {
                    check(++advWait < 40, "timed out waiting for client advancement ic2port:root");
                    return;
                }
                client.setScreen(new net.minecraft.client.gui.screen.advancement.AdvancementsScreen(advs));
                advs.selectTab(rootEntry, false);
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

    private static void runLiveWorldgenChecks(ServerWorld level, BlockPos origin) {
        Block plainLog = Registries.BLOCK.get(id("rubber_log"));
        Block wetLog = Registries.BLOCK.get(id("rubber_log_wet"));
        Block sapling = Registries.BLOCK.get(id("rubber_sapling"));

        BlockPos sapPos = origin.add(12, 0, 0);
        clearGrassPlatform(level, sapPos);
        level.setBlockState(sapPos, sapling.getDefaultState(), Block.NOTIFY_ALL);
        boolean grew = RubberSaplingGenerator1201.INSTANCE.generate(
                level, level.getChunkManager().getChunkGenerator(), sapPos,
                sapling.getDefaultState(), level.getRandom());
        check(grew, "RubberSaplingGenerator1201.generate returned false");
        Block grownBlk = level.getBlockState(sapPos).getBlock();
        check(grownBlk == plainLog || grownBlk == wetLog,
                "expected rubber_log at sapling pos, got " + Registries.BLOCK.getId(grownBlk));

        BlockPos treePos = origin.add(24, 0, 0);
        clearGrassPlatform(level, treePos);
        BlockPos oreCenter = origin.add(18, 2, 0);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    level.setBlockState(oreCenter.add(dx, dy, dz), Blocks.STONE.getDefaultState(), Block.NOTIFY_ALL);
                }
            }
        }
        //? if <1.21.2 {
        var featReg = level.getRegistryManager().get(RegistryKeys.CONFIGURED_FEATURE);
        var treeOpt = featReg.getEntry(RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, id("rubber_tree")));
        check(treeOpt.isPresent(), "missing configured_feature ic2port:rubber_tree");
        boolean placedTree = treeOpt.get().value().generate(level, level.getChunkManager().getChunkGenerator(), level.getRandom(), treePos);
        var oreOpt = featReg.getEntry(RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, id("tin_ore")));
        check(oreOpt.isPresent(), "missing configured_feature ic2port:tin_ore");
        oreOpt.get().value().generate(level, level.getChunkManager().getChunkGenerator(), level.getRandom(), oreCenter);
        //? } else {
        /*var featReg = level.getRegistryManager().getOrThrow(RegistryKeys.CONFIGURED_FEATURE);
        var treeOpt = featReg.getOptional(RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, id("rubber_tree")));
        check(treeOpt.isPresent(), "missing configured_feature ic2port:rubber_tree");
        boolean placedTree = treeOpt.get().value().generate(level, level.getChunkManager().getChunkGenerator(), level.getRandom(), treePos);
        var oreOpt = featReg.getOptional(RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, id("tin_ore")));
        check(oreOpt.isPresent(), "missing configured_feature ic2port:tin_ore");
        oreOpt.get().value().generate(level, level.getChunkManager().getChunkGenerator(), level.getRandom(), oreCenter);*///? }
        check(placedTree, "JSON-deserialized ic2port:rubber_tree failed to place");
        Block placedBlk = level.getBlockState(treePos).getBlock();
        check(placedBlk == plainLog || placedBlk == wetLog,
                "expected rubber_log at JSON rubber_tree pos, got " + Registries.BLOCK.getId(placedBlk));

        // Fuel121 live lookup checks (IC2 custom fuels + vanilla coal)
        check(Integer.valueOf(3200).equals(com.ic2port.fabric.v121.util.Fuel121.get(ModItems1201.byId("coke"))),
                "Fuel121 coke burn time mismatch");
        check(Integer.valueOf(350).equals(com.ic2port.fabric.v121.util.Fuel121.get(ModItems1201.byId("scrap"))),
                "Fuel121 scrap burn time mismatch");
        check(Integer.valueOf(1600).equals(com.ic2port.fabric.v121.util.Fuel121.get(ModItems1201.byId("coal_ball"))),
                "Fuel121 coal_ball burn time mismatch");
        check(Integer.valueOf(1600).equals(com.ic2port.fabric.v121.util.Fuel121.get(Items.COAL)),
                "Fuel121 vanilla coal burn time mismatch");

        // IC2 Fluid placement, bucket placeFluid, and FluidCellItem1201 round-trip
        Fluid uuFluid = Registries.FLUID.get(id("uu_matter"));
        Fluid coolantFluid = Registries.FLUID.get(id("coolant"));
        BlockPos basin1 = origin.add(6, 0, -4);
        BlockPos basin2 = origin.add(8, 0, -4);
        BlockPos basin3 = origin.add(10, 0, -4);
        for (BlockPos bp : new BlockPos[]{basin1, basin2, basin3}) {
            level.setBlockState(bp.down(), Blocks.STONE.getDefaultState(), Block.NOTIFY_ALL);
            level.setBlockState(bp, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        }
        level.setBlockState(basin1, uuFluid.getDefaultState().getBlockState(), Block.NOTIFY_ALL);
        check(level.getFluidState(basin1).isStill(), "placed uu_matter fluid should be still source");
        level.setBlockState(basin2, coolantFluid.getDefaultState().getBlockState(), Block.NOTIFY_ALL);
        check(level.getFluidState(basin2).isStill(), "placed coolant fluid should be still source");
        Item uuBucket = ModFluids1201.BUCKETS.get("uu_matter");
        check(uuBucket instanceof net.minecraft.item.FluidModificationItem,
                "uu_matter bucket must be FluidModificationItem");
        boolean placed = ((net.minecraft.item.FluidModificationItem) uuBucket)
                .placeFluid(null, level, basin3, null);
        check(placed && level.getFluidState(basin3).isStill(),
                "uu_matter bucket placeFluid failed to place still fluid");
        ItemStack uuCell = FluidCellItem1201.filledCell(FluidVariant.of(uuFluid));
        check(!uuCell.isEmpty() && FluidCellItem1201.fluid(uuCell).equals(FluidVariant.of(uuFluid)),
                "FluidCellItem1201.filledCell round-trip failed for uu_matter");

        // Regression checks: Boat drops/picks, Chainsaw/ElectricHoe non-damageable, Bronze/Armor repair tags
        var cBoat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, level);
        cBoat.setBoatKind(Ic2BoatEntity1201.KIND_CARBON);
        check(cBoat.getPickBlockStack().isOf(ModItems1201.byId("carbon_boat")),
                "carbon boat pick/drop mismatch: " + cBoat.getPickBlockStack());
        var eBoat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, level);
        eBoat.setBoatKind(Ic2BoatEntity1201.KIND_ELECTRIC);
        check(eBoat.getPickBlockStack().isOf(ModItems1201.byId("electric_boat")),
                "electric boat pick/drop mismatch: " + eBoat.getPickBlockStack());

        ItemStack cs = new ItemStack(ModItems1201.byId("chainsaw"));
        ItemStack ics = new ItemStack(ModItems1201.byId("iridium_chainsaw"));
        ItemStack ehoe = new ItemStack(ModItems1201.byId("electric_hoe"));
        check(!cs.isDamageable() && !ics.isDamageable() && !ehoe.isDamageable(),
                "electric tools must not have vanilla durability");
        var csModsEmpty = cs.get(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS);
        double csDmgEmpty = csModsEmpty == null ? 0.0 : csModsEmpty.modifiers().stream()
                .filter(e -> e.attribute().getIdAsString().endsWith("attack_damage"))
                .mapToDouble(e -> e.modifier().value()).sum();
        check(csDmgEmpty == 0.0, "uncharged chainsaw attack damage should be 0.0, got " + csDmgEmpty);
        com.ic2port.fabric.v121.item.ChainsawItem1201.setCharge(cs, 10_000L);
        var csModsFull = cs.get(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS);
        double csDmgFull = csModsFull == null ? 0.0 : csModsFull.modifiers().stream()
                .filter(e -> e.attribute().getIdAsString().endsWith("attack_damage"))
                .mapToDouble(e -> e.modifier().value()).sum();
        check(csDmgFull >= 9.0, "charged chainsaw attack damage should be >= 9.0, got " + csDmgFull);

        //? if >=1.21.2 {
        /*ItemStack bronzeIngot = new ItemStack(ModItems1201.byId("bronze_ingot"));
        ItemStack ironIngot = new ItemStack(Items.IRON_INGOT);
        ItemStack rubberItem = new ItemStack(ModItems1201.byId("rubber"));
        var pickRep = new ItemStack(ModItems1201.byId("bronze_pickaxe"))
                .get(net.minecraft.component.DataComponentTypes.REPAIRABLE);
        var helmRep = new ItemStack(ModItems1201.byId("bronze_helmet"))
                .get(net.minecraft.component.DataComponentTypes.REPAIRABLE);
        var hazRep = new ItemStack(ModItems1201.byId("hazmat_chestplate"))
                .get(net.minecraft.component.DataComponentTypes.REPAIRABLE);
        check(pickRep != null && pickRep.matches(bronzeIngot) && !pickRep.matches(ironIngot),
                "bronze_pickaxe repair tag must accept bronze_ingot and reject iron_ingot");
        check(helmRep != null && helmRep.matches(bronzeIngot) && !helmRep.matches(ironIngot),
                "bronze_helmet repair tag must accept bronze_ingot and reject iron_ingot");
        check(hazRep != null && hazRep.matches(rubberItem) && !hazRep.matches(ironIngot),
                "hazmat_chestplate repair tag must accept rubber and reject iron_ingot");*///? }
        verifyDropAndInteractionIntegrity(level, origin);
        LOGGER.info("ic2port client selftest: live worldgen, Fuel121, fluid & drop-integrity checks OK");
    }

    private static void verifyDropAndInteractionIntegrity(ServerWorld level, BlockPos origin) {
        var players = level.getServer().getPlayerManager().getPlayerList();
        check(!players.isEmpty(), "expected server player for drop integrity checks");
        var player = players.get(0);
        BlockPos base = origin.add(10, 8, 10);
        var box = new net.minecraft.util.math.Box(base).expand(6.0);
        java.lang.Runnable clearDrops = () -> {
            for (var e : level.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, box, x -> true)) {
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
            BlockPos p = base.add(i * 2 - 4, 0, 0);
            Block blk = Registries.BLOCK.get(id(blockId));
            ItemStack payload = new ItemStack(Registries.ITEM.get(Identifier.of(itemId)), 1);
            check(blk != Blocks.AIR && !payload.isEmpty(), "missing drop test block/item: " + blockId + "/" + itemId);
            clearDrops.run();
            level.setBlockState(p, blk.getDefaultState(), Block.NOTIFY_ALL);
            var be = level.getBlockEntity(p);
            check(be instanceof net.minecraft.inventory.Inventory, "expected Inventory BE for " + blockId + ", got " + be);
            ((net.minecraft.inventory.Inventory) be).setStack(0, payload.copy());
            level.breakBlock(p, false);
            int dropped = 0;
            for (var e : level.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, box, x -> true)) {
                if (e.getStack().isOf(payload.getItem())) dropped += e.getStack().getCount();
            }
            clearDrops.run();
            check(dropped == 1, "break drop count mismatch for " + blockId + ": expected 1 " + itemId + ", got " + dropped);
        }

        // 2. No reactor chamber / access hatch proxy container spill/dupe
        BlockPos rp = base.add(0, 0, 2);
        var fuelItem = ModItems1201.byId("uranium_fuel_rod");
        clearDrops.run();
        level.setBlockState(rp, Registries.BLOCK.get(id("nuclear_reactor")).getDefaultState(), Block.NOTIFY_ALL);
        level.setBlockState(rp.east(), Registries.BLOCK.get(id("reactor_chamber")).getDefaultState(), Block.NOTIFY_ALL);
        level.setBlockState(rp.west(), Registries.BLOCK.get(id("reactor_access_hatch")).getDefaultState(), Block.NOTIFY_ALL);
        var rbe = (net.minecraft.inventory.Inventory) level.getBlockEntity(rp);
        rbe.setStack(0, new ItemStack(fuelItem, 1));
        level.breakBlock(rp.east(), false);
        level.breakBlock(rp.west(), false);
        int leakedRods = 0;
        for (var e : level.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, box, x -> true)) {
            if (e.getStack().isOf(fuelItem)) leakedRods += e.getStack().getCount();
        }
        check(leakedRods == 0, "breaking reactor chamber/hatch leaked " + leakedRods + " fuel rod(s)");
        check(rbe.getStack(0).isOf(fuelItem), "breaking reactor chamber/hatch emptied core reactor slot 0");
        rbe.clear();
        level.breakBlock(rp, false);
        clearDrops.run();

        // 3. No sorting_machine ghost-filter drop
        BlockPos sp = base.add(2, 0, 2);
        clearDrops.run();
        level.setBlockState(sp, Registries.BLOCK.get(id("sorting_machine")).getDefaultState(), Block.NOTIFY_ALL);
        var sbe = (net.minecraft.inventory.Inventory) level.getBlockEntity(sp);
        sbe.setStack(0, new ItemStack(Items.COPPER_INGOT, 1));
        sbe.setStack(18, new ItemStack(Items.DIAMOND, 1));
        level.breakBlock(sp, false);
        int copperDropped = 0;
        int diamondDropped = 0;
        for (var e : level.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, box, x -> true)) {
            if (e.getStack().isOf(Items.COPPER_INGOT)) copperDropped += e.getStack().getCount();
            if (e.getStack().isOf(Items.DIAMOND)) diamondDropped += e.getStack().getCount();
        }
        clearDrops.run();
        check(copperDropped == 1 && diamondDropped == 0,
                "sorting_machine break mismatch: copper=" + copperDropped + ", diamond=" + diamondDropped);

        // 4. No wrench-dismantle double drop on macerator
        BlockPos mp = base.add(-2, 0, 2);
        Block macBlk = Registries.BLOCK.get(id("macerator"));
        clearDrops.run();
        level.setBlockState(mp, macBlk.getDefaultState(), Block.NOTIFY_ALL);
        ((net.minecraft.inventory.Inventory) level.getBlockEntity(mp)).setStack(0, new ItemStack(Items.RAW_IRON, 1));
        boolean prevShift = player.isSneaking();
        try {
            player.setSneaking(true);
            com.ic2port.fabric.v121.item.WrenchItem1201.wrench(
                    level, mp, player, new ItemStack(ModItems1201.byId("wrench")), net.minecraft.util.math.Direction.UP);
        } finally {
            player.setSneaking(prevShift);
        }
        int rawDropped = 0;
        int macDropped = 0;
        for (var e : level.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, box, x -> true)) {
            if (e.getStack().isOf(Items.RAW_IRON)) rawDropped += e.getStack().getCount();
            if (e.getStack().isOf(macBlk.asItem())) macDropped += e.getStack().getCount();
        }
        clearDrops.run();
        check(rawDropped == 1 && macDropped == 1,
                "wrench dismantle macerator mismatch: raw_iron=" + rawDropped + ", macerator=" + macDropped);

        // 5. FrequencyTransmitterItem1201 clears selected/dimension after linking two teleporters
        BlockPos t1 = base.add(-4, 0, 2);
        BlockPos t2 = base.add(-4, 0, 4);
        Block tpBlk = Registries.BLOCK.get(id("teleporter"));
        level.setBlockState(t1, tpBlk.getDefaultState(), Block.NOTIFY_ALL);
        level.setBlockState(t2, tpBlk.getDefaultState(), Block.NOTIFY_ALL);
        ItemStack tx = new ItemStack(ModItems1201.byId("frequency_transmitter"));
        ItemStack prevMain = player.getMainHandStack();
        try {
            player.setSneaking(false);
            player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, tx);
            var h1 = new net.minecraft.util.hit.BlockHitResult(net.minecraft.util.math.Vec3d.ofCenter(t1), net.minecraft.util.math.Direction.UP, t1, false);
            var h2 = new net.minecraft.util.hit.BlockHitResult(net.minecraft.util.math.Vec3d.ofCenter(t2), net.minecraft.util.math.Direction.UP, t2, false);
            tx.getItem().useOnBlock(new net.minecraft.item.ItemUsageContext(player, net.minecraft.util.Hand.MAIN_HAND, h1));
            var nbtMid = com.ic2port.fabric.v121.util.ItemNbt1206.get(tx);
            check(nbtMid != null && nbtMid.contains("selected"), "frequency_transmitter must store selected on first click");
            tx.getItem().useOnBlock(new net.minecraft.item.ItemUsageContext(player, net.minecraft.util.Hand.MAIN_HAND, h2));
            var tp1 = (com.ic2port.fabric.v121.special.SpecialMachineBlockEntity1201) level.getBlockEntity(t1);
            var tp2 = (com.ic2port.fabric.v121.special.SpecialMachineBlockEntity1201) level.getBlockEntity(t2);
            check(t2.equals(tp1.target()) && t1.equals(tp2.target()), "teleporters were not reciprocally linked");
            var nbtAfter = com.ic2port.fabric.v121.util.ItemNbt1206.get(tx);
            check(nbtAfter == null || (!nbtAfter.contains("selected") && !nbtAfter.contains("dimension")),
                    "frequency_transmitter must clear selected/dimension after linking: " + nbtAfter);
        } finally {
            player.setSneaking(prevShift);
            player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, prevMain);
            level.breakBlock(t1, false);
            level.breakBlock(t2, false);
            clearDrops.run();
        }

        // 6. Electric/diagnostic items must not carry negative durability / MAX_DAMAGE
        String[] noDmgIds = {
                "mining_drill", "diamond_drill", "iridium_drill",
                "mining_laser", "cropnalyzer", "wind_meter", "thermometer"
        };
        for (String idStr : noDmgIds) {
            ItemStack st = new ItemStack(ModItems1201.byId(idStr));
            check(!st.isDamageable() && st.get(net.minecraft.component.DataComponentTypes.MAX_DAMAGE) == null,
                    "item must not have MAX_DAMAGE/durability: " + idStr);
        }
    }

    private static void clearGrassPlatform(ServerWorld level, BlockPos center) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                level.setBlockState(center.add(dx, -1, dz), Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
                for (int dy = 0; dy <= 12; dy++) {
                    level.setBlockState(center.add(dx, dy, dz), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                }
            }
        }
    }

    private static void tickLiveNetworkAndWorldgen(MinecraftClient client) {
        if (worldgenErr != null) throw new IllegalStateException("worldgen failed: " + worldgenErr);
        if (netErr != null) throw new IllegalStateException("net round-trip failed: " + netErr);
        MinecraftServer server = client.getServer();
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
                    ServerWorld lvl = server.getOverworld();
                    if (!(lvl.getBlockEntity(mfePos) instanceof StorageBlockEntity1201 storage)) {
                        netErr = "missing StorageBlockEntity1201 at " + mfePos;
                        return;
                    }
                    for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                        sp.openHandledScreen(new net.minecraft.screen.SimpleNamedScreenHandlerFactory(
                                (syncId, inventory, ignored) -> new StorageScreenHandler1201(
                                        syncId, inventory, storage, storage.properties(),
                                        ScreenHandlerContext.create(lvl, mfePos),
                                        storage.spec().capacity(), false),
                                Text.translatable("block.ic2port.mfe")));
                    }
                });
            }
            case 1 -> {
                if (client.currentScreen instanceof MachineStatusScreen1201) {
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, 1, 0);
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
                    ServerWorld lvl = server.getOverworld();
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
                    for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                        sp.openHandledScreen(new net.minecraft.screen.SimpleNamedScreenHandlerFactory(
                                (syncId, inventory, ignored) -> new TransformerScreenHandler1201(
                                        syncId, inventory, xf.properties(),
                                        ScreenHandlerContext.create(lvl, xfPos),
                                        xf, xf.spec()),
                                Text.translatable("block.ic2port.mv_transformer")));
                    }
                });
            }
            case 3 -> {
                if (mfeCheckOk && client.currentScreen instanceof TransformerScreen1201) {
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, 1, 1);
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
                    ServerWorld lvl = server.getOverworld();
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
                    for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                        ItemStack hs = sp.getInventory().getStack(3);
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
                        sp.getInventory().setStack(3, ItemStack.EMPTY);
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

    private static List<ScreenCase> buildScreens(MinecraftClient client) {
        var inv = client.player.getInventory();
        List<ScreenCase> out = new ArrayList<>();
        int waterId = Registries.FLUID.getRawId(Fluids.WATER);
        int lavaId = Registries.FLUID.getRawId(Fluids.LAVA);
        int uuId = Registries.FLUID.getRawId(Registries.FLUID.get(id("uu_matter")));
        int coolantId = Registries.FLUID.getRawId(Registries.FLUID.get(id("coolant")));

        for (String mid : new String[]{
                "macerator", "compressor", "extractor", "ore_washer",
                "thermal_centrifuge", "metal_former", "canner", "electrolyzer",
                "fermenter", "induction_furnace"
        }) {
            var props = new ArrayPropertyDelegate(17);
            props.set(0, 1200);
            props.set(1, 75);
            props.set(2, 150);
            props.set(4, 3500);
            props.set(6, 4000);
            props.set(7, 2000);
            props.set(12, 5000);
            props.set(13, "fermenter".equals(mid) ? coolantId : waterId);
            props.set(14, "electrolyzer".equals(mid) ? coolantId : uuId);
            var handler = new OreProcessorScreenHandler1201(
                    0, inv, new SimpleInventory(12), props, mid);
            out.add(new ScreenCase("machine_" + mid, new OreProcessorScreen1201<>(
                    handler, inv, Text.translatable("block.ic2port." + mid))));
        }
        var storageProps = new ArrayPropertyDelegate(10);
        writeEnergy(storageProps, 0, 1_234_567L);
        writeEnergy(storageProps, 4, 4_000_000L);
        out.add(new ScreenCase("storage_mfe", new MachineStatusScreen1201(
                new StorageScreenHandler1201(0, inv, storageProps, ScreenHandlerContext.EMPTY, 4_000_000L),
                inv, Text.translatable("block.ic2port.mfe"))));
        for (String gid : new String[]{"generator", "geothermal_generator", "solar_generator", "wind_kinetic_generator", "creative_generator"}) {
            var gp = new ArrayPropertyDelegate(22);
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
            var gh = new GeneratorScreenHandler1201(0, inv, new SimpleInventory(3), gp, ScreenHandlerContext.EMPTY, gid);
            out.add(new ScreenCase("gen_" + gid, new GeneratorStatusScreen1201(
                    gh, inv, Text.translatable("block.ic2port." + gid))));
        }
        out.add(new ScreenCase("reactor", new ReactorScreen1201(
                new ReactorScreenHandler1201(0, inv), inv,
                Text.translatable("block.ic2port.nuclear_reactor"))));
        var mfProps = new ArrayPropertyDelegate(12);
        mfProps.set(0, 50000);
        mfProps.set(2, 40);
        mfProps.set(3, 100);
        mfProps.set(4, 250);
        mfProps.set(6, 0);
        out.add(new ScreenCase("matter_mass_fabricator", new MatterScreen1201(
                new MatterScreenHandler1201(0, inv, new SimpleInventory(7), mfProps, 0), inv,
                Text.translatable("block.ic2port.mass_fabricator"))));
        var repProps = new ArrayPropertyDelegate(12);
        repProps.set(0, 50000);
        repProps.set(2, 60);
        repProps.set(3, 100);
        repProps.set(4, 500);
        repProps.set(6, 2);
        out.add(new ScreenCase("matter_replicator", new MatterScreen1201(
                new MatterScreenHandler1201(0, inv, new SimpleInventory(7), repProps, 2), inv,
                Text.translatable("block.ic2port.replicator"))));
        out.add(new ScreenCase("miner", new MinerScreen1201(
                new MinerScreenHandler1201(0, inv, false), inv,
                Text.translatable("block.ic2port.miner"))));
        var pumpProps = new ArrayPropertyDelegate(8);
        pumpProps.set(0, 400);
        pumpProps.set(1, 5000);
        pumpProps.set(2, 8000);
        pumpProps.set(6, 1);
        pumpProps.set(7, waterId);
        out.add(new ScreenCase("pump", new PumpScreen1201(
                new PumpScreenHandler1201(0, inv, new SimpleInventory(PumpScreenHandler1201.SLOTS), pumpProps), inv,
                Text.translatable("block.ic2port.pump"))));
        out.add(new ScreenCase("crop_harvester", new CropMachineScreen1201(
                new CropMachineScreenHandler1201(0, inv, false), inv,
                Text.translatable("block.ic2port.crop_harvester"))));
        out.add(new ScreenCase("pattern_storage", new PatternStorageScreen1201(
                new PatternStorageScreenHandler1201(0, inv), inv,
                Text.translatable("block.ic2port.pattern_storage"))));
        out.add(new ScreenCase("logistics", new LogisticsScreen1201(
                new LogisticsScreenHandler1201(0, inv, "item_buffer"), inv,
                Text.translatable("block.ic2port.item_buffer"))));
        out.add(new ScreenCase("workbench", new IndustrialWorkbenchScreen1201(
                new IndustrialWorkbenchScreenHandler1201(0, inv), inv,
                Text.translatable("block.ic2port.industrial_workbench"))));
        out.add(new ScreenCase("cropnalyzer", new CropnalyzerScreen1201(
                new CropnalyzerScreenHandler1201(0, inv), inv,
                Text.translatable("item.ic2port.cropnalyzer"))));
        out.add(new ScreenCase("lathe", new LatheScreen1201(
                new LatheScreenHandler1201(0, inv), inv,
                Text.translatable("block.ic2port.lathe"))));
        out.add(new ScreenCase("containment_box", new ContainmentBoxScreen1201(
                new ContainmentBoxScreenHandler1201(0, inv), inv,
                Text.translatable("item.ic2port.containment_box"))));
        out.add(new ScreenCase("nuke", new NukeScreen1201(
                new NukeScreenHandler1201(0, inv), inv,
                Text.translatable("block.ic2port.nuke"))));
        out.add(new ScreenCase("storage_box", new StorageBoxScreen1201(
                new StorageBoxScreenHandler1201(0, inv), inv,
                Text.translatable("block.ic2port.wooden_storage_box"))));
        out.add(new ScreenCase("transformer", new TransformerScreen1201(
                new TransformerScreenHandler1201(0, inv), inv,
                Text.translatable("block.ic2port.mv_transformer"))));
        out.add(new ScreenCase("rci", new CondensatorInjectorScreen1201(
                new CondensatorInjectorScreenHandler1201(0, inv), inv,
                Text.translatable("block.ic2port.rci_lzh"))));
        out.add(new ScreenCase("special_safe", new SpecialScreen1201(
                new SpecialScreenHandler1201(0, inv, 0), inv,
                Text.translatable("block.ic2port.personal_safe"))));
        out.add(new ScreenCase("guide_book", new GuideBookScreen1201()));
        out.add(new ScreenCase("config", new Ic2ConfigScreen1201(null)));
        return out;
    }

    private static void writeEnergy(ArrayPropertyDelegate props, int offset, long value) {
        for (int w = 0; w < 4; w++) {
            props.set(offset + w, (int) ((value >>> (w * 16)) & 0xffffL));
        }
    }
}
