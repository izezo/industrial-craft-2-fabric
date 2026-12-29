package com.ic2port.fabric.v1206.item;

/** Coordinates ItemStackMixin and PlayerInventoryMixin so a broken chestplate salvages its jetpack once. */
public final class JetpackSalvageGuard {
    private static final ThreadLocal<Boolean> SALVAGED = new ThreadLocal<Boolean>() {
        @Override protected Boolean initialValue() { return Boolean.FALSE; }
    };
    private JetpackSalvageGuard() { }
    public static void clear() { SALVAGED.set(Boolean.FALSE); }
    public static void markSalvaged() { SALVAGED.set(Boolean.TRUE); }
    public static boolean consumeSalvaged() {
        if (Boolean.TRUE.equals(SALVAGED.get())) {
            SALVAGED.set(Boolean.FALSE);
            return true;
        }
        return false;
    }
}
