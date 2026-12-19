package com.ic2port.fabric.v1201.machine;

import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v1201.ModBlocks1201;
import com.ic2port.fabric.v1201.ModItems1201;
import com.ic2port.fabric.v1201.item.FluidCellItem1201;
import com.ic2port.fabric.v1201.network.Ic2Packets1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import com.ic2port.fabric.v1201.Ic2Advancements1201;
import net.minecraft.server.world.ServerWorld;

/** Fluid UU-Matter Replicator: accepts ic2port:uu_matter fluid/cells/items & adjacent Pattern Storage. */
public final class ReplicatorBlockEntity1201 extends MatterMachineBlockEntity1201
        implements Ic2Packets1201.MachineActionHandler {
    public static final int PATTERN_SLOT = 0, OUTPUT_SLOT = 1, MATTER_SLOT = 2, SIZE = 3;
    public static final int MODE_STOP = 0, MODE_SINGLE = 1, MODE_REPEAT = 2;
    public static final int ACTION_SET_MODE = 1;
    public static final int ACTION_PREV_PATTERN = 2;
    public static final int ACTION_NEXT_PATTERN = 3;
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L;

    private final SingleFluidStorage uuTank = SingleFluidStorage.withFixedCapacity(
            FluidConstants.BUCKET * 16, this::markDirty);
    private int mode = MODE_STOP;
    private String activePatternId = "";

    public ReplicatorBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.REPLICATOR_ENTITY, pos, state, VoltageTier.HV, 1_000_000);
    }

    public SingleFluidStorage uuTank() { return uuTank; }
    public Storage<FluidVariant> uuStorage() {
        return new FilteringStorage<>(uuTank) {
            @Override protected boolean canInsert(FluidVariant resource) {
                return Registries.FLUID.getId(resource.getFluid()).toString().equals("ic2port:uu_matter");
            }
        };
    }

    public int mode() { return mode; }
    public void setMode(int mode) { this.mode = Math.max(0, Math.min(2, mode)); markDirty(); }
    @Override protected int extraMetric() { return mode; }
    @Override protected int machineKind() { return 2; }
    @Override protected int selectedItemRawId() {
        String p = patternId();
        if (p.isEmpty()) return 0;
        Identifier id = Identifier.tryParse(p);
        if (id == null || !Registries.ITEM.containsId(id)) return 0;
        return Registries.ITEM.getRawId(Registries.ITEM.get(id));
    }

    @Override public void handleMachineAction(ServerPlayerEntity player, int actionId, int arg) {
        if (actionId == ACTION_SET_MODE) {
            setMode(arg >= 0 && arg <= 2 ? arg : (mode + 1) % 3);
        } else if ((actionId == ACTION_PREV_PATTERN || actionId == ACTION_NEXT_PATTERN) && world != null) {
            for (Direction dir : Direction.values()) {
                BlockPos adj = pos.offset(dir);
                if (!world.isChunkLoaded(adj)) continue;
                BlockEntity be = world.getBlockEntity(adj);
                if (be instanceof PatternStorageBlockEntity1201 ps) {
                    if (actionId == ACTION_PREV_PATTERN) ps.selectPrev();
                    else ps.selectNext();
                    break;
                }
            }
        }
    }

    private String patternId() {
        ItemStack pattern = inventory[PATTERN_SLOT];
        if (!pattern.isEmpty() && (pattern.isOf(ModItems1201.MEMORY_CRYSTAL)
                || pattern.isOf(ModItems1201.PATTERN_STORAGE))) {
            NbtCompound nbt = pattern.getNbt();
            if (nbt != null) {
                String value = nbt.getString("scanned");
                Identifier id = Identifier.tryParse(value);
                if (id != null && Registries.ITEM.containsId(id) && ReplicationRecipes.canReplicate(value)) {
                    return value;
                }
            }
        }
        if (world != null) {
            for (Direction dir : Direction.values()) {
                BlockPos adj = pos.offset(dir);
                if (!world.isChunkLoaded(adj)) continue;
                BlockEntity be = world.getBlockEntity(adj);
                if (be instanceof PatternStorageBlockEntity1201 ps) {
                    String value = ps.selectedPattern();
                    Identifier id = Identifier.tryParse(value);
                    if (id != null && Registries.ITEM.containsId(id) && ReplicationRecipes.canReplicate(value)) {
                        return value;
                    }
                }
            }
        }
        return "";
    }

    private void drainMatterSlot() {
        ItemStack matterStack = inventory[MATTER_SLOT];
        if (matterStack.isEmpty()) return;
        Fluid uuFluid = Registries.FLUID.get(new Identifier("ic2port:uu_matter"));
        if (uuFluid == Fluids.EMPTY) return;
        FluidVariant variant = FluidVariant.of(uuFluid);
        if (matterStack.isOf(ModItems1201.UU_MATTER)) {
            if (uuTank.getCapacity() - uuTank.getAmount() >= FluidConstants.BUCKET) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (uuTank.insert(variant, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        matterStack.decrement(1);
                    }
                }
            }
        } else if (matterStack.getItem() instanceof FluidCellItem1201) {
            FluidVariant cellFluid = FluidCellItem1201.fluid(matterStack);
            if (!cellFluid.isBlank() && cellFluid.isOf(uuFluid)
                    && uuTank.getCapacity() - uuTank.getAmount() >= FluidConstants.BUCKET) {
                boolean wasUniversal = matterStack.isOf(ModItems1201.byId("universal_fluid_cell"));
                ItemStack emptyCell = new ItemStack(ModItems1201.byId(
                        wasUniversal ? "universal_fluid_cell" : "empty_cell"));
                ItemStack out = inventory[OUTPUT_SLOT];
                boolean fitInOutput = out.isEmpty() || (ItemStack.canCombine(out, emptyCell)
                        && out.getCount() < out.getMaxCount());
                if (matterStack.getCount() > 1 && !fitInOutput) {
                    return;
                }
                try (Transaction tx = Transaction.openOuter()) {
                    if (uuTank.insert(variant, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        if (matterStack.getCount() > 1) {
                            matterStack.decrement(1);
                            if (out.isEmpty()) inventory[OUTPUT_SLOT] = emptyCell;
                            else out.increment(1);
                        } else {
                            inventory[MATTER_SLOT] = emptyCell;
                        }
                    }
                }
            }
        }
    }

    @Override protected boolean processTick() {
        drainMatterSlot();
        if (mode == MODE_STOP) {
            resetProgress();
            return false;
        }
        String id = patternId();
        if (id.isEmpty()) {
            activePatternId = "";
            resetProgress();
            return false;
        }
        if (!id.equals(activePatternId)) {
            activePatternId = id;
            resetProgress();
        }
        int costMb = ReplicationRecipes.getCost(id);
        long costDroplets = costMb * DROPLETS_PER_MB;
        long totalEnergy = ReplicationRecipes.getEnergyCost(id);
        long euPerTick = totalEnergy > 0 ? Math.max(64L, totalEnergy / Math.max(1, duration())) : 64L;
        Item item = Registries.ITEM.get(new Identifier(id));
        ItemStack output = inventory[OUTPUT_SLOT];
        if (item == Items.AIR || uuTank.getAmount() < costDroplets || (!output.isEmpty()
                && (!ItemStack.canCombine(output, new ItemStack(item)) || output.getCount() >= output.getMaxCount()))
                || energy.buffer().stored() < euPerTick) return false;
        energy.buffer().extract(euPerTick);
        if (++progress >= duration()) {
            try (Transaction tx = Transaction.openOuter()) {
                if (uuTank.extract(uuTank.getResource(), costDroplets, tx) == costDroplets) {
                    tx.commit();
                    if (output.isEmpty()) inventory[OUTPUT_SLOT] = new ItemStack(item);
                    else output.increment(1);
                    if (mode == MODE_SINGLE) mode = MODE_STOP;
                    if (world instanceof ServerWorld sw) {
                        Ic2Advancements1201.grantNearby(sw, pos, 24.0, "replicate_object");
                    }
                }
            }
            resetProgress();
        }
        return true;
    }

    public void addUuMatter(int amountMb) {
        if (amountMb <= 0) return;
        Fluid uuFluid = Registries.FLUID.get(new Identifier("ic2port:uu_matter"));
        if (uuFluid == Fluids.EMPTY) return;
        try (Transaction tx = Transaction.openOuter()) {
            uuTank.insert(FluidVariant.of(uuFluid), amountMb * DROPLETS_PER_MB, tx);
            tx.commit();
        }
        markDirty();
    }
    @Override protected int duration() { return 100 + ReplicationRecipes.getCost(patternId()) / 10; }
    @Override protected int matterStored() { return (int) (uuTank.getAmount() / DROPLETS_PER_MB); }
    @Override protected int outputSlot() { return OUTPUT_SLOT; }
    @Override protected String[] inventoryKeys() { return new String[]{"pattern", "output", "matterInput"}; }
    @Override public boolean isValid(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (slot == MATTER_SLOT) {
            if (stack.isOf(ModItems1201.UU_MATTER)) return true;
            if (stack.getItem() instanceof FluidCellItem1201) {
                FluidVariant fv = FluidCellItem1201.fluid(stack);
                return !fv.isBlank() && Registries.FLUID.getId(fv.getFluid()).toString().equals("ic2port:uu_matter");
            }
            return false;
        }
        return slot == PATTERN_SLOT && (stack.isOf(ModItems1201.MEMORY_CRYSTAL)
                || stack.isOf(ModItems1201.PATTERN_STORAGE)) && stack.getNbt() != null
                && ReplicationRecipes.canReplicate(stack.getNbt().getString("scanned"));
    }
    @Override public int[] getAvailableSlots(Direction side) {
        if (side == null) return new int[0];
        return side == Direction.DOWN ? new int[]{OUTPUT_SLOT, MATTER_SLOT} : new int[]{0, 1, 2};
    }

    @Override public boolean canExtract(int slot, ItemStack stack, Direction side) {
        return side != null && (slot == OUTPUT_SLOT || (slot == PATTERN_SLOT && side != Direction.DOWN)
                || (slot == MATTER_SLOT && (stack.isOf(ModItems1201.byId("empty_cell"))
                || (stack.isOf(ModItems1201.byId("universal_fluid_cell")) && FluidCellItem1201.fluid(stack).isBlank()))));
    }
    @Override protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putInt("mode", mode);
        if (!activePatternId.isEmpty()) nbt.putString("activePattern", activePatternId);
        NbtCompound tNbt = new NbtCompound();
        uuTank.writeNbt(tNbt);
        nbt.put("uuTank", tNbt);
    }
    @Override public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        mode = nbt.contains("mode") ? Math.max(0, Math.min(2, nbt.getInt("mode"))) : MODE_STOP;
        activePatternId = nbt.getString("activePattern");
        if (nbt.contains("uuTank")) {
            uuTank.readNbt(nbt.getCompound("uuTank"));
        } else if (nbt.contains("uuMatter")) {
            addUuMatter(Math.max(0, Math.min(16_000, nbt.getInt("uuMatter"))));
        }
    }
}
