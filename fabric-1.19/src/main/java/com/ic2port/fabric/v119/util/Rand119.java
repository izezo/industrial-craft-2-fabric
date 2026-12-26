package com.ic2port.fabric.v119.util;

/** Utility constants for Random compatibility across 1.19+ and 1.18.2. */
public final class Rand119 {
    private Rand119() { }

    //? if >=1.19 {
    public static net.minecraft.util.math.random.Random create() {
        return net.minecraft.util.math.random.Random.create();
    }
    //?} else {
    /*public static java.util.Random create() {
        return new java.util.Random();
    }*/
    //?}
}
