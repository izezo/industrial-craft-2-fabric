package com.ic2port.fabric.v116.fluid.compat;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.registry.Registry;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Iterator;

/** Drop-in 1.16.5 FluidStorage using Fabric API Lookup v1 (present in FAPI 0.42.0+1.16). */
public final class FluidStorage {
    @SuppressWarnings("unchecked")
    public static final BlockApiLookup<Storage<FluidVariant>, Direction> SIDED =
            BlockApiLookup.get(new Identifier("ic2port", "fluid_storage_sided"),
                    (Class<Storage<FluidVariant>>) (Class<?>) Storage.class, Direction.class);

    @SuppressWarnings("unchecked")
    public static final ItemApiLookup<Storage<FluidVariant>, ContainerItemContext> ITEM =
            ItemApiLookup.get(new Identifier("ic2port", "fluid_storage_item"),
                    (Class<Storage<FluidVariant>>) (Class<?>) Storage.class, ContainerItemContext.class);

    private static Field bucketFluidField;

    static {
        try {
            for (Field f : BucketItem.class.getDeclaredFields()) {
                if (Fluid.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    bucketFluidField = f;
                    break;
                }
            }
        } catch (Throwable ignored) { }

        ITEM.registerFallback((stack, ctx) -> {
            if (stack == null || stack.isEmpty() || ctx == null) return null;
            if (stack.getItem() instanceof BucketItem) {
                return new BucketStorage((BucketItem) stack.getItem(), ctx);
            }
            return null;
        });
    }

    private static Fluid fluidOfBucket(BucketItem bucket) {
        if (bucket == Items.BUCKET) return Fluids.EMPTY;
        if (bucket == Items.WATER_BUCKET) return Fluids.WATER;
        if (bucket == Items.LAVA_BUCKET) return Fluids.LAVA;
        if (bucketFluidField != null) {
            try {
                Object val = bucketFluidField.get(bucket);
                if (val instanceof Fluid) return (Fluid) val;
            } catch (Throwable ignored) { }
        }
        return Fluids.EMPTY;
    }

    private static Item bucketForFluid(Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY) return Items.BUCKET;
        Item bucket = fluid.getBucketItem();
        return bucket != null ? bucket : Items.AIR;
    }

    private static final class BucketStorage implements Storage<FluidVariant>, StorageView<FluidVariant> {
        private final BucketItem fallbackBucket;
        private final ContainerItemContext ctx;

        BucketStorage(BucketItem bucket, ContainerItemContext ctx) {
            this.fallbackBucket = bucket;
            this.ctx = ctx;
        }

        private Fluid currentFluid() {
            ItemStack cur = ctx.getItemStack();
            if (cur != null && !cur.isEmpty()) {
                return cur.getItem() instanceof BucketItem ? fluidOfBucket((BucketItem) cur.getItem()) : Fluids.EMPTY;
            }
            return Fluids.EMPTY;
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext tx) {
            if (resource == null || resource.isBlank() || resource.hasNbt() || maxAmount < FluidConstants.BUCKET) return 0L;
            ItemStack cur = ctx.getItemStack();
            if (cur.isEmpty() || !(cur.getItem() instanceof BucketItem) || fluidOfBucket((BucketItem) cur.getItem()) != Fluids.EMPTY) return 0L;
            Item filled = bucketForFluid(resource.getFluid());
            if (filled == Items.AIR || filled == Items.BUCKET) return 0L;
            if (cur.getCount() < 1) return 0L;
            return ctx.exchange(new ItemStack(filled, 1), 1, tx) == 1 ? FluidConstants.BUCKET : 0L;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext tx) {
            Fluid f = currentFluid();
            if (f == Fluids.EMPTY || resource == null || resource.getFluid() != f) return 0L;
            if (maxAmount < FluidConstants.BUCKET) return 0L;
            ItemStack cur = ctx.getItemStack();
            if (cur.getCount() != 1) return 0L;
            return ctx.exchange(new ItemStack(Items.BUCKET, 1), 1, tx) == 1 ? FluidConstants.BUCKET : 0L;
        }

        @Override public boolean isResourceBlank() { return currentFluid() == Fluids.EMPTY; }
        @Override public FluidVariant getResource() { return FluidVariant.of(currentFluid()); }
        @Override public long getAmount() { return isResourceBlank() ? 0L : FluidConstants.BUCKET; }
        @Override public long getCapacity() { return FluidConstants.BUCKET; }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            return Collections.<StorageView<FluidVariant>>singletonList(this).iterator();
        }
    }

    private FluidStorage() { }
}
