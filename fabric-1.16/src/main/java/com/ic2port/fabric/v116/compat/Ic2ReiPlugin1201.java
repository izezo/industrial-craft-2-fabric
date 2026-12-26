package com.ic2port.fabric.v116.compat;

import com.ic2port.core.machine.MultiOutputRecipeBooks;
import com.ic2port.core.machine.RecipeBooks;
import com.ic2port.core.recipe.MachineOutput;
import com.ic2port.core.recipe.MachineRecipe;
import com.ic2port.core.recipe.MultiOutputRecipe;
import com.ic2port.core.recipe.MultiOutputRecipeBook;
import com.ic2port.core.recipe.RecipeBook;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v116.Ic2PortFabric1201;
import com.ic2port.fabric.v116.ModItems1201;
import com.ic2port.fabric.v116.util.Misc116;
import com.ic2port.fabric.v116.util.Reg119;
import com.ic2port.fabric.v116.util.Text119;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.EntryStack;
import me.shedaniel.rei.api.RecipeCategory;
import me.shedaniel.rei.api.RecipeDisplay;
import me.shedaniel.rei.api.RecipeHelper;
import me.shedaniel.rei.api.plugins.REIPluginV0;
import me.shedaniel.rei.api.widgets.Widgets;
import me.shedaniel.rei.gui.widget.Widget;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** REI 5 plugin for Minecraft 1.16.5 exposing all IC2 TSV recipe books, multi-output machines, and UU-Matter. */
public final class Ic2ReiPlugin1201 implements REIPluginV0 {
    private static final String[] BOOK_SINGLE_MACHINES = {
            "macerator", "compressor", "extractor", "metal_former_rolling",
            "metal_former_extruding", "metal_former_cutting", "electric_furnace",
            "block_cutter", "canner", "fermenter"
    };
    private static final String[] MULTI_MACHINES = {
            "ore_washer", "thermal_centrifuge", "blast_furnace"
    };
    private static final String[] SPECIAL_CATEGORIES = {
            "coke_kiln", "replicator", "mass_fabricator", "recycler"
    };

    private static Identifier cat(String id) {
        return new Identifier(Ic2PortFabric1201.MOD_ID, id);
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
        String blockId = machineId.startsWith("metal_former_") ? "metal_former" : machineId;
        String titleKey = machineId.startsWith("metal_former_")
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
            helper.registerWorkingStations(cat(c), EntryStack.create(new ItemStack(ws)));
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
        addWorkstation(helper, "crucible", "electric_furnace");
        addWorkstation(helper, "solid_canner", "canner");
        addWorkstation(helper, "fluid_bottler", "canner");
        addWorkstation(helper, "uu_assembly_bench", "replicator");
        addWorkstation(helper, "coke_kiln_hatch", "coke_kiln");
    }

    @Override
    public void registerRecipeDisplays(RecipeHelper helper) {
        for (String machineId : BOOK_SINGLE_MACHINES) {
            RecipeBook book = RecipeBooks.book(machineId);
            if (book == null) continue;
            Identifier cid = cat(machineId);
            for (MachineRecipe r : book.all()) {
                Item in = findItem(r.input());
                Item out = findItem(r.output());
                if (in == Items.AIR || out == Items.AIR) continue;
                List<List<EntryStack>> inputs = Collections.singletonList(
                        Collections.singletonList(EntryStack.create(new ItemStack(in, Math.max(1, r.inputCount())))));
                List<EntryStack> outputs = Collections.singletonList(
                        EntryStack.create(new ItemStack(out, Math.max(1, r.outputCount()))));
                helper.registerDisplay(new Ic2MachineDisplay(cid, inputs, outputs));
            }
        }

        for (String machineId : MULTI_MACHINES) {
            MultiOutputRecipeBook book = MultiOutputRecipeBooks.book(machineId);
            if (book == null) continue;
            Identifier cid = cat(machineId);
            for (MultiOutputRecipe r : book.all()) {
                Item in = findItem(r.input());
                if (in == Items.AIR) continue;
                List<EntryStack> outputs = new ArrayList<EntryStack>();
                for (MachineOutput mo : r.outputs()) {
                    Item out = findItem(mo.itemId());
                    if (out != Items.AIR) {
                        outputs.add(EntryStack.create(new ItemStack(out, Math.max(1, mo.count()))));
                    }
                }
                if (outputs.isEmpty()) continue;
                List<List<EntryStack>> inputs = Collections.singletonList(
                        Collections.singletonList(EntryStack.create(new ItemStack(in, Math.max(1, r.inputCount())))));
                helper.registerDisplay(new Ic2MachineDisplay(cid, inputs, outputs));
            }
        }

        Identifier cokeCat = cat("coke_kiln");
        Item coalCoke = ModItems1201.byId("coke");
        if (coalCoke != null) {
            helper.registerDisplay(new Ic2MachineDisplay(cokeCat,
                    Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(Items.COAL)))),
                    Collections.singletonList(EntryStack.create(new ItemStack(coalCoke)))));
            helper.registerDisplay(new Ic2MachineDisplay(cokeCat,
                    Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(Items.OAK_LOG)))),
                    Collections.singletonList(EntryStack.create(new ItemStack(Items.CHARCOAL)))));
        }

        Identifier repCat = cat("replicator");
        Item uuCell = ModItems1201.byId("universal_fluid_cell");
        for (String itemId : ReplicationRecipes.allReplicatable()) {
            Item target = findItem(itemId);
            if (target == Items.AIR) continue;
            List<List<EntryStack>> inputs = Collections.singletonList(
                    Collections.singletonList(EntryStack.create(new ItemStack(uuCell != null ? uuCell : Items.BUCKET))));
            List<EntryStack> outputs = Collections.singletonList(EntryStack.create(new ItemStack(target)));
            helper.registerDisplay(new Ic2MachineDisplay(repCat, inputs, outputs));
        }

        Identifier mfCat = cat("mass_fabricator");
        Item scrap = ModItems1201.byId("scrap");
        Item scrapBox = ModItems1201.byId("scrap_box");
        Item uu = ModItems1201.byId("uu_matter");
        if (uu != null) {
            if (scrap != null) {
                helper.registerDisplay(new Ic2MachineDisplay(mfCat,
                        Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(scrap)))),
                        Collections.singletonList(EntryStack.create(new ItemStack(uu)))));
            }
            if (scrapBox != null) {
                helper.registerDisplay(new Ic2MachineDisplay(mfCat,
                        Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(scrapBox)))),
                        Collections.singletonList(EntryStack.create(new ItemStack(uu)))));
            }
        }

        Identifier recCat = cat("recycler");
        if (scrap != null) {
            helper.registerDisplay(new Ic2MachineDisplay(recCat,
                    Collections.singletonList(Collections.singletonList(EntryStack.create(new ItemStack(Items.COBBLESTONE)))),
                    Collections.singletonList(EntryStack.create(new ItemStack(scrap)))));
        }
    }

    public static final class Ic2MachineDisplay implements RecipeDisplay {
        private final Identifier category;
        private final List<List<EntryStack>> inputs;
        private final List<EntryStack> outputs;

        public Ic2MachineDisplay(Identifier category, List<List<EntryStack>> inputs, List<EntryStack> outputs) {
            this.category = category;
            this.inputs = inputs;
            this.outputs = outputs;
        }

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
        public List<Widget> setupDisplay(Ic2MachineDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<Widget>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int cx = bounds.getCenterX();
            int cy = bounds.getCenterY();
            int inX = cx - 54;
            int outX = cx + 6;

            List<List<EntryStack>> inputs = display.getInputEntries();
            if (!inputs.isEmpty()) {
                widgets.add(Widgets.createSlot(new Point(inX, cy - 6)).entries(inputs.get(0)).markInput());
            }
            widgets.add(Widgets.createArrow(new Point(cx - 24, cy - 6)));
            List<EntryStack> outs = display.getOutputEntries();
            for (int i = 0; i < Math.min(3, outs.size()); i++) {
                widgets.add(Widgets.createSlot(new Point(outX + i * 18, cy - 6)).entry(outs.get(i)).markOutput());
            }
            widgets.add(Widgets.createLabel(new Point(cx, bounds.y + 6), Text119.translatable(titleKey)));
            return widgets;
        }
    }
}
