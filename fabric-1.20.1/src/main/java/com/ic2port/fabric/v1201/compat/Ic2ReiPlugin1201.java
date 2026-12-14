package com.ic2port.fabric.v1201.compat;

import com.ic2port.core.machine.MultiOutputRecipeBooks;
import com.ic2port.core.machine.RecipeBooks;
import com.ic2port.core.recipe.MachineOutput;
import com.ic2port.core.recipe.MachineRecipe;
import com.ic2port.core.recipe.MultiOutputRecipe;
import com.ic2port.core.recipe.MultiOutputRecipeBook;
import com.ic2port.core.recipe.RecipeBook;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v1201.CreativeTabFilter1201;
import com.ic2port.fabric.v1201.Ic2PortFabric1201;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Optional REI Client Plugin exposing all IC2 machine TSV recipe books and UU-Matter replication costs.
 */
public final class Ic2ReiPlugin1201 implements REIClientPlugin {
    private static final String[] SINGLE_MACHINES = {
            "macerator", "compressor", "extractor", "metal_former_rolling",
            "metal_former_extruding", "metal_former_cutting",
            "block_cutter", "electric_furnace", "canner"
    };
    private static final String[] MULTI_MACHINES = {
            "ore_washer", "thermal_centrifuge", "blast_furnace"
    };

    @Override
    public void registerCategories(CategoryRegistry registry) {
        for (String id : SINGLE_MACHINES) {
            registerMachineCategory(registry, id);
        }
        Item inductionIcon = Registries.ITEM.get(new Identifier(Ic2PortFabric1201.MOD_ID, "induction_furnace"));
        if (inductionIcon != Items.AIR) {
            registry.addWorkstations(CategoryIdentifier.of(Ic2PortFabric1201.MOD_ID, "electric_furnace"),
                    EntryStacks.of(inductionIcon));
        }
        for (String id : MULTI_MACHINES) {
            registerMachineCategory(registry, id);
        }
        registerMachineCategory(registry, "replicator");
    }

    private static void registerMachineCategory(CategoryRegistry registry, String machineId) {
        CategoryIdentifier<Ic2MachineDisplay> catId = CategoryIdentifier.of(Ic2PortFabric1201.MOD_ID, machineId);
        String blockId = machineId.startsWith("metal_former_") ? "metal_former" : machineId;
        String titleKey = machineId.startsWith("metal_former_")
                ? "jei.ic2port." + machineId : "block.ic2port." + machineId;
        Item icon = Registries.ITEM.get(new Identifier(Ic2PortFabric1201.MOD_ID, blockId));
        registry.add(new Ic2MachineCategory(catId, titleKey, icon));
        if (icon != Items.AIR) {
            registry.addWorkstations(catId, EntryStacks.of(icon));
        }
    }

    private static boolean isHiddenRecipeItem(String id) {
        Identifier parsed = Identifier.tryParse(id);
        return parsed != null && Ic2PortFabric1201.MOD_ID.equals(parsed.getNamespace())
                && CreativeTabFilter1201.isHiddenItem(parsed.getPath());
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (String machineId : SINGLE_MACHINES) {
            CategoryIdentifier<Ic2MachineDisplay> catId = CategoryIdentifier.of(Ic2PortFabric1201.MOD_ID, machineId);
            RecipeBook book = RecipeBooks.book(machineId);
            if (book == null) continue;
            for (MachineRecipe recipe : book.all()) {
                if (isHiddenRecipeItem(recipe.input()) || isHiddenRecipeItem(recipe.output())) continue;
                Item in = Registries.ITEM.get(Identifier.tryParse(recipe.input()));
                Item out = Registries.ITEM.get(Identifier.tryParse(recipe.output()));
                if (in == Items.AIR || out == Items.AIR) continue;
                String info = recipe.energyCost() + " EU (" + recipe.duration() + "t)";
                registry.add(new Ic2MachineDisplay(catId,
                        Collections.singletonList(EntryIngredients.of(new ItemStack(in, recipe.inputCount()))),
                        Collections.singletonList(EntryIngredients.of(new ItemStack(out, recipe.outputCount()))),
                        info));
            }
        }
        Item airCell = Registries.ITEM.get(new Identifier(Ic2PortFabric1201.MOD_ID, "air_cell"));
        for (String machineId : MULTI_MACHINES) {
            CategoryIdentifier<Ic2MachineDisplay> catId = CategoryIdentifier.of(Ic2PortFabric1201.MOD_ID, machineId);
            MultiOutputRecipeBook book = MultiOutputRecipeBooks.book(machineId);
            if (book == null) continue;
            for (MultiOutputRecipe recipe : book.all()) {
                if (isHiddenRecipeItem(recipe.input())) continue;
                Item in = Registries.ITEM.get(Identifier.tryParse(recipe.input()));
                if (in == Items.AIR) continue;
                List<EntryIngredient> outputs = new ArrayList<>();
                for (MachineOutput entry : recipe.outputs()) {
                    Item out = Registries.ITEM.get(Identifier.tryParse(entry.itemId()));
                    if (out != Items.AIR) outputs.add(EntryIngredients.of(new ItemStack(out, entry.count())));
                }
                if (outputs.isEmpty()) continue;
                List<EntryIngredient> inputs = new ArrayList<>();
                inputs.add(EntryIngredients.of(new ItemStack(in, recipe.inputCount())));
                if ("blast_furnace".equals(machineId) && airCell != Items.AIR) {
                    inputs.add(EntryIngredients.of(new ItemStack(airCell)));
                }
                String info = "blast_furnace".equals(machineId)
                        ? Math.max(100, recipe.minHeat()) + " hU (" + recipe.duration() + "t)"
                        : recipe.energyCost() + " EU (" + recipe.duration() + "t)";
                registry.add(new Ic2MachineDisplay(catId, inputs, outputs, info));
            }
        }
        CategoryIdentifier<Ic2MachineDisplay> repCat = CategoryIdentifier.of(Ic2PortFabric1201.MOD_ID, "replicator");
        Item uuCell = Registries.ITEM.get(new Identifier(Ic2PortFabric1201.MOD_ID, "uu_matter_cell"));
        for (String itemId : ReplicationRecipes.allReplicatable()) {
            Item out = Registries.ITEM.get(Identifier.tryParse(itemId));
            if (out == Items.AIR) continue;
            int mb = ReplicationRecipes.getCost(itemId);
            long eu = ReplicationRecipes.getEnergyCost(itemId);
            registry.add(new Ic2MachineDisplay(repCat,
                    Collections.singletonList(EntryIngredients.of(new ItemStack(uuCell != Items.AIR ? uuCell : Items.BUCKET))),
                    Collections.singletonList(EntryIngredients.of(new ItemStack(out))),
                    mb + " mB UU | " + (eu / 1000L) + "k EU"));
        }
    }

    public static final class Ic2MachineDisplay extends BasicDisplay {
        private final CategoryIdentifier<Ic2MachineDisplay> categoryId;
        private final String info;

        public Ic2MachineDisplay(CategoryIdentifier<Ic2MachineDisplay> categoryId,
                List<EntryIngredient> inputs, List<EntryIngredient> outputs, String info) {
            super(inputs, outputs);
            this.categoryId = categoryId;
            this.info = info;
        }

        public String info() { return info; }

        @Override public CategoryIdentifier<?> getCategoryIdentifier() { return categoryId; }
    }

    private static final class Ic2MachineCategory implements DisplayCategory<Ic2MachineDisplay> {
        private final CategoryIdentifier<Ic2MachineDisplay> id;
        private final String titleKey;
        private final Item icon;

        private Ic2MachineCategory(CategoryIdentifier<Ic2MachineDisplay> id, String titleKey, Item icon) {
            this.id = id;
            this.titleKey = titleKey;
            this.icon = icon;
        }

        @Override public CategoryIdentifier<? extends Ic2MachineDisplay> getCategoryIdentifier() { return id; }
        @Override public Text getTitle() { return Text.translatable(titleKey); }
        @Override public Renderer getIcon() { return EntryStacks.of(icon != Items.AIR ? icon : Items.IRON_INGOT); }
        @Override public int getDisplayHeight() { return 54; }

        @Override
        public List<Widget> setupDisplay(Ic2MachineDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            Point start = new Point(bounds.getCenterX() - 58, bounds.getCenterY() - 12);
            List<EntryIngredient> ins = display.getInputEntries();
            int inCount = Math.min(2, ins.size());
            for (int i = 0; i < inCount; i++) {
                widgets.add(Widgets.createSlot(new Point(start.x + i * 18, start.y))
                        .entries(ins.get(i)).markInput());
            }
            if (inCount == 0) {
                widgets.add(Widgets.createSlot(new Point(start.x, start.y)).markInput());
            }
            widgets.add(Widgets.createArrow(new Point(start.x + (inCount > 1 ? 38 : 22), start.y)));
            List<EntryIngredient> outs = display.getOutputEntries();
            int outStartX = start.x + (inCount > 1 ? 66 : 52);
            for (int i = 0; i < Math.min(3, outs.size()); i++) {
                widgets.add(Widgets.createSlot(new Point(outStartX + i * 20, start.y))
                        .entries(outs.get(i)).markOutput());
            }
            widgets.add(Widgets.createLabel(new Point(bounds.getCenterX(), bounds.getMaxY() - 14),
                    Text.literal(display.info())).color(0xFF404040, 0xFFBBBBBB).noShadow());
            return widgets;
        }
    }
}
