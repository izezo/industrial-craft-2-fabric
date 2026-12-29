package com.ic2port.fabric.v116.machine;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v116.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v116.energy.WorldEnergyNetworks1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import com.ic2port.fabric.v116.screen.EnergyProperties1201;

/** Shared persistence, automation and screen contract for matter machines. */
public abstract class MatterMachineBlockEntity1201 extends BlockEntity implements SidedInventory, EnergyNodeProvider1201, net.minecraft.util.Tickable{
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }

    protected final BufferedEnergyNode energy;
    protected final ItemStack[] inventory = {
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
    };
    protected int progress;
    private ItemStack activeItem = ItemStack.EMPTY;
    private final PropertyDelegate properties = new PropertyDelegate() {
        @Override public int get(int index) {
            switch (index) {
    case 0:
return (int) (energy.buffer().stored() & 0xffff);
    case 1:
return (int) ((energy.buffer().stored() >>> 16) & 0xffff);
    case 2:
return progress;
    case 3:
return duration();
    case 4:
return matterStored();
    case 5:
return EnergyProperties1201.low16(extraMetric());
    case 6:
return machineKind();
    case 7:
return EnergyProperties1201.low16(energy.buffer().capacity());
    case 8:
return EnergyProperties1201.high16(energy.buffer().capacity());
    case 9:
return EnergyProperties1201.high16(extraMetric());
    case 10:
return EnergyProperties1201.low16(selectedItemRawId());
    case 11:
return EnergyProperties1201.high16(selectedItemRawId());
    default:
return 0;
}
        }
        @Override public void set(int index, int value) { }
        @Override public int size() { return 12; }
    };

    protected MatterMachineBlockEntity1201(BlockEntityType<?> type,
            VoltageTier tier, long capacity) {
        super(type);
        energy = new BufferedEnergyNode(tier, capacity);
    }

    protected MatterMachineBlockEntity1201(BlockEntityType<?> type, BlockPos pos,
            BlockState state, VoltageTier tier, long capacity) {
        super(type);
        energy = new BufferedEnergyNode(tier, capacity);
    }

    protected abstract boolean processTick();
    protected abstract int duration();
    protected abstract int outputSlot();
    protected abstract String[] inventoryKeys();
    protected int matterStored() { return 0; }
    protected int extraMetric() { return 0; }
    protected int machineKind() { return 0; }
    protected int selectedItemRawId() { return 0; }

    public static void tick(World world, BlockPos pos, BlockState state, MatterMachineBlockEntity1201 machine) {
        if (world.isClient) return;
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        long prevEnergy = machine.energy.buffer().stored();
        int prevProg = machine.progress;
        boolean working = machine.processTick();
        boolean litChanged = state.contains(Properties.LIT) && state.get(Properties.LIT) != working;
        if (litChanged) {
            world.setBlockState(pos, state.with(Properties.LIT, working), 2);
        }
        if (working || litChanged || machine.energy.buffer().stored() != prevEnergy || machine.progress != prevProg) {
            machine.markDirty();
        }
    }

    protected void trackInput(ItemStack stack) {
        if (com.ic2port.fabric.v116.util.Misc116.canCombine(activeItem, stack)) return;
        activeItem = com.ic2port.fabric.v116.util.Misc119.copyWithCount(stack, 1);
        progress = 0;
    }

    protected void resetProgress() {
        progress = 0;
        activeItem = ItemStack.EMPTY;
    }

    public PropertyDelegate properties() { return properties; }
    public long storedEnergy() { return energy.buffer().stored(); }
    public long energyCapacity() { return energy.buffer().capacity(); }
    public int progress() { return progress; }
    public int currentDuration() { return duration(); }
    public int currentMatter() { return matterStored(); }
    public int currentKind() { return machineKind(); }
    @Override public EnergyNode energyNode() { return energy; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canEmitTo(Direction side) { return false; }
    @Override public int size() { return inventory.length; }
    @Override public boolean isEmpty() {
        for (ItemStack stack : inventory) if (!stack.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getStack(int slot) {
        return slot >= 0 && slot < size() ? inventory[slot] : ItemStack.EMPTY;
    }
    @Override public ItemStack removeStack(int slot, int amount) {
        if (amount <= 0) return ItemStack.EMPTY;
        ItemStack removed = getStack(slot).split(amount);
        if (!removed.isEmpty()) markDirty();
        return removed;
    }
    @Override public ItemStack removeStack(int slot) {
        ItemStack stack = getStack(slot);
        if (slot >= 0 && slot < size()) inventory[slot] = ItemStack.EMPTY;
        markDirty();
        return stack;
    }
    @Override public void setStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= size()) return;
        inventory[slot] = stack;
        if (!stack.isEmpty()) stack.setCount(Math.min(stack.getCount(), Math.min(getMaxCountPerStack(), stack.getMaxCount())));
        markDirty();
    }
    @Override public boolean canPlayerUse(PlayerEntity player) {
        return world != null && player.world == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64;
    }
    @Override public void clear() {
        for (int slot = 0; slot < size(); slot++) inventory[slot] = ItemStack.EMPTY;
        resetProgress();
        markDirty();
    }
    @Override public int[] getAvailableSlots(Direction side) {
        return side == null ? new int[0] : side == Direction.DOWN ? new int[]{outputSlot()} : new int[]{0, 1, 2};
    }
    @Override public boolean canInsert(int slot, ItemStack stack, Direction side) {
        return side != null && side != Direction.DOWN && isValid(slot, stack);
    }
    @Override public boolean canExtract(int slot, ItemStack stack, Direction side) {
        return side != null && slot == outputSlot();
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putLong("energy", energy.buffer().stored());
        nbt.putInt("progress", progress);
        if (!activeItem.isEmpty()) nbt.put("activeItem", activeItem.writeNbt(new NbtCompound()));
        String[] keys = inventoryKeys();
        for (int slot = 0; slot < size(); slot++) {
            String key = slot < keys.length ? keys[slot] : ("up" + (slot - 3));
            if (!inventory[slot].isEmpty()) nbt.put(key, inventory[slot].writeNbt(new NbtCompound()));
        }
    

        return nbt;

    }

    @Override public void fromTag(net.minecraft.block.BlockState state, NbtCompound nbt) {
        super.fromTag(state, nbt);
        energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), nbt.getLong("energy"))));
        progress = Math.max(0, Math.min(10_000, nbt.getInt("progress")));
        activeItem = nbt.contains("activeItem") ? ItemStack.fromNbt(nbt.getCompound("activeItem")) : ItemStack.EMPTY;
        String[] keys = inventoryKeys();
        for (int slot = 0; slot < size(); slot++) {
            String key = slot < keys.length ? keys[slot] : ("up" + (slot - 3));
            inventory[slot] = nbt.contains(key) ? ItemStack.fromNbt(nbt.getCompound(key)) : ItemStack.EMPTY;
        }
    }
}
