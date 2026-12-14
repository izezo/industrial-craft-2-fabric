package com.ic2port.core.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Immutable lookup table shared by all platform adapters. */
public final class RecipeBook {
    private final Map<String, MachineRecipe> recipes;

    public RecipeBook(List<MachineRecipe> recipes) {
        if (recipes == null) throw new NullPointerException("recipes are required");
        Map<String, MachineRecipe> copy = new LinkedHashMap<>();
        for (MachineRecipe recipe : recipes) {
            if (recipe == null) throw new IllegalArgumentException("recipes must not contain null");
            String key = recipe.input() + ":" + recipe.inputCount();
            if (copy.put(key, recipe) != null) {
                throw new IllegalArgumentException("duplicate recipe input: " + key);
            }
        }
        this.recipes = Collections.unmodifiableMap(copy);
    }

    public MachineRecipe find(String input) {
        if (input == null) return null;
        MachineRecipe exact = recipes.get(input + ":1");
        if (exact != null) return exact;
        for (MachineRecipe recipe : recipes.values()) {
            if (input.equals(recipe.input())) return recipe;
        }
        return null;
    }
    public MachineRecipe find(String input, int inputCount) {
        return input == null ? null : recipes.get(input + ":" + inputCount);
    }
    public List<MachineRecipe> all() { return Collections.unmodifiableList(new ArrayList<>(recipes.values())); }
}
