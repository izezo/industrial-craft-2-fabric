package com.ic2port.fabric.v121;

import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.fabric.v121.energy.StorageBlock1201;
import com.ic2port.fabric.v121.item.ChargeableItem1201;
import com.ic2port.fabric.v121.util.ItemNbt1206;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.recipe.RawShapedRecipe;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.registry.RegistryWrapper;

/**
 * Shaped crafting recipe that preserves and sums stored EU from chargeable
 * ingredients (batteries, crystals, tools, armor) onto the crafted result.
 */
public final class ChargeTransferRecipe1201 extends ShapedRecipe {
    public static final RecipeSerializer<ChargeTransferRecipe1201> SERIALIZER = new Serializer();

    private final RawShapedRecipe rawRef;
    private final ItemStack resultRef;

    public ChargeTransferRecipe1201(ShapedRecipe base) {
        //? if <1.21.2 {
        this(base.getGroup(), base.getCategory(),
                new RawShapedRecipe(base.getWidth(), base.getHeight(),
                        base.getIngredients(), java.util.Optional.empty()),
                base.getResult(null), base.showNotification());
        //? } else {
        /*this(base.getGroup(), base.getCategory(),
                new RawShapedRecipe(base.getWidth(), base.getHeight(),
                        base.getIngredients(), java.util.Optional.empty()),
                ItemStack.EMPTY, base.showNotification());*/
        //? }
    }

    public ChargeTransferRecipe1201(String group, CraftingRecipeCategory category,
            RawShapedRecipe raw, ItemStack result, boolean showNotification) {
        super(group, category, raw, result, showNotification);
        this.rawRef = raw;
        this.resultRef = result;
    }

    @Override public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup registries) {
        ItemStack result = super.craft(input, registries);
        if (result.isEmpty()) return result;
        long totalCharge = 0;
        for (int i = 0; i < input.getSize(); i++) {
            ItemStack stack = input.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            if (ChargeableItem1201.capacityOf(stack) > 0) {
                totalCharge += ChargeableItem1201.charge(stack);
            } else if (stack.getItem() instanceof BlockItem blockItem
                    && blockItem.getBlock() instanceof StorageBlock1201) {
                NbtCompound beNbt = ItemNbt1206.getBlockEntityNbt(stack);
                long s = beNbt != null && beNbt.contains("stored") ? com.ic2port.fabric.v121.util.Nbt121.getLong(beNbt, "stored")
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

    //? if <1.21.2 {
    @Override public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
    //? } else {
    /*@Override public RecipeSerializer<ShapedRecipe> getSerializer() {
        return (RecipeSerializer) SERIALIZER;
    }*/
    //? }

    private static final class Serializer implements RecipeSerializer<ChargeTransferRecipe1201> {
        private static final MapCodec<ChargeTransferRecipe1201> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(
                        Codec.STRING.optionalFieldOf("group", "").forGetter(ShapedRecipe::getGroup),
                        CraftingRecipeCategory.CODEC.fieldOf("category")
                                .orElse(CraftingRecipeCategory.MISC).forGetter(ShapedRecipe::getCategory),
                        RawShapedRecipe.CODEC.forGetter(r -> r.rawRef),
                        ItemStack.VALIDATED_CODEC.fieldOf("result").forGetter(r -> r.resultRef),
                        Codec.BOOL.optionalFieldOf("show_notification", true).forGetter(ShapedRecipe::showNotification)
                ).apply(instance, ChargeTransferRecipe1201::new));

        //? if <1.21.2 {
        private static final PacketCodec<RegistryByteBuf, ChargeTransferRecipe1201> PACKET_CODEC =
                PacketCodec.ofStatic(
                        (buf, recipe) -> RecipeSerializer.SHAPED.packetCodec().encode(buf, recipe),
                        buf -> new ChargeTransferRecipe1201(RecipeSerializer.SHAPED.packetCodec().decode(buf)));
        //? } else {
        /*private static final PacketCodec<RegistryByteBuf, ChargeTransferRecipe1201> PACKET_CODEC =
                PacketCodec.ofStatic(
                        (buf, recipe) -> {
                            buf.writeString(recipe.getGroup());
                            buf.writeEnumConstant(recipe.getCategory());
                            RawShapedRecipe.PACKET_CODEC.encode(buf, recipe.rawRef);
                            ItemStack.PACKET_CODEC.encode(buf, recipe.resultRef);
                            buf.writeBoolean(recipe.showNotification());
                        },
                        buf -> new ChargeTransferRecipe1201(
                                buf.readString(),
                                buf.readEnumConstant(CraftingRecipeCategory.class),
                                RawShapedRecipe.PACKET_CODEC.decode(buf),
                                ItemStack.PACKET_CODEC.decode(buf),
                                buf.readBoolean()));*/
        //? }

        @Override public MapCodec<ChargeTransferRecipe1201> codec() {
            return CODEC;
        }

        @Override public PacketCodec<RegistryByteBuf, ChargeTransferRecipe1201> packetCodec() {
            return PACKET_CODEC;
        }
    }
}
