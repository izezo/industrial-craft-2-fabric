package com.ic2port.fabric.v116.machine;

import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v116.ModBlocks1201;
import com.ic2port.fabric.v116.ModItems1201;
import com.ic2port.fabric.v116.config.Ic2Config1201;
import com.ic2port.fabric.v116.item.FluidCellItem1201;
import com.ic2port.fabric.v116.fluid.compat.FluidConstants;
import com.ic2port.fabric.v116.fluid.compat.FluidVariant;
import com.ic2port.fabric.v116.fluid.compat.SingleFluidStorage;
import com.ic2port.fabric.v116.fluid.compat.Storage;
import com.ic2port.fabric.v116.fluid.compat.FilteringStorage;
import com.ic2port.fabric.v116.fluid.compat.Transaction;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import com.ic2port.fabric.v116.util.Reg119;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.fabric.v116.Ic2Advancements1201;
import com.ic2port.fabric.v116.fluid.compat.FluidStorage;
import com.ic2port.fabric.v116.fluid.compat.StorageUtil;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Direction;

/** Fluid UU-Matter generator: converts EU (+ scrap amplifier) into liquid ic2port:uu_matter. */
public final class MassFabricatorBlockEntity1201 extends MatterMachineBlockEntity1201 {
    public static final int SCRAP_SLOT = 0, CELL_INPUT_SLOT = 1, OUTPUT_SLOT = 2;
    public static final int UPGRADE_START = 3, UPGRADE_SLOTS = 4, SIZE = 7;
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L;
    private final SingleFluidStorage uuTank = SingleFluidStorage.withFixedCapacity(
            FluidConstants.BUCKET * 8, this::markDirty);
    private long invested;
    private long amplifierRemaining;
    private boolean redstoneInverter;
    private boolean fluidEjector;
    private Direction fluidEjectDir;
    private int fluidEjectorRange = 1;

    public MassFabricatorBlockEntity1201() {
        super(ModBlocks1201.MASS_FABRICATOR_ENTITY, VoltageTier.EV, 1_000_000);
    }

    public SingleFluidStorage uuTank() { return uuTank; }
    public Storage<FluidVariant> uuStorage() { return FilteringStorage.extractOnlyOf(uuTank); }
    @Override protected int extraMetric() { return (int) Math.min(Integer.MAX_VALUE, amplifierRemaining); }
    @Override protected int machineKind() { return 0; }

    @Override protected boolean processTick() {
        applyUpgrades();
        fillCellFromTank();
        if (fluidEjector) pushUuFluid();
        if (world != null && redstoneInverter != world.isReceivingRedstonePower(pos)) return false;
        Fluid uuFluid = Reg119.FLUID.get(new Identifier("ic2port:uu_matter"));
        if (uuFluid == Fluids.EMPTY || uuTank.getAmount() + DROPLETS_PER_MB > uuTank.getCapacity()) return false;
        if (energy.buffer().stored() <= 0) return false;
        if (amplifierRemaining == 0 && isValid(SCRAP_SLOT, inventory[SCRAP_SLOT])) {
            String id = Reg119.ITEM.getId(inventory[SCRAP_SLOT].getItem()).getPath();
            amplifierRemaining = "scrap_box".equals(id) ? 45_000 : 5_000;
            inventory[SCRAP_SLOT].decrement(1);
        }
        long costPerMb = Math.max(1000L, Ic2Config1201.get().uuEnergyCost());
        long multiplier = amplifierRemaining > 0 ? 6 : 1;
        long amount = Math.min(energy.packetLimit(), energy.buffer().stored());
        if (amplifierRemaining > 0) amount = Math.min(amount, amplifierRemaining);
        long spent = energy.buffer().extract(amount);
        invested += spent * multiplier;
        if (amplifierRemaining > 0) amplifierRemaining = Math.max(0, amplifierRemaining - spent);
        if (invested >= costPerMb) {
            long mb = invested / costPerMb;
            FluidVariant variant = FluidVariant.of(uuFluid);
            try (Transaction tx = Transaction.openOuter()) {
                long inserted = uuTank.insert(variant, mb * DROPLETS_PER_MB, tx);
                long insertedMb = inserted / DROPLETS_PER_MB;
                if (insertedMb > 0) {
                    tx.commit();
                    invested -= insertedMb * costPerMb;
                    if (world instanceof ServerWorld) { ServerWorld sw = (ServerWorld) (world); 
                        Ic2Advancements1201.grantNearby(sw, pos, 16.0, "acquire_matter");
                    }
                }
            }
        }
        fillCellFromTank();
        if (fluidEjector) pushUuFluid();
        progress = computeDisplayProgress(costPerMb);
        return spent > 0;
    }

    private void pushUuFluid() {
        if (world == null || uuTank.getAmount() <= 0) return;
        Direction[] dirs = fluidEjectDir != null ? new Direction[]{fluidEjectDir} : Direction.values();
        for (Direction dir : dirs) {
            for (int dist = 1; dist <= fluidEjectorRange; dist++) {
                BlockPos adj = pos.offset(dir, dist);
                if (!world.isChunkLoaded(adj)) continue;
                Storage<FluidVariant> target = FluidStorage.SIDED.find(world, adj, dir.getOpposite());
                if (target == null) continue;
                StorageUtil.move(uuTank, target, fv -> true, FluidConstants.BUCKET, null);
                if (uuTank.getAmount() <= 0) return;
            }
        }
    }

    private int computeDisplayProgress(long costPerMb) {
        long cycleCost = Math.max(1L, costPerMb);
        return (int) Math.min(10_000L, (invested * 10_000L) / cycleCost);
    }

    private void fillCellFromTank() {
        if (uuTank.isResourceBlank()) return;
        FluidVariant res = uuTank.getResource();
        long availMb = uuTank.getAmount() / DROPLETS_PER_MB;
        if (availMb <= 0) return;

        // 1. Top up a partially filled universal cell already sitting in OUTPUT_SLOT
        ItemStack out = inventory[OUTPUT_SLOT];
        if (!out.isEmpty() && out.getCount() == 1 && FluidCellItem1201.isUniversalCell(out)
                && res.equals(FluidCellItem1201.fluid(out))) {
            int curMb = FluidCellItem1201.amountMb(out);
            int roomMb = 1000 - curMb;
            if (roomMb > 0) {
                int takeMb = (int) Math.min(roomMb, availMb);
                long takeDroplets = takeMb * DROPLETS_PER_MB;
                try (Transaction tx = Transaction.openOuter()) {
                    if (uuTank.extract(res, takeDroplets, tx) == takeDroplets) {
                        tx.commit();
                        FluidCellItem1201.setFluid(out, res, curMb + takeMb);
                        markDirty();
                        availMb -= takeMb;
                    }
                }
            }
        }

        // 2. Process CELL_INPUT_SLOT (partial universal cell, empty_cell, or vanilla bucket)
        ItemStack cellIn = inventory[CELL_INPUT_SLOT];
        if (cellIn.isEmpty() || availMb <= 0) return;
        out = inventory[OUTPUT_SLOT];

        if (FluidCellItem1201.isUniversalCell(cellIn)) {
            FluidVariant cellFluid = FluidCellItem1201.fluid(cellIn);
            if (!cellFluid.isBlank() && !res.equals(cellFluid)) return;
            int curMb = cellFluid.isBlank() ? 0 : FluidCellItem1201.amountMb(cellIn);
            int roomMb = 1000 - curMb;
            if (roomMb <= 0) {
                if (out.isEmpty() || (com.ic2port.fabric.v116.util.Misc116.canCombine(out, cellIn) && out.getCount() < out.getMaxCount())) {
                    ItemStack moved = com.ic2port.fabric.v116.util.Misc119.copyWithCount(cellIn, 1);
                    cellIn.decrement(1);
                    if (cellIn.isEmpty()) inventory[CELL_INPUT_SLOT] = ItemStack.EMPTY;
                    if (out.isEmpty()) inventory[OUTPUT_SLOT] = moved;
                    else out.increment(1);
                    markDirty();
                }
                return;
            }
            int takeMb = (int) Math.min(roomMb, availMb);
            long takeDroplets = takeMb * DROPLETS_PER_MB;
            ItemStack filled = new ItemStack(cellIn.getItem());
            FluidCellItem1201.setFluid(filled, res, curMb + takeMb);
            boolean outCanAccept = out.isEmpty()
                    || (com.ic2port.fabric.v116.util.Misc116.canCombine(out, filled) && out.getCount() < out.getMaxCount());
            if (outCanAccept) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (uuTank.extract(res, takeDroplets, tx) == takeDroplets) {
                        tx.commit();
                        cellIn.decrement(1);
                        if (cellIn.isEmpty()) inventory[CELL_INPUT_SLOT] = ItemStack.EMPTY;
                        if (out.isEmpty()) inventory[OUTPUT_SLOT] = filled;
                        else out.increment(1);
                        markDirty();
                    }
                }
            } else if (cellIn.getCount() == 1) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (uuTank.extract(res, takeDroplets, tx) == takeDroplets) {
                        tx.commit();
                        FluidCellItem1201.setFluid(cellIn, res, curMb + takeMb);
                        markDirty();
                    }
                }
            }
            return;
        }

        if (availMb < 1000) return;
        if (com.ic2port.fabric.v116.util.Misc116.isOf(cellIn, Items.BUCKET)) {
            Item uuBucket = ModItems1201.byId("uu_matter_bucket");
            if (uuBucket == null || !out.isEmpty()) return;
            try (Transaction tx = Transaction.openOuter()) {
                if (uuTank.extract(res, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                    tx.commit();
                    cellIn.decrement(1);
                    if (cellIn.isEmpty()) inventory[CELL_INPUT_SLOT] = ItemStack.EMPTY;
                    inventory[OUTPUT_SLOT] = new ItemStack(uuBucket);
                    markDirty();
                }
            }
            return;
        }

        if (!com.ic2port.fabric.v116.util.Misc116.isOf(cellIn, ModItems1201.byId("empty_cell"))) return;
        ItemStack filled = FluidCellItem1201.filledCell(res);
        if (!out.isEmpty() && (!com.ic2port.fabric.v116.util.Misc116.canCombine(out, filled) || out.getCount() >= out.getMaxCount())) return;
        try (Transaction tx = Transaction.openOuter()) {
            if (uuTank.extract(res, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                tx.commit();
                cellIn.decrement(1);
                if (cellIn.isEmpty()) inventory[CELL_INPUT_SLOT] = ItemStack.EMPTY;
                if (out.isEmpty()) inventory[OUTPUT_SLOT] = filled;
                else out.increment(1);
                markDirty();
            }
        }
    }

    private void applyUpgrades() {
        int transformers = 0;
        int storage = 0;
        boolean inverter = false;
        boolean ejectFluid = false;
        boolean advEjectFluid = false;
        Direction ejDir = null;
        for (int slot = UPGRADE_START; slot < SIZE; slot++) {
            ItemStack stack = inventory[slot];
            if (stack.isEmpty()) continue;
            com.ic2port.core.machine.UpgradeCatalog.UpgradeSpec spec = UpgradeCatalog.find(Reg119.ITEM.getId(stack.getItem()).getPath());
            if (spec == null) continue;
            int count = stack.getCount();
            if (spec.type() == UpgradeCatalog.Type.TRANSFORMER) transformers += count;
            else if (spec.type() == UpgradeCatalog.Type.ENERGY_STORAGE) storage += count;
            else if (spec.type() == UpgradeCatalog.Type.REDSTONE_INVERTER) inverter = true;
            else if (spec.type() == UpgradeCatalog.Type.FLUID_EJECTOR) {
                ejectFluid = true;
                ejDir = com.ic2port.fabric.v116.item.UpgradeItem1201.configuredDirection(stack, ejDir);
            } else if (spec.type() == UpgradeCatalog.Type.ADVANCED_FLUID_EJECTOR) {
                ejectFluid = true;
                advEjectFluid = true;
                ejDir = com.ic2port.fabric.v116.item.UpgradeItem1201.configuredDirection(stack, ejDir);
            }
        }
        energy.setTierBonus(Math.min(4, transformers));
        energy.setCapacityBonus(Math.min(64L, storage) * 10_000L);
        redstoneInverter = inverter;
        fluidEjector = ejectFluid;
        fluidEjectorRange = advEjectFluid ? 2 : 1;
        fluidEjectDir = ejDir;
    }

    @Override protected int duration() { return 10_000; }
    @Override protected int matterStored() { return (int) (uuTank.getAmount() / DROPLETS_PER_MB); }
    @Override protected int outputSlot() { return OUTPUT_SLOT; }
    @Override protected String[] inventoryKeys() {
        return new String[]{"scrap", "cellInput", "output", "up0", "up1", "up2", "up3"};
    }
    @Override public boolean isValid(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (slot >= UPGRADE_START && slot < SIZE) {
            com.ic2port.core.machine.UpgradeCatalog.UpgradeSpec spec = UpgradeCatalog.find(Reg119.ITEM.getId(stack.getItem()).getPath());
            return spec != null && (spec.type() == UpgradeCatalog.Type.TRANSFORMER
                    || spec.type() == UpgradeCatalog.Type.ENERGY_STORAGE
                    || spec.type() == UpgradeCatalog.Type.REDSTONE_INVERTER
                    || spec.type() == UpgradeCatalog.Type.FLUID_EJECTOR
                    || spec.type() == UpgradeCatalog.Type.ADVANCED_FLUID_EJECTOR);
        }
        if (slot == CELL_INPUT_SLOT) {
            if (com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("empty_cell")) || com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.BUCKET)) return true;
            if (FluidCellItem1201.isUniversalCell(stack)) {
                com.ic2port.fabric.v116.fluid.compat.FluidVariant fv = FluidCellItem1201.fluid(stack);
                if (fv.isBlank()) return true;
                return "ic2port:uu_matter".equals(Reg119.FLUID.getId(fv.getFluid()).toString())
                        && FluidCellItem1201.amountMb(stack) < 1000;
            }
            return false;
        }
        if (slot != SCRAP_SLOT) return false;
        String id = Reg119.ITEM.getId(stack.getItem()).getPath();
        return id.equals("scrap") || id.equals("scrap_box");
    }

    @Override public boolean canExtract(int slot, ItemStack stack, Direction side) {
        return side != null && slot == OUTPUT_SLOT
                && !(FluidCellItem1201.isUniversalCell(stack) && FluidCellItem1201.amountMb(stack) < 1000);
    }
    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putInt("nbtV", 2);
        nbt.putLong("invested", invested);
        nbt.putLong("amplifier", amplifierRemaining);
        NbtCompound tNbt = new NbtCompound();
        uuTank.writeNbt(tNbt);
        nbt.put("uuTank", tNbt);
    
        return nbt;
    }
    @Override public void fromTag(net.minecraft.block.BlockState state, NbtCompound nbt) {
        super.fromTag(state, nbt);
        if (!nbt.contains("nbtV") || nbt.getInt("nbtV") < 2) {
            ItemStack tmp = inventory[CELL_INPUT_SLOT];
            inventory[CELL_INPUT_SLOT] = inventory[OUTPUT_SLOT];
            inventory[OUTPUT_SLOT] = tmp;
        }
        applyUpgrades();
        energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), nbt.getLong("energy"))));
        invested = Math.max(0, nbt.getLong("invested"));
        amplifierRemaining = Math.max(0, Math.min(45_000, nbt.getLong("amplifier")));
        if (nbt.contains("uuTank")) {
            uuTank.readNbt(nbt.getCompound("uuTank"));
            uuTank.amount = Math.max(0L, Math.min(uuTank.getCapacity(), uuTank.amount));
            if (uuTank.amount == 0L || uuTank.variant.isBlank()) {
                uuTank.amount = 0L;
                uuTank.variant = FluidVariant.blank();
            }
        }
        long costPerMb = Math.max(1L, Ic2Config1201.get().uuEnergyCost());
        progress = computeDisplayProgress(costPerMb);
    }
}
