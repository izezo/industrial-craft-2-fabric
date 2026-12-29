package com.ic2port.fabric.v115.special;

import com.ic2port.fabric.v115.ModBlocks1201;
import com.ic2port.fabric.v115.screen.StorageBoxScreenHandler1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import com.ic2port.fabric.v115.util.Reg119;
import net.minecraft.container.NameableContainerFactory;
import net.minecraft.container.Container;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Arrays;

/**
 * Tiered IC2 storage boxes matching original guidef capacities:
 * wooden=27, bronze=45, iron=45, steel=63, iridium=126.
 */
public final class StorageBoxBlockEntity1201 extends BlockEntity implements SidedInventory, NameableContainerFactory {
    private String boxId;
    private int slotCount;
    private ItemStack[] items;
    private int[] allSlots;

    private void initFromState(BlockState state) {
        if (state == null) return;
        String nextId = Reg119.BLOCK.getId(state.getBlock()).getPath();
        if (items != null && nextId.equals(this.boxId)) return;
        this.boxId = nextId;
        this.slotCount = capacityFor(this.boxId);
        this.items = new ItemStack[this.slotCount];
        Arrays.fill(this.items, ItemStack.EMPTY);
        this.allSlots = new int[this.slotCount];
        for (int i = 0; i < this.slotCount; i++) this.allSlots[i] = i;
    }

    public StorageBoxBlockEntity1201() { this(ModBlocks1201.blockById("wooden_storage_box").getDefaultState()); }
    public StorageBoxBlockEntity1201(BlockState state) {
        super(ModBlocks1201.STORAGE_BOX_ENTITY);
        initFromState(state);
    }

    public static int capacityFor(String id) {
        if ("wooden_storage_box".equals(id)) return 27;
        if ("bronze_storage_box".equals(id) || "iron_storage_box".equals(id)) return 45;
        if ("steel_storage_box".equals(id)) return 63;
        if ("iridium_storage_box".equals(id)) return 126;
        return 27;
    }

    public String boxId() { return boxId; }
    public int slotCount() { return slotCount; }

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        if (boxId != null) nbt.putString("boxId", boxId);
        ListTag list = new ListTag();
        for (int i = 0; i < slotCount; i++) {
            if (!items[i].isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putShort("Slot", (short) i);
                items[i].toTag(entry);
                list.add(entry);
            }
        }
        nbt.put("Items", list);
    

        return nbt;

    }

    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        if (hasWorld()) initFromState(getCachedState());
        else if (nbt.contains("boxId")) {
            net.minecraft.block.Block b = ModBlocks1201.blockById(nbt.getString("boxId"));
            if (b != null) initFromState(b.getDefaultState());
        }
        Arrays.fill(items, ItemStack.EMPTY);
        ListTag list = nbt.getList("Items", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getShort("Slot") & 0xFFFF;
            if (slot < slotCount && entry.contains("id")) {
                items[slot] = ItemStack.fromTag(entry);
            }
        }
    }

    @Override public Text getDisplayName() { return com.ic2port.fabric.v115.util.Text119.translatable("block.ic2port." + boxId); }
    @Override public Container createMenu(int syncId, PlayerInventory inv, PlayerEntity player) {
        return new StorageBoxScreenHandler1201(syncId, inv, this);
    }

    @Override public int getInvSize() { return slotCount; }
    @Override public boolean isInvEmpty() {
        for (ItemStack s : items) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getInvStack(int slot) { return slot >= 0 && slot < slotCount ? items[slot] : ItemStack.EMPTY; }
    @Override public ItemStack takeInvStack(int slot, int amount) {
        if (slot < 0 || slot >= slotCount || amount <= 0 || items[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack out = items[slot].split(amount);
        if (items[slot].isEmpty()) items[slot] = ItemStack.EMPTY;
        markDirty();
        return out;
    }
    @Override public ItemStack removeInvStack(int slot) {
        if (slot < 0 || slot >= slotCount) return ItemStack.EMPTY;
        ItemStack out = items[slot];
        items[slot] = ItemStack.EMPTY;
        markDirty();
        return out;
    }
    @Override public void setInvStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= slotCount) return;
        items[slot] = stack;
        if (stack.getCount() > getInvMaxStackAmount()) stack.setCount(getInvMaxStackAmount());
        markDirty();
    }
    @Override public boolean canPlayerUseInv(PlayerEntity player) {
        return world != null && player.world == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public void clear() { Arrays.fill(items, ItemStack.EMPTY); markDirty(); }
    @Override public int[] getInvAvailableSlots(Direction side) { return allSlots; }
    @Override public boolean canInsertInvStack(int slot, ItemStack stack, Direction side) { return true; }
    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction side) { return true; }
}
