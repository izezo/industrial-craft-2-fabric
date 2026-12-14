package com.ic2port.core.machine;

import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.recipe.RecipeBook;

/**
 * Immutable description of one processing machine. Adapters use it to create a
 * block entity with the right tier, buffer and recipe book; the tick logic stays
 * in {@code ProcessingMachineNode}.
 */
public final class MachineSpec {
    private final String id;
    private final VoltageTier tier;
    private final long energyCapacity;
    private final String recipeBook;

    public MachineSpec(String id, VoltageTier tier, long energyCapacity, String recipeBook) {
        if (id == null || id.length() == 0) throw new IllegalArgumentException("id must not be empty");
        if (tier == null) throw new NullPointerException("tier is required");
        if (energyCapacity <= 0) throw new IllegalArgumentException("energyCapacity must be positive");
        this.id = id;
        this.tier = tier;
        this.energyCapacity = energyCapacity;
        this.recipeBook = recipeBook;
    }

    public String id() { return id; }
    public VoltageTier tier() { return tier; }
    public long energyCapacity() { return energyCapacity; }
    public String recipeBook() { return recipeBook; }

    /**
     * The machine's recipes, or an empty book when the catalog entry has no
     * book yet. Returning null here made every such block crash on placement.
     */
    public RecipeBook recipes() {
        // A catalog entry may use its own id as the book key even when it did
        // not need an alias (the historical null value used to make it inert).
        String source = recipeBook == null ? id : recipeBook;
        RecipeBook book = RecipeBooks.book(source);
        return book == null ? EMPTY : book;
    }

    private static final RecipeBook EMPTY = new RecipeBook(java.util.Collections.<com.ic2port.core.recipe.MachineRecipe>emptyList());
}
