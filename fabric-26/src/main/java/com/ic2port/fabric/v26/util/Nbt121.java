package com.ic2port.fabric.v26.util;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/** Cross-version NBT helper (1.21.1-1.21.4 direct getters vs 1.21.5+ Optional/OrEmpty getters). */
public final class Nbt121 {
    private Nbt121() { }

    public static int getInt(CompoundTag nbt, String key) {
        return nbt.getIntOr(key, 0);
    }

    public static long getLong(CompoundTag nbt, String key) {
        return nbt.getLongOr(key, 0L);
    }

    public static double getDouble(CompoundTag nbt, String key) {
        return nbt.getDoubleOr(key, 0.0);
    }

    public static float getFloat(CompoundTag nbt, String key) {
        return nbt.getFloatOr(key, 0.0f);
    }

    public static short getShort(CompoundTag nbt, String key) {
        return nbt.getShortOr(key, (short) 0);
    }

    public static byte getByte(CompoundTag nbt, String key) {
        return nbt.getByteOr(key, (byte) 0);
    }

    public static boolean getBoolean(CompoundTag nbt, String key) {
        return nbt.getBooleanOr(key, false);
    }

    public static String getString(CompoundTag nbt, String key) {
        return nbt.getStringOr(key, "");
    }

    public static CompoundTag getCompound(CompoundTag nbt, String key) {
        return nbt.getCompoundOrEmpty(key);
    }

    public static ListTag getList(CompoundTag nbt, String key, int type) {
        return nbt.getListOrEmpty(key);
    }

    public static int[] getIntArray(CompoundTag nbt, String key) {
        return nbt.getIntArray(key).orElse(new int[0]);
    }

    public static long[] getLongArray(CompoundTag nbt, String key) {
        return nbt.getLongArray(key).orElse(new long[0]);
    }

    public static boolean containsType(CompoundTag nbt, String key, int type) {
        var el = nbt.get(key);
        if (el == null) return false;
        if (type == 99) return el instanceof net.minecraft.nbt.NumericTag;
        return el.getId() == type;
    }

    public static void putUuid(CompoundTag nbt, String key, UUID uuid) {
        nbt.putIntArray(key, UUIDUtil.uuidToIntArray(uuid));
    }

    public static boolean containsUuid(CompoundTag nbt, String key) {
        return nbt.getIntArray(key).map(a -> a.length == 4).orElse(false);
    }

    public static UUID getUuid(CompoundTag nbt, String key) {
        return UUIDUtil.uuidFromIntArray(nbt.getIntArray(key).orElseThrow());
    }

    public static CompoundTag listCompound(ListTag list, int index) {
        return list.getCompoundOrEmpty(index);
    }

    public static String listString(ListTag list, int index) {
        return list.getStringOr(index, "");
    }

    public static int listInt(ListTag list, int index) {
        return list.getIntOr(index, 0);
    }

    public static int getType(CompoundTag nbt, String key) {
        var el = nbt.get(key);
        return el == null ? 0 : el.getId();
    }
}
