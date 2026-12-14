package com.ic2port.fabric.v1201;

import com.google.gson.JsonObject;
import com.ic2port.fabric.v1201.item.ChargeableItem1201;
import net.minecraft.inventory.RecipeInputInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.util.Identifier;

/**
 * Shaped crafting recipe that preserves and sums stored EU from chargeable
 * ingredients (batteries, crystals, tools, armor) onto the crafted result.
 */
public final class ChargeTransferRecipe1201 extends ShapedRecipe {
    public static final RecipeSerializer<ChargeTransferRecipe1201> SERIALIZER = new Serializer();

    public ChargeTransferRecipe1201(ShapedRecipe base) {
        super(base.getId(), base.getGroup(), base.getCategory(), base.getWidth(), base.getHeight(),
                base.getIngredients(), base.getOutput(null), base.showNotification());
    }

    @Override public ItemStack craft(RecipeInputInventory inventory, DynamicRegistryManager registryManager) {
        ItemStack result = super.craft(inventory, registryManager);
        if (result.isEmpty()) return result;
        long totalCharge = 0;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty()) continue;
            if (ChargeableItem1201.capacityOf(stack) > 0) {
                totalCharge += ChargeableItem1201.charge(stack);
            } else if (stack.getItem() instanceof net.minecraft.item.BlockItem blockItem
                    && blockItem.getBlock() instanceof com.ic2port.fabric.v1201.energy.StorageBlock1201) {
                net.minecraft.nbt.NbtCompound beNbt = net.minecraft.item.BlockItem.getBlockEntityNbt(stack);
                long s = beNbt != null && beNbt.contains("stored") ? beNbt.getLong("stored")
                        : (stack.getNbt() != null ? stack.getNbt().getLong("stored") : 0L);
                totalCharge += Math.max(0L, s);
            }
        }
        if (totalCharge > 0) {
            if (ChargeableItem1201.capacityOf(result) > 0) {
                ChargeableItem1201.insert(result, totalCharge);
            } else if (result.getItem() instanceof net.minecraft.item.BlockItem blockItem
                    && blockItem.getBlock() instanceof com.ic2port.fabric.v1201.energy.StorageBlock1201 storage) {
                com.ic2port.core.energy.StorageCatalog.StorageSpec spec =
                        com.ic2port.core.energy.StorageCatalog.find(storage.storageId());
                long cap = spec == null ? 40_000L : spec.capacity();
                result.getOrCreateNbt().putLong("stored", Math.min(cap, totalCharge));
            }
        }
        return result;
    }

    @Override public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    private static final class Serializer implements RecipeSerializer<ChargeTransferRecipe1201> {
        @Override public ChargeTransferRecipe1201 read(Identifier id, JsonObject json) {
            return new ChargeTransferRecipe1201(RecipeSerializer.SHAPED.read(id, json));
        }

        @Override public ChargeTransferRecipe1201 read(Identifier id, PacketByteBuf buf) {
            return new ChargeTransferRecipe1201(RecipeSerializer.SHAPED.read(id, buf));
        }

        @Override public void write(PacketByteBuf buf, ChargeTransferRecipe1201 recipe) {
            RecipeSerializer.SHAPED.write(buf, recipe);
        }
    }
}
