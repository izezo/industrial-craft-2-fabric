package com.ic2port.core.fuel;

import java.util.Arrays;

public final class FuelBookTest {
    public static void main(String[] args) {
        FuelValue coal = new FuelValue("minecraft:coal", 1600, 4, null);
        FuelValue capsule = new FuelValue("minecraft:lava_bucket", 20000, 4, "minecraft:bucket");
        FuelBook book = new FuelBook(Arrays.asList(coal, capsule));
        check(book.find("minecraft:coal") == coal, "fuel lookup");
        check(book.find("missing") == null, "unknown fuel is empty");
        check(book.find("minecraft:lava_bucket").remainderId().equals("minecraft:bucket"), "remainder preserved");
        check(book.all().size() == 2, "registration order preserved");
        checkThrows(() -> new FuelBook(Arrays.asList(coal, coal)));
        System.out.println("FuelBookTest: OK");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static void checkThrows(Runnable action) {
        try { action.run(); throw new AssertionError("expected exception"); }
        catch (IllegalArgumentException expected) { }
    }
}
