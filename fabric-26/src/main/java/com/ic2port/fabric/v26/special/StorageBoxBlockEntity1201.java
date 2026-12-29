package com.ic2port.fabric.v26.special;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.screen.StorageBoxScreenHandler1201;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tiered IC2 storage boxes matching original guidef capacities:
 * wooden=27, bronze=45, iron=45, steel=63, iridium=126.
 */
public final class StorageBoxBlockEntity1201 extends BlockEntity implements WorldlyContainer, MenuProvider {
    private final String boxId;
    private final int slotCount;
    private final ItemStack[] items;
    private final int[] allSlots;

    public StorageBoxBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.STORAGE_BOX_ENTITY, pos, state);
        this.boxId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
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

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {ListTag list = new ListTag();
        for (int i = 0; i < slotCount; i++) {
            if (!items[i].isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putShort("Slot", (short) i);
                com.ic2port.fabric.v26.util.ItemNbt1206.encodeItemInto(items[i], entry);
                list.add(entry);
            }
        }
        nbt.put("Items", list);
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {Arrays.fill(items, ItemStack.EMPTY);
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {Arrays.fill(items, ItemStack.EMPTY);*///? }
        ListTag list = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "Items", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = com.ic2port.fabric.v26.util.Nbt121.listCompound(list, i);
            int slot = com.ic2port.fabric.v26.util.Nbt121.getShort(entry, "Slot") & 0xFFFF;
            if (slot < slotCount && entry.contains("id")) {
                items[slot] = com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, entry);
            }
        }
    }

    @Override public Component getDisplayName() { return Component.translatable("block.ic2port." + boxId); }
    @Override public AbstractContainerMenu createMenu(int syncId, Inventory inv, Player player) {
        return new StorageBoxScreenHandler1201(syncId, inv, this);
    }

    @Override public int getContainerSize() { return slotCount; }
    @Override public boolean isEmpty() {
        for (ItemStack s : items) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getItem(int slot) { return slot >= 0 && slot < slotCount ? items[slot] : ItemStack.EMPTY; }
    @Override public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= slotCount || amount <= 0 || items[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack out = items[slot].split(amount);
        if (items[slot].isEmpty()) items[slot] = ItemStack.EMPTY;
        setChanged();
        return out;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= slotCount) return ItemStack.EMPTY;
        ItemStack out = items[slot];
        items[slot] = ItemStack.EMPTY;
        setChanged();
        return out;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= slotCount) return;
        items[slot] = stack;
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }
    @Override public boolean stillValid(Player player) {
        return level != null && player.level() == level && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }
    @Override public void clearContent() { Arrays.fill(items, ItemStack.EMPTY); setChanged(); }
    @Override public int[] getSlotsForFace(Direction side) { return allSlots; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            net.minecraft.world.Containers.dropContents(level, pos, this); clearContent();
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
