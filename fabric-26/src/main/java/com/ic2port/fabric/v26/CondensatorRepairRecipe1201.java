package com.ic2port.fabric.v26;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import com.ic2port.fabric.v26.recipe.TagRecipeResolver1201;
import com.ic2port.fabric.v26.util.ItemNbt1206;

/** Stateful filler crafting: preserve a component and reduce its stored heat. */
public final class CondensatorRepairRecipe1201 extends CustomRecipe {
    public static final RecipeSerializer<CondensatorRepairRecipe1201> SERIALIZER =
            new RecipeSerializer<>(
                    com.mojang.serialization.MapCodec.unit(new CondensatorRepairRecipe1201()),
                    net.minecraft.network.codec.StreamCodec.unit(new CondensatorRepairRecipe1201()));

    public CondensatorRepairRecipe1201() { super(); }

    private ItemStack repair(CraftingInput inventory) {
        ItemStack component = ItemStack.EMPTY;
        int redstone = 0, lapis = 0;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (id.equals("ic2port:rsh_condensator") || id.equals("ic2port:lzh_condensator")) {
                if (!component.isEmpty()) return ItemStack.EMPTY;
                component = stack;
            } else if (stack.is(Items.REDSTONE)
                    || TagRecipeResolver1201.isRedstoneDust(stack)) redstone++;
            else if (stack.is(Items.LAPIS_LAZULI)
                    || TagRecipeResolver1201.isLapis(stack)) lapis++;
            else return ItemStack.EMPTY;
        }
        if (component.isEmpty() || redstone + lapis == 0) return ItemStack.EMPTY;
        boolean rsh = BuiltInRegistries.ITEM.getKey(component.getItem()).getPath().equals("rsh_condensator");
        if (rsh && lapis > 0) return ItemStack.EMPTY;
        long heat = ItemNbt1206.getLong(component, "reactorHeat");
        int dmg = ItemNbt1206.getInt(component, "reactorDamage");
        if (heat <= 0 && dmg <= 0) return ItemStack.EMPTY;
        long repair = redstone * (rsh ? 10000L : 5000L) + lapis * 40000L;
        ItemStack result = component.copyWithCount(1);
        var outNbt = ItemNbt1206.getOrEmpty(result);
        long remainingRepair = repair;
        if (dmg > 0 && remainingRepair > 0L) {
            int dmgHeal = (int) Math.min((long) dmg, remainingRepair);
            int nextDmg = dmg - dmgHeal;
            remainingRepair -= dmgHeal;
            if (nextDmg > 0) outNbt.putInt("reactorDamage", nextDmg);
            else outNbt.remove("reactorDamage");
        }
        if (heat > 0 && remainingRepair > 0L) {
            long heatHeal = Math.min(heat, remainingRepair);
            long nextHeat = heat - heatHeal;
            if (nextHeat > 0L) outNbt.putLong("reactorHeat", nextHeat);
            else outNbt.remove("reactorHeat");
        }
        ItemNbt1206.set(result, outNbt);
        return result;
    }
    @Override public boolean matches(CraftingInput inventory, Level world) { return !repair(inventory).isEmpty(); }
    @Override public ItemStack assemble(CraftingInput inventory) { return repair(inventory); }
    public boolean fits(int width, int height) { return width * height >= 2; }
    @Override public RecipeSerializer<CondensatorRepairRecipe1201> getSerializer() { return SERIALIZER; }
}
