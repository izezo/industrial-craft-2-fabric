package com.ic2port.core.recipe;

import java.util.Arrays;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.RecipeBooks;

public final class RecipeMachineTest {
    public static void main(String[] args) {
        RecipeBook book = new RecipeBook(Arrays.asList(
                new MachineRecipe("ore:copper", "ingot:copper", 1, 40, 4)));
        ProcessingMachineNode machine = new ProcessingMachineNode(VoltageTier.LV, 100, book);
        check(machine.insertEnergy(40) == 40, "energy inserted");
        check(machine.tick("ore:copper") == null, "first tick makes progress");
        check(machine.tick("ore:copper") == null, "second tick makes progress");
        check(machine.tick("ore:copper") == null, "third tick makes progress");
        MachineOutput result = machine.tick("ore:copper");
        check(result != null && "ingot:copper".equals(result.itemId()), "recipe output id");
        check(result.count() == 1, "recipe output count");
        check(machine.storedEnergy() == 0, "recipe consumed energy");

        ProcessingMachineNode stalled = new ProcessingMachineNode(VoltageTier.LV, 100, book);
        stalled.tick("ore:copper");
        check(stalled.progress() == 0, "machine waits without energy");
        stalled.insertEnergy(10);
        stalled.tick("ore:copper");
        check(stalled.progress() == 1, "machine advances after receiving power");

        ProcessingMachineNode incremental = new ProcessingMachineNode(VoltageTier.LV, 100, book);
        incremental.insertEnergy(10);
        incremental.tick("ore:copper");
        check(incremental.progress() == 1, "machine starts with one tick of power");
        incremental.insertEnergy(30);
        incremental.tick("ore:copper");
        incremental.tick("ore:copper");
        incremental.tick("ore:copper");
        check(!incremental.active(), "incrementally powered recipe completes");
        stalled.tick("ore:tin");
        check(stalled.progress() == 0 && !stalled.active(), "changing input cancels recipe progress");

        ProcessingMachineNode poweredByNetwork = new ProcessingMachineNode(VoltageTier.LV, 100, book);
        check(poweredByNetwork.accept(100) == 32, "machine accepts at most one LV packet");
        check(poweredByNetwork.storedEnergy() == 32, "machine stores transferred EU");

        ProcessingMachineNode saving = new ProcessingMachineNode(VoltageTier.LV, 100, book);
        saving.insertEnergy(40);
        saving.tick("ore:copper");
        saving.tick("ore:copper");
        ProcessingMachineNode loaded = new ProcessingMachineNode(VoltageTier.LV, 100, book);
        loaded.restoreEnergy(saving.storedEnergy());
        loaded.restoreProgress(saving.activeInput(), saving.progress());
        check(loaded.progress() == 2 && "ore:copper".equals(loaded.activeInput()), "in-flight recipe restored");
        check(loaded.tick("ore:copper") == null, "restored recipe continues");
        check(loaded.tick("ore:copper") != null, "restored recipe completes once");

        // Stage T1: All >=12 RecipeBooks load non-empty valid entries
        check(RecipeBooks.ids().size() >= 12, "all RecipeBooks present: " + RecipeBooks.ids().size());
        for (String bookId : RecipeBooks.ids()) {
            RecipeBook rb = RecipeBooks.book(bookId);
            check(rb != null && !rb.all().isEmpty(), "non-empty RecipeBook: " + bookId);
        }
        loaded.restoreEnergy(Long.MAX_VALUE);
        check(loaded.storedEnergy() == loaded.energyCapacity(), "restored energy is bounded");
        check(book.find(null) == null, "null recipe lookup is empty");
        check(book.all().get(0) == book.find("ore:copper"), "recipe book keeps registration order");

        // Every catalog machine configured with a recipe book must have recipes.
        for (com.ic2port.core.machine.MachineSpec spec : MachineCatalog.all()) {
            if (spec.recipeBook() == null) continue;
            RecipeBook machineBook = spec.recipes();
            check(!machineBook.all().isEmpty(), "catalog machine has recipes: " + spec.id());
        }

        RecipeBook extractor = DefaultRecipes.extractor();
        MachineRecipe rubberRecipe = extractor.find("minecraft:oak_log");
        check(rubberRecipe != null, "extractor has a baseline recipe");
        check(rubberRecipe.inputCount() == 1, "extractor input quantity");
        check("ic2port:rubber".equals(rubberRecipe.output()), "extractor output id");
        check(rubberRecipe.outputCount() == 1, "extractor output quantity");
        check(rubberRecipe.energyCost() == 20 && rubberRecipe.duration() == 20,
                "extractor baseline energy and duration");
        check(extractor.find("minecraft:stone") == null, "extractor rejects unsupported input");

        MachineRecipe batch = new MachineRecipe("ore:tin", 2, "ingot:tin", 3, 20, 2);
        RecipeBook batchBook = new RecipeBook(Arrays.asList(batch));
        ProcessingMachineNode batchMachine = new ProcessingMachineNode(VoltageTier.LV, 100, batchBook);
        check(batchMachine.requiredInputCount("ore:tin") == 2, "recipe exposes exact input quantity");
        check(batchMachine.activeInputCount() == 0, "inactive machine has no input quantity");
        batchMachine.insertEnergy(20);
        batchMachine.tick("ore:tin");
        check(batchMachine.activeInputCount() == 2, "active recipe retains input quantity");
        check(batchMachine.tick("ore:tin") != null, "batch recipe completes");
        checkThrows(() -> new RecipeBook(null), "null recipe list is rejected");
        checkThrows(() -> new RecipeBook(Arrays.asList((MachineRecipe) null)), "null recipe entry is rejected");
        // Phase 1 regressions: null input safety, zero-energy overclocker handling, and consumeEnergy
        check(batchMachine.tick(null) == null, "ProcessingMachineNode handles null input cleanly");
        RecipeBook freeBook = new RecipeBook(Arrays.asList(
                new MachineRecipe("ic2port:empty_cell", "ic2port:water_cell", 1, 0, 10)));
        ProcessingMachineNode freeOverclocked = new ProcessingMachineNode(VoltageTier.LV, 100, freeBook);
        freeOverclocked.setOverclockLevel(4);
        MachineOutput freeOut = null;
        for (int t = 0; t < 10 && freeOut == null; t++) {
            freeOut = freeOverclocked.tick("ic2port:empty_cell");
        }
        check(freeOut != null && "ic2port:water_cell".equals(freeOut.itemId()),
                "zero-energy recipe with overclockers finishes without overflow");
        freeOverclocked.insertEnergy(10);
        freeOverclocked.consumeEnergy(5);
        check(freeOverclocked.storedEnergy() == 5L, "consumeEnergy subtracts internal EU directly");

        // Exponential overclocker curve: 4 overclockers -> ~0.7^4 duration and ~1.57x total EU, max 16 clamps to 1t
        RecipeBook expBook = new RecipeBook(Arrays.asList(
                new MachineRecipe("ore:test", "ingot:test", 1, 2000, 200)));
        ProcessingMachineNode expNode = new ProcessingMachineNode(VoltageTier.HV, 100_000, expBook);
        expNode.setOverclockLevel(4);
        expNode.insertEnergy(100_000);
        int expTicks = 0;
        MachineOutput expOut = null;
        while (expOut == null && expTicks < 100) {
            expOut = expNode.tick("ore:test");
            expTicks++;
        }
        long expSpent = 100_000L - expNode.storedEnergy();
        check(expOut != null && expTicks == Math.round(200 * Math.pow(0.7, 4))
                && expSpent > 2000L && expSpent < 4000L,
                "4 overclockers use exponential 0.7^4 duration and ~1.57x EU: ticks=" + expTicks + ", eu=" + expSpent);
        expNode.setOverclockLevel(16);
        check(ProcessingMachineNode.effectiveDuration(200, 16) == 1,
                "16 overclockers clamp duration to 1 tick");

        System.out.println("RecipeMachineTest: OK");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static void checkThrows(Runnable action, String message) {
        try {
            action.run();
            throw new AssertionError(message);
        } catch (NullPointerException | IllegalArgumentException expected) {
            // expected
        }
    }
}
