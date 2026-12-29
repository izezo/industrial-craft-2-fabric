package com.ic2port.fabric.v26.machine;

import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Stores replication patterns synced from adjacent Scanner or imported from Memory Crystals. */
public final class PatternStorageBlockEntity1201 extends BlockEntity
        implements WorldlyContainer, Ic2Packets1201.MachineActionHandler {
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
        if (itemId == null || itemId.isEmpty() || !com.ic2port.fabric.v26.recipe.ModernVanillaCompat26.canReplicate(itemId)) return false;
        if (!patterns.contains(itemId)) {
            if (patterns.size() >= MAX_PATTERNS) return false;
            boolean wasEmpty = patterns.isEmpty();
            patterns.add(itemId);
            if (wasEmpty) selectedIndex = 0;
        } else {
            selectedIndex = patterns.indexOf(itemId);
        }
        updateLitState();
        setChanged();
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
        setChanged();
    }

    public void selectPrev() {
        if (patterns.isEmpty()) return;
        selectedIndex = (selectedIndex - 1 + patterns.size()) % patterns.size();
        setChanged();
    }

    public boolean importFromCrystal() {
        ItemStack stack = slots[CRYSTAL_SLOT];
        if (stack.isEmpty() || !stack.is(ModItems1201.MEMORY_CRYSTAL) || com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null) return false;
        return addPattern(com.ic2port.fabric.v26.util.Nbt121.getString(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "scanned"));
    }

    public boolean exportToCrystal() {
        String id = selectedPattern();
        ItemStack stack = slots[CRYSTAL_SLOT];
        if (id.isEmpty() || stack.isEmpty() || !stack.is(ModItems1201.MEMORY_CRYSTAL)
                || (com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("scanned"))
                || !slots[1].isEmpty()) return false;
        com.ic2port.fabric.v26.util.ItemNbt1206.putString(stack, "scanned", id);
        slots[1] = stack.copy();
        slots[CRYSTAL_SLOT] = ItemStack.EMPTY;
        setChanged();
        return true;
    }

    public void updateLitState() {
        if (level != null && !level.isClientSide() && level.hasChunkAt(worldPosition)) {
            BlockState state = level.getBlockState(worldPosition);
            boolean lit = !patterns.isEmpty();
            if (state.hasProperty(PatternStorageBlock1201.LIT) && state.getValue(PatternStorageBlock1201.LIT) != lit) {
                level.setBlock(worldPosition, state.setValue(PatternStorageBlock1201.LIT, lit), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override public void handleMachineAction(ServerPlayer player, int actionId, int arg) {
        switch (actionId) {
            case ACTION_PREV -> selectPrev();
            case ACTION_NEXT -> selectNext();
            case ACTION_IMPORT -> importFromCrystal();
            case ACTION_EXPORT -> exportToCrystal();
            default -> { }
        }
    }

    public void dropInventory() {
        if (level == null || level.isClientSide()) return;
        for (int i = 0; i < SIZE; i++) {
            if (!slots[i].isEmpty()) Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), slots[i]);
            slots[i] = ItemStack.EMPTY;
        }
    }

    @Override public int[] getSlotsForFace(Direction side) { return side == null ? new int[0] : new int[]{0, 1}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return dir != null && slot == CRYSTAL_SLOT && canPlaceItem(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) { return dir != null && slot == 1; }
    @Override public int getContainerSize() { return SIZE; }
    @Override public boolean isEmpty() { return slots[0].isEmpty() && slots[1].isEmpty(); }
    @Override public ItemStack getItem(int slot) { return slot >= 0 && slot < SIZE ? slots[slot] : ItemStack.EMPTY; }
    @Override public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0 || slots[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack removed = slots[slot].split(amount);
        if (slots[slot].isEmpty()) slots[slot] = ItemStack.EMPTY;
        setChanged();
        return removed;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack removed = slots[slot];
        slots[slot] = ItemStack.EMPTY;
        setChanged();
        return removed;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        slots[slot] = stack;
        setChanged();
    }
    @Override public boolean stillValid(Player player) {
        return level != null && player.level() == level && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == CRYSTAL_SLOT && !stack.isEmpty() && stack.is(ModItems1201.MEMORY_CRYSTAL);
    }
    @Override public void clearContent() {
        slots[0] = ItemStack.EMPTY;
        slots[1] = ItemStack.EMPTY;
        setChanged();
    }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {
        if (!patterns.isEmpty()) {
            ListTag list = new ListTag();
            for (String p : patterns) list.add(StringTag.valueOf(p));
            nbt.put("patterns", list);
            nbt.putInt("selected", selectedIndex);
        }
        for (int i = 0; i < SIZE; i++) {
            if (!slots[i].isEmpty()) nbt.put("slot" + i, com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(slots[i], registryLookup));
        }
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {patterns.clear();
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {patterns.clear();*///? }
        ListTag list = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "patterns", Tag.TAG_STRING);
        for (int i = 0; i < list.size() && patterns.size() < MAX_PATTERNS; i++) {
            String p = com.ic2port.fabric.v26.util.Nbt121.listString(list, i);
            if (!p.isEmpty() && com.ic2port.fabric.v26.recipe.ModernVanillaCompat26.canReplicate(p) && !patterns.contains(p)) patterns.add(p);
        }
        selectedIndex = patterns.isEmpty() ? 0 : Math.max(0, Math.min(patterns.size() - 1, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "selected")));
        for (int i = 0; i < SIZE; i++) {
            slots[i] = nbt.contains("slot" + i) ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "slot" + i)) : ItemStack.EMPTY;
        }
    }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            dropInventory();
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
