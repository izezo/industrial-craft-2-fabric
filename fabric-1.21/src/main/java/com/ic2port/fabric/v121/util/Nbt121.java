package com.ic2port.fabric.v121.util;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.Uuids;
import java.util.UUID;

/** Cross-version NBT helper (1.21.1-1.21.4 direct getters vs 1.21.5+ Optional/OrEmpty getters). */
public final class Nbt121 {
    private Nbt121() { }

    public static int getInt(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.getInt(key);
        //? } else {
        /*return nbt.getInt(key, 0);*/
        //? }
    }

    public static long getLong(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.getLong(key);
        //? } else {
        /*return nbt.getLong(key, 0L);*/
        //? }
    }

    public static double getDouble(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.getDouble(key);
        //? } else {
        /*return nbt.getDouble(key, 0.0);*/
        //? }
    }

    public static float getFloat(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.getFloat(key);
        //? } else {
        /*return nbt.getFloat(key, 0.0f);*/
        //? }
    }

    public static short getShort(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.getShort(key);
        //? } else {
        /*return nbt.getShort(key, (short) 0);*/
        //? }
    }

    public static byte getByte(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.getByte(key);
        //? } else {
        /*return nbt.getByte(key, (byte) 0);*/
        //? }
    }

    public static boolean getBoolean(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.getBoolean(key);
        //? } else {
        /*return nbt.getBoolean(key, false);*/
        //? }
    }

    public static String getString(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.getString(key);
        //? } else {
        /*return nbt.getString(key, "");*/
        //? }
    }

    public static NbtCompound getCompound(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.getCompound(key);
        //? } else {
        /*return nbt.getCompoundOrEmpty(key);*/
        //? }
    }

    public static NbtList getList(NbtCompound nbt, String key, int type) {
        //? if <1.21.5 {
        return nbt.getList(key, type);
        //? } else {
        /*return nbt.getListOrEmpty(key);*/
        //? }
    }

    public static int[] getIntArray(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.getIntArray(key);
        //? } else {
        /*return nbt.getIntArray(key).orElse(new int[0]);*/
        //? }
    }

    public static long[] getLongArray(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.getLongArray(key);
        //? } else {
        /*return nbt.getLongArray(key).orElse(new long[0]);*/
        //? }
    }

    public static boolean containsType(NbtCompound nbt, String key, int type) {
        //? if <1.21.5 {
        return nbt.contains(key, type);
        //? } else {
        /*var el = nbt.get(key);
        if (el == null) return false;
        if (type == 99) return el instanceof net.minecraft.nbt.AbstractNbtNumber;
        return el.getType() == type;*/
        //? }
    }

    public static void putUuid(NbtCompound nbt, String key, UUID uuid) {
        //? if <1.21.5 {
        nbt.putUuid(key, uuid);
        //? } else {
        /*nbt.putIntArray(key, Uuids.toIntArray(uuid));*/
        //? }
    }

    public static boolean containsUuid(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.containsUuid(key);
        //? } else {
        /*return nbt.getIntArray(key).map(a -> a.length == 4).orElse(false);*/
        //? }
    }

    public static UUID getUuid(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.getUuid(key);
        //? } else {
        /*return Uuids.toUuid(nbt.getIntArray(key).orElseThrow());*/
        //? }
    }

    public static NbtCompound listCompound(NbtList list, int index) {
        //? if <1.21.5 {
        return list.getCompound(index);
        //? } else {
        /*return list.getCompoundOrEmpty(index);*/
        //? }
    }

    public static String listString(NbtList list, int index) {
        //? if <1.21.5 {
        return list.getString(index);
        //? } else {
        /*return list.getString(index, "");*/
        //? }
    }

    public static int listInt(NbtList list, int index) {
        //? if <1.21.5 {
        return list.getInt(index);
        //? } else {
        /*return list.getInt(index, 0);*/
        //? }
    }

    public static int getType(NbtCompound nbt, String key) {
        //? if <1.21.5 {
        return nbt.getType(key);
        //? } else {
        /*var el = nbt.get(key);
        return el == null ? 0 : el.getType();*/
        //? }
    }
}
