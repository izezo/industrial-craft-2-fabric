package com.ic2port.fabric.v114;

import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.*;
//? if >=1.19.3 {
/*/^ crc ^/
*///?}
//? if >=1.19.4 {
/*import net.minecraft.registry.DynamicRegistryManager;
*///?}
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.recipe.TagRecipeResolver1201;

/** Stateful filler crafting: preserve a component and reduce its stored heat. */
public final class CondensatorRepairRecipe1201 extends SpecialCraftingRecipe {
    public static final RecipeSerializer<CondensatorRepairRecipe1201> SERIALIZER =
            new SpecialRecipeSerializer<>(CondensatorRepairRecipe1201::new);

    //? if >=1.19.3 {
    /*public CondensatorRepairRecipe1201(Identifier id, CraftingRecipeCategory category) { super(id, category); }
    *///?} else {
    public CondensatorRepairRecipe1201(Identifier id) { super(id); }
    //?}

    private ItemStack repair(CraftingInventory inventory) {
        ItemStack component = ItemStack.EMPTY;
        int redstone = 0, lapis = 0;
        for (int i = 0; i < inventory.getInvSize(); i++) {
            ItemStack stack = inventory.getInvStack(i);
            if (stack.isEmpty()) continue;
            String id = Reg119.ITEM.getId(stack.getItem()).toString();
            if (id.equals("ic2port:rsh_condensator") || id.equals("ic2port:lzh_condensator")) {
                if (!component.isEmpty()) return ItemStack.EMPTY;
                component = stack;
            } else if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.REDSTONE)
                    || TagRecipeResolver1201.isRedstoneDust(stack)) redstone++;
            else if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.LAPIS_LAZULI)
                    || TagRecipeResolver1201.isLapis(stack)) lapis++;
            else return ItemStack.EMPTY;
        }
        if (component.isEmpty() || redstone + lapis == 0) return ItemStack.EMPTY;
        boolean rsh = Reg119.ITEM.getId(component.getItem()).getPath().equals("rsh_condensator");
        if (rsh && lapis > 0) return ItemStack.EMPTY;
        long heat = component.getTag() == null ? 0 : component.getTag().getLong("reactorHeat");
        int dmg = component.getTag() == null ? 0 : component.getTag().getInt("reactorDamage");
        if (heat <= 0 && dmg <= 0) return ItemStack.EMPTY;
        long repair = redstone * (rsh ? 10000L : 5000L) + lapis * 40000L;
        ItemStack result = component.copy();
        result.setCount(1);
        net.minecraft.nbt.CompoundTag outNbt = result.getOrCreateTag();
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
        if (outNbt.isEmpty()) result.setTag(null);
        return result;
    }
    @Override public boolean matches(CraftingInventory inventory, World world) { return !repair(inventory).isEmpty(); }
    //? if >=1.19.4 {
    /*@Override public ItemStack craft(CraftingInventory inventory, DynamicRegistryManager registries) { return repair(inventory); }
    *///?} else {
    @Override public ItemStack craft(CraftingInventory inventory) { return repair(inventory); }
    //?}
    @Override public boolean fits(int width, int height) { return width * height >= 2; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER; }
}
