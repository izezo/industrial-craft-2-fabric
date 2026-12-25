package com.ic2port.fabric.v26.util;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;

/** Cross-version Slot subclass handling MC 26.4 Slot.Section constructor param cleanly. */
public class Ic2Slot1201 extends Slot {
    public Ic2Slot1201(Container container, int slot, int x, int y) {
        //? if <26.4 {
        super(container, slot, x, y);
        //? } else {
        /*super(container, slot, x, y,
                container instanceof net.minecraft.world.entity.player.Inventory
                        ? (slot < 9 ? Slot.Section.HOTBAR : Slot.Section.INVENTORY)
                        : Slot.Section.CONTAINER);*///? }
    }
}
