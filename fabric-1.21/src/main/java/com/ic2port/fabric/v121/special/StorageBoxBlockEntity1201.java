package com.ic2port.fabric.v121.special;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.screen.StorageBoxScreenHandler1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Arrays;

/**
 * Tiered IC2 storage boxes matching original guidef capacities:
 * wooden=27, bronze=45, iron=45, steel=63, iridium=126.
 */
public final class StorageBoxBlockEntity1201 extends BlockEntity implements SidedInventory, NamedScreenHandlerFactory {
    private final String boxId;
    private final int slotCount;
    private final ItemStack[] items;
    private final int[] allSlots;

    public StorageBoxBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.STORAGE_BOX_ENTITY, pos, state);
        this.boxId = Registries.BLOCK.getId(state.getBlock()).getPath();
        this.slotCount = capacityFor(this.boxId);
        this.items = new ItemStack[this.slotCount];
        Arrays.fill(this.items, ItemStack.EMPTY);
        this.allSlots = new int[this.slotCount];
        for (int i = 0; i < this.slotCount; i++) this.allSlots[i] = i;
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

    //? if <1.21.6 {
    @Override protected void writeNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        writeIc2Nbt(nbt, registryLookup);
    }
    //? } else {
    /*@Override protected void writeData(net.minecraft.storage.WriteView view) {
        super.writeData(view);
        NbtCompound _ic2Nbt = new NbtCompound();
        writeIc2Nbt(_ic2Nbt, getWorld() != null ? getWorld().getRegistryManager() : com.ic2port.fabric.v121.util.ItemNbt1206.registries());
        com.ic2port.fabric.v121.util.View121.putAll(view, _ic2Nbt);
    }*/
    //? }
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {NbtList list = new NbtList();
        for (int i = 0; i < slotCount; i++) {
            if (!items[i].isEmpty()) {
                NbtCompound entry = new NbtCompound();
                entry.putShort("Slot", (short) i);
                com.ic2port.fabric.v121.util.ItemNbt1206.encodeItemInto(items[i], entry);
                list.add(entry);
            }
        }
        nbt.put("Items", list);
    }

    //? if <1.21.6 {
    @Override public void readNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        readIc2Nbt(nbt, registryLookup);
    }
    //? } else {
    /*@Override protected void readData(net.minecraft.storage.ReadView view) {
        super.readData(view);
        readIc2Nbt(com.ic2port.fabric.v121.util.View121.toNbt(view), view.getRegistries());
    }*/
    //? }
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {Arrays.fill(items, ItemStack.EMPTY);
        NbtList list = com.ic2port.fabric.v121.util.Nbt121.getList(nbt, "Items", 10);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound entry = com.ic2port.fabric.v121.util.Nbt121.listCompound(list, i);
            int slot = com.ic2port.fabric.v121.util.Nbt121.getShort(entry, "Slot") & 0xFFFF;
            if (slot < slotCount && entry.contains("id")) {
                items[slot] = com.ic2port.fabric.v121.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, entry);
            }
        }
    }

    @Override public Text getDisplayName() { return Text.translatable("block.ic2port." + boxId); }
    @Override public ScreenHandler createMenu(int syncId, PlayerInventory inv, PlayerEntity player) {
        return new StorageBoxScreenHandler1201(syncId, inv, this);
    }

    @Override public int size() { return slotCount; }
    @Override public boolean isEmpty() {
        for (ItemStack s : items) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getStack(int slot) { return slot >= 0 && slot < slotCount ? items[slot] : ItemStack.EMPTY; }
    @Override public ItemStack removeStack(int slot, int amount) {
        if (slot < 0 || slot >= slotCount || amount <= 0 || items[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack out = items[slot].split(amount);
        if (items[slot].isEmpty()) items[slot] = ItemStack.EMPTY;
        markDirty();
        return out;
    }
    @Override public ItemStack removeStack(int slot) {
        if (slot < 0 || slot >= slotCount) return ItemStack.EMPTY;
        ItemStack out = items[slot];
        items[slot] = ItemStack.EMPTY;
        markDirty();
        return out;
    }
    @Override public void setStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= slotCount) return;
        items[slot] = stack;
        if (stack.getCount() > getMaxCountPerStack()) stack.setCount(getMaxCountPerStack());
        markDirty();
    }
    @Override public boolean canPlayerUse(PlayerEntity player) {
        return world != null && com.ic2port.fabric.v121.util.World121.entityWorld(player) == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public void clear() { Arrays.fill(items, ItemStack.EMPTY); markDirty(); }
    @Override public int[] getAvailableSlots(Direction side) { return allSlots; }
    @Override public boolean canInsert(int slot, ItemStack stack, Direction side) { return true; }
    @Override public boolean canExtract(int slot, ItemStack stack, Direction side) { return true; }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
        if (world != null && !world.isClient && !oldState.isOf(world.getBlockState(pos).getBlock())) {
            net.minecraft.util.ItemScatterer.spawn(world, pos, this); clear();
        }
        super.onBlockReplaced(pos, oldState);
    }*/
    //? }
}
