package com.ic2port.fabric.v121.machine;

import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.core.recipe.ProcessingMachineNode;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.item.FluidCellItem1201;
import com.ic2port.fabric.v121.network.Ic2Packets1201;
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
import net.minecraft.util.ItemScatterer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import com.ic2port.fabric.v121.Ic2Advancements1201;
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

    public ReplicatorBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.REPLICATOR_ENTITY, pos, state, VoltageTier.EV, 2_000_000);
    }

    public SingleFluidStorage uuTank() { return uuTank; }
    public Storage<FluidVariant> uuStorage() {
        return new FilteringStorage<>(uuTank) {
            @Override protected boolean canInsert(FluidVariant resource) {
                return Registries.FLUID.getId(resource.getFluid()).toString().equals("ic2port:uu_matter");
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
                if (be instanceof PatternStorageBlockEntity1201 ps && ps.patternCount() > 0) {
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
        if (!pattern.isEmpty() && pattern.isOf(ModItems1201.MEMORY_CRYSTAL)) {
            NbtCompound nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(pattern);
            if (nbt != null) {
                String value = com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "scanned");
                Identifier id = Identifier.tryParse(value);
                if (id != null && Registries.ITEM.containsId(id) && com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.canReplicate(value)) {
                    return value;
                }
            }
        }
        if (world != null) {
            boolean anyUnloaded = false;
            for (Direction dir : Direction.values()) {
                BlockPos adj = pos.offset(dir);
                if (!world.isChunkLoaded(adj)) {
                    anyUnloaded = true;
                    continue;
                }
                BlockEntity be = world.getBlockEntity(adj);
                if (be instanceof PatternStorageBlockEntity1201 ps) {
                    String value = ps.selectedPattern();
                    Identifier id = Identifier.tryParse(value);
                    if (id != null && Registries.ITEM.containsId(id) && com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.canReplicate(value)) {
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
        Fluid uuFluid = Registries.FLUID.get(Identifier.of("ic2port:uu_matter"));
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
        } else if (matterStack.isOf(ModItems1201.byId("uu_matter_bucket"))) {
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
            if (cellFluid.isBlank() || !cellFluid.isOf(uuFluid)) return;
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
            var spec = UpgradeCatalog.find(Registries.ITEM.getId(st.getItem()).getPath());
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
        int costMb = com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.getReplicationCost(id);
        long costDroplets = costMb * DROPLETS_PER_MB;
        long totalEnergy = com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.getReplicationEnergyCost(id);
        int effDur = duration();
        int baseDur = baseDuration(id);
        long baseEuPerTick = totalEnergy > 0 ? Math.min(512L, Math.max(64L, (totalEnergy + baseDur - 1) / baseDur)) : 64L;
        long euPerTick = ProcessingMachineNode.scaledCost(baseEuPerTick, overclockLevel);
        Item item = Registries.ITEM.get(Identifier.of(id));
        ItemStack output = inventory[OUTPUT_SLOT];
        if (item == Items.AIR || uuTank.getAmount() < costDroplets || (!output.isEmpty()
                && (!ItemStack.areItemsAndComponentsEqual(output, new ItemStack(item)) || output.getCount() >= output.getMaxCount()))
                || energy.buffer().stored() < euPerTick) return false;
        energy.buffer().extract(euPerTick);
        if (++progress >= effDur) {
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
        Fluid uuFluid = Registries.FLUID.get(Identifier.of("ic2port:uu_matter"));
        if (uuFluid == Fluids.EMPTY) return;
        try (Transaction tx = Transaction.openOuter()) {
            uuTank.insert(FluidVariant.of(uuFluid), amountMb * DROPLETS_PER_MB, tx);
            tx.commit();
        }
        markDirty();
    }
    private static int baseDuration(String patternId) {
        return Math.max(100 + com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.getReplicationCost(patternId) / 10,
                (int) Math.ceil(com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.getReplicationEnergyCost(patternId) / 512.0));
    }

    @Override protected int duration() {
        return ProcessingMachineNode.effectiveDuration(baseDuration(patternId()), overclockLevel);
    }
    @Override protected int matterStored() { return (int) (uuTank.getAmount() / DROPLETS_PER_MB); }
    @Override protected int outputSlot() { return OUTPUT_SLOT; }
    @Override protected String[] inventoryKeys() { return new String[]{"pattern", "output", "matterInput", "up0", "up1", "up2", "up3"}; }
    @Override public boolean isValid(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (slot >= UPGRADE_START && slot < SIZE) {
            var spec = UpgradeCatalog.find(Registries.ITEM.getId(stack.getItem()).getPath());
            return spec != null && (spec.type() == UpgradeCatalog.Type.OVERCLOCKER
                    || spec.type() == UpgradeCatalog.Type.TRANSFORMER
                    || spec.type() == UpgradeCatalog.Type.ENERGY_STORAGE
                    || spec.type() == UpgradeCatalog.Type.REDSTONE_INVERTER);
        }
        if (slot == MATTER_SLOT) {
            if (stack.isOf(ModItems1201.UU_MATTER) || stack.isOf(ModItems1201.byId("uu_matter_bucket"))) return true;
            if (stack.getItem() instanceof FluidCellItem1201) {
                FluidVariant fv = FluidCellItem1201.fluid(stack);
                return !fv.isBlank() && Registries.FLUID.getId(fv.getFluid()).toString().equals("ic2port:uu_matter");
            }
            return false;
        }
        return slot == PATTERN_SLOT && stack.isOf(ModItems1201.MEMORY_CRYSTAL) && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null
                && com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.canReplicate(com.ic2port.fabric.v121.util.Nbt121.getString(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "scanned"));
    }
    @Override public int[] getAvailableSlots(Direction side) {
        if (side == null) return new int[0];
        return side == Direction.DOWN ? new int[]{OUTPUT_SLOT, MATTER_SLOT} : new int[]{0, 1, 2};
    }

    @Override public boolean canExtract(int slot, ItemStack stack, Direction side) {
        return side != null && (slot == OUTPUT_SLOT
                || (slot == MATTER_SLOT && (stack.isOf(Items.BUCKET)
                || stack.isOf(ModItems1201.byId("empty_cell"))
                || (FluidCellItem1201.isUniversalCell(stack) && FluidCellItem1201.fluid(stack).isBlank()))));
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
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {nbt.putInt("mode", mode);
        if (!activePatternId.isEmpty()) nbt.putString("activePattern", activePatternId);
        NbtCompound tNbt = new NbtCompound();
        com.ic2port.fabric.v121.util.View121.writeTank(uuTank, tNbt, registryLookup);
        nbt.put("uuTank", tNbt);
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
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {applyUpgrades();
        energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "energy"))));
        mode = nbt.contains("mode") ? Math.max(0, Math.min(2, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "mode"))) : MODE_STOP;
        activePatternId = com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "activePattern");
        if (nbt.contains("uuTank")) {
            com.ic2port.fabric.v121.util.View121.readTank(uuTank, com.ic2port.fabric.v121.util.Nbt121.getCompound(nbt, "uuTank"), registryLookup);
            uuTank.amount = Math.max(0L, Math.min(uuTank.getCapacity(), uuTank.amount));
            if (uuTank.amount == 0L || uuTank.variant.isBlank()) {
                uuTank.amount = 0L;
                uuTank.variant = FluidVariant.blank();
            }
        } else if (nbt.contains("uuMatter")) {
            addUuMatter(Math.max(0, Math.min(16_000, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "uuMatter"))));
        }
    }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
        if (world != null && !world.isClient && !oldState.isOf(world.getBlockState(pos).getBlock())) {
            net.minecraft.util.ItemScatterer.spawn(world, pos, this); clear();
        }
        super.onBlockReplaced(pos, oldState);
    }*/
    //? }
}
