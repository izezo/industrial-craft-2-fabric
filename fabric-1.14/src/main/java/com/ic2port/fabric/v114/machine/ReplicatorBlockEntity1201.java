package com.ic2port.fabric.v114.machine;

import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.core.recipe.ProcessingMachineNode;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.item.FluidCellItem1201;
import com.ic2port.fabric.v114.network.Ic2Packets1201;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import com.ic2port.fabric.v114.fluid.compat.SingleFluidStorage;
import com.ic2port.fabric.v114.fluid.compat.Storage;
import com.ic2port.fabric.v114.fluid.compat.FilteringStorage;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.util.ItemScatterer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import com.ic2port.fabric.v114.Ic2Advancements1201;
import net.minecraft.server.world.ServerWorld;

/** Fluid UU-Matter Replicator: accepts ic2port:uu_matter fluid/cells/items & adjacent Pattern Storage. */
public final class ReplicatorBlockEntity1201 extends MatterMachineBlockEntity1201
        implements Ic2Packets1201.MachineActionHandler {
    public static final int PATTERN_SLOT = 0, OUTPUT_SLOT = 1, MATTER_SLOT = 2, UPGRADE_START = 3, SIZE = 7;
    public static final int MODE_STOP = 0, MODE_SINGLE = 1, MODE_REPEAT = 2;
    public static final int ACTION_SET_MODE = 1;
    public static final int ACTION_PREV_PATTERN = 2;
    public static final int ACTION_NEXT_PATTERN = 3;
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L;

    private final SingleFluidStorage uuTank = SingleFluidStorage.withFixedCapacity(
            FluidConstants.BUCKET * 16, this::markDirty);
    private int mode = MODE_STOP;
    private String activePatternId = "";
    private int overclockLevel;
    private boolean redstoneInverter;

    public ReplicatorBlockEntity1201() {
        super(ModBlocks1201.REPLICATOR_ENTITY, VoltageTier.EV, 2_000_000);
    }

    public SingleFluidStorage uuTank() { return uuTank; }
    public Storage<FluidVariant> uuStorage() {
        return new FilteringStorage<FluidVariant>(uuTank) {
            @Override protected boolean canInsert(FluidVariant resource) {
                return Reg119.FLUID.getId(resource.getFluid()).toString().equals("ic2port:uu_matter");
            }
            @Override protected boolean canExtract(FluidVariant resource) {
                return false;
            }
        };
    }

    public int mode() { return mode; }
    public void setMode(int mode) {
        this.mode = Math.max(0, Math.min(2, mode));
        if (this.mode == MODE_STOP) {
            resetProgress();
            activePatternId = "";
        }
        markDirty();
    }
    @Override protected int extraMetric() { return mode; }
    @Override protected int machineKind() { return 2; }
    @Override protected int selectedItemRawId() {
        String p = patternId();
        if (p.isEmpty()) return 0;
        Identifier id = Identifier.tryParse(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(p));
        if (id == null || !com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, id)) return 0;
        return Reg119.ITEM.getRawId(Reg119.ITEM.get(id));
    }

    @Override public void handleMachineAction(ServerPlayerEntity player, int actionId, int arg) {
        if (actionId == ACTION_SET_MODE) {
            setMode(arg >= 0 && arg <= 2 ? arg : (mode + 1) % 3);
        } else if ((actionId == ACTION_PREV_PATTERN || actionId == ACTION_NEXT_PATTERN) && world != null) {
            for (Direction dir : Direction.values()) {
                BlockPos adj = pos.offset(dir);
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj)) continue;
                BlockEntity be = world.getBlockEntity(adj);
                if (be instanceof PatternStorageBlockEntity1201 && ((PatternStorageBlockEntity1201) (be)).patternCount() > 0) { PatternStorageBlockEntity1201 ps = (PatternStorageBlockEntity1201) (be); 
                    if (actionId == ACTION_PREV_PATTERN) ps.selectPrev();
                    else ps.selectNext();
                    resetProgress();
                    break;
                }
            }
        }
    }

    private String resolvePatternIdOrNullIfUnloaded() {
        ItemStack pattern = inventory[PATTERN_SLOT];
        if (!pattern.isEmpty() && com.ic2port.fabric.v114.util.Misc116.isOf(pattern, ModItems1201.MEMORY_CRYSTAL)) {
            CompoundTag nbt = pattern.getTag();
            if (nbt != null) {
                String value = com.ic2port.fabric.v114.util.Misc116.toCoreItemId(nbt.getString("scanned"));
                Identifier id = Identifier.tryParse(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(value));
                if (id != null && com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, id) && ReplicationRecipes.canReplicate(value)) {
                    return value;
                }
            }
        }
        if (world != null) {
            boolean anyUnloaded = false;
            for (Direction dir : Direction.values()) {
                BlockPos adj = pos.offset(dir);
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj)) {
                    anyUnloaded = true;
                    continue;
                }
                BlockEntity be = world.getBlockEntity(adj);
                if (be instanceof PatternStorageBlockEntity1201) { PatternStorageBlockEntity1201 ps = (PatternStorageBlockEntity1201) (be); 
                    String value = com.ic2port.fabric.v114.util.Misc116.toCoreItemId(ps.selectedPattern());
                    Identifier id = Identifier.tryParse(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(value));
                    if (id != null && com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, id) && ReplicationRecipes.canReplicate(value)) {
                        return value;
                    }
                }
            }
            if (anyUnloaded) return null;
        }
        return "";
    }

    private String patternId() {
        String resolved = resolvePatternIdOrNullIfUnloaded();
        return resolved != null ? resolved : activePatternId;
    }

    private void drainMatterSlot() {
        ItemStack matterStack = inventory[MATTER_SLOT];
        if (matterStack.isEmpty()) return;
        Fluid uuFluid = Reg119.FLUID.get(new Identifier("ic2port:uu_matter"));
        if (uuFluid == Fluids.EMPTY) return;
        FluidVariant variant = FluidVariant.of(uuFluid);
        if (com.ic2port.fabric.v114.util.Misc116.isOf(matterStack, ModItems1201.UU_MATTER)) {
            if (uuTank.getCapacity() - uuTank.getAmount() >= FluidConstants.BUCKET) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (uuTank.insert(variant, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        matterStack.decrement(1);
                    }
                }
            }
        } else if (com.ic2port.fabric.v114.util.Misc116.isOf(matterStack, ModItems1201.byId("uu_matter_bucket"))) {
            if (matterStack.getCount() == 1 && uuTank.getCapacity() - uuTank.getAmount() >= FluidConstants.BUCKET) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (uuTank.insert(variant, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        inventory[MATTER_SLOT] = new ItemStack(Items.BUCKET);
                        markDirty();
                    }
                }
            }
        } else if (matterStack.getItem() instanceof FluidCellItem1201) {
            FluidVariant cellFluid = FluidCellItem1201.fluid(matterStack);
            if (cellFluid.isBlank() || !com.ic2port.fabric.v114.util.Misc116.isOf(cellFluid, uuFluid)) return;
            if (FluidCellItem1201.isUniversalCell(matterStack)) {
                int cellMb = FluidCellItem1201.amountMb(matterStack);
                long freeMb = (uuTank.getCapacity() - uuTank.getAmount()) / DROPLETS_PER_MB;
                int takeMb = (int) Math.min(cellMb, freeMb);
                if (takeMb <= 0) return;
                long takeDroplets = takeMb * DROPLETS_PER_MB;
                try (Transaction tx = Transaction.openOuter()) {
                    if (uuTank.insert(variant, takeDroplets, tx) == takeDroplets) {
                        tx.commit();
                        if (matterStack.getCount() == 1) {
                            FluidCellItem1201.setFluid(matterStack, variant, cellMb - takeMb);
                        } else {
                            matterStack.decrement(1);
                            ItemStack updated = new ItemStack(matterStack.getItem());
                            FluidCellItem1201.setFluid(updated, variant, cellMb - takeMb);
                            if (world != null) ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, updated);
                        }
                        markDirty();
                    }
                }
            } else if (uuTank.getCapacity() - uuTank.getAmount() >= FluidConstants.BUCKET) {
                ItemStack emptyCell = new ItemStack(ModItems1201.byId("empty_cell"));
                try (Transaction tx = Transaction.openOuter()) {
                    if (uuTank.insert(variant, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        if (matterStack.getCount() == 1) {
                            inventory[MATTER_SLOT] = emptyCell;
                        } else {
                            matterStack.decrement(1);
                            if (world != null) ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, emptyCell);
                        }
                        markDirty();
                    }
                }
            }
        }
    }

    private void applyUpgrades() {
        int oc = 0, transformers = 0, storage = 0;
        boolean inverter = false;
        for (int slot = UPGRADE_START; slot < SIZE; slot++) {
            ItemStack st = inventory[slot];
            if (st.isEmpty()) continue;
            com.ic2port.core.machine.UpgradeCatalog.UpgradeSpec spec = UpgradeCatalog.find(Reg119.ITEM.getId(st.getItem()).getPath());
            if (spec == null) continue;
            if (spec.type() == UpgradeCatalog.Type.OVERCLOCKER) oc += st.getCount();
            else if (spec.type() == UpgradeCatalog.Type.TRANSFORMER) transformers += st.getCount();
            else if (spec.type() == UpgradeCatalog.Type.ENERGY_STORAGE) storage += st.getCount();
            else if (spec.type() == UpgradeCatalog.Type.REDSTONE_INVERTER) inverter = true;
        }
        int nextOc = Math.min(16, oc);
        if (nextOc != overclockLevel && progress > 0 && !activePatternId.isEmpty()) {
            int baseDur = baseDuration(activePatternId);
            int oldDur = ProcessingMachineNode.effectiveDuration(baseDur, overclockLevel);
            int newDur = ProcessingMachineNode.effectiveDuration(baseDur, nextOc);
            progress = Math.max(0, Math.min(newDur - 1, (int) ((long) progress * newDur / oldDur)));
        }
        overclockLevel = nextOc;
        energy.setTierBonus(Math.min(4, transformers));
        energy.setCapacityBonus(Math.min(64L, storage) * 10_000L);
        redstoneInverter = inverter;
    }

    @Override protected boolean processTick() {
        applyUpgrades();
        drainMatterSlot();
        if (world != null && redstoneInverter && world.isReceivingRedstonePower(pos)) return false;
        if (mode == MODE_STOP) {
            return false;
        }
        String id = resolvePatternIdOrNullIfUnloaded();
        if (id == null) {
            return false;
        }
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
        int effDur = duration();
        int baseDur = baseDuration(id);
        long baseEuPerTick = totalEnergy > 0 ? Math.min(512L, Math.max(64L, (totalEnergy + baseDur - 1) / baseDur)) : 64L;
        long euPerTick = ProcessingMachineNode.scaledCost(baseEuPerTick, overclockLevel);
        Item item = Reg119.ITEM.get(new Identifier(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(id)));
        ItemStack output = inventory[OUTPUT_SLOT];
        if (item == Items.AIR || uuTank.getAmount() < costDroplets || (!output.isEmpty()
                && (!com.ic2port.fabric.v114.util.Misc116.canCombine(output, new ItemStack(item)) || output.getCount() >= output.getMaxCount()))
                || energy.buffer().stored() < euPerTick) return false;
        energy.buffer().extract(euPerTick);
        if (++progress >= effDur) {
            try (Transaction tx = Transaction.openOuter()) {
                if (uuTank.extract(uuTank.getResource(), costDroplets, tx) == costDroplets) {
                    tx.commit();
                    if (output.isEmpty()) inventory[OUTPUT_SLOT] = new ItemStack(item);
                    else output.increment(1);
                    if (mode == MODE_SINGLE) mode = MODE_STOP;
                    if (world instanceof ServerWorld) { ServerWorld sw = (ServerWorld) (world); 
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
        Fluid uuFluid = Reg119.FLUID.get(new Identifier("ic2port:uu_matter"));
        if (uuFluid == Fluids.EMPTY) return;
        try (Transaction tx = Transaction.openOuter()) {
            uuTank.insert(FluidVariant.of(uuFluid), amountMb * DROPLETS_PER_MB, tx);
            tx.commit();
        }
        markDirty();
    }
    private static int baseDuration(String patternId) {
        return Math.max(100 + ReplicationRecipes.getCost(patternId) / 10,
                (int) Math.ceil(ReplicationRecipes.getEnergyCost(patternId) / 512.0));
    }

    @Override protected int duration() {
        return ProcessingMachineNode.effectiveDuration(baseDuration(patternId()), overclockLevel);
    }
    @Override protected int matterStored() { return (int) (uuTank.getAmount() / DROPLETS_PER_MB); }
    @Override protected int outputSlot() { return OUTPUT_SLOT; }
    @Override protected String[] inventoryKeys() { return new String[]{"pattern", "output", "matterInput", "up0", "up1", "up2", "up3"}; }
    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (slot >= UPGRADE_START && slot < SIZE) {
            com.ic2port.core.machine.UpgradeCatalog.UpgradeSpec spec = UpgradeCatalog.find(Reg119.ITEM.getId(stack.getItem()).getPath());
            return spec != null && (spec.type() == UpgradeCatalog.Type.OVERCLOCKER
                    || spec.type() == UpgradeCatalog.Type.TRANSFORMER
                    || spec.type() == UpgradeCatalog.Type.ENERGY_STORAGE
                    || spec.type() == UpgradeCatalog.Type.REDSTONE_INVERTER);
        }
        if (slot == MATTER_SLOT) {
            if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.UU_MATTER) || com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("uu_matter_bucket"))) return true;
            if (stack.getItem() instanceof FluidCellItem1201) {
                FluidVariant fv = FluidCellItem1201.fluid(stack);
                return !fv.isBlank() && Reg119.FLUID.getId(fv.getFluid()).toString().equals("ic2port:uu_matter");
            }
            return false;
        }
        return slot == PATTERN_SLOT && com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.MEMORY_CRYSTAL) && stack.getTag() != null
                && ReplicationRecipes.canReplicate(com.ic2port.fabric.v114.util.Misc116.toCoreItemId(stack.getTag().getString("scanned")));
    }
    @Override public int[] getInvAvailableSlots(Direction side) {
        if (side == null) return new int[0];
        return side == Direction.DOWN ? new int[]{OUTPUT_SLOT, MATTER_SLOT} : new int[]{0, 1, 2};
    }

    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction side) {
        return side != null && (slot == OUTPUT_SLOT
                || (slot == MATTER_SLOT && (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.BUCKET)
                || com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("empty_cell"))
                || (FluidCellItem1201.isUniversalCell(stack) && FluidCellItem1201.fluid(stack).isBlank()))));
    }
    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        nbt.putInt("mode", mode);
        if (!activePatternId.isEmpty()) nbt.putString("activePattern", activePatternId);
        CompoundTag tNbt = new CompoundTag();
        uuTank.toTag(tNbt);
        nbt.put("uuTank", tNbt);
    
        return nbt;
    }
    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        applyUpgrades();
        energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), nbt.getLong("energy"))));
        mode = nbt.contains("mode") ? Math.max(0, Math.min(2, nbt.getInt("mode"))) : MODE_STOP;
        activePatternId = nbt.getString("activePattern");
        if (nbt.contains("uuTank")) {
            uuTank.readNbt(nbt.getCompound("uuTank"));
            uuTank.amount = Math.max(0L, Math.min(uuTank.getCapacity(), uuTank.amount));
            if (uuTank.amount == 0L || uuTank.variant.isBlank()) {
                uuTank.amount = 0L;
                uuTank.variant = FluidVariant.blank();
            }
        } else if (nbt.contains("uuMatter")) {
            addUuMatter(Math.max(0, Math.min(16_000, nbt.getInt("uuMatter"))));
        }
    }
}
