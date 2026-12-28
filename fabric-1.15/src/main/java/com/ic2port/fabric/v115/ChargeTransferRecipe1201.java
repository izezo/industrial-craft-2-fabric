package com.ic2port.fabric.v115;

import com.google.gson.JsonObject;
import com.ic2port.fabric.v115.item.ChargeableItem1201;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.PacketByteBuf;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.ShapedRecipe;
//? if >=1.19.4 {
/*import net.minecraft.registry.DynamicRegistryManager;
*///?}
import net.minecraft.util.Identifier;
import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.fabric.v115.energy.StorageBlock1201;
import net.minecraft.item.BlockItem;
import net.minecraft.nbt.CompoundTag;

/**
 * Shaped crafting recipe that preserves and sums stored EU from chargeable
 * ingredients (batteries, crystals, tools, armor) onto the crafted result.
 */
public final class ChargeTransferRecipe1201 extends ShapedRecipe {
    public static final RecipeSerializer<ChargeTransferRecipe1201> SERIALIZER = new Serializer();

    public ChargeTransferRecipe1201(ShapedRecipe base) {
        //? if >=1.19.4 {
        /*super(base.getId(), base.getGroup(), base.getCategory(), base.getWidth(), base.getHeight(),
                base.getPreviewInputs(), base.getOutput(null), base.showNotification());
        *///?} elif >=1.19.3 {
        /*super(base.getId(), base.getGroup(), base.getCategory(), base.getWidth(), base.getHeight(),
                base.getPreviewInputs(), base.getOutput());*/
        //?} else {
        super(base.getId(), "", base.getWidth(), base.getHeight(),
                base.getPreviewInputs(), base.getOutput());
        //?}
    }

    //? if >=1.19.4 {
    /*@Override public ItemStack craft(CraftingInventory inventory, DynamicRegistryManager registryManager) {
        ItemStack result = super.craft(inventory, registryManager);
        return transferCharge(inventory, result);
    }
    *///?} else {
    @Override public ItemStack craft(CraftingInventory inventory) {
        ItemStack result = super.craft(inventory);
        return transferCharge(inventory, result);
    }
    //?}

    private ItemStack transferCharge(CraftingInventory inventory, ItemStack result) {
        if (result.isEmpty()) return result;
        long totalCharge = 0;
        for (int i = 0; i < inventory.getInvSize(); i++) {
            ItemStack stack = inventory.getInvStack(i);
            if (stack.isEmpty()) continue;
            if (ChargeableItem1201.capacityOf(stack) > 0) {
                totalCharge += ChargeableItem1201.charge(stack);
            } else if (stack.getItem() instanceof BlockItem
                    && ((BlockItem) (stack.getItem())).getBlock() instanceof StorageBlock1201) { BlockItem blockItem = (BlockItem) (stack.getItem()); 
                CompoundTag beNbt = stack.getSubTag("BlockEntityTag");
                long s = beNbt != null && beNbt.contains("stored") ? beNbt.getLong("stored")
                        : (stack.getTag() != null ? stack.getTag().getLong("stored") : 0L);
                totalCharge += Math.max(0L, s);
            }
        }
        if (totalCharge > 0) {
            if (ChargeableItem1201.capacityOf(result) > 0) {
                ChargeableItem1201.insert(result, totalCharge);
            } else if (result.getItem() instanceof BlockItem
                    && ((BlockItem) result.getItem()).getBlock() instanceof StorageBlock1201) {
                StorageBlock1201 storage = (StorageBlock1201) ((BlockItem) result.getItem()).getBlock(); 
                StorageCatalog.StorageSpec spec =
                        StorageCatalog.find(storage.storageId());
                long cap = spec == null ? 40_000L : spec.capacity();
                result.getOrCreateTag().putLong("stored", Math.min(cap, totalCharge));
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
