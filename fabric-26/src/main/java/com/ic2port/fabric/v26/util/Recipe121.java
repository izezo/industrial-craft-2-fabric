package com.ic2port.fabric.v26.util;

import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Shared recipe-input and recipe-manager adapter across MC 1.21.x versions. */
public final class Recipe121 {
    private Recipe121() { }

    public static CraftingInput craftingInput(TransientCraftingContainer inv) {
        return inv.asCraftInput();
    }

    /** Computes 3x3-indexed recipe remainders so smaller trimmed inputs never shift or throw IndexOutOfBoundsException. */
    public static NonNullList<ItemStack> remainders3x3(TransientCraftingContainer inv, CraftingRecipe recipe) {
        NonNullList<ItemStack> out = NonNullList.withSize(9, ItemStack.EMPTY);
        int minR = 3, maxR = -1, minC = 3, maxC = -1;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                if (!inv.getItem(r * 3 + c).isEmpty()) {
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
                trimmed.add(inv.getItem((minR + r) * 3 + (minC + c)));
            }
        }
        CraftingInput input = CraftingInput.of(w, h, trimmed);
        NonNullList<ItemStack> raw = recipe.getRemainingItems(input);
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

    public static CraftingInput craftingInput(Container inv, int width, int height) {
        List<ItemStack> items = new ArrayList<>(width * height);
        for (int i = 0; i < width * height; i++) {
            items.add(i < inv.getContainerSize() ? inv.getItem(i) : ItemStack.EMPTY);
        }
        return CraftingInput.of(width, height, items);
    }

    public static SingleRecipeInput singleInput(ItemStack stack) {
        return new SingleRecipeInput(stack);
    }

    public static Optional<RecipeHolder<CraftingRecipe>> matchCrafting(Level world, CraftingInput input) {
        if (world instanceof ServerLevel sw) {
            return sw.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, sw);
        }
        return Optional.empty();
    }

    public static Optional<RecipeHolder<SmeltingRecipe>> matchSmelting(Level world, SingleRecipeInput input) {
        if (world instanceof ServerLevel sw) {
            return sw.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, sw);
        }
        return Optional.empty();
    }

    public static Optional<RecipeHolder<?>> get(MinecraftServer server, Identifier id) {
        return server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, id));
    }

    public static Collection<RecipeHolder<?>> values(MinecraftServer server) {
        return server.getRecipeManager().getRecipes();
    }

    public static Identifier idOf(RecipeHolder<?> entry) {
        return entry.id().identifier();
    }

    public static ItemStack result(RecipeHolder<?> entry, Level world) {
        var r = entry.value();
        if (r instanceof net.minecraft.world.item.crafting.ShapedRecipe sr) {
            return sr.assemble(CraftingInput.EMPTY);
        }
        if (r instanceof net.minecraft.world.item.crafting.ShapelessRecipe sl) {
            return sl.assemble(CraftingInput.EMPTY);
        }
        if (r instanceof net.minecraft.world.item.crafting.SingleItemRecipe ss) {
            return ss.assemble(new SingleRecipeInput(ItemStack.EMPTY));
        }
        return ItemStack.EMPTY;
    }

    public static boolean hasNonEmptyIngredients(Recipe<?> recipe) {
        /*for (var ing : recipe.getIngredientPlacement().getIngredients()) {
            if (ing.getMatchingItems().isEmpty()) return false;
        }
        return true;*/
        for (var ing : recipe.placementInfo().ingredients()) {
            if (ing.items().findAny().isEmpty()) return false;
        }
        return true;
    }

    public static net.minecraft.world.item.ItemStack smeltResult(SmeltingRecipe recipe, SingleRecipeInput input, Level world) {
        return recipe.assemble(input).copy();
    }
}
