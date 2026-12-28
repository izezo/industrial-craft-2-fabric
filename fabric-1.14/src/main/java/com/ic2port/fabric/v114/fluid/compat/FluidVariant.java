package com.ic2port.fabric.v114.fluid.compat;

import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;

import java.util.Objects;

/** Drop-in 1.16.5 FluidVariant matching Fabric Transfer API v1. */
public final class FluidVariant {
    private static final FluidVariant BLANK = new FluidVariant(Fluids.EMPTY, null);

    private final Fluid fluid;
    private final CompoundTag nbt;

    private FluidVariant(Fluid fluid, CompoundTag nbt) {
        this.fluid = fluid == null ? Fluids.EMPTY : fluid;
        this.nbt = (nbt == null || nbt.isEmpty() || this.fluid == Fluids.EMPTY) ? null : nbt.copy();
    }

    public static FluidVariant blank() {
        return BLANK;
    }

    public static FluidVariant of(Fluid fluid) {
        return (fluid == null || fluid == Fluids.EMPTY) ? BLANK : new FluidVariant(fluid, null);
    }

    public static FluidVariant of(Fluid fluid, CompoundTag nbt) {
        return (fluid == null || fluid == Fluids.EMPTY) ? BLANK : new FluidVariant(fluid, nbt);
    }

    public Fluid getFluid() {
        return fluid;
    }

    public Fluid getObject() {
        return fluid;
    }

    public boolean isBlank() {
        return fluid == Fluids.EMPTY;
    }

    public boolean isOf(Fluid other) {
        return fluid == other;
    }

    public boolean hasNbt() {
        return nbt != null && !nbt.isEmpty();
    }

    public CompoundTag getNbt() {
        return nbt == null ? null : nbt.copy();
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("fluid", Registry.FLUID.getId(fluid).toString());
        if (nbt != null && !nbt.isEmpty()) {
            tag.put("tag", nbt.copy());
        }
        return tag;
    }

    public static FluidVariant fromNbt(CompoundTag tag) {
        if (tag == null || !tag.contains("fluid")) return BLANK;
        Identifier id = Identifier.tryParse(tag.getString("fluid"));
        if (id == null || !com.ic2port.fabric.v114.util.Reg119.containsId(Registry.FLUID, id)) return BLANK;
        Fluid f = Registry.FLUID.get(id);
        CompoundTag sub = tag.contains("tag") ? tag.getCompound("tag") : null;
        return of(f, sub);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FluidVariant)) return false;
        FluidVariant that = (FluidVariant) o;
        return fluid == that.fluid && Objects.equals(nbt, that.nbt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fluid, nbt);
    }

    @Override
    public String toString() {
        return "FluidVariant{" + Registry.FLUID.getId(fluid) + (nbt != null ? ", nbt=" + nbt : "") + '}';
    }
}
