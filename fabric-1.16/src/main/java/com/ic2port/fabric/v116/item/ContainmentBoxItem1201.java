package com.ic2port.fabric.v116.item;

import com.ic2port.fabric.v116.screen.ContainmentBoxScreenHandler1201;
import net.minecraft.client.item.TooltipContext;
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
import com.ic2port.fabric.v116.radiation.RadiationStatusEffect1201;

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
        NbtCompound nbt = box.getTag();
        if (nbt == null || !nbt.contains("Items")) return inv;
        NbtList list = nbt.getList("Items", 10);
        int limit = Math.min(list.size(), 64);
        for (int i = 0; i < limit; i++) {
            NbtCompound entry = list.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot < SLOTS && entry.contains("id")) {
                inv.setStack(slot, ItemStack.fromNbt(entry));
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
                st.writeNbt(entry);
                list.add(entry);
            }
        }
        if (list.isEmpty()) {
            if (box.getTag() != null) {
                box.getTag().remove("Items");
                if (box.getTag().isEmpty()) box.setTag(null);
            }
        } else {
            box.getOrCreateTag().put("Items", list);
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
        NbtCompound nbt = box.getTag();
        if (nbt == null || !nbt.contains("Items")) return 0;
        return Math.min(SLOTS, nbt.getList("Items", 10).size());
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        int count = storedSlotCount(stack);
        tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.shielded_slots", count, SLOTS).formatted(Formatting.GRAY));
    }
}
