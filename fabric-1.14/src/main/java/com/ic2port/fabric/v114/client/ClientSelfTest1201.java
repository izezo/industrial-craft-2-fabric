package com.ic2port.fabric.v114.client;

import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.fabric.v114.CreativeTabFilter1201;
import com.ic2port.fabric.v114.Ic2PortFabric1201;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.ModSounds1201;
import com.ic2port.fabric.v114.energy.CableBlock1201;
import com.ic2port.fabric.v114.fluid.TankBlockEntity1201;
import com.ic2port.fabric.v114.item.ChargeableItem1201;
import com.ic2port.fabric.v114.item.ElectricArmorItem1201;
import com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v114.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v114.screen.*;
import com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201;
import com.ic2port.fabric.v114.special.SpecialScreen1201;
import com.ic2port.fabric.v114.special.SpecialScreenHandler1201;
import com.mojang.blaze3d.platform.GlStateManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import com.ic2port.fabric.v114.util.Draw119;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.AbstractButtonWidget;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.BoatEntityModel;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.texture.MissingSprite;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.ScreenshotUtils;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.container.ArrayPropertyDelegate;
import net.minecraft.container.PlayerContainer;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.Container;
import net.minecraft.container.BlockContext;
import net.minecraft.container.Slot;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.opengl.GL11;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.fabric.v114.crop.CropBlock1201;
import com.ic2port.fabric.v114.fluid.Ic2FluidType1201;
import com.ic2port.fabric.v114.fluid.ModFluids1201;
import com.ic2port.fabric.v114.item.FluidCellItem1201;
import com.ic2port.fabric.v114.item.NanoSaberItem1201;
import com.ic2port.fabric.v114.special.NukeBlockEntity1201;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
import net.minecraft.fluid.Fluid;
import net.minecraft.util.math.Direction;
import java.util.Locale;

/**
 * Automated live-client verification executed inside real Minecraft 1.20.1 via -Pic2portClientSelfTest=true.
 * Verifies baked block/item models, fluid sprites, armor/GUI textures, sounds, translations,
 * renders populated PNG screenshots across all 19 HandledScreens & variants in both EN and RU locales,
 * bounds/overlap-checks slots and buttons, and smoke-tests 3D BlockEntityRenderers.
 */
public final class ClientSelfTest1201 {
    private static final Logger LOGGER = LogManager.getLogger(Ic2PortFabric1201.MOD_ID);
    private static final int LOGICAL_W = 450;
    private static final int LOGICAL_H = 320;
    private static final int FB_W = 900;
    private static final int FB_H = 640;
    private static boolean completed;

    private static final class ScreenCase {
    private final String id;
    private final ContainerScreen<?> screen;
    private final int w;
    private final int h;
    private final int hoverRelX;
    private final int hoverRelY;
    private ScreenCase(String id, ContainerScreen<?> screen, int w, int h, int hoverRelX, int hoverRelY) {
        this.id = id;
        this.screen = screen;
        this.w = w;
        this.h = h;
        this.hoverRelX = hoverRelX;
        this.hoverRelY = hoverRelY;
    }
    public String id() { return this.id; }
    public ContainerScreen<?> screen() { return this.screen; }
    public int w() { return this.w; }
    public int h() { return this.h; }
    public int hoverRelX() { return this.hoverRelX; }
    public int hoverRelY() { return this.hoverRelY; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ScreenCase)) return false;
        ScreenCase that = (ScreenCase) o;
        return java.util.Objects.equals(this.id, that.id) && java.util.Objects.equals(this.screen, that.screen) && java.util.Objects.equals(this.w, that.w) && java.util.Objects.equals(this.h, that.h) && java.util.Objects.equals(this.hoverRelX, that.hoverRelX) && java.util.Objects.equals(this.hoverRelY, that.hoverRelY);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.id, this.screen, this.w, this.h, this.hoverRelX, this.hoverRelY); }
    @Override public String toString() { return "ScreenCase[id=" + this.id + ", screen=" + this.screen + ", w=" + this.w + ", h=" + this.h + ", hoverRelX=" + this.hoverRelX + ", hoverRelY=" + this.hoverRelY + "]"; }
}

    private ClientSelfTest1201() { }

    public static void install() {
        if (!Boolean.parseBoolean(System.getProperty("ic2port.clientselftest", "false"))) return;
        ClientTickEvents.END_CLIENT_TICK.register(ClientSelfTest1201::onClientTick);
    }

    private static void onClientTick(MinecraftClient client) {
        if (completed || client.getOverlay() != null) return;
        completed = true;
        String resultPath = System.getProperty("ic2port.clientselftest.result", "result.txt");
        try {
            runAll(client);
            com.ic2port.fabric.v114.util.Col116.writeString(java.nio.file.Paths.get(resultPath), "PASS\n");
            LOGGER.info("ic2port client selftest: ALL CHECKS PASS");
        } catch (Throwable t) {
            LOGGER.error("ic2port client selftest: FAIL", t);
            try {
                com.ic2port.fabric.v114.util.Col116.writeString(java.nio.file.Paths.get(resultPath), "FAIL: " + t.getMessage() + "\n");
            } catch (Exception e) {
                LOGGER.warn("ic2port client selftest: failed to write result file {}", resultPath, e);
            }
        } finally {
            client.scheduleStop();
        }
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new IllegalStateException(msg);
    }

    private static ItemStack item(String id, int count) {
        Item it = ModItems1201.byId(id);
        if (it == null) {
            Item reg = Reg119.ITEM.get(new Identifier(Ic2PortFabric1201.MOD_ID, id));
            if (reg != Items.AIR) it = reg;
        }
        return it == null ? ItemStack.EMPTY : new ItemStack(it, count);
    }

    private static void writeEnergy(ArrayPropertyDelegate props, int offset, long value) {
        for (int w = 0; w < 4; w++) {
            props.set(offset + w, (int) ((value >>> (w * 16)) & 0xffffL));
        }
    }

    private static ItemStack chargedItem(String id, long eu) {
        ItemStack st = item(id, 1);
        if (!st.isEmpty()) ChargeableItem1201.insert(st, eu);
        return st;
    }

    private static void runAll(MinecraftClient client) throws Exception {
        // 1. Baked models for all registered ic2port block states and items
        net.minecraft.client.render.block.BlockModels blockModels = client.getBakedModelManager().getBlockModels();
        net.minecraft.client.render.item.ItemRenderer itemRenderer = client.getItemRenderer();
        net.minecraft.client.render.model.BakedModel missingModel = client.getBakedModelManager().getMissingModel();
        int checkedBlocks = 0;
        for (Block block : ModBlocks1201.ALL_BLOCKS) {
            for (BlockState st : block.getStateManager().getStates()) {
                BakedModel bm = blockModels.getModel(st);
                check(bm != null && bm != missingModel,
                        "missing block baked model for " + Reg119.BLOCK.getId(block) + " " + st);
                checkedBlocks++;
            }
        }
        int checkedItems = 0;
        for (Item item : ModItems1201.ALL_ITEMS) {
            BakedModel im = itemRenderer.getHeldItemModel(new ItemStack(item), null, null);
            check(im != null && im != missingModel,
                    "missing item baked model for " + Reg119.ITEM.getId(item));
            checkedItems++;
        }
        LOGGER.info("ic2port client selftest: verified {} blockstates and {} item models", checkedBlocks, checkedItems);

        // 2. Stitched fluid sprites in BLOCK_ATLAS_TEXTURE
        java.util.function.Function<net.minecraft.util.Identifier, net.minecraft.client.texture.Sprite> atlas = client.getSpriteAtlas()::getSprite;
        Identifier missingSpriteId = MissingSprite.getMissingSpriteId();
        List<String> stillFluids = com.ic2port.fabric.v114.util.Col116.listOf(
                "air", "biogas", "biomass", "construction_foam", "coolant", "creosote",
                "distilled_water", "heavy_water", "hot_coolant", "hot_water", "hydrogen",
                "milk", "oxygen", "pahoehoe_lava", "steam", "superheated_steam", "uu_matter", "weed_ex");
        for (String name : stillFluids) {
            Sprite s = atlas.apply(new Identifier(Ic2PortFabric1201.MOD_ID, "block/fluid/" + name + "_still"));
            check(s != null && !s.getId().equals(missingSpriteId),
                    "missing stitched still fluid sprite: " + name);
        }
        List<String> flowFluids = com.ic2port.fabric.v114.util.Col116.listOf(
                "biomass", "construction_foam", "coolant", "creosote",
                "distilled_water", "heavy_water", "hot_coolant", "hot_water", "milk", "uu_matter");
        for (String name : flowFluids) {
            Sprite s = atlas.apply(new Identifier(Ic2PortFabric1201.MOD_ID, "block/fluid/" + name + "_flow"));
            check(s != null && !s.getId().equals(missingSpriteId),
                    "missing stitched flowing fluid sprite: " + name);
        }
        LOGGER.info("ic2port client selftest: verified 18 still + 10 flow stitched fluid sprites");

        // 3. Armor, GUI, overlay, rotor, and entity textures
        net.minecraft.resource.ResourceManager rm = client.getResourceManager();
        String[] armorMats = {"bronze", "composite", "hazmat", "rubber", "batpack", "advbatpack",
                "lappack", "energypack", "jetpack", "solar", "nightvision", "nano", "quantum"};
        for (String mat : armorMats) {
            for (int layer = 1; layer <= 2; layer++) {
                Identifier id = new Identifier(Ic2PortFabric1201.MOD_ID, "textures/models/armor/" + mat + "_layer_" + layer + ".png");
                //? if >=1.19 {
                /*check(rm.getResource(id).isPresent(), "missing armor texture in client RM: " + id);
                *///?} else {
                check(rm.containsResource(id), "missing armor texture in client RM: " + id);
                //?}
            }
        }
        for (String gui : new String[]{"guinuclearreactor.png", "guinuclearreactorfluid.png", "guicropnalyzer.png",
                "common.png", "guilathe.png", "guichargepadblock.png", "guicontainmentbox.png", "guinuke.png",
                "guitransfomer.png", "overlay/blast_furnace.png", "overlay/canner_arrow.png",
                "overlay/induction_furnace_input.png", "overlay/induction_furnace_output.png",
                "overlay/pump_arrow.png", "overlay/solar_sun.png"}) {
            Identifier id = OriginalGui1201.texture(gui);
            //? if >=1.19 {
            /*check(rm.getResource(id).isPresent(), "missing GUI texture in client RM: " + id);
            *///?} else {
            check(rm.containsResource(id), "missing GUI texture in client RM: " + id);
            //?}
        }
        for (String mat : new String[]{"wood", "iron", "bronze", "steel", "carbon"}) {
            Identifier id = new Identifier(Ic2PortFabric1201.MOD_ID, "textures/entity/rotor/" + mat + "_rotor_model.png");
            //? if >=1.19 {
            /*check(rm.getResource(id).isPresent(), "missing rotor model texture in client RM: " + id);
            *///?} else {
            check(rm.containsResource(id), "missing rotor model texture in client RM: " + id);
            //?}
        }
        for (String ent : new String[]{"beam", "laser", "boat_rubber", "boat_carbon", "boat_electric", "newsafe"}) {
            Identifier id = new Identifier(Ic2PortFabric1201.MOD_ID, "textures/entity/" + ent + ".png");
            //? if >=1.19 {
            /*check(rm.getResource(id).isPresent(), "missing entity texture in client RM: " + id);
            *///?} else {
            check(rm.containsResource(id), "missing entity texture in client RM: " + id);
            //?}
        }

        // 4. All 38 ModSounds1201 resolve in SoundManager
        net.minecraft.client.sound.SoundManager soundMgr = client.getSoundManager();
        for (java.util.Map.Entry<String, net.minecraft.sound.SoundEvent> entry : ModSounds1201.ALL.entrySet()) {
            Identifier sid = Reg119.SOUND_EVENT.getId(entry.getValue());
            check(sid != null && soundMgr.get(sid) != null, "missing WeightedSoundSet in SoundManager: " + sid);
        }

        // 5. Translations resolve
        check(I18n.hasTranslation("category.ic2port") && I18n.hasTranslation("key.ic2port.mode")
                && I18n.hasTranslation("effect.ic2port.radiation") && I18n.hasTranslation("block.ic2port.macerator")
                && I18n.hasTranslation("message.ic2port.wind_meter") && I18n.hasTranslation("hud.ic2port.hover")
                && I18n.hasTranslation("screen.ic2port.transformer_step_up")
                && I18n.hasTranslation("screen.ic2port.tank_contents")
                && I18n.hasTranslation("tooltip.ic2port.single_use_energy"),
                "client i18n keys resolved");
        for (int rsMode = 0; rsMode < 7; rsMode++) {
            check(I18n.hasTranslation("screen.ic2port.redstone_mode." + rsMode)
                            && I18n.hasTranslation("screen.ic2port.redstone_short." + rsMode),
                    "missing redstone mode i18n key #" + rsMode);
        }
        for (int tm = 0; tm < 3; tm++) {
            check(I18n.hasTranslation("screen.ic2port.transformer_mode_full." + tm),
                    "missing transformer full mode i18n key #" + tm);
        }
        checkV011ClientChecks(client);
        checkOptionalCompatPlugins();

        // 6. Smoke-test 3D BlockEntityRenderers & Block RenderLayers/ColorProviders
        smokeTest3DRenderers(client);
        Block rLeaves = Reg119.BLOCK.get(new Identifier("ic2port", "rubber_leaves"));
        check(client.getBlockColorMap().getColor(rLeaves.getDefaultState(), null, null) != -1,
                "rubber_leaves color provider registered");
        check(Reg119.BLOCK.get(new Identifier("ic2port", "rubber_sapling")).getRenderLayer()
                == RenderLayer.CUTOUT,
                "rubber_sapling cutout render layer");
        check(Reg119.BLOCK.get(new Identifier("ic2port", "reinforced_glass")).getRenderLayer()
                == RenderLayer.TRANSLUCENT,
                "reinforced_glass translucent render layer");

        for (Fluid f : ModFluids1201.ALL_FLUIDS.values()) {
            check(f.getDefaultState().getRenderLayer()
                    == RenderLayer.TRANSLUCENT,
                    "fluid translucent render layer: " + Reg119.FLUID.getId(f));
        }
        check(Reg119.BLOCK.get(new Identifier("ic2port", "bronze_tank")).getRenderLayer()
                == RenderLayer.CUTOUT,
                "bronze_tank cutout render layer");
        check(Reg119.BLOCK.get(new Identifier("ic2port", "reinforced_construction_foam")).getRenderLayer()
                == RenderLayer.CUTOUT,
                "reinforced_construction_foam cutout render layer");

        // 7. Capture populated OpenGL screenshots, full item/block contact sheets, active/special states, armor & boats, and screens in BOTH en_us and ru_ru
        //? if >=1.19.4 {
        /*String prevLang = client.getLanguageManager().getLanguage();
        *///?} else {
        net.minecraft.client.resource.language.LanguageDefinition prevLang = client.getLanguageManager().getLanguage();
        //?}
        List<String> layoutWarnings = new ArrayList<>();
        Framebuffer fb = new Framebuffer(FB_W, FB_H, true, MinecraftClient.IS_SYSTEM_MAC);
        Framebuffer sheetFb = new Framebuffer(1280, 800, true, MinecraftClient.IS_SYSTEM_MAC);
        try {
            renderShowcaseGrid(client, fb, java.nio.file.Paths.get("screenshots", "blocks_and_items_showcase.png"));
            int[] itemStats = renderAuditItemSheets(client, sheetFb, layoutWarnings);
            renderItemStatesSheet(client, sheetFb, layoutWarnings);
            int[] blockStats = renderAuditBlockSheets(client, sheetFb, layoutWarnings);
            renderActiveBlockSheet(client, sheetFb, layoutWarnings);
            renderSpecialStatesSheet(client, sheetFb, layoutWarnings);
            renderArmorAndBoatSheet(client, sheetFb, layoutWarnings);
            for (String lang : new String[]{"en_us", "ru_ru"}) {
                //? if >=1.19.4 {
                /*client.getLanguageManager().setLanguage(lang);
                *///?} else {
                client.getLanguageManager().setLanguage(client.getLanguageManager().getLanguage(lang));
                //?}
                client.getLanguageManager().apply(client.getResourceManager());
                if ("ru_ru".equals(lang)) {
                    String macRu = I18n.translate("block.ic2port.macerator");
                    check(!macRu.equals("Macerator") && !macRu.contains("block.ic2port."),
                            "ru_ru reloaded into I18n cleanly (got: " + macRu + ")");
                }
                List<ScreenCase> cases = buildPopulatedScreenCases();
                Path outDir = java.nio.file.Paths.get("screenshots", lang);
                Files.createDirectories(outDir);
                for (ScreenCase sc : cases) {
                    renderVerifyAndSave(client, fb, outDir, sc, lang, layoutWarnings);
                }
                renderVerifyGuideBook(client, fb, outDir, lang, layoutWarnings);
                verifyAllItemTooltips(client, lang, layoutWarnings);
                verifyAllDynamicButtonModes(client, new PlayerInventory(null), lang, layoutWarnings);
                verifyConfigScreenAtLogicalSize(client, fb, lang, layoutWarnings);
                LOGGER.info("ic2port client selftest [{}]: verified and captured {} HandledScreens cleanly", lang, cases.size());
            }
            com.ic2port.fabric.v114.util.Col116.writeString(java.nio.file.Paths.get("screenshots", "layout_warnings.txt"),
                    String.join("\n", layoutWarnings) + (layoutWarnings.isEmpty() ? "" : "\n"));
            String summaryJson = String.format(Locale.ROOT,
                    "{\n  \"creative_items_rendered\": %d,\n  \"item_sheets\": %d,\n  \"visible_blocks_rendered\": %d,\n  \"block_sheets\": %d,\n  \"layout_warnings\": %d\n}\n",
                    itemStats[0], itemStats[1], blockStats[0], blockStats[1], layoutWarnings.size());
            com.ic2port.fabric.v114.util.Col116.writeString(java.nio.file.Paths.get("screenshots", "audit_summary.json"), summaryJson);
            LOGGER.info("ic2port client selftest: audit summary saved (items={}, blocks={}, layoutWarnings={})",
                    itemStats[0], blockStats[0], layoutWarnings.size());
            check(layoutWarnings.isEmpty(), "client selftest layout/visual warnings: " + layoutWarnings);
        } finally {
            client.getLanguageManager().setLanguage(prevLang);
            client.getLanguageManager().apply(client.getResourceManager());
            fb.delete();
            sheetFb.delete();
        }
    }

    private static List<ScreenCase> buildPopulatedScreenCases() {
        net.minecraft.entity.player.PlayerInventory pInv = new PlayerInventory(null);
        pInv.setInvStack(0, new ItemStack(com.ic2port.fabric.v114.ModItems1201.byId("copper_ingot"), 16));
        pInv.setInvStack(1, item("tin_ingot", 16));
        pInv.setInvStack(2, chargedItem("re_battery", 6000L));
        pInv.setInvStack(3, item("overclocker_upgrade", 2));
        pInv.setInvStack(9, item("iron_dust", 8));
        pInv.setInvStack(10, item("rubber", 12));

        List<ScreenCase> list = new ArrayList<>();
        // Processing machine variants (all machines sharing OreProcessorScreen1201)
        list.add(procCase("macerator", pInv, 0, 2600, 120, 200, 0, 0, 0, 0, new ItemStack(com.ic2port.fabric.v114.ModBlocks1201.blockById("copper_ore").asItem(), 8), item("crushed_copper", 16), 56, 36));
        list.add(procCase("compressor", pInv, 1, 3100, 90, 200, 0, 0, 0, 0, item("mixed_metal_ingot", 4), item("advanced_alloy", 2), 80, 35));
        list.add(procCase("extractor", pInv, 2, 2000, 140, 200, 0, 0, 0, 0, item("sticky_resin", 12), item("rubber", 18), 80, 35));
        list.add(procCase("electric_furnace", pInv, 3, 1800, 100, 150, 0, 0, 0, 0, new ItemStack(Items.IRON_ORE, 8), new ItemStack(Items.IRON_INGOT, 8), 80, 35));
        list.add(procCase("recycler", pInv, 4, 1500, 80, 120, 0, 0, 0, 0, new ItemStack(Items.COBBLESTONE, 32), item("scrap", 12), 80, 35));
        list.add(procCase("induction_furnace", pInv, 5, 4200, 75, 100, 4200, 0, 0, 0, new ItemStack(com.ic2port.fabric.v114.ModBlocks1201.blockById("copper_ore").asItem(), 16), new ItemStack(com.ic2port.fabric.v114.ModItems1201.byId("copper_ingot"), 16), 34, 36));
        list.add(procCase("block_cutter", pInv, 6, 2900, 90, 200, 0, 0, 0, 0, new ItemStack(Items.IRON_BLOCK, 2), item("iron_plate", 18), 80, 35));
        list.add(procCase("metal_former", pInv, 7, 2800, 75, 200, 0, 1, 0, 0, new ItemStack(com.ic2port.fabric.v114.ModItems1201.byId("copper_ingot"), 8), item("copper_plate", 6), 56, 36));
        list.add(procCase("canner", pInv, 8, 2400, 110, 200, 0, 2, 2400, 0, item("tin_can", 8), item("filled_tin_can", 4), 16, 30));
        list.add(procCase("solid_canner", pInv, 9, 2100, 95, 200, 0, 1, 0, 0, item("empty_fuel_rod", 4), item("uranium_fuel_rod", 2), 80, 35));
        list.add(procCase("fluid_bottler", pInv, 10, 2300, 105, 200, 0, 0, 3000, 0, item("empty_cell", 8), item("water_cell", 8), 16, 30));
        list.add(procCase("blast_furnace", pInv, 11, 2200, 150, 200, 3800, 0, 0, 0, item("refined_iron_ingot", 4), item("steel_ingot", 2), 56, 36));
        list.add(procCase("coke_kiln", pInv, 12, 1500, 100, 200, 2500, 0, 0, 2500, new ItemStack(Items.COAL, 16), item("coke", 8), 146, 30));
        list.add(procCase("fermenter", pInv, 13, 1900, 130, 200, 0, 0, 2200, 1800, item("bio_chaff", 8), item("fertilizer", 4), 16, 30));
        list.add(procCase("liquid_heat_exchanger", pInv, 14, 2100, 110, 200, 3200, 0, 2800, 2400, item("heat_conductor", 2), item("coolant_cell_10k", 1), 56, 36));
        list.add(procCase("solar_distiller", pInv, 15, 0, 100, 200, 0, 0, 3400, 1600, item("water_cell", 4), item("distilled_water_cell", 4), 146, 30));
        list.add(procCase("condenser", pInv, 16, 2400, 120, 200, 0, 0, 3100, 2900, item("heat_vent", 2), item("distilled_water_cell", 4), 16, 30));
        list.add(procCase("electrolyzer", pInv, 17, 3500, 140, 200, 0, 0, 3200, 2100, item("empty_cell", 8), item("electrolyzed_water_cell", 4), 16, 30));
        list.add(procCase("steam_repressurizer", pInv, 18, 2500, 90, 200, 1600, 0, 3000, 2600, ItemStack.EMPTY, ItemStack.EMPTY, 80, 35));

        // Multi-output machines
        list.add(multiCase("ore_washer", pInv, 3200, 120, 200, 5000, item("crushed_iron", 8), item("purified_iron", 8), item("tiny_iron_dust", 16), item("stone_dust", 8), 16, 30));
        list.add(multiCase("thermal_centrifuge", pInv, 3400, 95, 200, 0, item("purified_uranium", 4), item("uranium_238", 16), item("uranium_235", 4), ItemStack.EMPTY, 56, 36));

        // Energy Storage & Chargepads
        for (String[] storSpec : new String[][]{
                {"batbox", "40000", "32"},
                {"mfe", "4000000", "512"},
                {"mfsu", "40000000", "2048"},
                {"chargepad_batbox", "40000", "32"},
                {"chargepad_mfsu", "40000000", "2048"}
        }) {
            net.minecraft.inventory.BasicInventory sInv = new BasicInventory(6);
            sInv.setInvStack(0, chargedItem("re_battery", 4500L));
            sInv.setInvStack(1, new ItemStack(Items.REDSTONE, 16));
            long cap = Long.parseLong(storSpec[1]);
            net.minecraft.container.ArrayPropertyDelegate sProps = new ArrayPropertyDelegate(10);
            writeEnergy(sProps, 0, cap * 3 / 5);
            writeEnergy(sProps, 4, cap);
            sProps.set(8, 1);
            sProps.set(9, Integer.parseInt(storSpec[2]));
            Text sTitle = com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port." + storSpec[0]);
            list.add(new ScreenCase(storSpec[0], new MachineStatusScreen1201(
                    new StorageScreenHandler1201(3, pInv, sInv, sProps, BlockContext.EMPTY, cap, false),
                    pInv, sTitle), 176, OriginalGui1201.machineHeight(sTitle), 162, 14));
        }

        // Generators (all major families)
        list.add(genCase("generator", pInv, 140, 200, 2800, 0, 0, 25, 0, 0, new ItemStack(Items.COAL, 32), 140, 50));
        list.add(genCase("geothermal_generator", pInv, 80, 100, 3200, 0, 0, 25, 6200, 0, item("lava_cell", 8), 20, 36));
        list.add(genCase("solar_generator", pInv, 100, 100, 1200, 0, 0, 25, 0, 0, ItemStack.EMPTY, 140, 50));
        list.add(genCase("wind_generator", pInv, 60, 100, 1800, 0, 0, 25, 0, 0, ItemStack.EMPTY, 140, 50));
        list.add(genCase("water_generator", pInv, 75, 100, 1600, 0, 0, 25, 0, 0, item("water_cell", 4), 140, 50));
        list.add(genCase("wind_kinetic_generator", pInv, 90, 100, 2000, 0, 180, 25, 0, 0, item("rotor_carbon", 1), 140, 50));
        list.add(genCase("water_kinetic_generator", pInv, 85, 100, 1400, 0, 120, 25, 0, 0, item("rotor_iron", 1), 140, 50));
        list.add(genCase("kinetic_generator", pInv, 90, 100, 2600, 0, 240, 25, 0, 0, ItemStack.EMPTY, 140, 50));
        list.add(genCase("stirling_generator", pInv, 110, 200, 2400, 180, 0, 25, 0, 0, ItemStack.EMPTY, 140, 50));
        list.add(genCase("semifluid_generator", pInv, 120, 200, 3000, 0, 0, 25, 4500, 0, item("biofuel_cell", 4), 20, 36));
        list.add(genCase("rt_generator", pInv, 100, 100, 3500, 0, 0, 25, 0, 0, item("radioisotope_heat_generator_pellet", 4), 140, 50));
        list.add(genCase("solid_heat_generator", pInv, 150, 200, 0, 240, 0, 25, 0, 0, new ItemStack(Items.COAL, 16), 140, 50));
        list.add(genCase("fluid_heat_generator", pInv, 130, 200, 0, 300, 0, 25, 5000, 0, item("lava_cell", 8), 20, 36));
        list.add(genCase("electric_heat_generator", pInv, 100, 100, 2400, 160, 0, 25, 0, 0, item("coil", 4), 140, 50));
        list.add(genCase("steam_kinetic_generator", pInv, 120, 200, 0, 0, 320, 120, 4800, 1200, item("steam_turbine", 1), 20, 36));
        list.add(genCase("electric_kinetic_generator", pInv, 100, 100, 2200, 0, 210, 25, 0, 0, item("electric_motor", 4), 140, 50));
        list.add(genCase("steam_generator", pInv, 100, 200, 0, 100, 0, 340, 5400, 4200, ItemStack.EMPTY, 156, 36));
        list.add(genCase("rt_heat_generator", pInv, 100, 100, 0, 80, 0, 25, 0, 0, item("radioisotope_heat_generator_pellet", 4), 38, 26));
        list.add(genCase("stirling_kinetic_generator", pInv, 100, 100, 0, 80, 160, 25, 1600, 800, ItemStack.EMPTY, 20, 36));
        list.add(genCase("manual_kinetic_generator", pInv, 100, 100, 0, 0, 400, 25, 0, 0, ItemStack.EMPTY, 38, 26));

        // Reactors (EU & Fluid)
        net.minecraft.container.ArrayPropertyDelegate rEuProps = new ArrayPropertyDelegate(9);
        rEuProps.set(0, 4200); rEuProps.set(1, 10000); rEuProps.set(2, 180); rEuProps.set(4, 3); rEuProps.set(6, 240);
        list.add(new ScreenCase("nuclear_reactor_eu", new ReactorScreen1201(
                new ReactorScreenHandler1201(5, pInv, null, rEuProps), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.nuclear_reactor")),
                212, 243, 40, 142));

        net.minecraft.container.ArrayPropertyDelegate rFlProps = new ArrayPropertyDelegate(9);
        rFlProps.set(0, 6800); rFlProps.set(1, 10000); rFlProps.set(4, 6); rFlProps.set(5, 1);
        rFlProps.set(6, 480); rFlProps.set(7, 7200); rFlProps.set(8, 3800);
        list.add(new ScreenCase("nuclear_reactor_fluid", new ReactorScreen1201(
                new ReactorScreenHandler1201(6, pInv, null, rFlProps), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.nuclear_reactor")),
                212, 243, 14, 70));

        // Matter machines
        net.minecraft.inventory.BasicInventory mfInv = new BasicInventory(7);
        mfInv.setInvStack(0, item("scrap", 32));
        net.minecraft.container.ArrayPropertyDelegate mfProps = new ArrayPropertyDelegate(12);
        EnergyProperties1201.write32(mfProps, 0, 1, 640_000L);
        mfProps.set(2, 3200); mfProps.set(3, 5000); mfProps.set(4, 3200);
        EnergyProperties1201.write32(mfProps, 5, 9, 45_000L);
        EnergyProperties1201.write32(mfProps, 7, 8, 1_000_000L);
        list.add(new ScreenCase("mass_fabricator", new MatterScreen1201(
                new MatterScreenHandler1201(7, pInv, mfInv, mfProps), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.mass_fabricator")),
                176, 166, 102, 35));

        net.minecraft.inventory.BasicInventory repInv = new BasicInventory(3);
        repInv.setInvStack(0, item("crystal_memory", 1));
        repInv.setInvStack(1, item("iridium_ore", 4));
        net.minecraft.container.ArrayPropertyDelegate repProps = new ArrayPropertyDelegate(11);
        EnergyProperties1201.write32(repProps, 0, 1, 120_000L);
        repProps.set(2, 11400); repProps.set(3, 20000); repProps.set(4, 2);
        EnergyProperties1201.write32(repProps, 7, 8, 200_000L);
        repProps.set(10, Reg119.ITEM.getRawId(Reg119.ITEM.get(new Identifier("ic2port:iridium_ore"))));
        list.add(new ScreenCase("replicator", new MatterScreen1201(
                new MatterScreenHandler1201(8, pInv, repInv, repProps, 2), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.replicator")),
                176, 184, 38, 46));

        net.minecraft.inventory.BasicInventory scanInv = new BasicInventory(3);
        scanInv.setInvStack(0, item("iridium_ore", 1));
        scanInv.setInvStack(1, item("crystal_memory", 1));
        net.minecraft.container.ArrayPropertyDelegate scanProps = new ArrayPropertyDelegate(11);
        EnergyProperties1201.write32(scanProps, 0, 1, 240_000L);
        scanProps.set(2, 180); scanProps.set(3, 300); scanProps.set(4, 1);
        EnergyProperties1201.write32(scanProps, 7, 8, 512_000L);
        scanProps.set(10, Reg119.ITEM.getRawId(Reg119.ITEM.get(new Identifier("ic2port:iridium_ore"))));
        list.add(new ScreenCase("scanner", new MatterScreen1201(
                new MatterScreenHandler1201(22, pInv, scanInv, scanProps, 1), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.scanner")),
                176, 166, 102, 35));

        // Miner & Advanced Miner
        net.minecraft.inventory.BasicInventory minerInv = new BasicInventory(MinerBlockEntity1201.SIZE);
        minerInv.setInvStack(0, chargedItem("diamond_drill", 10000L));
        minerInv.setInvStack(1, chargedItem("advanced_scanner", 5000L));
        minerInv.setInvStack(2, item("mining_pipe", 32));
        minerInv.setInvStack(4, new ItemStack(Items.IRON_ORE, 12));
        net.minecraft.container.ArrayPropertyDelegate minerProps = new ArrayPropertyDelegate(8);
        EnergyProperties1201.write32(minerProps, 0, 5, 650L);
        minerProps.set(1, 42); minerProps.set(2, 1); minerProps.set(4, 0);
        EnergyProperties1201.write32(minerProps, 6, 7, 800L);
        list.add(new ScreenCase("miner", new MinerScreen1201(
                new MinerScreenHandler1201(9, pInv, minerInv, minerProps, null, false), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.miner")),
                176, 166, 158, 46));

        net.minecraft.inventory.BasicInventory advMinerInv = new BasicInventory(MinerBlockEntity1201.SIZE);
        advMinerInv.setInvStack(0, chargedItem("iridium_drill", 100000L));
        advMinerInv.setInvStack(1, chargedItem("advanced_scanner", 5000L));
        advMinerInv.setInvStack(13, new ItemStack(Items.COBBLESTONE, 1));
        net.minecraft.container.ArrayPropertyDelegate advMinerProps = new ArrayPropertyDelegate(8);
        EnergyProperties1201.write32(advMinerProps, 0, 5, 2_800_000L);
        advMinerProps.set(1, 18); advMinerProps.set(2, 1); advMinerProps.set(3, 1); advMinerProps.set(4, 1);
        EnergyProperties1201.write32(advMinerProps, 6, 7, 4_000_000L);
        list.add(new ScreenCase("advanced_miner", new MinerScreen1201(
                new MinerScreenHandler1201(23, pInv, advMinerInv, advMinerProps, null, true), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.advanced_miner")),
                176, 203, 14, 58));

        // Pump
        net.minecraft.inventory.BasicInventory pumpInv = new BasicInventory(PumpScreenHandler1201.SLOTS);
        pumpInv.setInvStack(0, item("fluid_cell", 16));
        pumpInv.setInvStack(1, item("water_cell", 8));
        pumpInv.setInvStack(6, chargedItem("re_battery", 4000L));
        net.minecraft.container.ArrayPropertyDelegate pumpProps = new ArrayPropertyDelegate(6);
        EnergyProperties1201.write32(pumpProps, 0, 3, 650L);
        pumpProps.set(1, 5600); pumpProps.set(2, 8000);
        EnergyProperties1201.write32(pumpProps, 4, 5, 800L);
        list.add(new ScreenCase("pump", new PumpScreen1201(
                new PumpScreenHandler1201(10, pInv, pumpInv, pumpProps), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.pump")),
                176, 166, 146, 35));

        // CropMatron & Crop Harvester
        net.minecraft.inventory.BasicInventory cropInv = new BasicInventory(CropMachineScreenHandler1201.SLOTS);
        cropInv.setInvStack(0, item("fertilizer", 16));
        cropInv.setInvStack(1, item("weed_ex", 4));
        net.minecraft.container.ArrayPropertyDelegate cropProps = new ArrayPropertyDelegate(7);
        EnergyProperties1201.write32(cropProps, 0, 4, 2900L);
        cropProps.set(1, 3200); cropProps.set(2, 4000); cropProps.set(3, 1);
        EnergyProperties1201.write32(cropProps, 5, 6, 4000L);
        list.add(new ScreenCase("cropmatron", new CropMachineScreen1201(
                new CropMachineScreenHandler1201(11, pInv, cropInv, cropProps, true), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.cropmatron")),
                176, 192, 142, 88));

        net.minecraft.inventory.BasicInventory harvInv = new BasicInventory(CropMachineScreenHandler1201.SLOTS);
        harvInv.setInvStack(0, new ItemStack(Items.WHEAT, 24));
        harvInv.setInvStack(1, item("hops", 12));
        net.minecraft.container.ArrayPropertyDelegate harvProps = new ArrayPropertyDelegate(7);
        EnergyProperties1201.write32(harvProps, 0, 4, 3200L);
        harvProps.set(1, 0); harvProps.set(2, 4000); harvProps.set(3, 0);
        EnergyProperties1201.write32(harvProps, 5, 6, 4000L);
        list.add(new ScreenCase("crop_harvester", new CropMachineScreen1201(
                new CropMachineScreenHandler1201(24, pInv, harvInv, harvProps, false), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.crop_harvester")),
                176, 166, 22, 42));

        // Pattern Storage
        net.minecraft.inventory.BasicInventory psInv = new BasicInventory(2);
        psInv.setInvStack(0, item("crystal_memory", 1));
        net.minecraft.container.ArrayPropertyDelegate psProps = new ArrayPropertyDelegate(6);
        psProps.set(0, 5); psProps.set(1, 2); psProps.set(2, 1200); psProps.set(3, 48);
        EnergyProperties1201.write32(psProps, 4, 5,
                Reg119.ITEM.getRawId(Reg119.ITEM.get(new Identifier("ic2port:iridium_ore"))));
        list.add(new ScreenCase("pattern_storage", new PatternStorageScreen1201(
                new PatternStorageScreenHandler1201(12, pInv, psInv, psProps, null), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.pattern_storage")),
                176, 166, 10, 10));

        // Logistics & Batch Crafter & Chunk Loader & Energy-O-Mat
        for (String logId : new String[]{
                "sorting_machine", "item_buffer", "batch_crafter",
                "fluid_distributor", "weighted_fluid_distributor", "fluid_regulator",
                "weighted_item_distributor", "chunk_loader", "energy_o_mat"
        }) {
            net.minecraft.inventory.BasicInventory logInv = new BasicInventory(LogisticsScreenHandler1201.SLOTS);
            logInv.setInvStack(0, item("copper_plate", 16));
            logInv.setInvStack(1, new ItemStack(Items.REDSTONE, 8));
            net.minecraft.container.ArrayPropertyDelegate logProps = new ArrayPropertyDelegate(13);
            EnergyProperties1201.write32(logProps, 0, 5, 600L);
            logProps.set(1, 5200); logProps.set(2, 1); logProps.set(3, 400); logProps.set(4, 3);
            EnergyProperties1201.write32(logProps, 6, 7, 800L);
            int kind = ((java.util.function.Supplier<Integer>) (() -> { switch (logId) {
            case "batch_crafter":
                return 1;
            case "energy_o_mat":
                return 2;
            case "sorting_machine":
                return 3;
            case "fluid_regulator":
                return 4;
            case "fluid_distributor":
            case "weighted_fluid_distributor":
            case "chunk_loader":
                return 5;
            case "weighted_item_distributor":
                return 6;
            default:
                return 0;
        } })).get();
            logProps.set(9, kind);
            logProps.set(10, 2); logProps.set(11, 0); logProps.set(12, 10);
            com.ic2port.fabric.v114.screen.LogisticsScreenHandler1201 logHandler = new LogisticsScreenHandler1201(13, pInv, logInv, logProps, null, logId);
            list.add(new ScreenCase(logId, new LogisticsScreen1201(
                    logHandler, pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port." + logId)),
                    logHandler.panelWidth(), logHandler.panelHeight(), 10, 10));
        }

        // Industrial Workbench
        net.minecraft.inventory.BasicInventory wbInv = new BasicInventory(IndustrialWorkbenchScreenHandler1201.MACHINE_SLOTS);
        wbInv.setInvStack(0, new ItemStack(Items.OAK_LOG, 4));
        wbInv.setInvStack(9, item("copper_plate", 8));
        wbInv.setInvStack(27, item("forge_hammer", 1));
        wbInv.setInvStack(28, item("cutter", 1));
        list.add(new ScreenCase("industrial_workbench", new IndustrialWorkbenchScreen1201(
                new IndustrialWorkbenchScreenHandler1201(25, pInv, wbInv, null), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.industrial_workbench")),
                194, 228, 124, 61));

        // Cropnalyzer
        net.minecraft.inventory.BasicInventory caInv = new BasicInventory(2);
        ItemStack unscannedSeed = item("crop_seed_bag", 1);
        unscannedSeed.getOrCreateTag().putString("crop", "ferru");
        unscannedSeed.getOrCreateTag().putInt("scan", 0);
        unscannedSeed.getOrCreateTag().putInt("growth", 12);
        unscannedSeed.getOrCreateTag().putInt("gain", 15);
        unscannedSeed.getOrCreateTag().putInt("resistance", 8);
        caInv.setInvStack(0, unscannedSeed);
        caInv.setInvStack(1, chargedItem("re_battery", 8000L));
        net.minecraft.container.ArrayPropertyDelegate caProps = new ArrayPropertyDelegate(6);
        caProps.set(0, 4); caProps.set(1, 12); caProps.set(2, 15); caProps.set(3, 8);
        EnergyProperties1201.write32(caProps, 4, 5, 8000L);
        list.add(new ScreenCase("cropnalyzer", new CropnalyzerScreen1201(
                new CropnalyzerScreenHandler1201(14, pInv, caInv, caProps), pInv, com.ic2port.fabric.v114.util.Text119.translatable("item.ic2port.cropnalyzer")),
                176, 223, 10, 10));

        // Special screens: Personal Safe, Trade-O-Mat (owner & customer), Terraformer
        net.minecraft.inventory.BasicInventory safeInv = new BasicInventory(27);
        safeInv.setInvStack(0, item("iridium_plate", 4));
        safeInv.setInvStack(1, chargedItem("re_battery", 8000L));
        safeInv.setInvStack(2, item("uranium_ingot", 8));
        net.minecraft.container.ArrayPropertyDelegate safeProps = new ArrayPropertyDelegate(3);
        safeProps.set(0, 3);
        list.add(new ScreenCase("personal_safe", new SpecialScreen1201(
                new SpecialScreenHandler1201(15, pInv, safeInv, safeProps), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.personal_safe")),
                176, 166, 10, 10));

        net.minecraft.container.ArrayPropertyDelegate tradeOwnerProps = new ArrayPropertyDelegate(3);
        tradeOwnerProps.set(0, 1);
        list.add(new ScreenCase("trade_o_mat_owner", new SpecialScreen1201(
                new SpecialScreenHandler1201(25, pInv, safeInv, tradeOwnerProps), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.trade_o_mat")),
                176, 192, 10, 10));

        net.minecraft.container.ArrayPropertyDelegate tradeCustProps = new ArrayPropertyDelegate(3);
        tradeCustProps.set(0, 2);
        list.add(new ScreenCase("trade_o_mat_customer", new SpecialScreen1201(
                new SpecialScreenHandler1201(26, pInv, safeInv, tradeCustProps), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.trade_o_mat")),
                176, 166, 10, 10));

        net.minecraft.container.ArrayPropertyDelegate terraProps = new ArrayPropertyDelegate(3);
        terraProps.set(0, 0);
        terraProps.set(1, 5000);
        list.add(new ScreenCase("terraformer", new SpecialScreen1201(
                new SpecialScreenHandler1201(27, pInv, safeInv, terraProps), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.terraformer")),
                176, 166, 58, 42));

        // Lathe
        net.minecraft.inventory.BasicInventory latheInv = new BasicInventory(3);
        latheInv.setInvStack(0, item("iron_turning_blank", 1));
        latheInv.setInvStack(1, item("lathing_tool", 1));
        net.minecraft.container.ArrayPropertyDelegate latheProps = new ArrayPropertyDelegate(7);
        latheProps.set(0, 5); latheProps.set(1, 4); latheProps.set(2, 3); latheProps.set(3, 4); latheProps.set(4, 5); latheProps.set(5, 240);
        list.add(new ScreenCase("lathe", new LatheScreen1201(
                new LatheScreenHandler1201(16, pInv, latheInv, latheProps, null), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.lathe")),
                176, 166, 10, 10));

        // Containment Box
        net.minecraft.inventory.BasicInventory cbInv = new BasicInventory(12);
        cbInv.setInvStack(0, item("plutonium", 4));
        cbInv.setInvStack(1, item("uranium_235", 8));
        list.add(new ScreenCase("containment_box", new ContainmentBoxScreen1201(
                new ContainmentBoxScreenHandler1201(17, pInv, cbInv), pInv, com.ic2port.fabric.v114.util.Text119.translatable("item.ic2port.containment_box")),
                176, 166, 10, 10));

        // Nuke
        net.minecraft.inventory.BasicInventory nukeInv = new BasicInventory(NukeBlockEntity1201.SIZE);
        nukeInv.setInvStack(0, item("plutonium", 4));
        nukeInv.setInvStack(1, item("industrial_tnt", 32));
        net.minecraft.container.ArrayPropertyDelegate nukeProps = new ArrayPropertyDelegate(2);
        nukeProps.set(0, 42);
        nukeProps.set(1, 128);
        list.add(new ScreenCase("nuke", new NukeScreen1201(
                new NukeScreenHandler1201(18, pInv, nukeInv, nukeProps), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.nuke")),
                176, 219, 10, 10));

        // Storage Boxes (Wooden 27-slot + Iridium 126-slot)
        net.minecraft.inventory.BasicInventory wsbInv = new BasicInventory(27);
        for (int s = 0; s < 9; s++) wsbInv.setInvStack(s, item("rubber", 16));
        list.add(new ScreenCase("wooden_storage_box", new StorageBoxScreen1201(
                new StorageBoxScreenHandler1201(28, pInv, wsbInv), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.wooden_storage_box")),
                176, 222, 10, 10));

        net.minecraft.inventory.BasicInventory sbInv = new BasicInventory(126);
        for (int s = 0; s < 54; s++) sbInv.setInvStack(s, s % 2 == 0 ? new ItemStack(com.ic2port.fabric.v114.ModItems1201.byId("copper_ingot"), 16) : item("tin_ingot", 16));
        list.add(new ScreenCase("iridium_storage_box", new StorageBoxScreen1201(
                new StorageBoxScreenHandler1201(19, pInv, sbInv), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.iridium_storage_box")),
                176, 222, 10, 10));

        // RCI RSH & RCI LZH
        net.minecraft.inventory.BasicInventory rciInv = new BasicInventory(9);
        rciInv.setInvStack(0, new ItemStack(Items.REDSTONE, 64));
        net.minecraft.container.ArrayPropertyDelegate rciProps = new ArrayPropertyDelegate(2);
        rciProps.set(0, 1450); rciProps.set(1, 0);
        list.add(new ScreenCase("rci_rsh", new CondensatorInjectorScreen1201(
                new CondensatorInjectorScreenHandler1201(20, pInv, rciInv, rciProps), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.rci_rsh")),
                176, 166, 10, 10));

        net.minecraft.inventory.BasicInventory rciLzhInv = new BasicInventory(9);
        rciLzhInv.setInvStack(0, new ItemStack(Items.LAPIS_LAZULI, 64));
        net.minecraft.container.ArrayPropertyDelegate rciLzhProps = new ArrayPropertyDelegate(2);
        rciLzhProps.set(0, 6200); rciLzhProps.set(1, 1);
        list.add(new ScreenCase("rci_lzh", new CondensatorInjectorScreen1201(
                new CondensatorInjectorScreenHandler1201(29, pInv, rciLzhInv, rciLzhProps), pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.rci_lzh")),
                176, 166, 10, 10));

        // Transformers (LV, MV, HV, EV)
        for (String[] trSpec : new String[][]{
                {"lv_transformer", "2800", "4000", "2", "1", "128", "32", "21"},
                {"mv_transformer", "4800", "16000", "0", "0", "512", "128", "31"},
                {"hv_transformer", "42000", "64000", "2", "1", "2048", "512", "32"},
                {"ev_transformer", "120000", "256000", "1", "0", "8192", "2048", "30"}
        }) {
            net.minecraft.container.ArrayPropertyDelegate trProps = new ArrayPropertyDelegate(12);
            writeEnergy(trProps, 0, Long.parseLong(trSpec[1]));
            writeEnergy(trProps, 4, Long.parseLong(trSpec[2]));
            trProps.set(8, Integer.parseInt(trSpec[3]));
            trProps.set(9, Integer.parseInt(trSpec[4]));
            trProps.set(10, Integer.parseInt(trSpec[5]));
            trProps.set(11, Integer.parseInt(trSpec[6]));
            list.add(new ScreenCase(trSpec[0], new TransformerScreen1201(
                    new TransformerScreenHandler1201(Integer.parseInt(trSpec[7]), pInv, trProps,
                            BlockContext.EMPTY, null, TransformerCatalog.find(trSpec[0])),
                    pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port." + trSpec[0])),
                    176, 219, 20, 38));
        }
        list.add(procCase("crucible", pInv, 19, 1800, 110, 200, 2900, 0, 0, 0, new ItemStack(Items.IRON_ORE, 8), item("steel_ingot", 2), 56, 36));
        list.add(genCase("creative_generator", pInv, 100, 200, 10000, 0, 0, 25, 0, 0, ItemStack.EMPTY, 140, 50));

        // Idle-state verification cases (catch inverted idle-arrow regressions)
        list.add(new ScreenCase("macerator_idle", new OreProcessorScreen1201<>(
                new OreProcessorScreenHandler1201(391, pInv, new BasicInventory(OreProcessorScreenHandler1201.MACHINE_SLOTS),
                        idleProcProps(1200L, 0), "macerator"), pInv,
                com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.macerator")), 176, 166, 80, 38));
        net.minecraft.container.ArrayPropertyDelegate pumpIdleProps = new ArrayPropertyDelegate(8);
        EnergyProperties1201.write32(pumpIdleProps, 0, 3, 0L);
        pumpIdleProps.set(1, 0); pumpIdleProps.set(2, 8000);
        EnergyProperties1201.write32(pumpIdleProps, 4, 5, 800L);
        pumpIdleProps.set(6, 0); pumpIdleProps.set(7, -1);
        list.add(new ScreenCase("pump_idle", new PumpScreen1201(
                new PumpScreenHandler1201(392, pInv, new BasicInventory(PumpScreenHandler1201.SLOTS), pumpIdleProps),
                pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.pump")), 176, 166, 80, 35));
        list.add(new ScreenCase("coke_kiln_idle", new OreProcessorScreen1201<>(
                new OreProcessorScreenHandler1201(393, pInv, new BasicInventory(OreProcessorScreenHandler1201.MACHINE_SLOTS),
                        idleProcProps(0L, 24), "coke_kiln"), pInv,
                com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.coke_kiln")), 176, 166, 71, 36));
        return list;
    }

    private static ArrayPropertyDelegate idleProcProps(long cap, int auxFlags) {
        net.minecraft.container.ArrayPropertyDelegate props = new ArrayPropertyDelegate(13);
        EnergyProperties1201.write32(props, 0, 8, 0L);
        props.set(1, 0); props.set(2, 200);
        EnergyProperties1201.write32(props, 9, 10, cap);
        props.set(11, auxFlags);
        props.set(12, 4000);
        return props;
    }

    private static ScreenCase procCase(String id, PlayerInventory pInv, int idxOffset,
            int energy, int prog, int dur, int heat, int mode, int fIn, int fOut,
            ItemStack in, ItemStack out, int hx, int hy) {
        boolean nonEu = "blast_furnace".equals(id) || "fermenter".equals(id) || "coke_kiln".equals(id)
                || "crucible".equals(id) || "burning_box".equals(id)
                || "liquid_heat_exchanger".equals(id) || "solar_distiller".equals(id);
        net.minecraft.inventory.BasicInventory inv = new BasicInventory(OreProcessorScreenHandler1201.MACHINE_SLOTS);
        inv.setInvStack(0, in);
        inv.setInvStack(1, out);
        if (!nonEu) {
            inv.setInvStack(2, item("overclocker_upgrade", 2));
            inv.setInvStack(9, chargedItem("re_battery", 5000L));
        }
        inv.setInvStack(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, new ItemStack(Items.COAL, 4));
        inv.setInvStack(ProcessingMachineBlockEntity1201.TOOL_SLOT, new ItemStack(Items.BLAZE_POWDER, 2));
        inv.setInvStack(ProcessingMachineBlockEntity1201.AUX_OUTPUT_SLOT, item("slag", 3));
        com.ic2port.core.machine.MachineSpec spec = MachineCatalog.find(id);
        long cap = spec != null ? spec.energyCapacity() : 800L;
        long shown = Math.min(Math.max(0L, energy), cap);
        net.minecraft.container.ArrayPropertyDelegate props = new ArrayPropertyDelegate(13);
        EnergyProperties1201.write32(props, 0, 8, shown);
        props.set(1, prog); props.set(2, dur); props.set(3, 2);
        props.set(4, heat); props.set(5, mode); props.set(6, fIn); props.set(7, fOut);
        EnergyProperties1201.write32(props, 9, 10, cap);
        int auxFlags = ("induction_furnace".equals(id) || "blast_furnace".equals(id) || "solid_canner".equals(id) || "canner".equals(id)) ? 1 : 0;
        if ("induction_furnace".equals(id) || "blast_furnace".equals(id)) auxFlags |= 2;
        if ("blast_furnace".equals(id)) auxFlags |= 4;
        if (nonEu) auxFlags |= 24;
        props.set(11, auxFlags);
        props.set(12, "induction_furnace".equals(id) ? 10000
                : ("fermenter".equals(id) || "coke_kiln".equals(id) || "crucible".equals(id)) ? 4000
                : ("burning_box".equals(id) ? 2000 : 5000));
        com.ic2port.fabric.v114.screen.OreProcessorScreenHandler1201 ph = new OreProcessorScreenHandler1201(100 + idxOffset, pInv, inv, props, id);
        return new ScreenCase(id, new OreProcessorScreen1201<>(
                ph, pInv,
                com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port." + id)), ph.layout().width(), ph.layout().height(), hx, hy);
    }

    private static ScreenCase multiCase(String id, PlayerInventory pInv, int energy, int prog, int dur, int waterMb,
            ItemStack in, ItemStack o1, ItemStack o2, ItemStack o3, int hx, int hy) {
        net.minecraft.inventory.BasicInventory inv = new BasicInventory(9);
        inv.setInvStack(0, in); inv.setInvStack(1, o1); inv.setInvStack(2, o2); inv.setInvStack(3, o3);
        inv.setInvStack(8, chargedItem("re_battery", 5000L));
        com.ic2port.core.machine.MachineSpec spec = MachineCatalog.find(id);
        long cap = spec != null ? spec.energyCapacity() : 1600L;
        long shown = Math.min(Math.max(0L, energy), cap);
        net.minecraft.container.ArrayPropertyDelegate props = new ArrayPropertyDelegate(13);
        EnergyProperties1201.write32(props, 0, 8, shown);
        props.set(1, prog); props.set(2, dur); props.set(6, waterMb);
        EnergyProperties1201.write32(props, 9, 10, cap);
        props.set(12, 2000);
        com.ic2port.fabric.v114.screen.MultiOutputScreenHandler1201 mh = new MultiOutputScreenHandler1201(200, pInv, inv, props, id);
        return new ScreenCase(id, new OreProcessorScreen1201<>(
                mh, pInv,
                com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port." + id)), mh.layout().width(), mh.layout().height(), hx, hy);
    }

    private static int generatorSlotMask(String id) {
        switch (id) {
    case "geothermal_generator":
    case "semifluid_generator":
    case "water_generator":
return 7;
    case "solid_heat_generator":
    case "fluid_heat_generator":
return 3;
    case "solar_generator":
    case "wind_generator":
    case "stirling_generator":
    case "kinetic_generator":
    case "creative_generator":
return 4;
    case "generator":
    case "rt_generator":
    case "electric_heat_generator":
    case "electric_kinetic_generator":
return 5;
    case "rt_heat_generator":
    case "wind_kinetic_generator":
    case "water_kinetic_generator":
    case "steam_kinetic_generator":
return 1;
    case "steam_generator":
    case "stirling_kinetic_generator":
    case "steam_repressurizer":
    case "manual_kinetic_generator":
    case "steam_engine":
return 0;
    default:
return 7;
}
    }

    private static ScreenCase genCase(String id, PlayerInventory pInv, int burn, int totalBurn, int energy,
            int heat, int kinetic, int temp, int fIn, int fOut, ItemStack fuel, int hx, int hy) {
        int mask = generatorSlotMask(id);
        net.minecraft.inventory.BasicInventory inv = new BasicInventory(3);
        inv.setInvStack(0, (mask & 1) != 0 ? fuel : ItemStack.EMPTY);
        inv.setInvStack(1, (mask & 2) != 0 ? item("empty_cell", 4) : ItemStack.EMPTY);
        inv.setInvStack(2, (mask & 4) != 0 ? chargedItem("re_battery", 2500L) : ItemStack.EMPTY);
        net.minecraft.container.ArrayPropertyDelegate props = new ArrayPropertyDelegate(22);
        props.set(0, burn); props.set(1, totalBurn);
        EnergyProperties1201.write32(props, 2, 8, energy);
        props.set(3, heat);
        props.set(4, kinetic); props.set(5, temp); props.set(6, fIn); props.set(7, fOut);
        EnergyProperties1201.write32(props, 9, 10, Math.max(4000L, energy));
        props.set(11, "steam_generator".equals(id) ? 220 : 0);
        props.set(12, 10);
        props.set(13, ("solar_generator".equals(id) || "wind_generator".equals(id) || burn > 0) ? 1 : 0);
        props.set(14, "wind_kinetic_generator".equals(id) ? 60 : ("water_kinetic_generator".equals(id) ? 45 : 0));
        props.set(15, ("wind_kinetic_generator".equals(id) || "wind_generator".equals(id)) ? 18 : 0);
        props.set(18, "steam_generator".equals(id) ? 12 : 0);
        props.set(21, mask);
        com.ic2port.fabric.v114.screen.GeneratorScreenHandler1201 genHandler = new GeneratorScreenHandler1201(300, pInv, inv, props, BlockContext.EMPTY, id);
        return new ScreenCase(id, new GeneratorStatusScreen1201(
                genHandler, pInv,
                com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port." + id)), genHandler.panelWidth(), genHandler.panelHeight(), hx, hy);
    }

    private static void verifyAllItemTooltips(MinecraftClient client, String lang, List<String> warnings) {
        int checked = 0;
        Set<String> seen = new HashSet<>();
        for (Block block : ModBlocks1201.ALL_BLOCKS) {
            Identifier id = Reg119.BLOCK.getId(block);
            if (!"ic2port".equals(id.getNamespace()) || CreativeTabFilter1201.isHiddenBlock(id.getPath())) continue;
            if (!seen.add(id.getPath())) continue;
            ItemStack st = new ItemStack(block);
            if (!st.isEmpty()) {
                checkSingleTooltip("block:" + id.getPath(), st, lang, warnings);
                checked++;
            }
        }
        for (Item item : ModItems1201.ALL_ITEMS) {
            Identifier id = Reg119.ITEM.getId(item);
            if (!"ic2port".equals(id.getNamespace()) || CreativeTabFilter1201.isHiddenItem(id.getPath())) {
                continue;
            }
            seen.add(id.getPath());
            ItemStack emptyStack = new ItemStack(item);
            checkSingleTooltip(id.getPath() + "[empty]", emptyStack, lang, warnings);
            checked++;
            long cap = ChargeableItem1201.capacityOf(emptyStack);
            if (cap > 0L) {
                ItemStack fullStack = new ItemStack(item);
                ChargeableItem1201.insert(fullStack, cap);
                checkSingleTooltip(id.getPath() + "[full]", fullStack, lang, warnings);
                checked++;
            }
        }
        LOGGER.info("ic2port client selftest [{}]: verified {} item/block tooltips cleanly", lang, checked);
    }

    private static void checkSingleTooltip(String label, ItemStack stack, String lang, List<String> warnings) {
        List<Text> lines = stack.getTooltip(null, net.minecraft.client.item.TooltipContext.Default.NORMAL);
        List<String> trimmed = new ArrayList<>(lines.size());
        for (Text t : lines) {
            String s = t.getString().trim();
            trimmed.add(s);
            if (s.isEmpty()) continue;
            if (s.contains("item.ic2port.") || s.contains("block.ic2port.")
                    || s.contains("tooltip.ic2port.") || s.contains("screen.ic2port.")
                    || s.contains("message.ic2port.") || s.contains("crop.ic2port.")
                    || s.contains("laser_mode.ic2port.") || s.contains("jei.ic2port.")) {
                warnings.add("[" + lang + "] untranslated tooltip on " + label + ": " + s);
            }
            if (s.contains("%s") || s.contains("%d") || s.contains("%1$s")) {
                warnings.add("[" + lang + "] unresolved format placeholder on " + label + ": " + s);
            }
        }
        for (int i = 0; i < trimmed.size(); i++) {
            String s = trimmed.get(i);
            if (s.isEmpty() || !s.endsWith(":")) continue;
            int next = i + 1;
            if (next >= trimmed.size() || trimmed.get(next).isEmpty() || trimmed.get(next).endsWith(":")) {
                warnings.add("[" + lang + "] empty tooltip header on " + label + ": " + s);
            }
        }
    }

    private static void renderVerifyAndSave(MinecraftClient client, Framebuffer fb, Path outDir,
            ScreenCase sc, String lang, List<String> layoutWarnings) throws Exception {
        ContainerScreen<?> screen = sc.screen();
        int w = sc.w();
        int h = sc.h();
        screen.init(client, LOGICAL_W, LOGICAL_H);
        int panelX = (LOGICAL_W - w) / 2;
        int panelY = (LOGICAL_H - h) / 2;

        // Validate title & raw translation keys
        String titleStr = screen.getTitle().getString();
        warnIfRawKeys(sc.id() + "[" + lang + "] title", titleStr, layoutWarnings);

        // Validate all enabled slots: bounds & no overlaps
        Container sh = screen.getContainer();
        List<Slot> enabledSlots = new ArrayList<>();
        for (int i = 0; i < sh.slots.size(); i++) {
            Slot s = sh.slots.get(i);
            if (!(s.xPosition >= 0 && s.xPosition + 16 <= w && s.yPosition >= 0 && s.yPosition + 16 <= h)) {
                layoutWarnings.add(sc.id() + "[" + lang + "] slot " + i + " (" + s.xPosition + "," + s.yPosition + ") out of bounds " + w + "x" + h);
            }
            if (com.ic2port.fabric.v114.util.Misc116.slotEnabled(s)) {
                for (Slot prev : enabledSlots) {
                    if (!(Math.abs(prev.xPosition - s.xPosition) >= 16 || Math.abs(prev.yPosition - s.yPosition) >= 16)) {
                        layoutWarnings.add(sc.id() + "[" + lang + "] overlapping enabled slots (" + prev.xPosition + "," + prev.yPosition
                                + ") vs (" + s.xPosition + "," + s.yPosition + ")");
                    }
                }
                enabledSlots.add(s);
            }
        }

        // Validate all visible ButtonWidgets: bounds inside panel, no slot collision, no text overflow, no raw keys
        for (net.minecraft.client.gui.Element child : screen.children()) {
            if (child instanceof AbstractButtonWidget && ((AbstractButtonWidget) (child)).visible) { AbstractButtonWidget widget = (AbstractButtonWidget) (child); 
                int bx = widget.x;
                int by = widget.y;
                int bw = widget.getWidth();
                int bh = widget.height;
                String msg = widget.getMessage();
                warnIfRawKeys(sc.id() + "[" + lang + "] button", msg, layoutWarnings);
                if (!(bx >= panelX && bx + bw <= panelX + w && by >= panelY && by + bh <= panelY + h)) {
                    layoutWarnings.add(sc.id() + "[" + lang + "] button '" + msg + "' out of panel bounds");
                }
                if (widget instanceof ButtonWidget) {
                    int tw = client.textRenderer.getStringWidth(widget.getMessage());
                    if (tw > bw - 4) {
                        layoutWarnings.add(sc.id() + "[" + lang + "] button '" + msg + "' text width " + tw + " overflows button width " + bw);
                    }
                }
                for (Slot s : enabledSlots) {
                    int sx = panelX + s.xPosition;
                    int sy = panelY + s.yPosition;
                    boolean overlapX = bx < sx + 16 && bx + bw > sx;
                    boolean overlapY = by < sy + 16 && by + bh > sy;
                    if (overlapX && overlapY) {
                        layoutWarnings.add(sc.id() + "[" + lang + "] button '" + msg + "' overlaps slot at (" + s.xPosition + "," + s.yPosition + ")");
                    }
                }
            }
        }

        // Render to dedicated framebuffer & capture PNG
        GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.pushMatrix(); GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0, LOGICAL_W, LOGICAL_H, 0.0, 1000.0, 21000.0); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix(); GlStateManager.loadIdentity(); GlStateManager.translatef(0.0f, 0.0f, -11000.0f);
        DiffuseLighting.enableForItems();

        fb.beginWrite(true);
        GlStateManager.clearColor(0.10f, 0.11f, 0.14f, 1.0f);
        GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);
        GlStateManager.depthFunc(GL11.GL_LEQUAL);
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);

        Draw119 ctx = Draw119.of();
        List<AbstractButtonWidget> visibleButtons = new ArrayList<>();
        for (net.minecraft.client.gui.Element child : screen.children()) {
            if (child instanceof AbstractButtonWidget && ((AbstractButtonWidget) (child)).visible) { AbstractButtonWidget widget = (AbstractButtonWidget) (child); visibleButtons.add(widget); }
        }
        OriginalGui1201.FITTED_TEXT_OBSERVER = (raw, fitted, tx, ty, tw, th, truncated) -> {
            if (truncated && looksLikeNumericReadout(raw)) {
                layoutWarnings.add(sc.id() + "[" + lang + "] truncated numeric/status text: '" + raw + "' -> '" + fitted + "'");
            }
            for (Slot s : enabledSlots) {
                if (tx < s.xPosition + 16 && tx + tw > s.xPosition && ty < s.yPosition + 16 && ty + th > s.yPosition) {
                    layoutWarnings.add(sc.id() + "[" + lang + "] text '" + raw + "' (" + tx + "," + ty + "," + tw + "x" + th
                            + ") overlaps slot (" + s.xPosition + "," + s.yPosition + ")");
                }
            }
            for (AbstractButtonWidget bw : visibleButtons) {
                int bx = bw.x - panelX;
                int by = bw.y - panelY;
                if (tx < bx + bw.getWidth() && tx + tw > bx && ty < by + bw.height && ty + th > by) {
                    layoutWarnings.add(sc.id() + "[" + lang + "] text '" + raw + "' (" + tx + "," + ty + "," + tw + "x" + th
                            + ") overlaps button '" + bw.getMessage() + "'");
                }
            }
        };
        try {
            if (client.player != null) {
                screen.render(panelX + sc.hoverRelX(), panelY + sc.hoverRelY(), 0.0f);
            } else {
                renderHandledScreenOffline(screen, ctx, client, panelX, panelY,
                        panelX + sc.hoverRelX(), panelY + sc.hoverRelY(), 0.0f);
            }
            ctx.draw();
        } finally {
            OriginalGui1201.FITTED_TEXT_OBSERVER = null;
        }

        try (NativeImage img = ScreenshotUtils.method_1663(fb.textureWidth, fb.textureHeight, fb)) {
            int distinct = countSampleColors(img);
            check(distinct >= 12, sc.id() + "[" + lang + "] rendered blank/flat image (colors=" + distinct + ")");
            img.writeFile(outDir.resolve(sc.id() + ".png"));
        } finally {
            fb.endWrite();
            client.getFramebuffer().beginWrite(true);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.popMatrix(); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        }
    }

    private static boolean looksLikeNumericReadout(String s) {
        if (s == null || s.isEmpty()) return false;
        boolean hasDigit = false;
        for (int i = 0; i < s.length(); i++) {
            if (Character.isDigit(s.charAt(i))) { hasDigit = true; break; }
        }
        return hasDigit && (s.contains("EU") || s.contains("mB") || s.contains("мБ")
                || s.contains("hU") || s.contains("kU") || s.contains("%")
                || s.contains("Amp") || s.contains("Усил") || s.contains("Y:")
                || s.contains("/") || s.contains("°"));
    }

    private static void warnIfRawKeys(String label, String text, List<String> layoutWarnings) {
        if (text.contains("Format error:")) {
            layoutWarnings.add(label + " contains translation format error: " + text);
        }
        for (String prefix : new String[]{"ic2port.", "block.", "item.", "screen.", "tooltip.", "hud.", "message.", "guide.", "config."}) {
            if (text.contains(prefix)) {
                layoutWarnings.add(label + " contains untranslated key: " + text);
            }
        }
    }

    private static void verifyAllDynamicButtonModes(MinecraftClient client, PlayerInventory pInv,
            String lang, List<String> layoutWarnings) {
        // Metal Former modes 0..2 (roll, extrude, cut)
        for (int mode = 0; mode < 3; mode++) {
            ScreenCase sc = procCase("metal_former", pInv, 7, 2800, 75, 200, 0, mode, 0, 0,
                    new ItemStack(com.ic2port.fabric.v114.ModItems1201.byId("copper_ingot"), 8), item("copper_plate", 6), 56, 36);
            checkScreenButtonsOnly(client, sc.screen(), sc.w(), sc.h(),
                    "metal_former[mode=" + mode + "][" + lang + "]", layoutWarnings);
        }
        // Canner & Fluid Bottler modes 0..3 (fill, drain, bottle, enrich)
        for (String id : new String[]{"canner", "fluid_bottler"}) {
            for (int mode = 0; mode < 4; mode++) {
                ScreenCase sc = procCase(id, pInv, 8, 2800, 75, 200, 0, mode, 1000, 1000,
                        item("empty_cell", 4), item("water_cell", 4), 56, 36);
                checkScreenButtonsOnly(client, sc.screen(), sc.w(), sc.h(),
                        id + "[mode=" + mode + "][" + lang + "]", layoutWarnings);
            }
        }
        // Sorting Machine all 6 faces for both sortFaceBtn and sortDefBtn
        for (int dir = 0; dir < 6; dir++) {
            net.minecraft.inventory.BasicInventory logInv = new BasicInventory(LogisticsScreenHandler1201.SLOTS);
            net.minecraft.container.ArrayPropertyDelegate logProps = new ArrayPropertyDelegate(13);
            EnergyProperties1201.write32(logProps, 0, 5, 600L);
            EnergyProperties1201.write32(logProps, 6, 7, 800L);
            logProps.set(9, 3);
            logProps.set(10, dir);
            logProps.set(11, (dir + 3) % 6);
            com.ic2port.fabric.v114.screen.LogisticsScreenHandler1201 logHandler = new LogisticsScreenHandler1201(400 + dir, pInv, logInv, logProps, null, "sorting_machine");
            com.ic2port.fabric.v114.screen.LogisticsScreen1201 screen = new LogisticsScreen1201(logHandler, pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.sorting_machine"));
            checkScreenButtonsOnly(client, screen, logHandler.panelWidth(), logHandler.panelHeight(),
                    "sorting_machine[dir=" + dir + "][" + lang + "]", layoutWarnings);
        }
        // Fluid Regulator unit toggle mB/t vs mB/s
        for (int perSec = 0; perSec < 2; perSec++) {
            net.minecraft.inventory.BasicInventory logInv = new BasicInventory(LogisticsScreenHandler1201.SLOTS);
            net.minecraft.container.ArrayPropertyDelegate logProps = new ArrayPropertyDelegate(13);
            EnergyProperties1201.write32(logProps, 0, 5, 600L);
            EnergyProperties1201.write32(logProps, 6, 7, 800L);
            logProps.set(2, perSec);
            logProps.set(3, 500);
            logProps.set(9, 4);
            com.ic2port.fabric.v114.screen.LogisticsScreenHandler1201 logHandler = new LogisticsScreenHandler1201(410 + perSec, pInv, logInv, logProps, null, "fluid_regulator");
            com.ic2port.fabric.v114.screen.LogisticsScreen1201 screen = new LogisticsScreen1201(logHandler, pInv, com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port.fluid_regulator"));
            checkScreenButtonsOnly(client, screen, logHandler.panelWidth(), logHandler.panelHeight(),
                    "fluid_regulator[perSec=" + perSec + "][" + lang + "]", layoutWarnings);
        }
    }

    private static void checkScreenButtonsOnly(MinecraftClient client, ContainerScreen<?> screen, int w, int h,
            String label, List<String> layoutWarnings) {
        screen.init(client, LOGICAL_W, LOGICAL_H);
        int panelX = (LOGICAL_W - w) / 2;
        int panelY = (LOGICAL_H - h) / 2;
        for (net.minecraft.client.gui.Element child : screen.children()) {
            if (child instanceof AbstractButtonWidget && ((AbstractButtonWidget) (child)).visible) { AbstractButtonWidget widget = (AbstractButtonWidget) (child); 
                int bx = widget.x;
                int by = widget.y;
                int bw = widget.getWidth();
                int bh = widget.height;
                String msg = widget.getMessage();
                warnIfRawKeys(label + " button", msg, layoutWarnings);
                if (!(bx >= panelX && bx + bw <= panelX + w && by >= panelY && by + bh <= panelY + h)) {
                    layoutWarnings.add(label + " button '" + msg + "' out of panel bounds");
                }
                if (widget instanceof ButtonWidget) {
                    int tw = client.textRenderer.getStringWidth(widget.getMessage());
                    if (tw > bw - 4) {
                        layoutWarnings.add(label + " button '" + msg + "' text width " + tw + " overflows button width " + bw);
                    }
                }
            }
        }
    }

    private static void verifyConfigScreenAtLogicalSize(MinecraftClient client, Framebuffer fb,
            String lang, List<String> layoutWarnings) {
        Ic2ConfigScreen1201 cfgScreen = new Ic2ConfigScreen1201(null);
        cfgScreen.init(client, LOGICAL_W, LOGICAL_H);
        warnIfRawKeys("config_screen[" + lang + "] title", cfgScreen.getTitle().getString(), layoutWarnings);

        GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.pushMatrix(); GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0, LOGICAL_W, LOGICAL_H, 0.0, 1000.0, 21000.0); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix(); GlStateManager.loadIdentity(); GlStateManager.translatef(0.0f, 0.0f, -11000.0f);
        DiffuseLighting.enableForItems();
        try {
            for (Ic2ConfigScreen1201.Category cat : Ic2ConfigScreen1201.Category.values()) {
                cfgScreen.selectCategory(cat);
                check(cfgScreen.activeCategory() == cat,
                        "Ic2ConfigScreen1201 switched cleanly to " + cat + " [" + lang + "]");
                String label = "config_screen[" + cat + "][" + lang + "]";
                for (net.minecraft.client.gui.Element child : cfgScreen.children()) {
                    if (child instanceof AbstractButtonWidget && ((AbstractButtonWidget) (child)).visible) { AbstractButtonWidget widget = (AbstractButtonWidget) (child); 
                        int bx = widget.x;
                        int by = widget.y;
                        int bw = widget.getWidth();
                        int bh = widget.height;
                        String msg = widget.getMessage();
                        warnIfRawKeys(label + " widget", msg, layoutWarnings);
                        if (bx < 0 || by < 0 || bx + bw > LOGICAL_W || by + bh > LOGICAL_H) {
                            layoutWarnings.add(label + " widget '" + msg + "' out of screen bounds "
                                    + LOGICAL_W + "x" + LOGICAL_H);
                        }
                        if (widget instanceof ButtonWidget) {
                            int tw = client.textRenderer.getStringWidth(widget.getMessage());
                            if (tw > bw - 4) {
                                layoutWarnings.add(label + " button '" + msg + "' text width " + tw
                                        + " overflows button width " + bw);
                            }
                        }
                    }
                }
                fb.beginWrite(true);
                GlStateManager.clearColor(0.10f, 0.11f, 0.14f, 1.0f);
                GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);
                GlStateManager.depthFunc(GL11.GL_LEQUAL);
                GlStateManager.enableBlend();
                GlStateManager.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
                Draw119 ctx = Draw119.of();
                OriginalGui1201.FITTED_TEXT_OBSERVER = (raw, fitted, tx, ty, tw, th, truncated) -> {
                    warnIfRawKeys(label + " label", raw, layoutWarnings);
                    if (truncated) {
                        layoutWarnings.add(label + " truncated label: '" + raw + "' -> '" + fitted + "'");
                    }
                };
                try {
                    cfgScreen.render(LOGICAL_W / 2, LOGICAL_H / 2, 0.0f);
                    ctx.draw();
                } finally {
                    OriginalGui1201.FITTED_TEXT_OBSERVER = null;
                    fb.endWrite();
                    client.getFramebuffer().beginWrite(true);
                }
            }
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.popMatrix(); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        }
    }

    private static void renderVerifyGuideBook(MinecraftClient client, Framebuffer fb, Path outDir,
            String lang, List<String> layoutWarnings) throws Exception {
        for (String id : GuideBookData1201.allReferencedItemIds()) {
            Identifier rl = id.indexOf(':') >= 0
                    ? Identifier.tryParse(id)
                    : new Identifier(Ic2PortFabric1201.MOD_ID, id);
            check(rl != null && Reg119.ITEM.get(rl) != Items.AIR,
                    "guide_book[" + lang + "] invalid item ref: " + id);
        }

        com.ic2port.fabric.v114.screen.GuideBookScreen1201 guide = new GuideBookScreen1201();
        guide.init(client, LOGICAL_W, LOGICAL_H);
        warnIfRawKeys("guide_book[" + lang + "] title", guide.getTitle().getString(), layoutWarnings);
        for (int c = 0; c < guide.chapterCount(); c++) {
            com.ic2port.fabric.v114.screen.GuideBookData1201.ChapterSpec ch = GuideBookData1201.CHAPTERS.get(c);
            warnIfRawKeys("guide_book[" + lang + "] ch" + c, I18n.translate(ch.nameKey()), layoutWarnings);
            for (int p = 0; p < ch.pages().size(); p++) {
                guide.select(c, p);
                com.ic2port.fabric.v114.screen.GuideBookData1201.PageSpec pg = ch.pages().get(p);
                warnIfRawKeys("guide_book[" + lang + "] ch" + c + "p" + p + ".title",
                        I18n.translate(pg.titleKey()), layoutWarnings);
                warnIfRawKeys("guide_book[" + lang + "] ch" + c + "p" + p + ".body",
                        I18n.translate(pg.bodyKey()), layoutWarnings);
                com.ic2port.fabric.v114.screen.GuideBookData1201.VisualSpec vis = pg.visual();
                if (vis.captionKey() != null) {
                    warnIfRawKeys("guide_book[" + lang + "] ch" + c + "p" + p + ".vis",
                            I18n.translate(vis.captionKey()), layoutWarnings);
                }
                for (String hk : vis.headers()) {
                    warnIfRawKeys("guide_book[" + lang + "] hdr", I18n.translate(hk), layoutWarnings);
                }
                for (com.ic2port.fabric.v114.screen.GuideBookData1201.TableRow row : vis.rows()) {
                    warnIfRawKeys("guide_book[" + lang + "] row1", I18n.translate(row.col1Key()), layoutWarnings);
                    warnIfRawKeys("guide_book[" + lang + "] row2", I18n.translate(row.col2Key()), layoutWarnings);
                }
                for (com.ic2port.fabric.v114.screen.GuideBookData1201.FlowStep step : vis.steps()) {
                    if (step.badgeKey() != null) {
                        warnIfRawKeys("guide_book[" + lang + "] badge", I18n.translate(step.badgeKey()), layoutWarnings);
                    }
                }
                for (com.ic2port.fabric.v114.screen.GuideBookData1201.LayerSpec layer : vis.layers()) {
                    warnIfRawKeys("guide_book[" + lang + "] layer", I18n.translate(layer.labelKey()), layoutWarnings);
                }
                check(guide.currentWrappedLineCount() >= 3,
                        "guide_book[" + lang + "] ch" + c + " p" + p + " empty body");
            }
        }

        int[][] captures = {{0, 0}, {1, 0}, {4, 1}, {5, 1}, {7, 1}};
        String[] names = {
                "guide_book.png",
                "guide_book_table.png",
                "guide_book_flow.png",
                "guide_book_multiblock.png",
                "guide_book_reactor.png"
        };

        GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.pushMatrix(); GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0, LOGICAL_W, LOGICAL_H, 0.0, 1000.0, 21000.0); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix(); GlStateManager.loadIdentity(); GlStateManager.translatef(0.0f, 0.0f, -11000.0f);
        DiffuseLighting.enableForItems();

        try {
            for (int i = 0; i < captures.length; i++) {
                guide.select(captures[i][0], captures[i][1]);
                fb.beginWrite(true);
                GlStateManager.clearColor(0.10f, 0.11f, 0.14f, 1.0f);
                GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);
                GlStateManager.depthFunc(GL11.GL_LEQUAL);
                GlStateManager.enableBlend();
                GlStateManager.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);

                Draw119 ctx = Draw119.of();
                guide.render(LOGICAL_W / 2, LOGICAL_H / 2, 0.0f);
                ctx.draw();

                try (NativeImage img = ScreenshotUtils.method_1663(fb.textureWidth, fb.textureHeight, fb)) {
                    int distinct = countSampleColors(img);
                    check(distinct >= 12, names[i] + "[" + lang + "] rendered blank/flat image (colors=" + distinct + ")");
                    img.writeFile(outDir.resolve(names[i]));
                }
            }
            guide.select(0, 0);
        } finally {
            fb.endWrite();
            client.getFramebuffer().beginWrite(true);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.popMatrix(); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        }
    }

    private static int[] renderAuditItemSheets(MinecraftClient client, Framebuffer sheetFb,
            List<String> layoutWarnings) throws Exception {
        List<String> ids = new ArrayList<>();
        List<ItemStack> stacks = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Block block : ModBlocks1201.ALL_BLOCKS) {
            String path = Reg119.BLOCK.getId(block).getPath();
            if (CreativeTabFilter1201.isHiddenBlock(path)) continue;
            if (seen.add(path)) {
                ids.add(path);
                stacks.add(new ItemStack(block));
            }
        }
        for (Item item : ModItems1201.ALL_ITEMS) {
            String path = Reg119.ITEM.getId(item).getPath();
            if (CreativeTabFilter1201.isHiddenItem(path)) continue;
            if (seen.add(path)) {
                ids.add(path);
                stacks.add(new ItemStack(item));
            }
        }

        net.minecraft.client.render.item.ItemRenderer itemRenderer = client.getItemRenderer();
        net.minecraft.client.render.model.BakedModel missingModel = client.getBakedModelManager().getMissingModel();
        Identifier missingSpriteId = MissingSprite.getMissingSpriteId();

        int logicalW = 640, logicalH = 400;
        int cols = 10, rows = 6, perSheet = cols * rows;
        int cellW = 62, cellH = 60, startX = 10, startY = 24;
        int totalSheets = Math.max(1, (stacks.size() + perSheet - 1) / perSheet);
        Path dir = java.nio.file.Paths.get("screenshots", "audit_items");
        Files.createDirectories(dir);

        for (int sheet = 0; sheet < totalSheets; sheet++) {
            int from = sheet * perSheet;
            int to = Math.min(stacks.size(), from + perSheet);

            GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.pushMatrix(); GlStateManager.loadIdentity();
            GlStateManager.ortho(0.0, logicalW, logicalH, 0.0, 1000.0, 21000.0); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
            GlStateManager.pushMatrix(); GlStateManager.loadIdentity(); GlStateManager.translatef(0.0f, 0.0f, -11000.0f);
            DiffuseLighting.enableForItems();

            sheetFb.beginWrite(true);
            GlStateManager.clearColor(0.18f, 0.20f, 0.24f, 1.0f);
            GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);

            Draw119 ctx = Draw119.of();
            ctx.drawText(client.textRenderer,
                    com.ic2port.fabric.v114.util.Text119.literal("Creative Tab Audit Sheet " + (sheet + 1) + "/" + totalSheets + " (" + from + ".." + (to - 1) + ")"),
                    10, 7, 0xFFFFFF, false);

            for (int idx = from; idx < to; idx++) {
                int local = idx - from;
                int col = local % cols;
                int row = local / cols;
                int cx = startX + col * cellW;
                int cy = startY + row * cellH;
                String id = ids.get(idx);
                ItemStack st = stacks.get(idx);

                BakedModel bm = itemRenderer.getHeldItemModel(st, null, null);
                if (bm == null || bm == missingModel || bm.getSprite().getId().equals(missingSpriteId)) {
                    layoutWarnings.add("audit_items missing sprite/model for " + id);
                }

                int ix = cx + 13;
                int iy = cy + 2;
                ctx.fill(ix - 2, iy - 2, ix + 34, iy + 34, 0xFF8B8B8B);
                ctx.push2d();
                ctx.translate2d(ix, iy, 0.0f);
                ctx.scale2d(2.0f, 2.0f, 1.0f);
                ctx.drawItem(st, 0, 0);
                ctx.pop2d();

                String l1 = id.length() > 14 ? id.substring(0, 14) : id;
                String l2 = id.length() > 14 ? (id.length() > 28 ? id.substring(14, 28) : id.substring(14)) : "";
                ctx.push2d();
                ctx.translate2d(cx + 2, cy + 39, 0.0f);
                ctx.scale2d(0.6f, 0.6f, 1.0f);
                ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal(l1), 0, 0, 0xFFE8E8E8, false);
                if (!l2.isEmpty()) {
                    ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal(l2), 0, 11, 0xFFB8C4D4, false);
                }
                ctx.pop2d();
            }
            ctx.draw();

            Path outFile = dir.resolve(String.format(Locale.ROOT, "sheet_%02d.png", sheet + 1));
            try (NativeImage img = ScreenshotUtils.method_1663(sheetFb.textureWidth, sheetFb.textureHeight, sheetFb)) {
                for (int idx = from; idx < to; idx++) {
                    int local = idx - from;
                    int col = local % cols;
                    int row = local / cols;
                    int px0 = (startX + col * cellW + 13) * 2;
                    int py0 = (startY + row * cellH + 2) * 2;
                    if (countRectColors(img, px0, py0, 64, 64) <= 1) {
                        layoutWarnings.add("audit_items blank icon pixels for " + ids.get(idx));
                    }
                }
                img.writeFile(outFile);
            } finally {
                sheetFb.endWrite();
                client.getFramebuffer().beginWrite(true);
                GlStateManager.popMatrix();
                GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.popMatrix(); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
            }
        }
        return new int[]{stacks.size(), totalSheets};
    }

    private static void renderItemStatesSheet(MinecraftClient client, Framebuffer sheetFb,
            List<String> layoutWarnings) throws Exception {
        final class StateEntry {
    private final String label;
    private final ItemStack stack;
    StateEntry(String label, ItemStack stack) {
        this.label = label;
        this.stack = stack;
    }
    public String label() { return this.label; }
    public ItemStack stack() { return this.stack; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StateEntry)) return false;
        StateEntry that = (StateEntry) o;
        return java.util.Objects.equals(this.label, that.label) && java.util.Objects.equals(this.stack, that.stack);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.label, this.stack); }
    @Override public String toString() { return "StateEntry[label=" + this.label + ", stack=" + this.stack + "]"; }
}
        List<StateEntry> entries = new ArrayList<>();

        ItemStack saberOff = chargedItem("nano_saber", 160_000L);
        ItemStack saberOn = chargedItem("nano_saber", 160_000L);
        if (!saberOn.isEmpty()) NanoSaberItem1201.setActive(saberOn, true);
        entries.add(new StateEntry("saber_off", saberOff));
        entries.add(new StateEntry("saber_on", saberOn));

        for (String batId : new String[]{
                "battery", "advanced_battery", "energy_crystal", "lapotron_crystal",
                "charging_re_battery", "charging_lapotron_crystal"
        }) {
            long cap = ChargeableItem1201.capacityOf(item(batId, 1));
            entries.add(new StateEntry(batId + "_0", item(batId, 1)));
            entries.add(new StateEntry(batId + "_50", chargedItem(batId, cap / 2)));
            entries.add(new StateEntry(batId + "_100", chargedItem(batId, cap)));
        }

        entries.add(new StateEntry("cell_empty", item("universal_fluid_cell", 1)));
        ItemStack waterCell = item("universal_fluid_cell", 1);
        if (!waterCell.isEmpty()) FluidCellItem1201.setFluid(waterCell, FluidVariant.of(Fluids.WATER));
        entries.add(new StateEntry("cell_water", waterCell));
        ItemStack lavaCell = item("universal_fluid_cell", 1);
        if (!lavaCell.isEmpty()) FluidCellItem1201.setFluid(lavaCell, FluidVariant.of(Fluids.LAVA));
        entries.add(new StateEntry("cell_lava", lavaCell));
        ItemStack coolantCell = item("universal_fluid_cell", 1);
        net.minecraft.fluid.Fluid coolantF = ModFluids1201.ALL_FLUIDS.get("coolant");
        if (!coolantCell.isEmpty() && coolantF instanceof Ic2FluidType1201) { Ic2FluidType1201 cf = (Ic2FluidType1201) (coolantF); 
            FluidCellItem1201.setFluid(coolantCell, FluidVariant.of(cf.getStill()));
        }
        entries.add(new StateEntry("cell_cool", coolantCell));
        ItemStack uuCell = item("universal_fluid_cell", 1);
        net.minecraft.fluid.Fluid uuF = ModFluids1201.ALL_FLUIDS.get("uu_matter");
        if (!uuCell.isEmpty() && uuF instanceof Ic2FluidType1201) { Ic2FluidType1201 uf = (Ic2FluidType1201) (uuF); 
            FluidCellItem1201.setFluid(uuCell, FluidVariant.of(uf.getStill()));
        }
        entries.add(new StateEntry("cell_uu", uuCell));

        entries.add(new StateEntry("tin_can_food", item("filled_tin_can", 1)));
        entries.add(new StateEntry("cold_coffee", item("mug_cold_coffee", 1)));
        entries.add(new StateEntry("dark_coffee", item("mug_dark_coffee", 1)));
        entries.add(new StateEntry("mug_coffee", item("mug_coffee", 1)));
        entries.add(new StateEntry("iodine_tab", item("iodine_tablet", 1)));
        entries.add(new StateEntry("terra_wart", item("terra_wart", 1)));
        entries.add(new StateEntry("static_boots", item("static_boots", 1)));
        entries.add(new StateEntry("cf_pack", item("cf_pack", 1)));
        entries.add(new StateEntry("obscurator", chargedItem("obscurator", 100_000L)));

        net.minecraft.client.render.item.ItemRenderer itemRenderer = client.getItemRenderer();
        net.minecraft.client.render.model.BakedModel missingModel = client.getBakedModelManager().getMissingModel();
        Identifier missingSpriteId = MissingSprite.getMissingSpriteId();

        int logicalW = 640, logicalH = 400;
        int cols = 10, cellW = 62, cellH = 72, startX = 10, startY = 24;
        Path dir = java.nio.file.Paths.get("screenshots", "audit_items");
        Files.createDirectories(dir);

        GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.pushMatrix(); GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0, logicalW, logicalH, 0.0, 1000.0, 21000.0); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix(); GlStateManager.loadIdentity(); GlStateManager.translatef(0.0f, 0.0f, -11000.0f);
        DiffuseLighting.enableForItems();

        sheetFb.beginWrite(true);
        GlStateManager.clearColor(0.18f, 0.20f, 0.24f, 1.0f);
        GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);

        Draw119 ctx = Draw119.of();
        ctx.drawText(client.textRenderer,
                com.ic2port.fabric.v114.util.Text119.literal("Dynamic Item States Sheet (" + entries.size() + " states)"),
                10, 7, 0xFFFFFF, false);

        for (int idx = 0; idx < entries.size(); idx++) {
            int col = idx % cols;
            int row = idx / cols;
            int cx = startX + col * cellW;
            int cy = startY + row * cellH;
            StateEntry entry = entries.get(idx);
            ItemStack st = entry.stack();
            if (st.isEmpty()) {
                layoutWarnings.add("item_states empty stack for " + entry.label());
                continue;
            }
            BakedModel bm = itemRenderer.getHeldItemModel(st, null, null);
            if (bm == null || bm == missingModel || bm.getSprite().getId().equals(missingSpriteId)) {
                layoutWarnings.add("item_states missing sprite/model for " + entry.label());
            }
            int ix = cx + 13;
            int iy = cy + 2;
            ctx.fill(ix - 2, iy - 2, ix + 34, iy + 34, 0xFF8B8B8B);
            ctx.push2d();
            ctx.translate2d(ix, iy, 0.0f);
            ctx.scale2d(2.0f, 2.0f, 1.0f);
            ctx.drawItem(st, 0, 0);
            ctx.pop2d();

            String lbl = entry.label();
            String l1 = lbl.length() > 14 ? lbl.substring(0, 14) : lbl;
            String l2 = lbl.length() > 14 ? (lbl.length() > 28 ? lbl.substring(14, 28) : lbl.substring(14)) : "";
            ctx.push2d();
            ctx.translate2d(cx + 2, cy + 40, 0.0f);
            ctx.scale2d(0.58f, 0.58f, 1.0f);
            ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal(l1), 0, 0, 0xFFE8E8E8, false);
            if (!l2.isEmpty()) {
                ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal(l2), 0, 11, 0xFFB8C4D4, false);
            }
            ctx.pop2d();
        }
        ctx.draw();

        Path outFile = dir.resolve("item_states_sheet.png");
        try (NativeImage img = ScreenshotUtils.method_1663(sheetFb.textureWidth, sheetFb.textureHeight, sheetFb)) {
            for (int idx = 0; idx < entries.size(); idx++) {
                int col = idx % cols;
                int row = idx / cols;
                int px0 = (startX + col * cellW + 13) * 2;
                int py0 = (startY + row * cellH + 2) * 2;
                if (countRectColors(img, px0, py0, 64, 64) <= 1) {
                    layoutWarnings.add("item_states blank icon pixels for " + entries.get(idx).label());
                }
            }
            img.writeFile(outFile);
        } finally {
            sheetFb.endWrite();
            client.getFramebuffer().beginWrite(true);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.popMatrix(); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        }
    }

    private static int countRectColors(NativeImage img, int x0, int y0, int w, int h) {
        Set<Integer> colors = new HashSet<>();
        int maxX = Math.min(img.getWidth(), x0 + w);
        int maxY = Math.min(img.getHeight(), y0 + h);
        for (int y = Math.max(0, y0); y < maxY; y++) {
            for (int x = Math.max(0, x0); x < maxX; x++) {
                colors.add(img.getPixelRgba(x, y));
                if (colors.size() >= 8) return colors.size();
            }
        }
        return colors.size();
    }

    private static int[] renderAuditBlockSheets(MinecraftClient client, Framebuffer sheetFb,
            List<String> layoutWarnings) throws Exception {
        List<Block> blocks = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (Block block : ModBlocks1201.ALL_BLOCKS) {
            String path = Reg119.BLOCK.getId(block).getPath();
            if (CreativeTabFilter1201.isHiddenBlock(path)) continue;
            blocks.add(block);
            ids.add(path);
        }

        int logicalW = 640, logicalH = 400;
        int cols = 8, rows = 5, perSheet = cols * rows;
        int cellW = 78, cellH = 74, startX = 8, startY = 24;
        int totalSheets = Math.max(1, (blocks.size() + perSheet - 1) / perSheet);
        Path dir = java.nio.file.Paths.get("screenshots", "audit_blocks");
        Files.createDirectories(dir);

        net.minecraft.client.render.block.BlockRenderManager brm = client.getBlockRenderManager();
        java.util.function.Function<net.minecraft.util.Identifier, net.minecraft.client.texture.Sprite> atlas = client.getSpriteAtlas()::getSprite;

        for (int sheet = 0; sheet < totalSheets; sheet++) {
            int from = sheet * perSheet;
            int to = Math.min(blocks.size(), from + perSheet);

            GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.pushMatrix(); GlStateManager.loadIdentity();
            GlStateManager.ortho(0.0, logicalW, logicalH, 0.0, 1000.0, 21000.0); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
            GlStateManager.pushMatrix(); GlStateManager.loadIdentity(); GlStateManager.translatef(0.0f, 0.0f, -11000.0f);
            DiffuseLighting.enableForItems();

            sheetFb.beginWrite(true);
            GlStateManager.clearColor(0.14f, 0.16f, 0.20f, 1.0f);
            GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);

            Draw119 ctx = Draw119.of();
            ctx.drawText(client.textRenderer,
                    com.ic2port.fabric.v114.util.Text119.literal("3D World Blocks Audit Sheet " + (sheet + 1) + "/" + totalSheets + " (" + from + ".." + (to - 1) + ")"),
                    10, 7, 0xFFFFFF, false);

            for (int idx = from; idx < to; idx++) {
                int local = idx - from;
                int col = local % cols;
                int row = local / cols;
                int cx = startX + col * cellW;
                int cy = startY + row * cellH;
                String id = ids.get(idx);

                ctx.fill(cx + 2, cy + 2, cx + cellW - 2, cy + 54, 0xFF333945);
                String l1 = id;
                String l2 = "";
                if (id.length() > 16) {
                    int split = id.lastIndexOf('_', 17);
                    if (split <= 4) split = Math.min(16, id.length() / 2);
                    l1 = id.substring(0, split);
                    l2 = id.substring(split);
                }
                float s1 = Math.min(0.56f, (cellW - 8.0f) / Math.max(1, client.textRenderer.getStringWidth(l1)));
                ctx.push2d();
                ctx.translate2d(cx + 3, cy + 56, 0.0f);
                ctx.scale2d(s1, s1, 1.0f);
                ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal(l1), 0, 0, 0xFFEAEAEA, false);
                ctx.pop2d();
                if (!l2.isEmpty()) {
                    float s2 = Math.min(0.56f, (cellW - 8.0f) / Math.max(1, client.textRenderer.getStringWidth(l2)));
                    ctx.push2d();
                    ctx.translate2d(cx + 3, cy + 63, 0.0f);
                    ctx.scale2d(s2, s2, 1.0f);
                    ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal(l2), 0, 0, 0xFFB0C0D0, false);
                    ctx.pop2d();
                }
            }
            ctx.draw();

            GlStateManager.enableDepthTest();
            for (int idx = from; idx < to; idx++) {
                int local = idx - from;
                int col = local % cols;
                int row = local / cols;
                int cx = startX + col * cellW;
                int cy = startY + row * cellH;
                Block block = blocks.get(idx);
                String id = ids.get(idx);

                if (block instanceof FluidBlock) {
                    Sprite s = atlas.apply(new Identifier(Ic2PortFabric1201.MOD_ID, "block/fluid/" + id + "_still"));
                    ctx.drawSprite(cx + 23, cy + 12, 0, 32, 32, s);
                    ctx.draw();
                    continue;
                }

                BlockState state = block.getDefaultState();
                if (block instanceof CableBlock1201) {
                    state = state.with(Properties.NORTH, true).with(Properties.EAST, true).with(Properties.UP, true);
                }
                GlStateManager.pushMatrix();
                GlStateManager.translatef(cx + 39.0f, cy + (block instanceof DoorBlock ? 34.0f : 28.0f), 150.0f);
                GlStateManager.scalef(1.0f, -1.0f, 1.0f);
                float sc = block instanceof DoorBlock ? 20.0f : 30.0f;
                GlStateManager.scalef(sc, sc, sc);
                GlStateManager.rotatef(30.0f, 1.0f, 0.0f, 0.0f);
                GlStateManager.rotatef(225.0f, 0.0f, 1.0f, 0.0f);
                GlStateManager.translatef(-0.5f, -0.5f, -0.5f);
                client.getTextureManager().bindTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEX);
                GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);
                if (block instanceof DoorBlock && state.contains(DoorBlock.HALF)) {
                    renderBlockUnit(brm, state.with(DoorBlock.HALF, DoubleBlockHalf.LOWER));
                    GlStateManager.translatef(0.0f, 1.0f, 0.0f);
                    renderBlockUnit(brm, state.with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
                } else {
                    renderBlockUnit(brm, state);
                }
                GlStateManager.popMatrix();
                ctx.draw();
            }

            Path outFile = dir.resolve(String.format(Locale.ROOT, "block_sheet_%02d.png", sheet + 1));
            try (NativeImage img = ScreenshotUtils.method_1663(sheetFb.textureWidth, sheetFb.textureHeight, sheetFb)) {
                img.writeFile(outFile);
            } finally {
                sheetFb.endWrite();
                client.getFramebuffer().beginWrite(true);
                GlStateManager.popMatrix();
                GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.popMatrix(); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
            }
        }

        // Dedicated BER & fixed-block hero sheet (4x2 large 3D views)
        renderHeroBerSheet(client, sheetFb, dir.resolve("block_ber_hero.png"));
        return new int[]{blocks.size(), totalSheets};
    }

    private static void renderActiveBlockSheet(MinecraftClient client, Framebuffer sheetFb,
            List<String> layoutWarnings) throws Exception {
        String[] activeIds = {
                "macerator", "extractor", "compressor", "electric_furnace",
                "recycler", "induction_furnace", "blast_furnace", "coke_kiln",
                "burning_box", "fermenter", "fluid_bottler", "canner",
                "solid_canner", "liquid_heat_exchanger", "electrolyzer", "ore_washer",
                "thermal_centrifuge", "generator", "geothermal_generator", "stirling_generator",
                "cropmatron", "nuclear_reactor", "lv_transformer", "mv_transformer",
                "hv_transformer", "ev_transformer", "chargepad_batbox", "chargepad_cesu",
                "chargepad_mfe", "chargepad_mfsu", "teleporter", "terraformer",
                "rci_rsh", "rci_lzh", "luminator", "luminator_flat"
        };
        int logicalW = 640, logicalH = 400;
        int cols = 6, rows = 6, cellW = 104, cellH = 62, startX = 8, startY = 22;
        net.minecraft.client.render.block.BlockRenderManager brm = client.getBlockRenderManager();
        net.minecraft.client.render.model.BakedModel missingModel = client.getBakedModelManager().getMissingModel();

        GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.pushMatrix(); GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0, logicalW, logicalH, 0.0, 1000.0, 21000.0); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix(); GlStateManager.loadIdentity(); GlStateManager.translatef(0.0f, 0.0f, -11000.0f);
        DiffuseLighting.enableForItems();

        sheetFb.beginWrite(true);
        GlStateManager.clearColor(0.12f, 0.14f, 0.18f, 1.0f);
        GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);

        Draw119 ctx = Draw119.of();
        ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal("Active LIT=true Block States Audit (36 lit blocks)"), 10, 6, 0xFFFFFF, false);
        for (int i = 0; i < activeIds.length; i++) {
            int cx = startX + (i % cols) * cellW;
            int cy = startY + (i / cols) * cellH;
            ctx.fill(cx + 2, cy + 2, cx + cellW - 2, cy + 44, 0xFF2D333E);
            String lbl = activeIds[i];
            float lScale = Math.min(0.55f, (cellW - 8.0f) / Math.max(1, client.textRenderer.getStringWidth(lbl)));
            ctx.push2d();
            ctx.translate2d(cx + 4, cy + 47, 0.0f);
            ctx.scale2d(lScale, lScale, 1.0f);
            ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal(lbl), 0, 0, 0xFFEAEAEA, false);
            ctx.pop2d();
        }
        ctx.draw();

        GlStateManager.enableDepthTest();
        for (int i = 0; i < activeIds.length; i++) {
            int cx = startX + (i % cols) * cellW;
            int cy = startY + (i / cols) * cellH;
            Block blk = Reg119.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, activeIds[i]));
            BlockState st = blk.getDefaultState();
            if (st.contains(Properties.LIT)) {
                st = st.with(Properties.LIT, true);
            } else {
                layoutWarnings.add("active_sheet missing LIT property on " + activeIds[i]);
            }
            if (brm.getModel(st) == missingModel) {
                layoutWarnings.add("active_sheet missing BakedModel for LIT=true on " + activeIds[i]);
            }
            boolean emissiveLight = "luminator".equals(activeIds[i]) || "luminator_flat".equals(activeIds[i]);
            if (emissiveLight) {
                //? if >=1.19.3 {
                /*GlStateManager.setShaderLights(
                        new Vector3f(0.0f, -1.0f, 1.0f).normalize(),
                        new Vector3f(0.0f, 0.0f, 1.0f));
                *///?} else {
                net.minecraft.client.render.DiffuseLighting.enableForItems();
                //?}
            }
            GlStateManager.pushMatrix();
            GlStateManager.translatef(cx + cellW * 0.5f, cy + 24.0f, 150.0f);
            GlStateManager.scalef(26.0f, -26.0f, 26.0f);
            GlStateManager.rotatef(30.0f, 1.0f, 0.0f, 0.0f);
            GlStateManager.rotatef(225.0f, 0.0f, 1.0f, 0.0f);
            GlStateManager.translatef(-0.5f, -0.5f, -0.5f);
            client.getTextureManager().bindTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEX);
            GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);
            renderBlockUnit(brm, st);
            GlStateManager.popMatrix();
            ctx.draw();
            if (emissiveLight) {
                DiffuseLighting.enableForItems();
            }
        }

        Path outDir = java.nio.file.Paths.get("screenshots", "active_blocks");
        Files.createDirectories(outDir);
        try (NativeImage img = ScreenshotUtils.method_1663(sheetFb.textureWidth, sheetFb.textureHeight, sheetFb)) {
            img.writeFile(outDir.resolve("active_sheet.png"));
        } finally {
            sheetFb.endWrite();
            client.getFramebuffer().beginWrite(true);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.popMatrix(); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        }
    }

    private static void renderSpecialStatesSheet(MinecraftClient client, Framebuffer sheetFb,
            List<String> layoutWarnings) throws Exception {
        int logicalW = 640, logicalH = 400;
        net.minecraft.client.render.block.BlockRenderManager brm = client.getBlockRenderManager();
        net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher berd = net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher.INSTANCE;
        java.util.function.Function<net.minecraft.util.Identifier, net.minecraft.client.texture.Sprite> atlas = client.getSpriteAtlas()::getSprite;

        GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.pushMatrix(); GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0, logicalW, logicalH, 0.0, 1000.0, 21000.0); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix(); GlStateManager.loadIdentity(); GlStateManager.translatef(0.0f, 0.0f, -11000.0f);
        DiffuseLighting.enableForItems();

        sheetFb.beginWrite(true);
        GlStateManager.clearColor(0.14f, 0.16f, 0.20f, 1.0f);
        GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);

        Draw119 ctx = Draw119.of();
        ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal("Special States: Crops 0..7, Rubber Axes, Open-Bay Tanks + Fluids, Pipes, Panes"), 10, 6, 0xFFFFFF, false);

        String[] labels = new String[24];
        for (int s = 0; s < 8; s++) labels[s] = "crop stage=" + s;
        labels[8] = "rubber_log_wet (Y)";
        labels[9] = "rubber_log_wet (X)";
        labels[10] = "rubber_log_wet (Z)";
        labels[11] = "fluid_pipe (N+E+U)";
        labels[12] = "bronze_tank (water)";
        labels[13] = "iron_tank (coolant)";
        labels[14] = "steel_tank (hot_cool)";
        labels[15] = "iridium_tank (uu_mat)";
        labels[16] = "steam_tank (lava)";
        labels[17] = "reinforced_door";
        labels[18] = "glass_pane (N+S)";
        labels[19] = "cf_wall_blue";
        labels[20] = "fluid:uu_matter";
        labels[21] = "fluid:coolant";
        labels[22] = "fluid:creosote";
        labels[23] = "fluid:dist_water";

        int cols = 6, cellW = 104, cellH = 92, startX = 8, startY = 22;
        for (int i = 0; i < 24; i++) {
            int cx = startX + (i % cols) * cellW;
            int cy = startY + (i / cols) * cellH;
            ctx.fill(cx + 2, cy + 2, cx + cellW - 2, cy + 74, 0xFF2D3440);
            ctx.push2d();
            ctx.translate2d(cx + 4, cy + 77, 0.0f);
            ctx.scale2d(0.55f, 0.55f, 1.0f);
            ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal(labels[i]), 0, 0, 0xFFEAEAEA, false);
            ctx.pop2d();
        }
        ctx.draw();

        GlStateManager.enableDepthTest();
        String[] fluidSpriteIds = {"uu_matter", "coolant", "creosote", "distilled_water"};
        for (int i = 0; i < 24; i++) {
            int cx = startX + (i % cols) * cellW;
            int cy = startY + (i / cols) * cellH;
            if (i >= 20) {
                Sprite sp = atlas.apply(new Identifier(Ic2PortFabric1201.MOD_ID, "block/fluid/" + fluidSpriteIds[i - 20] + "_still"));
                ctx.drawSprite(cx + 32, cy + 18, 0, 40, 40, sp);
                ctx.draw();
                continue;
            }
            GlStateManager.pushMatrix();
            GlStateManager.translatef(cx + 52.0f, cy + 40.0f, 160.0f);
            GlStateManager.scalef(1.0f, -1.0f, 1.0f);
            float sc = (i == 17) ? 24.0f : 38.0f;
            GlStateManager.scalef(sc, sc, sc);
            GlStateManager.rotatef(28.0f, 1.0f, 0.0f, 0.0f);
            GlStateManager.rotatef(220.0f, 0.0f, 1.0f, 0.0f);
            GlStateManager.translatef(-0.5f, -0.5f, -0.5f);
            client.getTextureManager().bindTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEX);
            GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);
            if (i < 8) {
                BlockState cs = Reg119.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, "crop"))
                        .getDefaultState().with(CropBlock1201.STAGE, i);
                renderBlockUnit(brm, cs);
            } else if (i <= 10) {
                net.minecraft.util.math.Direction.Axis ax = i == 8 ? Direction.Axis.Y
                        : (i == 9 ? Direction.Axis.X : Direction.Axis.Z);
                BlockState ls = Reg119.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, "rubber_log_wet"))
                        .getDefaultState().with(Properties.AXIS, ax);
                renderBlockUnit(brm, ls);
            } else if (i == 11) {
                BlockState ps = Reg119.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, "fluid_pipe"))
                        .getDefaultState().with(Properties.NORTH, true).with(Properties.EAST, true).with(Properties.UP, true);
                renderBlockUnit(brm, ps);
            } else if (i <= 16) {
                String[] tkIds = {"bronze_tank", "iron_tank", "steel_tank", "iridium_tank", "steam_tank"};
                String[] tkFluids = {"minecraft:water", "ic2port:coolant", "ic2port:hot_coolant", "ic2port:uu_matter", "minecraft:lava"};
                Block tkBlk = Reg119.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, tkIds[i - 12]));
                com.ic2port.fabric.v114.fluid.TankBlockEntity1201 tkBe = new TankBlockEntity1201(tkBlk.getDefaultState());
                Fluid fl = Reg119.FLUID.get(new Identifier(tkFluids[i - 12]));
                try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
                    tkBe.tank.insert(FluidVariant.of(fl), tkBe.capacity() * 3 / 5, tx);
                    tx.commit();
                }
                renderBlockUnit(brm, tkBlk.getDefaultState());
                net.minecraft.client.render.block.entity.BlockEntityRenderer<com.ic2port.fabric.v114.fluid.TankBlockEntity1201> tkR = berd.get(tkBe);
                if (tkR != null) tkR.render(tkBe, 0.0, 0.0, 0.0, 0.5f, -1);
            } else if (i == 17) {
                BlockState ds = Reg119.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, "reinforced_door")).getDefaultState();
                renderBlockUnit(brm, ds.with(DoorBlock.HALF, DoubleBlockHalf.LOWER));
                GlStateManager.translatef(0.0f, 1.0f, 0.0f);
                renderBlockUnit(brm, ds.with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            } else if (i == 18) {
                BlockState gp = Reg119.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, "reinforced_glass_pane"))
                        .getDefaultState().with(Properties.NORTH, true).with(Properties.SOUTH, true);
                renderBlockUnit(brm, gp);
            } else {
                BlockState cf = Reg119.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, "construction_foam_wall_blue")).getDefaultState();
                renderBlockUnit(brm, cf);
            }
            GlStateManager.popMatrix();
            ctx.draw();
        }

        Path outDir = java.nio.file.Paths.get("screenshots", "special_states");
        Files.createDirectories(outDir);
        try (NativeImage img = ScreenshotUtils.method_1663(sheetFb.textureWidth, sheetFb.textureHeight, sheetFb)) {
            // Verify tank fluid bay center contains rendered, bright, distinct fluid colors
            Set<Integer> fluidSignatures = new HashSet<>();
            for (int t = 12; t <= 16; t++) {
                int cx = startX + (t % cols) * cellW;
                int cy = startY + (t / cols) * cellH;
                int x0 = (cx + 38) * 2, y0 = (cy + 26) * 2;
                if (countRectColors(img, x0, y0, 56, 56) < 2) {
                    layoutWarnings.add("special_states missing visible fluid inside tank #" + (t - 12));
                }
                int maxLum = 0;
                long rSum = 0, gSum = 0, bSum = 0;
                int samples = 0;
                for (int dy = 0; dy < 56; dy += 4) {
                    for (int dx = 0; dx < 56; dx += 4) {
                        int abgr = img.getPixelRgba(Math.min(img.getWidth() - 1, x0 + dx),
                                Math.min(img.getHeight() - 1, y0 + dy));
                        int r = abgr & 0xFF, g = (abgr >> 8) & 0xFF, b = (abgr >> 16) & 0xFF;
                        int lum = (r * 3 + g * 6 + b) / 10;
                        if (lum > maxLum) maxLum = lum;
                        rSum += r; gSum += g; bSum += b;
                        samples++;
                    }
                }
                if (maxLum <= 55) {
                    layoutWarnings.add("special_states dark/black fluid inside tank #" + (t - 12) + " (maxLum=" + maxLum + ")");
                }
                if (samples > 0) {
                    int qr = (int) (rSum / samples / 16);
                    int qg = (int) (gSum / samples / 16);
                    int qb = (int) (bSum / samples / 16);
                    fluidSignatures.add((qr << 16) | (qg << 8) | qb);
                }
            }
            if (fluidSignatures.size() < 3) {
                layoutWarnings.add("special_states open-tank fluids look identical (" + fluidSignatures.size() + " distinct avg colors)");
            }
            img.writeFile(outDir.resolve("special_states_sheet.png"));
        } finally {
            sheetFb.endWrite();
            client.getFramebuffer().beginWrite(true);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.popMatrix(); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        }
    }

    private static void renderArmorAndBoatSheet(MinecraftClient client, Framebuffer sheetFb,
            List<String> layoutWarnings) throws Exception {
        int logicalW = 640, logicalH = 400;
        Path outDir = java.nio.file.Paths.get("screenshots", "audit_armor");
        Files.createDirectories(outDir);

        String[][] sets = {
                {"Bronze", "bronze_helmet", "bronze_chestplate", "bronze_leggings", "bronze_boots"},
                {"Hazmat", "hazmat_helmet", "hazmat_chestplate", "hazmat_leggings", "rubber_boots"},
                {"NanoSuit", "nano_helmet", "nano_chestplate", "nano_leggings", "nano_boots"},
                {"Quantum", "quantum_helmet", "quantum_chestplate", "quantum_leggings", "quantum_boots"},
                {"AlloyChest", "", "alloy_chestplate", "", ""},
                {"Jetpack", "solar_helmet", "jetpack", "", "static_boots"},
                {"ElJetpack", "nightvision_goggles", "electric_jetpack", "", "rubber_boots"},
                {"Packs1", "", "batpack", "", ""},
                {"Packs2", "", "advanced_batpack", "", ""},
                {"Packs3", "", "energy_pack", "", ""},
                {"Packs4", "", "lappack", "", ""},
                {"CFPack", "", "cf_pack", "", ""},
                {"MiscArmor", "hazmat_helmet", "quantum_chestplate", "nano_leggings", "static_boots"}
        };

        net.minecraft.client.render.entity.model.BipedEntityModel<net.minecraft.entity.LivingEntity> baseModel = new net.minecraft.client.render.entity.model.PlayerEntityModel<LivingEntity>(0.0f, false);
        net.minecraft.client.render.entity.model.BipedEntityModel<net.minecraft.entity.LivingEntity> innerArmor = new BipedEntityModel<LivingEntity>(0.5f);
        net.minecraft.client.render.entity.model.BipedEntityModel<net.minecraft.entity.LivingEntity> outerArmor = new BipedEntityModel<LivingEntity>(1.0f);
        //? if >=1.19.3 {
        /*var boatModel = new BoatEntityModel(loader.getModelPart(EntityModelLayers.createBoat(BoatEntity.Type.OAK)));
        *///?} elif >=1.19 {
        /*var boatModel = new BoatEntityModel(loader.getModelPart(EntityModelLayers.createBoat(BoatEntity.Type.OAK)), false);*/
        //?} else {
        net.minecraft.client.render.entity.model.BoatEntityModel boatModel = new BoatEntityModel();
        //?}
        Identifier steveSkin = DefaultSkinHelper.getTexture();

        GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.pushMatrix(); GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0, logicalW, logicalH, 0.0, 1000.0, 21000.0); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix(); GlStateManager.loadIdentity(); GlStateManager.translatef(0.0f, 0.0f, -11000.0f);
        DiffuseLighting.enableForItems();

        sheetFb.beginWrite(true);
        GlStateManager.clearColor(0.14f, 0.16f, 0.20f, 1.0f);
        GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);

        Draw119 ctx = Draw119.of();
        ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal("Worn Armor Sets (13) & IC2 Boats (3) Audit"), 10, 6, 0xFFFFFF, false);

        int cols = 8, cellW = 78, cellH = 175, startX = 8, startY = 24;
        try {
            for (int i = 0; i < sets.length; i++) {
                int cx = startX + (i % cols) * cellW;
                int cy = startY + (i / cols) * cellH;
                ctx.fill(cx + 2, cy + 2, cx + cellW - 2, cy + cellH - 18, 0xFF2B313C);
                float ls = Math.min(0.8f, (cellW - 8.0f) / Math.max(1, client.textRenderer.getStringWidth(sets[i][0])));
                ctx.push2d();
                ctx.translate2d(cx + 4, cy + cellH - 14, 0.0f);
                ctx.scale2d(ls, ls, 1.0f);
                ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal(sets[i][0]), 0, 0, 0xFFEAEAEA, false);
                ctx.pop2d();
            }
            String[] boatKinds = {"rubber", "carbon", "electric"};
            for (int b = 0; b < boatKinds.length; b++) {
                int slotIdx = sets.length + b;
                int cx = startX + (slotIdx % cols) * cellW;
                int cy = startY + (slotIdx / cols) * cellH;
                ctx.fill(cx + 2, cy + 2, cx + cellW - 2, cy + cellH - 18, 0xFF2B313C);
                String lbl = "boat_" + boatKinds[b];
                float ls = Math.min(0.8f, (cellW - 8.0f) / Math.max(1, client.textRenderer.getStringWidth(lbl)));
                ctx.push2d();
                ctx.translate2d(cx + 4, cy + cellH - 14, 0.0f);
                ctx.scale2d(ls, ls, 1.0f);
                ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal(lbl), 0, 0, 0xFFEAEAEA, false);
                ctx.pop2d();
            }
            ctx.draw();

            GlStateManager.enableDepthTest();
            for (int i = 0; i < sets.length; i++) {
                int cx = startX + (i % cols) * cellW;
                int cy = startY + (i / cols) * cellH;
                GlStateManager.pushMatrix();
                GlStateManager.translatef(cx + 39.0f, cy + 54.0f, 150.0f);
                GlStateManager.scalef(46.0f, 46.0f, 46.0f);
                GlStateManager.rotatef(-12.0f, 1.0f, 0.0f, 0.0f);
                GlStateManager.rotatef(205.0f, 0.0f, 1.0f, 0.0f);
                GlStateManager.enableTexture();
                GlStateManager.disableCull();
                GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);

                baseModel.setVisible(true);
                client.getTextureManager().bindTexture(steveSkin);
                renderBipedParts(baseModel, 0.0625f);

                for (int s = 1; s <= 4; s++) {
                    if (sets[i][s].isEmpty()) continue;
                    Item piece = Reg119.ITEM.get(new Identifier(Ic2PortFabric1201.MOD_ID, sets[i][s]));
                    if (!(piece instanceof ArmorItem)) continue; ArmorItem armor = (ArmorItem) (piece); 
                    boolean legs = (s == 3);
                    BipedEntityModel<LivingEntity> armorModel = legs ? innerArmor : outerArmor;
                    armorModel.setVisible(false);
                    if (s == 1) {
                        armorModel.head.visible = true;
                        armorModel.helmet.visible = true;
                    } else if (s == 2) {
                        armorModel.torso.visible = true;
                        armorModel.rightArm.visible = true;
                        armorModel.leftArm.visible = true;
                    } else if (s == 3) {
                        armorModel.torso.visible = true;
                        armorModel.rightLeg.visible = true;
                        armorModel.leftLeg.visible = true;
                    } else {
                        armorModel.rightLeg.visible = true;
                        armorModel.leftLeg.visible = true;
                    }
                    String matName = armor.getMaterial().getName();
                    int colon = matName.indexOf(':');
                    if (colon >= 0) matName = matName.substring(colon + 1);
                    Identifier armorTex = new Identifier(Ic2PortFabric1201.MOD_ID,
                            "textures/models/armor/" + matName + "_layer_" + (legs ? "2" : "1") + ".png");
                    client.getTextureManager().bindTexture(armorTex);
                    renderBipedParts(armorModel, 0.0625f);
                }
                GlStateManager.enableCull();
                GlStateManager.popMatrix();
                ctx.draw();
            }

            for (int b = 0; b < boatKinds.length; b++) {
                int slotIdx = sets.length + b;
                int cx = startX + (slotIdx % cols) * cellW;
                int cy = startY + (slotIdx / cols) * cellH;
                Identifier boatTex = new Identifier(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_" + boatKinds[b] + ".png");
                GlStateManager.pushMatrix();
                GlStateManager.translatef(cx + 39.0f, cy + 88.0f, 150.0f);
                GlStateManager.scalef(22.0f, 22.0f, 22.0f);
                GlStateManager.rotatef(-24.0f, 1.0f, 0.0f, 0.0f);
                GlStateManager.rotatef(45.0f, 0.0f, 1.0f, 0.0f);
                GlStateManager.enableTexture();
                GlStateManager.disableCull();
                GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);
                client.getTextureManager().bindTexture(boatTex);
                renderBoatHull(boatModel, 0.0625f);
                GlStateManager.enableCull();
                GlStateManager.popMatrix();
                ctx.draw();
            }

            try (NativeImage img = ScreenshotUtils.method_1663(sheetFb.textureWidth, sheetFb.textureHeight, sheetFb)) {
                for (int c = 0; c < sets.length + boatKinds.length; c++) {
                    int cx = startX + (c % cols) * cellW;
                    int cy = startY + (c / cols) * cellH;
                    if (countRectColors(img, (cx + 12) * 2, (cy + 20) * 2, 100, 220) < 3) {
                        layoutWarnings.add("armor_sheet blank cell #" + c);
                    }
                }
                img.writeFile(outDir.resolve("armor_sheet.png"));
            }
        } finally {
            sheetFb.endWrite();
            client.getFramebuffer().beginWrite(true);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.popMatrix(); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        }
        // CRIT-1: ArmorFeatureRenderer.getArmorTexture must resolve IC2 armor textures without InvalidIdentifierException.
        {
            net.minecraft.client.render.entity.feature.ArmorFeatureRenderer<?, ?, ?> armorFeature = null;
            Object playerRenderer = null;
            Object dispatcher = client.getEntityRenderManager();
            for (java.lang.reflect.Field df : dispatcher.getClass().getDeclaredFields()) {
                if (!java.util.Map.class.isAssignableFrom(df.getType())) continue;
                df.setAccessible(true);
                Object mapObj = df.get(dispatcher);
                if (mapObj instanceof java.util.Map<?, ?>) {
                    Object candidate = ((java.util.Map<?, ?>) mapObj).get("default");
                    if (candidate != null) {
                        playerRenderer = candidate;
                        break;
                    }
                }
            }
            if (playerRenderer != null) {
                for (Class<?> cls = playerRenderer.getClass(); cls != null && armorFeature == null; cls = cls.getSuperclass()) {
                    for (java.lang.reflect.Field field : cls.getDeclaredFields()) {
                        if (!java.util.List.class.isAssignableFrom(field.getType())) continue;
                        field.setAccessible(true);
                        Object val = field.get(playerRenderer);
                        if (val instanceof java.util.List<?>) {
                            for (Object feat : (java.util.List<?>) val) {
                                if (feat instanceof net.minecraft.client.render.entity.feature.ArmorFeatureRenderer) {
                                    armorFeature = (net.minecraft.client.render.entity.feature.ArmorFeatureRenderer<?, ?, ?>) feat;
                                    break;
                                }
                            }
                        }
                        if (armorFeature != null) break;
                    }
                }
            }
            if (armorFeature == null) {
                throw new AssertionError("CRIT-1: could not locate ArmorFeatureRenderer on default player renderer");
            }
            java.util.List<java.lang.reflect.Method> texMethods = new java.util.ArrayList<java.lang.reflect.Method>();
            for (java.lang.reflect.Method m : net.minecraft.client.render.entity.feature.ArmorFeatureRenderer.class.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if (m.getReturnType() == Identifier.class && pt.length >= 2
                        && pt[0] == ArmorItem.class && pt[1] == boolean.class) {
                    m.setAccessible(true);
                    texMethods.add(m);
                }
            }
            if (texMethods.size() < 2) {
                throw new AssertionError("CRIT-1: expected both ArmorFeatureRenderer texture methods on 1.14.4, found " + texMethods.size());
            }
            String[][] critCases = {
                {"bronze_chestplate", "bronze", "1"},
                {"nano_chestplate", "nano", "1"},
                {"quantum_leggings", "quantum", "2"},
                {"jetpack", "jetpack", "1"}
            };
            for (java.lang.reflect.Method texMethod : texMethods) {
                for (String[] tc : critCases) {
                    Item armorItem = ModItems1201.byId(tc[0]);
                    if (!(armorItem instanceof ArmorItem)) {
                        throw new AssertionError("CRIT-1: missing ArmorItem " + tc[0]);
                    }
                    boolean legs = "2".equals(tc[2]);
                    Object res = texMethod.getParameterCount() == 2
                            ? texMethod.invoke(armorFeature, (ArmorItem) armorItem, legs)
                            : texMethod.invoke(armorFeature, (ArmorItem) armorItem, legs, (String) null);
                    Identifier texId = (Identifier) res;
                    Identifier expected = new Identifier("ic2port", "textures/models/armor/" + tc[1] + "_layer_" + tc[2] + ".png");
                    if (!expected.equals(texId)) {
                        throw new AssertionError("CRIT-1: " + texMethod.getName() + "(" + tc[0] + ") returned " + texId + " expected " + expected);
                    }
                    boolean present;
                    try (net.minecraft.resource.Resource _r = client.getResourceManager().getResource(texId)) { present = _r != null; } catch (Exception _ignored) { present = false; }
                    if (!present) {
                        throw new AssertionError("CRIT-1: missing armor texture resource " + texId);
                    }
                }
            }
        }

    }

    private static void renderHeroBerSheet(MinecraftClient client, Framebuffer sheetFb, Path outPath) throws Exception {
        int logicalW = 640, logicalH = 400;
        net.minecraft.client.render.block.BlockRenderManager brm = client.getBlockRenderManager();
        net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher berd = net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher.INSTANCE;

        String[] labels = {
                "personal_chest (CLOSED)", "personal_chest (OPEN)",
                "wind_kinetic + rotor_carbon", "water_kinetic + rotor_iron",
                "insulated_tin_cable (N+E+U)", "chargepad_batbox",
                "scaffold_wood", "bronze_tank (+fluid BER)"
        };

        GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.pushMatrix(); GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0, logicalW, logicalH, 0.0, 1000.0, 21000.0); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix(); GlStateManager.loadIdentity(); GlStateManager.translatef(0.0f, 0.0f, -11000.0f);
        DiffuseLighting.enableForItems();

        sheetFb.beginWrite(true);
        GlStateManager.clearColor(0.14f, 0.16f, 0.20f, 1.0f);
        GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);

        Draw119 ctx = Draw119.of();
        ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal("Hero 3D Block & BlockEntityRenderer Visual Verification"), 12, 8, 0xFFFFFF, false);

        int cols = 4, cellW = 154, cellH = 180, startX = 12, startY = 26;
        for (int i = 0; i < 8; i++) {
            int cx = startX + (i % cols) * cellW;
            int cy = startY + (i / cols) * cellH;
            ctx.fill(cx, cy, cx + cellW - 6, cy + cellH - 22, 0xFF424A58);
            ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal(labels[i]), cx + 4, cy + cellH - 18, 0xFFEFEFEF, false);
        }
        ctx.draw();

        GlStateManager.enableDepthTest();
        for (int i = 0; i < 8; i++) {
            int cx = startX + (i % cols) * cellW;
            int cy = startY + (i / cols) * cellH;
            GlStateManager.pushMatrix();
            GlStateManager.translatef(cx + 74.0f, cy + 82.0f, 180.0f);
            GlStateManager.scalef(1.0f, -1.0f, 1.0f);
            float sc = (i == 2 || i == 3) ? 24.0f : 56.0f;
            GlStateManager.scalef(sc, sc, sc);
            GlStateManager.rotatef(26.0f, 1.0f, 0.0f, 0.0f);
            GlStateManager.rotatef(215.0f, 0.0f, 1.0f, 0.0f);
            GlStateManager.translatef(-0.5f, -0.5f, -0.5f);
            client.getTextureManager().bindTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEX);
            GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);

            if (i == 0 || i == 1) {
                Block safeBlk = Reg119.BLOCK.get(new Identifier("ic2port", "personal_chest"));
                com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 safeBe = new SpecialMachineBlockEntity1201(safeBlk.getDefaultState());
                if (i == 1) safeBe.onInvOpen(null);
                renderBlockUnit(brm, safeBlk.getDefaultState());
                net.minecraft.client.render.block.entity.BlockEntityRenderer<com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201> safeR = berd.get(safeBe);
                if (safeR != null) safeR.render(safeBe, 0.0, 0.0, 0.0, 0.5f, -1);
            } else if (i == 2) {
                Block wgBlk = Reg119.BLOCK.get(new Identifier("ic2port", "wind_kinetic_generator"));
                com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 wgBe = new GeneratorBlockEntity1201(wgBlk.getDefaultState());
                wgBe.insertFuel(item("rotor_carbon", 1));
                renderBlockUnit(brm, wgBlk.getDefaultState());
                net.minecraft.client.render.block.entity.BlockEntityRenderer<com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201> wgR = berd.get(wgBe);
                if (wgR != null) wgR.render(wgBe, 0.0, 0.0, 0.0, 0.5f, -1);
            } else if (i == 3) {
                Block wkBlk = Reg119.BLOCK.get(new Identifier("ic2port", "water_kinetic_generator"));
                com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 wkBe = new GeneratorBlockEntity1201(wkBlk.getDefaultState());
                wkBe.insertFuel(item("rotor_iron", 1));
                renderBlockUnit(brm, wkBlk.getDefaultState());
                net.minecraft.client.render.block.entity.BlockEntityRenderer<com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201> wkR = berd.get(wkBe);
                if (wkR != null) wkR.render(wkBe, 0.0, 0.0, 0.0, 0.5f, -1);
            } else if (i == 4) {
                Block cableBlk = Reg119.BLOCK.get(new Identifier("ic2port", "insulated_tin_cable"));
                BlockState cState = cableBlk.getDefaultState()
                        .with(Properties.NORTH, true).with(Properties.EAST, true).with(Properties.UP, true);
                renderBlockUnit(brm, cState);
            } else if (i == 5) {
                renderBlockUnit(brm, Reg119.BLOCK.get(new Identifier("ic2port", "chargepad_batbox")).getDefaultState());
            } else if (i == 6) {
                renderBlockUnit(brm, Reg119.BLOCK.get(new Identifier("ic2port", "scaffold_wood")).getDefaultState());
            } else {
                Block tBlk = Reg119.BLOCK.get(new Identifier("ic2port", "bronze_tank"));
                com.ic2port.fabric.v114.fluid.TankBlockEntity1201 tBe = new TankBlockEntity1201(tBlk.getDefaultState());
                try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
                    tBe.tank.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 8, tx);
                    tx.commit();
                }
                renderBlockUnit(brm, tBlk.getDefaultState());
                net.minecraft.client.render.block.entity.BlockEntityRenderer<com.ic2port.fabric.v114.fluid.TankBlockEntity1201> tR = berd.get(tBe);
                if (tR != null) tR.render(tBe, 0.0, 0.0, 0.0, 0.5f, -1);
            }
            GlStateManager.popMatrix();
            ctx.draw();
        }

        try (NativeImage img = ScreenshotUtils.method_1663(sheetFb.textureWidth, sheetFb.textureHeight, sheetFb)) {
            img.writeFile(outPath);
        } finally {
            sheetFb.endWrite();
            client.getFramebuffer().beginWrite(true);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.popMatrix(); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        }
    }

    private static int countSampleColors(NativeImage img) {
        Set<Integer> colors = new HashSet<>();
        int stepX = Math.max(1, img.getWidth() / 40);
        int stepY = Math.max(1, img.getHeight() / 40);
        for (int y = 0; y < img.getHeight(); y += stepY) {
            for (int x = 0; x < img.getWidth(); x += stepX) {
                colors.add(img.getPixelRgba(x, y));
                if (colors.size() >= 16) return colors.size();
            }
        }
        return colors.size();
    }

    private static void renderShowcaseGrid(MinecraftClient client, Framebuffer fb, Path outPath) throws Exception {
        String[] showcaseIds = {
                "rubber_log", "rubber_log_wet", "rubber_log_dry", "rubber_leaves", "rubber_sapling", "macerator",
                "batbox", "chargepad_batbox", "coke_kiln", "coke_kiln_hatch", "luminator", "luminator_flat",
                "reinforced_glass", "scaffold_wood", "sheet_rubber", "nuke", "plasma_launcher", "bronze_tank",
                "barrel", "copper_cable", "glass_fiber_cable", "mining_drill", "diamond_drill", "nano_saber",
                "re_battery", "lapotron_crystal", "overclocker_upgrade", "electronic_circuit", "advanced_circuit", "uranium_fuel_rod",
                "rsh_condensator", "treetap", "electric_treetap", "iron_fence", "industrial_workbench", "uu_assembly_bench"
        };
        Files.createDirectories(outPath.getParent());
        GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.pushMatrix(); GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0, LOGICAL_W, LOGICAL_H, 0.0, 1000.0, 21000.0); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix(); GlStateManager.loadIdentity(); GlStateManager.translatef(0.0f, 0.0f, -11000.0f);
        DiffuseLighting.enableForItems();

        fb.beginWrite(true);
        GlStateManager.clearColor(0.22f, 0.24f, 0.28f, 1.0f);
        GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);

        Draw119 ctx = Draw119.of();
        ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal("IC2 Experimental Showcase (Authentic Textures & Models)"), 12, 8, 0xFFFFFF, false);
        int cols = 6;
        int cellW = 70;
        int cellH = 48;
        int startX = 16;
        int startY = 26;
        for (int i = 0; i < showcaseIds.length; i++) {
            String id = showcaseIds[i];
            int col = i % cols;
            int row = i / cols;
            int ix = startX + col * cellW + 18;
            int iy = startY + row * cellH + 4;
            ItemStack st = item(id, 1);
            check(!st.isEmpty(), "showcase item exists: " + id);
            ctx.fill(ix - 2, iy - 2, ix + 18, iy + 18, 0xFF8B8B8B);
            ctx.drawItem(st, ix, iy);
            String label = id.length() > 12 ? id.substring(0, 12) : id;
            int lw = client.textRenderer.getStringWidth(label);
            ctx.drawText(client.textRenderer, com.ic2port.fabric.v114.util.Text119.literal(label), ix + 8 - lw / 2, iy + 22, 0xE8E8E8, false);
        }
        ctx.draw();

        try (NativeImage img = ScreenshotUtils.method_1663(fb.textureWidth, fb.textureHeight, fb)) {
            int distinct = countSampleColors(img);
            check(distinct >= 12, "showcase rendered cleanly (colors=" + distinct + ")");
            img.writeFile(outPath);
        } finally {
            fb.endWrite();
            client.getFramebuffer().beginWrite(true);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION); GlStateManager.popMatrix(); GlStateManager.matrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        }
        LOGGER.info("ic2port client selftest: rendered 36-item visual showcase cleanly");
    }

    private static void checkNoRawKeys(String label, String text) {
        for (String prefix : new String[]{"ic2port.", "block.", "item.", "screen.", "tooltip.", "hud.", "message."}) {
            check(!text.contains(prefix), label + " contains untranslated key: " + text);
        }
    }

    private static void smokeTest3DRenderers(MinecraftClient client) {
        net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher berd = net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher.INSTANCE;

        // RotorBlockEntityRenderer1201 (both empty and with rotor_carbon installed)
        Block windGen = Reg119.BLOCK.get(new Identifier("ic2port", "wind_kinetic_generator"));
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 genBe = new GeneratorBlockEntity1201(windGen.getDefaultState());
        net.minecraft.client.render.block.entity.BlockEntityRenderer<com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201> rotorRenderer = berd.get(genBe);
        check(rotorRenderer instanceof RotorBlockEntityRenderer1201, "RotorBlockEntityRenderer1201 registered");
        check(!genBe.hasInstalledRotor(), "empty wind_kinetic_generator reports no installed rotor");
        rotorRenderer.render(genBe, 0.0, 0.0, 0.0, 0.5f, -1);
        genBe.insertFuel(item("rotor_carbon", 1));
        check(genBe.hasInstalledRotor(), "wind_kinetic_generator reports installed rotor after insert");
        rotorRenderer.render(genBe, 0.0, 0.0, 0.0, 0.5f, -1);

        // PersonalSafeRenderer1201 (closed & open)
        Block safeBlock = Reg119.BLOCK.get(new Identifier("ic2port", "personal_chest"));
        check(safeBlock != net.minecraft.block.Blocks.AIR, "personal_chest block registered");
        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 safeBe = new SpecialMachineBlockEntity1201(safeBlock.getDefaultState());
        net.minecraft.client.render.block.entity.BlockEntityRenderer<com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201> safeRenderer = berd.get(safeBe);
        check(safeRenderer instanceof PersonalSafeRenderer1201, "PersonalSafeRenderer1201 registered");
        safeRenderer.render(safeBe, 0.0, 0.0, 0.0, 0.5f, -1);
        safeBe.onInvOpen(null);
        safeRenderer.render(safeBe, 0.0, 0.0, 0.0, 0.5f, -1);

        // Radiation status effect sprite must be loaded (not missing sprite)
        net.minecraft.client.texture.Sprite radSprite = MinecraftClient.getInstance().getStatusEffectSpriteManager()
                .getSprite(RadiationStatusEffect1201.RADIATION);
        check(radSprite != null && !MissingSprite.getMissingSpriteId().equals(radSprite.getId()),
                "radiation status effect sprite loaded (not MissingSprite)");

        // TankFluidRenderer1201
        Block tankBlock = Reg119.BLOCK.get(new Identifier("ic2port", "bronze_tank"));
        com.ic2port.fabric.v114.fluid.TankBlockEntity1201 tankBe = new TankBlockEntity1201(tankBlock.getDefaultState());
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            tankBe.tank.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 4, tx);
            tx.commit();
        }
        net.minecraft.client.render.block.entity.BlockEntityRenderer<com.ic2port.fabric.v114.fluid.TankBlockEntity1201> tankRenderer = berd.get(tankBe);
        check(tankRenderer instanceof TankFluidRenderer1201, "TankFluidRenderer1201 registered");
        tankRenderer.render(tankBe, 0.0, 0.0, 0.0, 0.5f, -1);

        // Ic2HudOverlay1201 fuel jetpack / flight render path
        if (client.player != null) {
            ItemStack jp = item("jetpack", 1);
            ElectricArmorItem1201.addFuel(jp, 15000);
            ElectricArmorItem1201.toggleHoverMode(jp);
            client.player.equipStack(EquipmentSlot.CHEST, jp);
        }

        LOGGER.info("ic2port client selftest: 3D BlockEntityRenderers (Rotor, PersonalSafe, TankFluid) rendered cleanly");
    }

    private static void checkV011ClientChecks(MinecraftClient client) throws Exception {
        check(I18n.hasTranslation("config.ic2port.title") && I18n.hasTranslation("jei.ic2port.info_recycler"),
                "0 config & recycler i18n keys present");
        for (String fk : new String[]{
                "block.ic2port.air", "block.ic2port.biogas", "block.ic2port.biomass",
                "block.ic2port.construction_foam_fluid", "block.ic2port.coolant", "block.ic2port.creosote",
                "block.ic2port.cryotheum", "block.ic2port.distilled_water", "block.ic2port.heavy_water",
                "block.ic2port.hot_coolant", "block.ic2port.hot_water", "block.ic2port.hydrogen",
                "block.ic2port.methane", "block.ic2port.milk", "block.ic2port.oxygen",
                "block.ic2port.pahoehoe_lava", "block.ic2port.steam", "block.ic2port.superheated_steam"
        }) {
            check(I18n.hasTranslation(fk), "missing fluid translation key: " + fk);
        }
        check(ClientSelfTest1201.class.getClassLoader()
                        .getResource("com/ic2port/fabric/v114/compat/Ic2ModMenuApi1201.class") != null,
                "optional ModMenu entrypoint class bytecode present without hard runtime dep");
    }

    private static java.lang.reflect.Method findMethod(Class<?> cls, String name, Class<?>... params) throws NoSuchMethodException {
        Class<?> cur = cls;
        while (cur != null) {
            try {
                java.lang.reflect.Method m = cur.getDeclaredMethod(name, params);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException ignored) {
                cur = cur.getSuperclass();
            }
        }
        throw new NoSuchMethodException(cls.getName() + "." + name);
    }

    private static java.lang.reflect.Method findMethodOrFallback(Class<?> cls, String name, String fallback, Class<?>... params) throws NoSuchMethodException {
        try {
            return findMethod(cls, name, params);
        } catch (NoSuchMethodException ignored) {
            return findMethod(cls, fallback, params);
        }
    }

    private static void renderHandledScreenOffline(ContainerScreen<?> screen, Draw119 ctx,
            MinecraftClient client, int panelX, int panelY, int mx, int my, float delta) throws Exception {
        screen.renderBackground();
        findMethodOrFallback(screen.getClass(), "drawBackground", "method_2389", float.class, int.class, int.class)
                .invoke(screen, delta, mx, my);
        for (net.minecraft.client.gui.Element child : screen.children()) {
            if (child instanceof net.minecraft.client.gui.Drawable) {
                if (client.player == null && child.getClass().getName().startsWith("me.shedaniel.rei.")) continue;
                net.minecraft.client.gui.Drawable drawable = (net.minecraft.client.gui.Drawable) (child); 
                drawable.render(mx, my, delta);
            }
        }
        for (Slot slot : screen.getContainer().slots) {
            if (!com.ic2port.fabric.v114.util.Misc116.slotEnabled(slot)) continue;
            ItemStack st = slot.getStack();
            if (st != null && !st.isEmpty()) {
                int sx = panelX + slot.xPosition;
                int sy = panelY + slot.yPosition;
                ctx.drawItem(st, sx, sy);
                ctx.drawItemInSlot(client.textRenderer, st, sx, sy);
            }
        }
        ctx.push2d();
        ctx.translate2d((float) panelX, (float) panelY, 0.0f);
        findMethodOrFallback(screen.getClass(), "drawForeground", "method_2388", int.class, int.class)
                .invoke(screen, mx, my);
        ctx.pop2d();
        if (client.player != null) {
            findMethodOrFallback(screen.getClass(), "drawMouseoverTooltip", "method_2380", int.class, int.class)
                    .invoke(screen, mx, my);
        }
    }

    private static void checkOptionalCompatPlugins() {
        net.fabricmc.loader.api.FabricLoader loader = net.fabricmc.loader.api.FabricLoader.getInstance();
        if (loader.isModLoaded("roughlyenoughitems")) {
            boolean foundRei = false;
            for (Object ep : loader.getEntrypoints("rei_plugins_v0", Object.class)) {
                if (ep.getClass().getName().equals("com.ic2port.fabric.v114.compat.Ic2ReiPlugin1201")) {
                    foundRei = true;
                    break;
                }
            }
            check(foundRei, "REI loaded but Ic2ReiPlugin1201 not discovered in rei_plugins_v0");
            try {
                Class<?> reiCore = Class.forName("me.shedaniel.rei.RoughlyEnoughItemsCore");
                java.lang.reflect.Method getPlugins = reiCore.getMethod("getPlugins");
                Object pluginsObj = getPlugins.invoke(null);
                boolean registered = false;
                if (pluginsObj instanceof Iterable<?>) {
                    for (Object p : (Iterable<?>) pluginsObj) {
                        if (p != null && p.getClass().getName().equals("com.ic2port.fabric.v114.compat.Ic2ReiPlugin1201")) {
                            registered = true;
                            break;
                        }
                    }
                }
                check(registered, "REI loaded but Ic2ReiPlugin1201 not registered in RoughlyEnoughItemsCore.getPlugins()");
                LOGGER.info("ic2port client selftest: verified REI plugin Ic2ReiPlugin1201 registered cleanly");
            } catch (Exception e) {
                throw new IllegalStateException("REI plugin verification failed: " + e, e);
            }
        }
        if (loader.isModLoaded("modmenu")) {
            boolean foundMm = false;
            for (Object ep : loader.getEntrypoints("modmenu", Object.class)) {
                if (ep.getClass().getName().equals("com.ic2port.fabric.v114.compat.Ic2ModMenuApi1201")) {
                    foundMm = true;
                    try {
                        Object factory = ep.getClass().getMethod("getConfigScreenFactory").invoke(ep);
                        Object cfgScreen = ((java.util.function.Function<Object, Object>) factory).apply(null);
                        check(cfgScreen instanceof Ic2ConfigScreen1201, "ModMenu config factory did not return Ic2ConfigScreen1201");
                    } catch (Exception e) {
                        throw new IllegalStateException("ModMenu config factory failed: " + e, e);
                    }
                    break;
                }
            }
            check(foundMm, "ModMenu loaded but Ic2ModMenuApi1201 not discovered in modmenu entrypoint");
            LOGGER.info("ic2port client selftest: verified ModMenu plugin Ic2ModMenuApi1201 registered cleanly");
        }
    }

    private static void renderBlockUnit(net.minecraft.client.render.block.BlockRenderManager brm, BlockState state) {
        GlStateManager.pushMatrix();
        GlStateManager.rotatef(-90.0f, 0.0f, 1.0f, 0.0f);
        brm.renderDynamic(state, 1.0f);
        GlStateManager.popMatrix();
    }

    private static void renderBipedParts(BipedEntityModel<LivingEntity> model, float scale) {
        if (model.head.visible) model.head.render(scale);
        if (model.helmet.visible) model.helmet.render(scale);
        if (model.torso.visible) model.torso.render(scale);
        if (model.rightArm.visible) model.rightArm.render(scale);
        if (model.leftArm.visible) model.leftArm.render(scale);
        if (model.rightLeg.visible) model.rightLeg.render(scale);
        if (model.leftLeg.visible) model.leftLeg.render(scale);
    }

    private static void renderBoatHull(BoatEntityModel model, float scale) {
        try {
            for (java.lang.reflect.Field f : BoatEntityModel.class.getDeclaredFields()) {
                if (f.getType() == net.minecraft.client.model.ModelPart[].class) {
                    f.setAccessible(true);
                    net.minecraft.client.model.ModelPart[] parts = (net.minecraft.client.model.ModelPart[]) f.get(model);
                    if (parts != null && parts.length >= 5) {
                        for (net.minecraft.client.model.ModelPart part : parts) {
                            if (part != null) part.render(scale);
                        }
                        return;
                    }
                }
            }
        } catch (ReflectiveOperationException ignored) { }
    }

    public static boolean hasMatchingStacksClient(net.minecraft.recipe.Ingredient ingredient) {
        return ingredient != null && ingredient.getMatchingStacksClient().length > 0;
    }

    public static void appendItemGroupStacks(net.minecraft.util.DefaultedList<ItemStack> tabStacks) {
        ModBlocks1201.ITEM_GROUP.appendStacks(tabStacks);
    }

    public static boolean hasAdvancementIcon(net.minecraft.advancement.Advancement adv) {
        return adv != null && adv.getDisplay() != null && !adv.getDisplay().getIcon().isEmpty();
    }
}
