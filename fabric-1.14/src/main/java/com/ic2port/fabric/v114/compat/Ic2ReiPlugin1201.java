package com.ic2port.fabric.v114.compat;

import com.ic2port.core.machine.MultiOutputRecipeBooks;
import com.ic2port.core.machine.RecipeBooks;
import com.ic2port.core.recipe.MachineOutput;
import com.ic2port.core.recipe.MachineRecipe;
import com.ic2port.core.recipe.MultiOutputRecipe;
import com.ic2port.core.recipe.MultiOutputRecipeBook;
import com.ic2port.core.recipe.RecipeBook;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v114.CreativeTabFilter1201;
import com.ic2port.fabric.v114.Ic2PortFabric1201;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.util.Misc116;
import com.ic2port.fabric.v114.util.Reg119;
import com.ic2port.fabric.v114.util.Text119;
import me.shedaniel.math.api.Point;
import me.shedaniel.math.api.Rectangle;
import me.shedaniel.rei.api.EntryStack;
import me.shedaniel.rei.api.RecipeCategory;
import me.shedaniel.rei.api.RecipeDisplay;
import me.shedaniel.rei.api.RecipeHelper;
import me.shedaniel.rei.api.plugins.REIPluginV0;
import me.shedaniel.rei.gui.widget.EntryWidget;
import me.shedaniel.rei.gui.widget.LabelWidget;
import me.shedaniel.rei.gui.widget.RecipeArrowWidget;
import me.shedaniel.rei.gui.widget.RecipeBaseWidget;
import me.shedaniel.rei.gui.widget.Widget;
import java.util.function.Supplier;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** REI 3 plugin for Minecraft 1.14.4 exposing all IC2 TSV recipe books, multi-output machines, and UU-Matter. */
public final class Ic2ReiPlugin1201 implements REIPluginV0 {
    private static final String[] BOOK_SINGLE_MACHINES = {
            "macerator", "compressor", "extractor", "metal_former_rolling",
            "metal_former_extruding", "metal_former_cutting", "electric_furnace",
            "block_cutter", "canner"
    };
    private static final String[] MULTI_MACHINES = {
            "ore_washer", "thermal_centrifuge", "blast_furnace"
    };
    private static final String[] SPECIAL_CATEGORIES = {
            "fermenter", "electrolyzer", "condenser", "solar_distiller", "coke_kiln", "lathe", "replicator", "mass_fabricator", "recycler", "foam_hardening", "liquid_heat_exchanger", "steam_repressurizer"
    };

    private static Identifier cat(String id) {
        return new Identifier(Ic2PortFabric1201.MOD_ID, id);
    }

    private static boolean isHiddenRecipeItem(String idStr) {
        if (idStr == null) return false;
        String mapped = Misc116.remap116ItemId(idStr);
        Identifier id = Identifier.tryParse(mapped);
        return id != null && Ic2PortFabric1201.MOD_ID.equals(id.getNamespace())
                && CreativeTabFilter1201.isHiddenItem(id.getPath());
    }

    private static Item findItem(String idStr) {
        if (idStr == null) return Items.AIR;
        String mapped = Misc116.remap116ItemId(idStr);
        Identifier id = Identifier.tryParse(mapped);
        if (id == null || !Reg119.containsId(Registry.ITEM, id)) return Items.AIR;
        return Registry.ITEM.get(id);
    }

    private static Item safeIcon(String blockId) {
        Item i = findItem(Ic2PortFabric1201.MOD_ID + ":" + blockId);
        return i != Items.AIR ? i : Items.IRON_INGOT;
    }

    @Override
    public Identifier getPluginIdentifier() {
        return new Identifier(Ic2PortFabric1201.MOD_ID, "rei_plugin");
    }

    private static void registerCat(RecipeHelper helper, String machineId) {
        String blockId = machineId.startsWith("metal_former_") ? "metal_former" : ("foam_hardening".equals(machineId) ? "foam_sprayer" : machineId);
        String titleKey = machineId.startsWith("metal_former_") || "foam_hardening".equals(machineId)
                ? "jei.ic2port." + machineId : "block.ic2port." + machineId;
        helper.registerCategory(new Ic2MachineCategory(cat(machineId), titleKey, safeIcon(blockId)));
    }

    @Override
    public void registerPluginCategories(RecipeHelper helper) {
        for (String id : BOOK_SINGLE_MACHINES) registerCat(helper, id);
        for (String id : MULTI_MACHINES) registerCat(helper, id);
        for (String id : SPECIAL_CATEGORIES) registerCat(helper, id);
    }

    private static void addWorkstation(RecipeHelper helper, String blockId, String... categories) {
        Item ws = findItem(Ic2PortFabric1201.MOD_ID + ":" + blockId);
        if (ws == Items.AIR) return;
        for (String c : categories) {
            helper.registerWorkingStations(cat(c), new ItemStack(ws));
        }
    }

    @Override
    public void registerOthers(RecipeHelper helper) {
        for (String id : BOOK_SINGLE_MACHINES) {
            String blockId = id.startsWith("metal_former_") ? "metal_former" : id;
            addWorkstation(helper, blockId, id);
        }
        for (String id : MULTI_MACHINES) addWorkstation(helper, id, id);
        for (String id : SPECIAL_CATEGORIES) addWorkstation(helper, id, id);
        addWorkstation(helper, "induction_furnace", "electric_furnace");
        addWorkstation(helper, "solid_canner", "canner");
        addWorkstation(helper, "fluid_bottler", "canner");
        addWorkstation(helper, "uu_assembly_bench", "replicator");
        addWorkstation(helper, "coke_kiln_hatch", "coke_kiln");
        Identifier smeltingCat = new Identifier("minecraft", "plugins/smelting");
        for (String furnace : new String[]{"iron_furnace", "electric_furnace", "induction_furnace"}) {
            Item fw = findItem(Ic2PortFabric1201.MOD_ID + ":" + furnace);
            if (fw != Items.AIR) helper.registerWorkingStations(smeltingCat, new ItemStack(fw));
        }
    }

    @Override
    public void postRegister() {
        me.shedaniel.rei.api.EntryRegistry.getInstance().getStacksList().removeIf(entry -> {
            if (entry == null || entry.getType() != EntryStack.Type.ITEM) return false;
            ItemStack st = entry.getItemStack();
            if (st == null || st.isEmpty()) return false;
            Identifier id = Registry.ITEM.getId(st.getItem());
            return id != null && Ic2PortFabric1201.MOD_ID.equals(id.getNamespace())
                    && CreativeTabFilter1201.isHiddenItem(id.getPath());
        });
    }

    @Override
    public void registerRecipeDisplays(RecipeHelper helper) {
        for (String machineId : BOOK_SINGLE_MACHINES) {
            RecipeBook book = RecipeBooks.book(machineId);
            if (book == null) continue;
            Identifier cid = cat(machineId);
            for (MachineRecipe r : book.all()) {
                if (isHiddenRecipeItem(r.input()) || isHiddenRecipeItem(r.output())) continue;
                Item in = findItem(r.input());
                Item out = findItem(r.output());
                if (in == Items.AIR || out == Items.AIR) continue;
                List<List<EntryStack>> inputs = new ArrayList<List<EntryStack>>();
                inputs.add(Collections.singletonList(EntryStack.create(new ItemStack(in, Math.max(1, r.inputCount())))));
                String info = r.energyCost() + " EU (" + r.duration() + "t)";
                if ("block_cutter".equals(machineId)) {
                    int reqH = r.hardness() > 0 ? r.hardness() : 2;
                    List<EntryStack> blades = new ArrayList<EntryStack>();
                    Item bIron = findItem("ic2port:cutting_blade_iron");
                    Item bSteel = findItem("ic2port:cutting_blade_steel");
                    Item bDiamond = findItem("ic2port:cutting_blade_diamond");
                    if (reqH <= 2 && bIron != Items.AIR) blades.add(EntryStack.create(new ItemStack(bIron)));
                    if (reqH <= 3 && bSteel != Items.AIR) blades.add(EntryStack.create(new ItemStack(bSteel)));
                    if (bDiamond != Items.AIR) blades.add(EntryStack.create(new ItemStack(bDiamond)));
                    if (!blades.isEmpty()) inputs.add(blades);
                    info = r.energyCost() + " EU (" + r.duration() + "t) | H:" + reqH;
                }
                List<EntryStack> outputs = Collections.singletonList(
                        EntryStack.create(new ItemStack(out, Math.max(1, r.outputCount()))));
                helper.registerDisplay(cid, new Ic2MachineDisplay(cid, inputs, outputs, info));
            }
        }

        for (String machineId : MULTI_MACHINES) {
            MultiOutputRecipeBook book = MultiOutputRecipeBooks.book(machineId);
            if (book == null) continue;
            Identifier cid = cat(machineId);
            for (MultiOutputRecipe r : book.all()) {
                if (isHiddenRecipeItem(r.input())) continue;
                Item in = findItem(r.input());
                if (in == Items.AIR) continue;
                List<EntryStack> outputs = new ArrayList<EntryStack>();
                for (MachineOutput mo : r.outputs()) {
                    if (isHiddenRecipeItem(mo.itemId())) continue;
                    Item out = findItem(mo.itemId());
                    if (out != Items.AIR) {
                        outputs.add(EntryStack.create(new ItemStack(out, Math.max(1, mo.count()))));
                    }
                }
                if (outputs.isEmpty()) continue;
                List<List<EntryStack>> inputs = new ArrayList<List<EntryStack>>();
                inputs.add(Collections.singletonList(EntryStack.create(new ItemStack(in, Math.max(1, r.inputCount())))));
                if ("blast_furnace".equals(machineId)) {
                    Item airCell = findItem("ic2port:air_cell");
                    if (airCell != Items.AIR) inputs.add(Collections.singletonList(EntryStack.create(new ItemStack(airCell))));
                } else if ("ore_washer".equals(machineId)) {
                    Item wCell = findItem("ic2port:water_cell");
                    inputs.add(Collections.singletonList(EntryStack.create(new ItemStack(wCell != Items.AIR ? wCell : Items.WATER_BUCKET))));
                }
                String info = "blast_furnace".equals(machineId)
                        ? "6000 hU (" + r.duration() + "t)"
                        : ("thermal_centrifuge".equals(machineId)
                                ? (r.energyCost() + " EU | Min " + r.minHeat() + " hU")
                                : (r.energyCost() + " EU (" + r.duration() + "t) | 1000 mB Water"));
                helper.registerDisplay(cid, new Ic2MachineDisplay(cid, inputs, outputs, info));
            }
        }

        Identifier cokeCat = cat("coke_kiln");
        Item coalCoke = ModItems1201.byId("coke");
        if (coalCoke != null) {
            helper.registerDisplay(cokeCat, new Ic2MachineDisplay(cokeCat,
                    Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(Items.COAL)))),
                    Collections.singletonList(EntryStack.create(new ItemStack(coalCoke))),
                    "2000 hU (100t) | +Creosote"));
            helper.registerDisplay(cokeCat, new Ic2MachineDisplay(cokeCat,
                    Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(Items.OAK_LOG)))),
                    Collections.singletonList(EntryStack.create(new ItemStack(Items.CHARCOAL))),
                    "2000 hU (100t) | +Creosote"));
        }

        Identifier repCat = cat("replicator");
        Item uuCell = findItem("ic2port:uu_matter_cell");
        for (String itemId : ReplicationRecipes.allReplicatable()) {
            if (isHiddenRecipeItem(itemId)) continue;
            Item target = findItem(itemId);
            if (target == Items.AIR) continue;
            int mb = ReplicationRecipes.getCost(itemId);
            long eu = ReplicationRecipes.getEnergyCost(itemId);
            List<List<EntryStack>> inputs = Collections.singletonList(
                    Collections.singletonList(EntryStack.create(new ItemStack(uuCell != Items.AIR ? uuCell : Items.BUCKET))));
            List<EntryStack> outputs = Collections.singletonList(EntryStack.create(new ItemStack(target)));
            helper.registerDisplay(repCat, new Ic2MachineDisplay(repCat, inputs, outputs,
                    mb + " mB UU | " + formatKEu(eu)));
        }

        Identifier mfCat = cat("mass_fabricator");
        Item scrap = ModItems1201.byId("scrap");
        Item scrapBox = ModItems1201.byId("scrap_box");
        Item uu = uuCell != Items.AIR ? uuCell : ModItems1201.byId("uu_matter");
        if (uu != null) {
            if (scrap != null) {
                helper.registerDisplay(mfCat, new Ic2MachineDisplay(mfCat,
                        Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(scrap)))),
                        Collections.singletonList(EntryStack.create(new ItemStack(uu))),
                        "1 mB UU | Amp: 5000"));
            }
            if (scrapBox != null) {
                helper.registerDisplay(mfCat, new Ic2MachineDisplay(mfCat,
                        Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(scrapBox)))),
                        Collections.singletonList(EntryStack.create(new ItemStack(uu))),
                        "1 mB UU | Amp: 45000"));
            }
        }

        Identifier recCat = cat("recycler");
        if (scrap != null) {
            helper.registerDisplay(recCat, new Ic2MachineDisplay(recCat,
                    Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(Items.COBBLESTONE)))),
                    Collections.singletonList(EntryStack.create(new ItemStack(scrap))),
                    "45t | 1/8 chance"));
        }

        Item distCell = findItem("ic2port:distilled_water_cell");
        Item waterCell = findItem("ic2port:water_cell");
        Item biomassCell = findItem("ic2port:biomass_cell");
        Item biogasCell = findItem("ic2port:biogas_cell");
        Item fertilizer = findItem("ic2port:fertilizer");
        Item hotCoolantCell = findItem("ic2port:hot_coolant_cell");
        Item coolantCell = findItem("ic2port:coolant_cell");
        Item pahoehoeCell = findItem("ic2port:pahoehoe_lava_cell");
        Item hydrogenCell = findItem("ic2port:hydrogen_cell");
        Item oxygenCell = findItem("ic2port:oxygen_cell");
        Item steamCell = findItem("ic2port:steam_cell");
        Item superheatedSteamCell = findItem("ic2port:superheated_steam_cell");
        if (biomassCell != Items.AIR && biogasCell != Items.AIR) {
            List<EntryStack> fOut = new ArrayList<EntryStack>();
            fOut.add(EntryStack.create(new ItemStack(biogasCell)));
            if (fertilizer != Items.AIR) fOut.add(EntryStack.create(new ItemStack(fertilizer)));
            helper.registerDisplay(cat("fermenter"), new Ic2MachineDisplay(cat("fermenter"),
                    Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(biomassCell)))),
                    fOut, "20 mB -> 400 mB | 4000 hU (200t) | Fert. 4%"));
        }
        if (steamCell != Items.AIR && superheatedSteamCell != Items.AIR) {
            helper.registerDisplay(cat("steam_repressurizer"), new Ic2MachineDisplay(cat("steam_repressurizer"),
                    Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(steamCell)))),
                    Collections.singletonList(EntryStack.create(new ItemStack(superheatedSteamCell))),
                    "1000 hU (1 hU/mB)"));
        }
        if (hydrogenCell != Items.AIR && oxygenCell != Items.AIR) {
            List<EntryStack> eOut = new ArrayList<EntryStack>();
            eOut.add(EntryStack.create(new ItemStack(hydrogenCell)));
            eOut.add(EntryStack.create(new ItemStack(oxygenCell)));
            helper.registerDisplay(cat("electrolyzer"), new Ic2MachineDisplay(cat("electrolyzer"),
                    Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(distCell != Items.AIR ? distCell : (waterCell != Items.AIR ? waterCell : Items.WATER_BUCKET))))),
                    eOut, "500+500 mB | 1600 EU (100t)"));
        }
        if (distCell != Items.AIR) {
            helper.registerDisplay(cat("solar_distiller"), new Ic2MachineDisplay(cat("solar_distiller"),
                    Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(waterCell != Items.AIR ? waterCell : Items.WATER_BUCKET)))),
                    Collections.singletonList(EntryStack.create(new ItemStack(distCell))),
                    "Sunlight (72t)"));
            helper.registerDisplay(cat("condenser"), new Ic2MachineDisplay(cat("condenser"),
                    Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(steamCell != Items.AIR ? steamCell : Items.BUCKET)))),
                    Collections.singletonList(EntryStack.create(new ItemStack(distCell))),
                    "1000 mB -> 10 mB | 200 EU (25t)"));
            if (superheatedSteamCell != Items.AIR) {
                helper.registerDisplay(cat("condenser"), new Ic2MachineDisplay(cat("condenser"),
                        Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(superheatedSteamCell)))),
                        Collections.singletonList(EntryStack.create(new ItemStack(distCell))),
                        "1000 mB -> 10 mB | 200 EU (25t)"));
            }
        }
        Item turnBlank = findItem("ic2port:turning_blank");
        Item ironTurnBlank = findItem("ic2port:iron_turning_blank");
        Item bronzeShaft = findItem("ic2port:bronze_shaft");
        Item ironShaft = findItem("ic2port:iron_shaft");
        Item latheTool = findItem("ic2port:lathing_tool");
        if (latheTool == Items.AIR) latheTool = findItem("ic2port:lathe_tool");
        if (latheTool == Items.AIR) latheTool = findItem("ic2port:forge_hammer");
        if (ironTurnBlank != Items.AIR && ironShaft != Items.AIR) {
            List<List<EntryStack>> lIn = new ArrayList<List<EntryStack>>();
            lIn.add(Collections.singletonList(EntryStack.create(new ItemStack(ironTurnBlank))));
            if (latheTool != Items.AIR) lIn.add(Collections.singletonList(EntryStack.create(new ItemStack(latheTool))));
            helper.registerDisplay(cat("lathe"), new Ic2MachineDisplay(cat("lathe"),
                    lIn, Collections.singletonList(EntryStack.create(new ItemStack(ironShaft))),
                    "Profile: 5-4-3-4-5 | 400 kU"));
        }
        if (turnBlank != Items.AIR && bronzeShaft != Items.AIR) {
            List<List<EntryStack>> lIn = new ArrayList<List<EntryStack>>();
            lIn.add(Collections.singletonList(EntryStack.create(new ItemStack(turnBlank))));
            if (latheTool != Items.AIR) lIn.add(Collections.singletonList(EntryStack.create(new ItemStack(latheTool))));
            helper.registerDisplay(cat("lathe"), new Ic2MachineDisplay(cat("lathe"),
                    lIn, Collections.singletonList(EntryStack.create(new ItemStack(bronzeShaft))),
                    "Profile: 4-3-2-3-4 | 900 kU"));
        }
        Item sprayer = findItem("ic2port:foam_sprayer");
        Item ironScaffold = findItem("ic2port:scaffold_iron");
        Item woodScaffold = findItem("ic2port:scaffold_wood");
        Item reinforcedStone = findItem("ic2port:reinforced_stone");
        Item foamWall = findItem("ic2port:construction_foam_wall");
        if (sprayer != Items.AIR && ironScaffold != Items.AIR && reinforcedStone != Items.AIR) {
            List<List<EntryStack>> fhIn = new ArrayList<List<EntryStack>>();
            fhIn.add(Collections.singletonList(EntryStack.create(new ItemStack(sprayer))));
            fhIn.add(Collections.singletonList(EntryStack.create(new ItemStack(ironScaffold))));
            helper.registerDisplay(cat("foam_hardening"), new Ic2MachineDisplay(cat("foam_hardening"),
                    fhIn, Collections.singletonList(EntryStack.create(new ItemStack(reinforcedStone))),
                    "CF Harden"));
        }
        if (sprayer != Items.AIR && woodScaffold != Items.AIR && foamWall != Items.AIR) {
            List<List<EntryStack>> fhIn = new ArrayList<List<EntryStack>>();
            fhIn.add(Collections.singletonList(EntryStack.create(new ItemStack(sprayer))));
            fhIn.add(Collections.singletonList(EntryStack.create(new ItemStack(woodScaffold))));
            helper.registerDisplay(cat("foam_hardening"), new Ic2MachineDisplay(cat("foam_hardening"),
                    fhIn, Collections.singletonList(EntryStack.create(new ItemStack(foamWall))),
                    "CF Harden"));
        }
        if (sprayer != Items.AIR && foamWall != Items.AIR) {
            List<List<EntryStack>> fhIn = new ArrayList<List<EntryStack>>();
            fhIn.add(Collections.singletonList(EntryStack.create(new ItemStack(sprayer))));
            fhIn.add(Collections.singletonList(EntryStack.create(new ItemStack(Items.SAND))));
            helper.registerDisplay(cat("foam_hardening"), new Ic2MachineDisplay(cat("foam_hardening"),
                    fhIn, Collections.singletonList(EntryStack.create(new ItemStack(foamWall))),
                    "CF Harden (bare)"));
        }
        if (hotCoolantCell != Items.AIR && coolantCell != Items.AIR) {
            helper.registerDisplay(cat("liquid_heat_exchanger"), new Ic2MachineDisplay(cat("liquid_heat_exchanger"),
                    Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(hotCoolantCell)))),
                    Collections.singletonList(EntryStack.create(new ItemStack(coolantCell))),
                    "Output: +10000 hU (10 hU/mB)"));
        }
        if (pahoehoeCell != Items.AIR) {
            helper.registerDisplay(cat("liquid_heat_exchanger"), new Ic2MachineDisplay(cat("liquid_heat_exchanger"),
                    Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(Items.LAVA_BUCKET)))),
                    Collections.singletonList(EntryStack.create(new ItemStack(pahoehoeCell))),
                    "Output: +10000 hU (10 hU/mB)"));
        }
    }

    private static String formatKEu(long eu) {
        if (eu % 1000L == 0L) return (eu / 1000L) + " kEU";
        return String.format(java.util.Locale.ROOT, "%.1f kEU", eu / 1000.0);
    }

    public static final class Ic2MachineDisplay implements RecipeDisplay {
        private final Identifier category;
        private final List<List<EntryStack>> inputs;
        private final List<EntryStack> outputs;
        private final String info;

        public Ic2MachineDisplay(Identifier category, List<List<EntryStack>> inputs, List<EntryStack> outputs) {
            this(category, inputs, outputs, "");
        }

        public Ic2MachineDisplay(Identifier category, List<List<EntryStack>> inputs, List<EntryStack> outputs, String info) {
            this.category = category;
            this.inputs = inputs;
            this.outputs = outputs;
            this.info = info == null ? "" : info;
        }

        public String info() { return info; }

        @Override public List<List<EntryStack>> getInputEntries() { return inputs; }
        @Override public List<EntryStack> getOutputEntries() { return outputs; }
        @Override public Identifier getRecipeCategory() { return category; }
    }

    private static final class Ic2MachineCategory implements RecipeCategory<Ic2MachineDisplay> {
        private final Identifier id;
        private final String titleKey;
        private final EntryStack logo;

        private Ic2MachineCategory(Identifier id, String titleKey, Item icon) {
            this.id = id;
            this.titleKey = titleKey;
            this.logo = EntryStack.create(new ItemStack(icon));
        }

        @Override public Identifier getIdentifier() { return id; }
        @Override public EntryStack getLogo() { return logo; }
        @Override public String getCategoryName() { return I18n.translate(titleKey); }
        @Override public int getDisplayHeight() { return 50; }
        @Override public int getDisplayWidth(Ic2MachineDisplay display) { return 150; }

        @Override
        public List<Widget> setupDisplay(Supplier<Ic2MachineDisplay> recipeDisplaySupplier, Rectangle bounds) {
            Ic2MachineDisplay display = recipeDisplaySupplier.get();
            List<Widget> widgets = new ArrayList<Widget>();
            widgets.add(new RecipeBaseWidget(bounds));
            int cx = bounds.getCenterX();
            int cy = bounds.getCenterY();
            int inX = cx - 54;
            int outX = cx + 6;

            List<List<EntryStack>> inputs = display.getInputEntries();
            for (int i = 0; i < Math.min(2, inputs.size()); i++) {
                int ix = inputs.size() > 1 ? (inX - 10 + i * 18) : inX;
                widgets.add(EntryWidget.create(ix, cy - 6).entries(inputs.get(i)));
            }
            widgets.add(new RecipeArrowWidget(cx - 24, cy - 6, false));
            List<EntryStack> outs = display.getOutputEntries();
            for (int i = 0; i < Math.min(3, outs.size()); i++) {
                widgets.add(EntryWidget.create(outX + i * 18, cy - 6).entry(outs.get(i)));
            }
            widgets.add(new LabelWidget(cx, bounds.y + 6, I18n.translate(titleKey)));
            if (!display.info().isEmpty()) {
                widgets.add(new LabelWidget(cx, bounds.y + bounds.height - 12, display.info()));
            }
            return widgets;
        }
    }
}
