package com.ic2port.fabric.v121.machine;

import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.network.Ic2Packets1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Stores replication patterns synced from adjacent Scanner or imported from Memory Crystals. */
public final class PatternStorageBlockEntity1201 extends BlockEntity
        implements SidedInventory, Ic2Packets1201.MachineActionHandler {
    public static final int CRYSTAL_SLOT = 0;
    public static final int SIZE = 2;
    public static final int ACTION_PREV = 1;
    public static final int ACTION_NEXT = 2;
    public static final int ACTION_IMPORT = 3;
    public static final int ACTION_EXPORT = 4;

    public static final int MAX_PATTERNS = 256;
    private final List<String> patterns = new ArrayList<>();
    private final ItemStack[] slots = {ItemStack.EMPTY, ItemStack.EMPTY};
    private int selectedIndex;

    public PatternStorageBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.PATTERN_STORAGE_ENTITY, pos, state);
    }

    public boolean addPattern(String itemId) {
        if (itemId == null || itemId.isEmpty() || !com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.canReplicate(itemId)) return false;
        if (!patterns.contains(itemId)) {
            if (patterns.size() >= MAX_PATTERNS) return false;
            boolean wasEmpty = patterns.isEmpty();
            patterns.add(itemId);
            if (wasEmpty) selectedIndex = 0;
        } else {
            selectedIndex = patterns.indexOf(itemId);
        }
        updateLitState();
        markDirty();
        return true;
    }

    public List<String> patterns() { return Collections.unmodifiableList(patterns); }
    public int patternCount() { return patterns.size(); }
    public int selectedIndex() { return patterns.isEmpty() ? 0 : Math.max(0, Math.min(patterns.size() - 1, selectedIndex)); }

    public String selectedPattern() {
        if (patterns.isEmpty()) return "";
        if (selectedIndex < 0 || selectedIndex >= patterns.size()) selectedIndex = 0;
        return patterns.get(selectedIndex);
    }

    public void selectNext() {
        if (patterns.isEmpty()) return;
        selectedIndex = (selectedIndex + 1) % patterns.size();
        markDirty();
    }

    public void selectPrev() {
        if (patterns.isEmpty()) return;
        selectedIndex = (selectedIndex - 1 + patterns.size()) % patterns.size();
        markDirty();
    }

    public boolean importFromCrystal() {
        ItemStack stack = slots[CRYSTAL_SLOT];
        if (stack.isEmpty() || !stack.isOf(ModItems1201.MEMORY_CRYSTAL) || com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null) return false;
        return addPattern(com.ic2port.fabric.v121.util.Nbt121.getString(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "scanned"));
    }

    public boolean exportToCrystal() {
        String id = selectedPattern();
        ItemStack stack = slots[CRYSTAL_SLOT];
        if (id.isEmpty() || stack.isEmpty() || !stack.isOf(ModItems1201.MEMORY_CRYSTAL)
                || (com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains("scanned"))
                || !slots[1].isEmpty()) return false;
        com.ic2port.fabric.v121.util.ItemNbt1206.putString(stack, "scanned", id);
        slots[1] = stack.copy();
        slots[CRYSTAL_SLOT] = ItemStack.EMPTY;
        markDirty();
        return true;
    }

    public void updateLitState() {
        if (world != null && !world.isClient && world.isChunkLoaded(pos)) {
            BlockState state = world.getBlockState(pos);
            boolean lit = !patterns.isEmpty();
            if (state.contains(PatternStorageBlock1201.LIT) && state.get(PatternStorageBlock1201.LIT) != lit) {
                world.setBlockState(pos, state.with(PatternStorageBlock1201.LIT, lit), Block.NOTIFY_LISTENERS);
            }
        }
    }

    @Override public void handleMachineAction(ServerPlayerEntity player, int actionId, int arg) {
        switch (actionId) {
            case ACTION_PREV -> selectPrev();
            case ACTION_NEXT -> selectNext();
            case ACTION_IMPORT -> importFromCrystal();
            case ACTION_EXPORT -> exportToCrystal();
            default -> { }
        }
    }

    public void dropInventory() {
        if (world == null || world.isClient) return;
        for (int i = 0; i < SIZE; i++) {
            if (!slots[i].isEmpty()) ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), slots[i]);
            slots[i] = ItemStack.EMPTY;
        }
    }

    @Override public int[] getAvailableSlots(Direction side) { return side == null ? new int[0] : new int[]{0, 1}; }
    @Override public boolean canInsert(int slot, ItemStack stack, Direction dir) {
        return dir != null && slot == CRYSTAL_SLOT && isValid(slot, stack);
    }
    @Override public boolean canExtract(int slot, ItemStack stack, Direction dir) { return dir != null && slot == 1; }
    @Override public int size() { return SIZE; }
    @Override public boolean isEmpty() { return slots[0].isEmpty() && slots[1].isEmpty(); }
    @Override public ItemStack getStack(int slot) { return slot >= 0 && slot < SIZE ? slots[slot] : ItemStack.EMPTY; }
    @Override public ItemStack removeStack(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0 || slots[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack removed = slots[slot].split(amount);
        if (slots[slot].isEmpty()) slots[slot] = ItemStack.EMPTY;
        markDirty();
        return removed;
    }
    @Override public ItemStack removeStack(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack removed = slots[slot];
        slots[slot] = ItemStack.EMPTY;
        markDirty();
        return removed;
    }
    @Override public void setStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        slots[slot] = stack;
        markDirty();
    }
    @Override public boolean canPlayerUse(PlayerEntity player) {
        return world != null && com.ic2port.fabric.v121.util.World121.entityWorld(player) == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public boolean isValid(int slot, ItemStack stack) {
        return slot == CRYSTAL_SLOT && !stack.isEmpty() && stack.isOf(ModItems1201.MEMORY_CRYSTAL);
    }
    @Override public void clear() {
        slots[0] = ItemStack.EMPTY;
        slots[1] = ItemStack.EMPTY;
        markDirty();
    }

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
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        if (!patterns.isEmpty()) {
            NbtList list = new NbtList();
            for (String p : patterns) list.add(NbtString.of(p));
            nbt.put("patterns", list);
            nbt.putInt("selected", selectedIndex);
        }
        for (int i = 0; i < SIZE; i++) {
            if (!slots[i].isEmpty()) nbt.put("slot" + i, com.ic2port.fabric.v121.util.ItemNbt1206.toNbtAllowEmpty(slots[i], registryLookup));
        }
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
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {patterns.clear();
        NbtList list = com.ic2port.fabric.v121.util.Nbt121.getList(nbt, "patterns", NbtElement.STRING_TYPE);
        for (int i = 0; i < list.size() && patterns.size() < MAX_PATTERNS; i++) {
            String p = com.ic2port.fabric.v121.util.Nbt121.listString(list, i);
            if (!p.isEmpty() && com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.canReplicate(p) && !patterns.contains(p)) patterns.add(p);
        }
        selectedIndex = patterns.isEmpty() ? 0 : Math.max(0, Math.min(patterns.size() - 1, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "selected")));
        for (int i = 0; i < SIZE; i++) {
            slots[i] = nbt.contains("slot" + i) ? com.ic2port.fabric.v121.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v121.util.Nbt121.getCompound(nbt, "slot" + i)) : ItemStack.EMPTY;
        }
    }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
        if (world != null && !world.isClient && !oldState.isOf(world.getBlockState(pos).getBlock())) {
            dropInventory();
        }
        super.onBlockReplaced(pos, oldState);
    }*/
    //? }
}
