package com.ic2port.fabric.v115.fluid.compat;

import net.minecraft.nbt.CompoundTag;

import java.util.Collections;
import java.util.Iterator;
import java.util.Objects;

/** Drop-in 1.16.5 SingleFluidStorage with full transaction snapshot/rollback semantics. */
public abstract class SingleFluidStorage implements Storage<FluidVariant>, StorageView<FluidVariant> {
    public FluidVariant variant = FluidVariant.blank();
    public long amount = 0L;

    protected FluidVariant getBlankVariant() {
        return FluidVariant.blank();
    }

    protected long getCapacity(FluidVariant variant) {
        return getCapacity();
    }

    @Override
    public long getCapacity() {
        return 0L;
    }

    protected boolean canInsert(FluidVariant variant) {
        return true;
    }

    protected boolean canExtract(FluidVariant variant) {
        return true;
    }

    protected void onFinalCommit() { }

    private void snapshot(TransactionContext tx) {
        if (tx == null) return;
        final FluidVariant prevVariant = this.variant;
        final long prevAmount = this.amount;
        tx.addCloseCallback((t, result) -> {
            if (result.wasAborted()) {
                this.variant = prevVariant;
                this.amount = prevAmount;
            }
        });
        tx.addOuterCloseCallback(result -> {
            if (result.wasCommitted()) {
                onFinalCommit();
            }
        });
    }

    @Override
    public long insert(FluidVariant resource, long maxAmount, TransactionContext tx) {
        if (resource == null || resource.isBlank() || maxAmount <= 0L || !canInsert(resource)) return 0L;
        if (!variant.isBlank() && !Objects.equals(variant, resource)) return 0L;
        long cap = getCapacity(resource);
        long space = Math.max(0L, cap - amount);
        long inserted = Math.min(space, maxAmount);
        if (inserted <= 0L) return 0L;
        snapshot(tx);
        variant = resource;
        amount += inserted;
        if (tx == null) onFinalCommit();
        return inserted;
    }

    @Override
    public long extract(FluidVariant resource, long maxAmount, TransactionContext tx) {
        if (resource == null || resource.isBlank() || maxAmount <= 0L || !canExtract(resource)) return 0L;
        if (amount <= 0L || !Objects.equals(variant, resource)) return 0L;
        long extracted = Math.min(amount, maxAmount);
        snapshot(tx);
        amount -= extracted;
        if (amount <= 0L) {
            amount = 0L;
            variant = FluidVariant.blank();
        }
        if (tx == null) onFinalCommit();
        return extracted;
    }

    @Override public boolean isResourceBlank() { return amount <= 0L || variant.isBlank(); }
    @Override public FluidVariant getResource() { return amount <= 0L ? FluidVariant.blank() : variant; }
    @Override public long getAmount() { return amount; }

    @Override
    public Iterator<StorageView<FluidVariant>> iterator() {
        return Collections.<StorageView<FluidVariant>>singletonList(this).iterator();
    }

    public void writeNbt(CompoundTag nbt) {
        nbt.put("variant", variant.toNbt());
        nbt.putLong("amount", amount);
    }

    public CompoundTag toTag(CompoundTag nbt) {
        writeNbt(nbt);
        return nbt;
    }

    public void readNbt(CompoundTag nbt) {
        if (nbt == null) {
            variant = FluidVariant.blank();
            amount = 0L;
            return;
        }
        variant = FluidVariant.fromNbt(nbt.getCompound("variant"));
        amount = nbt.getLong("amount");
        if (amount <= 0L || variant.isBlank()) {
            variant = FluidVariant.blank();
            amount = 0L;
        }
    }

    public static SingleFluidStorage withFixedCapacity(final long capacity, final Runnable onChange) {
        return new SingleFluidStorage() {
            @Override protected long getCapacity(FluidVariant v) { return capacity; }
            @Override public long getCapacity() { return capacity; }
            @Override protected void onFinalCommit() {
                if (onChange != null) onChange.run();
            }
        };
    }
}
