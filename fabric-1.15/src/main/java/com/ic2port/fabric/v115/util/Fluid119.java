package com.ic2port.fabric.v115.util;

import com.ic2port.fabric.v115.fluid.compat.FluidVariant;
import com.ic2port.fabric.v115.fluid.compat.Storage;
import com.ic2port.fabric.v115.fluid.compat.StorageUtil;
import com.ic2port.fabric.v115.fluid.compat.StorageView;
import com.ic2port.fabric.v115.fluid.compat.TransactionContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;

/** 1.16.5 wrapper delegating to internal com.ic2port.fabric.v115.fluid.compat. */
public final class Fluid119 {
    private Fluid119() { }

    public abstract static class SingleFluidStorage extends com.ic2port.fabric.v115.fluid.compat.SingleFluidStorage { }

    public static boolean interactWithFluidStorage(Storage<FluidVariant> storage, PlayerEntity player, Hand hand) {
        return StorageUtil.interactWithFluidStorage(storage, player, hand);
    }

    public static Iterable<StorageView<FluidVariant>> views(Storage<FluidVariant> storage, TransactionContext tx) {
        return storage == null ? java.util.Collections.<StorageView<FluidVariant>>emptyList() : storage;
    }
}
