package com.ic2port.fabric.v114.machine;

import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.network.Ic2Packets1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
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

    public PatternStorageBlockEntity1201() {
        super(ModBlocks1201.PATTERN_STORAGE_ENTITY);
    }

    public boolean addPattern(String itemId) {
        String coreId = com.ic2port.fabric.v114.util.Misc116.toCoreItemId(itemId);
        if (coreId == null || coreId.isEmpty() || !ReplicationRecipes.canReplicate(coreId)) return false;
        itemId = coreId;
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
        if (stack.isEmpty() || !com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.MEMORY_CRYSTAL) || stack.getTag() == null) return false;
        return addPattern(stack.getTag().getString("scanned"));
    }

    public boolean exportToCrystal() {
        String id = selectedPattern();
        ItemStack stack = slots[CRYSTAL_SLOT];
        if (id.isEmpty() || stack.isEmpty() || !com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.MEMORY_CRYSTAL)
                || (stack.getTag() != null && stack.getTag().contains("scanned"))
                || !slots[1].isEmpty()) return false;
        stack.getOrCreateTag().putString("scanned", id);
        slots[1] = stack.copy();
        slots[CRYSTAL_SLOT] = ItemStack.EMPTY;
        markDirty();
        return true;
    }

    public void updateLitState() {
        if (world != null && !world.isClient && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, pos)) {
            BlockState state = world.getBlockState(pos);
            boolean lit = !patterns.isEmpty();
            if (state.contains(PatternStorageBlock1201.LIT) && state.get(PatternStorageBlock1201.LIT) != lit) {
                world.setBlockState(pos, state.with(PatternStorageBlock1201.LIT, lit), 2);
            }
        }
    }

    @Override public void handleMachineAction(ServerPlayerEntity player, int actionId, int arg) {
        switch (actionId) {
    case ACTION_PREV:
        selectPrev();
        break;
    case ACTION_NEXT:
        selectNext();
        break;
    case ACTION_IMPORT:
        importFromCrystal();
        break;
    case ACTION_EXPORT:
        exportToCrystal();
        break;
    default:
        {
            
        }
        break;
}
    }

    public void dropInventory() {
        if (world == null || world.isClient) return;
        for (int i = 0; i < SIZE; i++) {
            if (!slots[i].isEmpty()) ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), slots[i]);
            slots[i] = ItemStack.EMPTY;
        }
    }

    @Override public int[] getInvAvailableSlots(Direction side) { return side == null ? new int[0] : new int[]{0, 1}; }
    @Override public boolean canInsertInvStack(int slot, ItemStack stack, Direction dir) {
        return dir != null && slot == CRYSTAL_SLOT && isValidInvStack(slot, stack);
    }
    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction dir) { return dir != null && slot == 1; }
    @Override public int getInvSize() { return SIZE; }
    @Override public boolean isInvEmpty() { return slots[0].isEmpty() && slots[1].isEmpty(); }
    @Override public ItemStack getInvStack(int slot) { return slot >= 0 && slot < SIZE ? slots[slot] : ItemStack.EMPTY; }
    @Override public ItemStack takeInvStack(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0 || slots[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack removed = slots[slot].split(amount);
        if (slots[slot].isEmpty()) slots[slot] = ItemStack.EMPTY;
        markDirty();
        return removed;
    }
    @Override public ItemStack removeInvStack(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack removed = slots[slot];
        slots[slot] = ItemStack.EMPTY;
        markDirty();
        return removed;
    }
    @Override public void setInvStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        slots[slot] = stack;
        markDirty();
    }
    @Override public boolean canPlayerUseInv(PlayerEntity player) {
        return world != null && player.world == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
        return slot == CRYSTAL_SLOT && !stack.isEmpty() && com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.MEMORY_CRYSTAL);
    }
    @Override public void clear() {
        slots[0] = ItemStack.EMPTY;
        slots[1] = ItemStack.EMPTY;
        markDirty();
    }

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        if (!patterns.isEmpty()) {
            ListTag list = new ListTag();
            for (String p : patterns) list.add(new StringTag(p));
            nbt.put("patterns", list);
            nbt.putInt("selected", selectedIndex);
        }
        for (int i = 0; i < SIZE; i++) {
            if (!slots[i].isEmpty()) nbt.put("slot" + i, slots[i].toTag(new CompoundTag()));
        }
        return nbt;
    }

    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        patterns.clear();
        ListTag list = nbt.getList("patterns", net.fabricmc.fabric.api.util.NbtType.STRING);
        for (int i = 0; i < list.size() && patterns.size() < MAX_PATTERNS; i++) {
            String p = com.ic2port.fabric.v114.util.Misc116.toCoreItemId(list.getString(i));
            if (p != null && !p.isEmpty() && ReplicationRecipes.canReplicate(p) && !patterns.contains(p)) patterns.add(p);
        }
        selectedIndex = patterns.isEmpty() ? 0 : Math.max(0, Math.min(patterns.size() - 1, nbt.getInt("selected")));
        for (int i = 0; i < SIZE; i++) {
            slots[i] = nbt.contains("slot" + i) ? ItemStack.fromTag(nbt.getCompound("slot" + i)) : ItemStack.EMPTY;
        }
    }
}
