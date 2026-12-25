package com.ic2port.fabric.v121.util;

import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.collection.DefaultedList;
//? if >=1.21.6 {
/*import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.storage.NbtReadView;
import net.minecraft.storage.NbtWriteView;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ErrorReporter;
import java.util.stream.Stream;*/
//? }

/** Cross-version persistence bridge: NbtCompound (1.21.1-1.21.5) vs ReadView/WriteView (1.21.6+). */
public final class View121 {
    private View121() { }

    //? if >=1.21.6 {
    /*public static final MapCodec<NbtCompound> ROOT_NBT_CODEC = new MapCodec<>() {
        @Override
        public <T> Stream<T> keys(DynamicOps<T> ops) {
            return Stream.empty();
        }

        @Override
        public <T> DataResult<NbtCompound> decode(DynamicOps<T> ops, MapLike<T> input) {
            NbtCompound out = new NbtCompound();
            input.entries().forEach(pair -> {
                String key = ops.getStringValue(pair.getFirst()).result().orElse(null);
                if (key != null) {
                    NbtElement el = ops.convertTo(NbtOps.INSTANCE, pair.getSecond());
                    if (el != null) out.put(key, el);
                }
            });
            return DataResult.success(out);
        }

        @Override
        public <T> RecordBuilder<T> encode(NbtCompound input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
            for (String key : input.getKeys()) {
                NbtElement el = input.get(key);
                if (el != null) prefix.add(key, NbtOps.INSTANCE.convertTo(ops, el));
            }
            return prefix;
        }
    };

    public static void putAll(WriteView view, NbtCompound nbt) {
        if (nbt != null && !nbt.isEmpty()) {
            view.put(ROOT_NBT_CODEC, nbt);
        }
    }

    public static NbtCompound toNbt(ReadView view) {
        return view.read(ROOT_NBT_CODEC).orElseGet(NbtCompound::new);
    }*/
    //? }

    public static void writeTank(SingleFluidStorage tank, NbtCompound out, RegistryWrapper.WrapperLookup registries) {
        //? if <1.21.6 {
        tank.writeNbt(out, registries);
        //? } else {
        /*NbtWriteView wv = NbtWriteView.create(ErrorReporter.EMPTY, registries);
        tank.writeData(wv);
        out.copyFrom(wv.getNbt());*/
        //? }
    }

    public static void readTank(SingleFluidStorage tank, NbtCompound in, RegistryWrapper.WrapperLookup registries) {
        //? if <1.21.6 {
        tank.readNbt(in, registries);
        //? } else {
        /*tank.readData(NbtReadView.create(ErrorReporter.EMPTY, registries, in));*/
        //? }
    }

    public static void readBlockEntity(BlockEntity be, NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        //? if <1.21.6 {
        be.read(nbt, registries);
        //? } else {
        /*be.read(NbtReadView.create(ErrorReporter.EMPTY, registries, nbt));*/
        //? }
    }

    public static void writeEntity(Entity entity, NbtCompound out) {
        //? if <1.21.6 {
        entity.writeNbt(out);
        //? } else {
        /*NbtWriteView wv = NbtWriteView.create(ErrorReporter.EMPTY, entity.getRegistryManager());
        entity.writeData(wv);
        out.copyFrom(wv.getNbt());*/
        //? }
    }

    public static void readEntity(Entity entity, NbtCompound in) {
        //? if <1.21.6 {
        entity.readNbt(in);
        //? } else {
        /*entity.readData(NbtReadView.create(ErrorReporter.EMPTY, entity.getRegistryManager(), in));*/
        //? }
    }

    public static void writeInventory(NbtCompound out, DefaultedList<ItemStack> items, RegistryWrapper.WrapperLookup registries) {
        //? if <1.21.6 {
        Inventories.writeNbt(out, items, registries);
        //? } else {
        /*NbtWriteView wv = NbtWriteView.create(ErrorReporter.EMPTY, registries);
        Inventories.writeData(wv, items);
        out.copyFrom(wv.getNbt());*/
        //? }
    }

    public static void readInventory(NbtCompound in, DefaultedList<ItemStack> items, RegistryWrapper.WrapperLookup registries) {
        //? if <1.21.6 {
        Inventories.readNbt(in, items, registries);
        //? } else {
        /*Inventories.readData(NbtReadView.create(ErrorReporter.EMPTY, registries, in), items);*/
        //? }
    }
}
