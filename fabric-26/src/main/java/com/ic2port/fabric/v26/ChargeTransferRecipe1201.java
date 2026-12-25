package com.ic2port.fabric.v26;

import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.fabric.v26.energy.StorageBlock1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.util.ItemNbt1206;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

/**
 * Shaped crafting recipe that preserves and sums stored EU from chargeable
 * ingredients (batteries, crystals, tools, armor) onto the crafted result.
 */
public final class ChargeTransferRecipe1201 extends ShapedRecipe {
    private static final MapCodec<ChargeTransferRecipe1201> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfoRef),
                    CraftingBookInfo.MAP_CODEC.forGetter(r -> r.bookInfoRef),
                    ShapedRecipePattern.MAP_CODEC.forGetter(r -> r.rawRef),
                    ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.resultRef)
            ).apply(instance, ChargeTransferRecipe1201::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, ChargeTransferRecipe1201> PACKET_CODEC =
            StreamCodec.composite(
                    Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfoRef,
                    CraftingBookInfo.STREAM_CODEC, r -> r.bookInfoRef,
                    ShapedRecipePattern.STREAM_CODEC, r -> r.rawRef,
                    ItemStackTemplate.STREAM_CODEC, r -> r.resultRef,
                    ChargeTransferRecipe1201::new);

    public static final RecipeSerializer<ChargeTransferRecipe1201> SERIALIZER =
            new RecipeSerializer<>(CODEC, PACKET_CODEC);

    private final Recipe.CommonInfo commonInfoRef;
    private final CraftingBookInfo bookInfoRef;
    private final ShapedRecipePattern rawRef;
    private final ItemStackTemplate resultRef;

    public ChargeTransferRecipe1201(Recipe.CommonInfo commonInfo, CraftingBookInfo bookInfo,
            ShapedRecipePattern raw, ItemStackTemplate result) {
        super(commonInfo, bookInfo, raw, result);
        this.commonInfoRef = commonInfo;
        this.bookInfoRef = bookInfo;
        this.rawRef = raw;
        this.resultRef = result;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack result = super.assemble(input);
        if (result.isEmpty()) return result;
        long totalCharge = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (ChargeableItem1201.capacityOf(stack) > 0) {
                totalCharge += ChargeableItem1201.charge(stack);
            } else if (stack.getItem() instanceof BlockItem blockItem
                    && blockItem.getBlock() instanceof StorageBlock1201) {
                CompoundTag beNbt = ItemNbt1206.getBlockEntityNbt(stack);
                long s = beNbt != null && beNbt.contains("stored") ? com.ic2port.fabric.v26.util.Nbt121.getLong(beNbt, "stored")
                        : ItemNbt1206.getLong(stack, "stored");
                totalCharge += Math.max(0L, s);
            }
        }
        if (totalCharge > 0) {
            if (ChargeableItem1201.capacityOf(result) > 0) {
                ChargeableItem1201.insert(result, totalCharge);
            } else if (result.getItem() instanceof BlockItem blockItem
                    && blockItem.getBlock() instanceof StorageBlock1201 storage) {
                StorageCatalog.StorageSpec spec = StorageCatalog.find(storage.storageId());
                long cap = spec == null ? 40_000L : spec.capacity();
                ItemNbt1206.putLong(result, "stored", Math.min(cap, totalCharge));
            }
        }
        return result;
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public RecipeSerializer<ShapedRecipe> getSerializer() {
        return (RecipeSerializer) SERIALIZER;
    }
}
