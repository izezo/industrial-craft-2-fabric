package com.ic2port.fabric.v121.item;

import com.ic2port.fabric.v121.screen.ContainmentBoxScreenHandler1201;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;
import com.ic2port.fabric.v121.radiation.RadiationStatusEffect1201;

/**
 * Portable 12-slot lead-lined storage box that shields all stored radioactive items
 * from emitting radiation to the carrying player.
 */
public final class ContainmentBoxItem1201 extends Item {
    public static final int SLOTS = 12;

    public ContainmentBoxItem1201(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient) {
            SimpleInventory inv = readInventory(stack);
            inv.addListener(sender -> writeInventory(stack, inv));
            user.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, playerInv, player) -> new ContainmentBoxScreenHandler1201(syncId, playerInv, inv, stack),
                    stack.getName()));
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    public static SimpleInventory readInventory(ItemStack box) {
        SimpleInventory inv = new SimpleInventory(SLOTS);
        NbtCompound nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(box);
        if (nbt == null || !nbt.contains("Items")) return inv;
        NbtList list = com.ic2port.fabric.v121.util.Nbt121.getList(nbt, "Items", 10);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound entry = com.ic2port.fabric.v121.util.Nbt121.listCompound(list, i);
            int slot = com.ic2port.fabric.v121.util.Nbt121.getByte(entry, "Slot") & 255;
            if (slot < SLOTS && entry.contains("id")) {
                inv.setStack(slot, com.ic2port.fabric.v121.util.ItemNbt1206.decodeItem(entry));
            }
        }
        return inv;
    }

    public static void writeInventory(ItemStack box, SimpleInventory inv) {
        NbtList list = new NbtList();
        for (int i = 0; i < SLOTS; i++) {
            ItemStack st = inv.getStack(i);
            if (!st.isEmpty()) {
                NbtCompound entry = new NbtCompound();
                entry.putByte("Slot", (byte) i);
                com.ic2port.fabric.v121.util.ItemNbt1206.encodeItemInto(st, entry);
                list.add(entry);
            }
        }
        if (list.isEmpty()) {
            com.ic2port.fabric.v121.util.ItemNbt1206.remove(box, "Items");
        } else {
            com.ic2port.fabric.v121.util.ItemNbt1206.put(box, "Items", list);
        }
    }

    public static boolean insertItem(ItemStack box, ItemStack item) {
        if (box.isEmpty() || item.isEmpty()
                || !RadiationStatusEffect1201.isRadioactiveItem(item)) {
            return false;
        }
        SimpleInventory inv = readInventory(box);
        ItemStack remaining = inv.addStack(item.copy());
        int inserted = item.getCount() - remaining.getCount();
        if (inserted <= 0) return false;
        writeInventory(box, inv);
        item.decrement(inserted);
        return remaining.isEmpty();
    }

    public static int storedSlotCount(ItemStack box) {
        if (com.ic2port.fabric.v121.util.ItemNbt1206.get(box) == null || !com.ic2port.fabric.v121.util.ItemNbt1206.get(box).contains("Items")) return 0;
        return com.ic2port.fabric.v121.util.Nbt121.getList(com.ic2port.fabric.v121.util.ItemNbt1206.get(box), "Items", 10).size();
    }

    //? if <1.21.5 {
    @Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, java.util.List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        addTooltip121_stack(stack, context, tooltip, type);
    }
    //? } else {
    /*@Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent _td, java.util.function.Consumer<Text> _out, net.minecraft.item.tooltip.TooltipType type) {
        java.util.List<Text> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }*/
    //? }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        int count = storedSlotCount(stack);
        tooltip.add(Text.translatable("tooltip.ic2port.shielded_slots", count, SLOTS).formatted(Formatting.GRAY));
    }
}
