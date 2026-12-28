package com.ic2port.fabric.v121.util;

import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.SmeltingRecipe;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Shared recipe-input and recipe-manager adapter across MC 1.21.x versions. */
public final class Recipe121 {
    private Recipe121() { }

    public static CraftingRecipeInput craftingInput(CraftingInventory inv) {
        return inv.createRecipeInput();
    }

    /** Computes 3x3-indexed recipe remainders so smaller trimmed inputs never shift or throw IndexOutOfBoundsException. */
    public static DefaultedList<ItemStack> remainders3x3(CraftingInventory inv, CraftingRecipe recipe) {
        DefaultedList<ItemStack> out = DefaultedList.ofSize(9, ItemStack.EMPTY);
        int minR = 3, maxR = -1, minC = 3, maxC = -1;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                if (!inv.getStack(r * 3 + c).isEmpty()) {
                    if (r < minR) minR = r;
                    if (r > maxR) maxR = r;
                    if (c < minC) minC = c;
                    if (c > maxC) maxC = c;
                }
            }
        }
        if (maxR < minR) return out;
        int w = maxC - minC + 1;
        int h = maxR - minR + 1;
        List<ItemStack> trimmed = new ArrayList<>(w * h);
        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                trimmed.add(inv.getStack((minR + r) * 3 + (minC + c)));
            }
        }
        CraftingRecipeInput input = CraftingRecipeInput.create(w, h, trimmed);
        DefaultedList<ItemStack> raw = recipe.getRemainder(input);
        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                int rawIdx = r * w + c;
                if (rawIdx < raw.size()) {
                    out.set((minR + r) * 3 + (minC + c), raw.get(rawIdx));
                }
            }
        }
        return out;
    }

    public static CraftingRecipeInput craftingInput(Inventory inv, int width, int height) {
        List<ItemStack> items = new ArrayList<>(width * height);
        for (int i = 0; i < width * height; i++) {
            items.add(i < inv.size() ? inv.getStack(i) : ItemStack.EMPTY);
        }
        return CraftingRecipeInput.create(width, height, items);
    }

    public static SingleStackRecipeInput singleInput(ItemStack stack) {
        return new SingleStackRecipeInput(stack);
    }

    public static Optional<RecipeEntry<CraftingRecipe>> matchCrafting(World world, CraftingRecipeInput input) {
        //? if <1.21.2 {
        return world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, input, world);
        //? } else {
        /*if (world instanceof ServerWorld sw) {
            return sw.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, input, sw);
        }
        return Optional.empty();*/
        //? }
    }

    public static Optional<RecipeEntry<SmeltingRecipe>> matchSmelting(World world, SingleStackRecipeInput input) {
        //? if <1.21.2 {
        return world.getRecipeManager().getFirstMatch(RecipeType.SMELTING, input, world);
        //? } else {
        /*if (world instanceof ServerWorld sw) {
            return sw.getRecipeManager().getFirstMatch(RecipeType.SMELTING, input, sw);
        }
        return Optional.empty();*/
        //? }
    }

    public static Optional<RecipeEntry<?>> get(MinecraftServer server, Identifier id) {
        //? if <1.21.2 {
        return server.getRecipeManager().get(id);
        //? } else {
        /*return server.getRecipeManager().get(RegistryKey.of(RegistryKeys.RECIPE, id));*/
        //? }
    }

    public static Collection<RecipeEntry<?>> values(MinecraftServer server) {
        return server.getRecipeManager().values();
    }

    public static Identifier idOf(RecipeEntry<?> entry) {
        //? if <1.21.2 {
        return entry.id();
        //? } else {
        /*return entry.id().getValue();*/
        //? }
    }

    public static ItemStack result(RecipeEntry<?> entry, World world) {
        //? if <1.21.2 {
        return entry.value().getResult(world.getRegistryManager());
        //? } else {
        /*var r = entry.value();
        if (r instanceof net.minecraft.recipe.ShapedRecipe sr) {
            return sr.craft(CraftingRecipeInput.EMPTY, world.getRegistryManager());
        }
        if (r instanceof net.minecraft.recipe.ShapelessRecipe sl) {
            return sl.craft(CraftingRecipeInput.EMPTY, world.getRegistryManager());
        }
        if (r instanceof net.minecraft.recipe.SingleStackRecipe ss) {
            return ss.craft(new SingleStackRecipeInput(ItemStack.EMPTY), world.getRegistryManager());
        }
        return ItemStack.EMPTY;*/
        //? }
    }

    public static boolean hasNonEmptyIngredients(Recipe<?> recipe) {
        //? if <1.21.2 {
        for (var ing : recipe.getIngredients()) {
            if (!ing.isEmpty() && ing.getMatchingStacks().length == 0) return false;
        }
        return true;
        //? } else if <1.21.4 {
        /*for (var ing : recipe.getIngredientPlacement().getIngredients()) {
            if (ing.getMatchingItems().isEmpty()) return false;
        }
        return true;*/
        //? } else {
        /*for (var ing : recipe.getIngredientPlacement().getIngredients()) {
            if (ing.getMatchingItems().findAny().isEmpty()) return false;
        }
        return true;*/
        //? }
    }

    public static net.minecraft.item.ItemStack smeltResult(SmeltingRecipe recipe, SingleStackRecipeInput input, World world) {
        //? if <1.21.2 {
        return recipe.getResult(world.getRegistryManager()).copy();
        //? } else {
        /*return recipe.craft(input, world.getRegistryManager()).copy();*/
        //? }
    }
}
