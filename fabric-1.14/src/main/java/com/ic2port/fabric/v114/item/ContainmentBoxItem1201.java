package com.ic2port.fabric.v114.item;

import com.ic2port.fabric.v114.screen.ContainmentBoxScreenHandler1201;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.container.SimpleNamedContainerFactory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;
import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;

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
            BasicInventory inv = readInventory(stack);
            inv.addListener(sender -> writeInventory(stack, inv));
            user.openContainer(new SimpleNamedContainerFactory(
                    (syncId, playerInv, player) -> new ContainmentBoxScreenHandler1201(syncId, playerInv, inv, stack),
                    stack.getName()));
        }
        return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
    }

    public static BasicInventory readInventory(ItemStack box) {
        BasicInventory inv = new BasicInventory(SLOTS);
        CompoundTag nbt = box.getTag();
        if (nbt == null || !nbt.contains("Items")) return inv;
        ListTag list = nbt.getList("Items", 10);
        int limit = Math.min(list.size(), 64);
        for (int i = 0; i < limit; i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot < SLOTS && entry.contains("id")) {
                inv.setInvStack(slot, ItemStack.fromTag(entry));
            }
        }
        return inv;
    }

    public static void writeInventory(ItemStack box, BasicInventory inv) {
        ListTag list = new ListTag();
        for (int i = 0; i < SLOTS; i++) {
            ItemStack st = inv.getInvStack(i);
            if (!st.isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putByte("Slot", (byte) i);
                st.toTag(entry);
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
        BasicInventory inv = readInventory(box);
        ItemStack remaining = inv.add(item.copy());
        int inserted = item.getCount() - remaining.getCount();
        if (inserted <= 0) return false;
        writeInventory(box, inv);
        item.decrement(inserted);
        return remaining.isEmpty();
    }

    public static int storedSlotCount(ItemStack box) {
        CompoundTag nbt = box.getTag();
        if (nbt == null || !nbt.contains("Items")) return 0;
        return Math.min(SLOTS, nbt.getList("Items", 10).size());
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        int count = storedSlotCount(stack);
        tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.shielded_slots", count, SLOTS).formatted(Formatting.GRAY));
    }
}
