package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.screen.ContainmentBoxScreenHandler1201;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;

/**
 * Portable 12-slot lead-lined storage box that shields all stored radioactive items
 * from emitting radiation to the carrying player.
 */
public final class ContainmentBoxItem1201 extends Item {
    public static final int SLOTS = 12;

    public ContainmentBoxItem1201(Properties settings) {
        super(settings);
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!world.isClientSide()) {
            SimpleContainer inv = readInventory(stack, true);
            user.openMenu(new SimpleMenuProvider(
                    (syncId, playerInv, player) -> new ContainmentBoxScreenHandler1201(syncId, playerInv, inv, stack),
                    stack.getHoverName()));
        }
        return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
    }

    public static SimpleContainer readInventory(ItemStack box) {
        return readInventory(box, false);
    }

    private static SimpleContainer readInventory(ItemStack box, boolean autoSave) {
        final boolean[] loading = {true};
        SimpleContainer inv = autoSave
                ? new SimpleContainer(SLOTS) {
                    @Override public void setChanged() {
                        super.setChanged();
                        if (!loading[0]) writeInventory(box, this);
                    }
                }
                : new SimpleContainer(SLOTS);
        CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(box);
        if (nbt == null || !nbt.contains("Items")) {
            loading[0] = false;
            return inv;
        }
        ListTag list = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "Items", 10);
        int limit = Math.min(list.size(), 64);
        for (int i = 0; i < limit; i++) {
            CompoundTag entry = com.ic2port.fabric.v26.util.Nbt121.listCompound(list, i);
            int slot = com.ic2port.fabric.v26.util.Nbt121.getByte(entry, "Slot") & 255;
            if (slot < SLOTS && entry.contains("id")) {
                inv.setItem(slot, com.ic2port.fabric.v26.util.ItemNbt1206.decodeItem(entry));
            }
        }
        loading[0] = false;
        return inv;
    }

    public static void writeInventory(ItemStack box, SimpleContainer inv) {
        ListTag list = new ListTag();
        for (int i = 0; i < SLOTS; i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putByte("Slot", (byte) i);
                com.ic2port.fabric.v26.util.ItemNbt1206.encodeItemInto(st, entry);
                list.add(entry);
            }
        }
        if (list.isEmpty()) {
            com.ic2port.fabric.v26.util.ItemNbt1206.remove(box, "Items");
        } else {
            com.ic2port.fabric.v26.util.ItemNbt1206.put(box, "Items", list);
        }
    }

    public static boolean insertItem(ItemStack box, ItemStack item) {
        if (box.isEmpty() || item.isEmpty()
                || !RadiationStatusEffect1201.isRadioactiveItem(item)) {
            return false;
        }
        SimpleContainer inv = readInventory(box);
        ItemStack remaining = inv.addItem(item.copy());
        int inserted = item.getCount() - remaining.getCount();
        if (inserted <= 0) return false;
        writeInventory(box, inv);
        item.shrink(inserted);
        return remaining.isEmpty();
    }

    public static int storedSlotCount(ItemStack box) {
        CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(box);
        if (nbt == null || !nbt.contains("Items")) return 0;
        return Math.min(SLOTS, com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "Items", 10).size());
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        int count = storedSlotCount(stack);
        tooltip.add(Component.translatable("tooltip.ic2port.shielded_slots", count, SLOTS).withStyle(ChatFormatting.GRAY));
    }
}
