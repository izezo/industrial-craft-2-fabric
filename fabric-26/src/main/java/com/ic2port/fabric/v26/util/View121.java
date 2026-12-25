package com.ic2port.fabric.v26.util;

import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import net.minecraft.core.HolderLookup;
//? if >=26.4 {
/*import net.minecraft.core.HolderGetter;*///? }
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import java.util.stream.Stream;

/** Cross-version persistence bridge: NbtCompound (1.21.1-1.21.5) vs ReadView/WriteView (1.21.6+). */
public final class View121 {
    private View121() { }

    public static final MapCodec<CompoundTag> ROOT_NBT_CODEC = new MapCodec<>() {
        @Override
        public <T> Stream<T> keys(DynamicOps<T> ops) {
            return Stream.empty();
        }

        @Override
        public <T> DataResult<CompoundTag> decode(DynamicOps<T> ops, MapLike<T> input) {
            CompoundTag out = new CompoundTag();
            input.entries().forEach(pair -> {
                String key = ops.getStringValue(pair.getFirst()).result().orElse(null);
                if (key != null) {
                    Tag el = ops.convertTo(NbtOps.INSTANCE, pair.getSecond());
                    if (el != null) out.put(key, el);
                }
            });
            return DataResult.success(out);
        }

        @Override
        public <T> RecordBuilder<T> encode(CompoundTag input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
            for (String key : input.keySet()) {
                Tag el = input.get(key);
                if (el != null) prefix.add(key, NbtOps.INSTANCE.convertTo(ops, el));
            }
            return prefix;
        }
    };

    public static void putAll(ValueOutput view, CompoundTag nbt) {
        if (nbt != null && !nbt.isEmpty()) {
            view.store(ROOT_NBT_CODEC, nbt);
        }
    }

    public static CompoundTag toNbt(ValueInput view) {
        return view.read(ROOT_NBT_CODEC).orElseGet(CompoundTag::new);
    }

    //? if <26.4 {
    public static void writeTank(SingleFluidStorage tank, CompoundTag out, HolderLookup.Provider registries) {
    //? } else {
    /*public static void writeTank(SingleFluidStorage tank, CompoundTag out, HolderGetter.Provider registries) {*///? }
        TagValueOutput wv = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        tank.writeValue(wv);
        out.merge(wv.buildResult());
    }

    //? if <26.4 {
    public static void readTank(SingleFluidStorage tank, CompoundTag in, HolderLookup.Provider registries) {
    //? } else {
    /*public static void readTank(SingleFluidStorage tank, CompoundTag in, HolderGetter.Provider registries) {*///? }
        tank.readValue(TagValueInput.create(ProblemReporter.DISCARDING, registries, in));
    }

    //? if <26.4 {
    public static void readBlockEntity(BlockEntity be, CompoundTag nbt, HolderLookup.Provider registries) {
    //? } else {
    /*public static void readBlockEntity(BlockEntity be, CompoundTag nbt, HolderGetter.Provider registries) {*///? }
        be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, nbt));
    }

    public static void writeEntity(Entity entity, CompoundTag out) {
        TagValueOutput wv = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
        entity.saveWithoutId(wv);
        out.merge(wv.buildResult());
    }

    public static void readEntity(Entity entity, CompoundTag in) {
        entity.load(TagValueInput.create(ProblemReporter.DISCARDING, entity.registryAccess(), in));
    }

    //? if <26.4 {
    public static void writeInventory(CompoundTag out, NonNullList<ItemStack> items, HolderLookup.Provider registries) {
    //? } else {
    /*public static void writeInventory(CompoundTag out, NonNullList<ItemStack> items, HolderGetter.Provider registries) {*///? }
        TagValueOutput wv = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        ContainerHelper.saveAllItems(wv, items);
        out.merge(wv.buildResult());
    }

    //? if <26.4 {
    public static void readInventory(CompoundTag in, NonNullList<ItemStack> items, HolderLookup.Provider registries) {
    //? } else {
    /*public static void readInventory(CompoundTag in, NonNullList<ItemStack> items, HolderGetter.Provider registries) {*///? }
        ContainerHelper.loadAllItems(TagValueInput.create(ProblemReporter.DISCARDING, registries, in), items);
    }
}
