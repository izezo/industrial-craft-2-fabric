package com.ic2port.core.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Recipe book that supports multi-output recipes. */
public final class MultiOutputRecipeBook {
    private final Map<String, MultiOutputRecipe> recipes;

    public MultiOutputRecipeBook(List<MultiOutputRecipe> recipes) {
        if (recipes == null) throw new NullPointerException("recipes are required");
        Map<String, MultiOutputRecipe> copy = new LinkedHashMap<>();
        for (MultiOutputRecipe recipe : recipes) {
            if (recipe == null) throw new IllegalArgumentException("recipes must not contain null");
            String key = recipe.input() + ":" + recipe.inputCount();
            if (copy.put(key, recipe) != null) {
                throw new IllegalArgumentException("duplicate recipe input: " + key);
            }
        }
        this.recipes = Collections.unmodifiableMap(copy);
    }

    public MultiOutputRecipe find(String input) {
        if (input == null) return null;
        MultiOutputRecipe exact = recipes.get(input + ":1");
        if (exact != null) return exact;
        for (MultiOutputRecipe recipe : recipes.values()) {
            if (input.equals(recipe.input())) return recipe;
        }
        return null;
    }

    public MultiOutputRecipe find(String input, int inputCount) {
        return input == null ? null : recipes.get(input + ":" + inputCount);
    }

    public List<MultiOutputRecipe> all() {
        return Collections.unmodifiableList(new ArrayList<>(recipes.values()));
    }
}
