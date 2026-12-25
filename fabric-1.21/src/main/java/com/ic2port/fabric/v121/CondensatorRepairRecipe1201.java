package com.ic2port.fabric.v121;

import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.*;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import com.ic2port.fabric.v121.recipe.TagRecipeResolver1201;
import com.ic2port.fabric.v121.util.ItemNbt1206;
import net.minecraft.registry.RegistryWrapper;

/** Stateful filler crafting: preserve a component and reduce its stored heat. */
public final class CondensatorRepairRecipe1201 extends SpecialCraftingRecipe {
    public static final RecipeSerializer<CondensatorRepairRecipe1201> SERIALIZER =
            new SpecialRecipeSerializer<>(CondensatorRepairRecipe1201::new);

    public CondensatorRepairRecipe1201(CraftingRecipeCategory category) { super(category); }

    private ItemStack repair(CraftingRecipeInput inventory) {
        ItemStack component = ItemStack.EMPTY;
        int redstone = 0, lapis = 0;
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            String id = Registries.ITEM.getId(stack.getItem()).toString();
            if (id.equals("ic2port:rsh_condensator") || id.equals("ic2port:lzh_condensator")) {
                if (!component.isEmpty()) return ItemStack.EMPTY;
                component = stack;
            } else if (stack.isOf(Items.REDSTONE)
                    || TagRecipeResolver1201.isRedstoneDust(stack)) redstone++;
            else if (stack.isOf(Items.LAPIS_LAZULI)
                    || TagRecipeResolver1201.isLapis(stack)) lapis++;
            else return ItemStack.EMPTY;
        }
        if (component.isEmpty() || redstone + lapis == 0) return ItemStack.EMPTY;
        boolean rsh = Registries.ITEM.getId(component.getItem()).getPath().equals("rsh_condensator");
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
    @Override public boolean matches(CraftingRecipeInput inventory, World world) { return !repair(inventory).isEmpty(); }
    @Override public ItemStack craft(CraftingRecipeInput inventory, RegistryWrapper.WrapperLookup registries) { return repair(inventory); }
    //? if <1.21.2 {
    @Override public boolean fits(int width, int height) { return width * height >= 2; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER; }
    //? } else {
    /*public boolean fits(int width, int height) { return width * height >= 2; }
    @Override public RecipeSerializer<CondensatorRepairRecipe1201> getSerializer() { return SERIALIZER; }*/
    //? }
}
