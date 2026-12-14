package com.ic2port.core.catalog;

import com.ic2port.core.content.BlockCatalog;
import com.ic2port.core.content.ItemCatalog;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.core.energy.GeneratorCatalog;
import com.ic2port.core.energy.GeneratorNode;
import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.core.energy.TransformerNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.MachineSpec;
import com.ic2port.core.machine.RecipeBooks;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.core.recipe.MachineRecipe;
import com.ic2port.core.recipe.ProcessingMachineNode;
import com.ic2port.core.recipe.RecipeBook;
import com.ic2port.core.tool.ToolCatalog;

/** Boundary checks for the expanded catalog and its numeric contracts. */
public final class CatalogTest {
    public static void main(String[] args) {
        check(ItemCatalog.all().size() >= 120, "item catalog is populated");
        check(BlockCatalog.all().size() >= 15, "block catalog is populated");
        check(MachineCatalog.all().size() >= 15, "machine catalog is populated");
        check(GeneratorCatalog.all().size() >= 8, "generator catalog is populated");
        check(GeneratorCatalog.windProductionMultiplier(64, true) == 100, "wind has no low-altitude bonus");
        check(GeneratorCatalog.windProductionMultiplier(84, true) == 115, "wind bonus scales with height");
        check(GeneratorCatalog.windProductionMultiplier(320, true) == 250, "wind bonus is capped");
        check(GeneratorCatalog.windProductionMultiplier(320, false) == 100, "wind needs open sky");
        GeneratorNode disabled = new GeneratorNode(VoltageTier.LV, 10, 100);
        disabled.setProductionMultiplier(0);
        disabled.tick();
        check(disabled.available() == 0, "zero output multiplier safely disables production");
        check(StorageCatalog.all().size() >= 4, "storage catalog is populated");
        check(TransformerCatalog.all().size() == 4, "transformer catalog is populated");
        check(CableTypes.all().size() >= 8, "cable catalog is populated");
        check(ToolCatalog.all().size() >= 8, "tool catalog is populated");
        check(UpgradeCatalog.all().size() >= 8, "upgrade catalog is populated");

        for (MachineSpec spec : MachineCatalog.all()) {
            if (spec.recipeBook() == null) continue;
            RecipeBook book = spec.recipes();
            check(!book.all().isEmpty(), "machine has recipes: " + spec.id());
            for (MachineRecipe recipe : book.all()) {
                check(recipe.input().contains(":"), "recipe input is namespaced: " + recipe.input());
                check(recipe.output().contains(":"), "recipe output is namespaced: " + recipe.output());
                check(recipe.duration() > 0, "recipe has duration");
            }
        }

        // Transformer converts tiers without creating energy.
        TransformerCatalog.TransformerSpec lv = TransformerCatalog.find("lv_transformer");
        TransformerNode transformer = new TransformerNode(lv);
        check(transformer.accept(128) == 128, "transformer accepts its input tier");
        check(transformer.accept(512) == 128, "transformer caps the accepted packet at its input tier");
        check(transformer.offer(128) == 32, "transformer emits at its output tier");

        // Overclockers shorten duration exponentially (0.7^N) and scale power by 1.6^N.
        RecipeBook book = RecipeBooks.book("macerator");
        MachineRecipe ore = book.find("ic2port:tin_ore");
        ProcessingMachineNode plain = new ProcessingMachineNode(VoltageTier.LV, 100_000, book);
        ProcessingMachineNode clocked = new ProcessingMachineNode(VoltageTier.LV, 100_000, book);
        clocked.setOverclockLevel(2);
        plain.insertEnergy(100_000);
        clocked.insertEnergy(100_000);
        for (int i = 0; i < 10; i++) plain.tick("ic2port:tin_ore");
        for (int i = 0; i < 10; i++) clocked.tick("ic2port:tin_ore");
        check(clocked.activeDuration() < plain.activeDuration(), "overclocker shortens recipe duration");
        check(plain.storedEnergy() > clocked.storedEnergy(), "overclocker spends more energy per tick");

        // Energy storage upgrades grow and shrink the buffer.
        ProcessingMachineNode upgraded = new ProcessingMachineNode(VoltageTier.LV, 800, book);
        upgraded.setCapacityBonus(10_000);
        check(upgraded.energyCapacity() == 10_800, "energy storage upgrade grows the buffer");
        check(upgraded.accept(10_000) == 32, "upgrade keeps the LV packet limit");
        upgraded.setCapacityBonus(40_000);
        upgraded.restoreEnergy(40_800);
        check(upgraded.energyCapacity() == 40_800 && upgraded.storedEnergy() == 40_800, "expanded buffer fills to 40,800");
        upgraded.setCapacityBonus(0);
        check(upgraded.energyCapacity() == 800 && upgraded.storedEnergy() == 800,
                "removing energy storage upgrades shrinks buffer cleanly and clamps stored energy");

        // Transformer upgrade raises the accepted packet tier.
        ProcessingMachineNode tiered = new ProcessingMachineNode(VoltageTier.LV, 100_000, book);
        tiered.setTierBonus(1);
        check(tiered.packetLimit() == VoltageTier.MV.packetLimit(), "transformer upgrade raises the tier");

        // Stage T1: Verify all 23 generators, all 9+ upgrade types, all 127+ UU costs, and stacking upgrades
        check(GeneratorCatalog.all().size() == 23, "all 23 generators present in GeneratorCatalog");
        int uuCount = 0;
        for (String repId : com.ic2port.core.recipe.ReplicationRecipes.allReplicatable()) {
            check(com.ic2port.core.recipe.ReplicationRecipes.getCost(repId) > 0, "positive UU cost for " + repId);
            uuCount++;
        }
        check(uuCount >= 127, "at least 127 UU replication values loaded: " + uuCount);

        ProcessingMachineNode stacked = new ProcessingMachineNode(VoltageTier.LV, 100_000, book);
        stacked.setOverclockLevel(4);
        stacked.setCapacityBonus(40_000);
        stacked.setTierBonus(2);
        check(stacked.energyCapacity() == 140_000 && stacked.packetLimit() == VoltageTier.HV.packetLimit(),
                "stacked upgrades combine speed, capacity, and HV tier cleanly");

        System.out.println("CatalogTest: OK");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
