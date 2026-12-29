package com.ic2port.fabric.v26.machine;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v26.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v26.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v26.screen.EnergyProperties1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Shared persistence, automation and screen contract for matter machines. */
public abstract class MatterMachineBlockEntity1201 extends BlockEntity
        implements WorldlyContainer, EnergyNodeProvider1201 {
    protected final BufferedEnergyNode energy;
    protected final ItemStack[] inventory = {
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
    };
    protected int progress;
    private ItemStack activeItem = ItemStack.EMPTY;
    private final ContainerData properties = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> (int) (energy.buffer().stored() & 0xffff);
                case 1 -> (int) ((energy.buffer().stored() >>> 16) & 0xffff);
                case 2 -> progress;
                case 3 -> duration();
                case 4 -> matterStored();
                case 5 -> EnergyProperties1201.low16(extraMetric());
                case 6 -> machineKind();
                case 7 -> EnergyProperties1201.low16(energy.buffer().capacity());
                case 8 -> EnergyProperties1201.high16(energy.buffer().capacity());
                case 9 -> EnergyProperties1201.high16(extraMetric());
                case 10 -> EnergyProperties1201.low16(selectedItemRawId());
                case 11 -> EnergyProperties1201.high16(selectedItemRawId());
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 12; }
    };

    protected MatterMachineBlockEntity1201(BlockEntityType<?> type, BlockPos pos,
            BlockState state, VoltageTier tier, long capacity) {
        super(type, pos, state);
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

    public static void tick(Level world, BlockPos pos, BlockState state, MatterMachineBlockEntity1201 machine) {
        if (world.isClientSide()) return;
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        long prevEnergy = machine.energy.buffer().stored();
        int prevProg = machine.progress;
        boolean working = machine.processTick();
        boolean litChanged = state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT) != working;
        if (litChanged) {
            world.setBlock(pos, state.setValue(BlockStateProperties.LIT, working), Block.UPDATE_CLIENTS);
        }
        if (working || litChanged || machine.energy.buffer().stored() != prevEnergy || machine.progress != prevProg) {
            machine.setChanged();
        }
    }

    protected void trackInput(ItemStack stack) {
        if (ItemStack.isSameItemSameComponents(activeItem, stack)) return;
        activeItem = stack.copyWithCount(1);
        progress = 0;
    }

    protected void resetProgress() {
        progress = 0;
        activeItem = ItemStack.EMPTY;
    }

    public ContainerData properties() { return properties; }
    public long storedEnergy() { return energy.buffer().stored(); }
    public long energyCapacity() { return energy.buffer().capacity(); }
    public int progress() { return progress; }
    public int currentDuration() { return duration(); }
    public int currentMatter() { return matterStored(); }
    public int currentKind() { return machineKind(); }
    @Override public EnergyNode energyNode() { return energy; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canEmitTo(Direction side) { return false; }
    @Override public int getContainerSize() { return inventory.length; }
    @Override public boolean isEmpty() {
        for (ItemStack stack : inventory) if (!stack.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getItem(int slot) {
        return slot >= 0 && slot < getContainerSize() ? inventory[slot] : ItemStack.EMPTY;
    }
    @Override public ItemStack removeItem(int slot, int amount) {
        if (amount <= 0) return ItemStack.EMPTY;
        ItemStack removed = getItem(slot).split(amount);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        if (slot >= 0 && slot < getContainerSize()) inventory[slot] = ItemStack.EMPTY;
        setChanged();
        return stack;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= getContainerSize()) return;
        inventory[slot] = stack;
        if (!stack.isEmpty()) stack.setCount(Math.min(stack.getCount(), Math.min(getMaxStackSize(), stack.getMaxStackSize())));
        setChanged();
    }
    @Override public boolean stillValid(Player player) {
        return level != null && player.level() == level && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5) <= 64;
    }
    @Override public void clearContent() {
        for (int slot = 0; slot < getContainerSize(); slot++) inventory[slot] = ItemStack.EMPTY;
        resetProgress();
        setChanged();
    }
    @Override public int[] getSlotsForFace(Direction side) {
        return side == null ? new int[0] : side == Direction.DOWN ? new int[]{outputSlot()} : new int[]{0, 1, 2};
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != null && side != Direction.DOWN && canPlaceItem(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != null && slot == outputSlot();
    }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putLong("energy", energy.buffer().stored());
        nbt.putInt("progress", progress);
        if (!activeItem.isEmpty()) nbt.put("activeItem", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(activeItem, registryLookup));
        String[] keys = inventoryKeys();
        for (int slot = 0; slot < getContainerSize(); slot++) {
            String key = slot < keys.length ? keys[slot] : ("up" + (slot - 3));
            if (!inventory[slot].isEmpty()) nbt.put(key, com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(inventory[slot], registryLookup));
        }
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "energy"))));
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "energy"))));*///? }
        progress = Math.max(0, Math.min(10_000, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "progress")));
        activeItem = nbt.contains("activeItem") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "activeItem")) : ItemStack.EMPTY;
        String[] keys = inventoryKeys();
        for (int slot = 0; slot < getContainerSize(); slot++) {
            String key = slot < keys.length ? keys[slot] : ("up" + (slot - 3));
            inventory[slot] = nbt.contains(key) ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, key)) : ItemStack.EMPTY;
        }
    }
}
