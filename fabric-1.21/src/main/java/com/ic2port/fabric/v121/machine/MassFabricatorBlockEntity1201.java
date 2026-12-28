package com.ic2port.fabric.v121.machine;

import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.config.Ic2Config1201;
import com.ic2port.fabric.v121.item.FluidCellItem1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.fabric.v121.Ic2Advancements1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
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

    public MassFabricatorBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.MASS_FABRICATOR_ENTITY, pos, state, VoltageTier.EV, 1_000_000);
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
        Fluid uuFluid = Registries.FLUID.get(Identifier.of("ic2port:uu_matter"));
        if (uuFluid == Fluids.EMPTY || uuTank.getAmount() + DROPLETS_PER_MB > uuTank.getCapacity()) return false;
        if (energy.buffer().stored() <= 0) return false;
        if (amplifierRemaining == 0 && isValid(SCRAP_SLOT, inventory[SCRAP_SLOT])) {
            String id = Registries.ITEM.getId(inventory[SCRAP_SLOT].getItem()).getPath();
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
                    if (world instanceof ServerWorld sw) {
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
                if (out.isEmpty() || (ItemStack.areItemsAndComponentsEqual(out, cellIn) && out.getCount() < out.getMaxCount())) {
                    ItemStack moved = cellIn.copyWithCount(1);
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
                    || (ItemStack.areItemsAndComponentsEqual(out, filled) && out.getCount() < out.getMaxCount());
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
        if (cellIn.isOf(Items.BUCKET)) {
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

        if (!cellIn.isOf(ModItems1201.byId("empty_cell"))) return;
        ItemStack filled = FluidCellItem1201.filledCell(res);
        if (!out.isEmpty() && (!ItemStack.areItemsAndComponentsEqual(out, filled) || out.getCount() >= out.getMaxCount())) return;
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
            var spec = UpgradeCatalog.find(Registries.ITEM.getId(stack.getItem()).getPath());
            if (spec == null) continue;
            int count = stack.getCount();
            if (spec.type() == UpgradeCatalog.Type.TRANSFORMER) transformers += count;
            else if (spec.type() == UpgradeCatalog.Type.ENERGY_STORAGE) storage += count;
            else if (spec.type() == UpgradeCatalog.Type.REDSTONE_INVERTER) inverter = true;
            else if (spec.type() == UpgradeCatalog.Type.FLUID_EJECTOR) {
                ejectFluid = true;
                ejDir = com.ic2port.fabric.v121.item.UpgradeItem1201.configuredDirection(stack, ejDir);
            } else if (spec.type() == UpgradeCatalog.Type.ADVANCED_FLUID_EJECTOR) {
                ejectFluid = true;
                advEjectFluid = true;
                ejDir = com.ic2port.fabric.v121.item.UpgradeItem1201.configuredDirection(stack, ejDir);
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
            var spec = UpgradeCatalog.find(Registries.ITEM.getId(stack.getItem()).getPath());
            return spec != null && (spec.type() == UpgradeCatalog.Type.TRANSFORMER
                    || spec.type() == UpgradeCatalog.Type.ENERGY_STORAGE
                    || spec.type() == UpgradeCatalog.Type.REDSTONE_INVERTER
                    || spec.type() == UpgradeCatalog.Type.FLUID_EJECTOR
                    || spec.type() == UpgradeCatalog.Type.ADVANCED_FLUID_EJECTOR);
        }
        if (slot == CELL_INPUT_SLOT) {
            if (stack.isOf(ModItems1201.byId("empty_cell")) || stack.isOf(Items.BUCKET)) return true;
            if (FluidCellItem1201.isUniversalCell(stack)) {
                var fv = FluidCellItem1201.fluid(stack);
                if (fv.isBlank()) return true;
                return "ic2port:uu_matter".equals(Registries.FLUID.getId(fv.getFluid()).toString())
                        && FluidCellItem1201.amountMb(stack) < 1000;
            }
            return false;
        }
        if (slot != SCRAP_SLOT) return false;
        String id = Registries.ITEM.getId(stack.getItem()).getPath();
        return id.equals("scrap") || id.equals("scrap_box");
    }

    @Override public boolean canExtract(int slot, ItemStack stack, Direction side) {
        return side != null && slot == OUTPUT_SLOT
                && !(FluidCellItem1201.isUniversalCell(stack) && FluidCellItem1201.amountMb(stack) < 1000);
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
        nbt.putInt("nbtV", 2);
        nbt.putLong("invested", invested);
        nbt.putLong("amplifier", amplifierRemaining);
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
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        if (com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "nbtV") < 2) {
            ItemStack tmp = inventory[CELL_INPUT_SLOT];
            inventory[CELL_INPUT_SLOT] = inventory[OUTPUT_SLOT];
            inventory[OUTPUT_SLOT] = tmp;
        }
        applyUpgrades();
        energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "energy"))));
        invested = Math.max(0, com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "invested"));
        amplifierRemaining = Math.max(0, Math.min(45_000, com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "amplifier")));
        if (nbt.contains("uuTank")) {
            com.ic2port.fabric.v121.util.View121.readTank(uuTank, com.ic2port.fabric.v121.util.Nbt121.getCompound(nbt, "uuTank"), registryLookup);
            uuTank.amount = Math.max(0L, Math.min(uuTank.getCapacity(), uuTank.amount));
            if (uuTank.amount == 0L || uuTank.variant.isBlank()) {
                uuTank.amount = 0L;
                uuTank.variant = FluidVariant.blank();
            }
        }
        long costPerMb = Math.max(1L, Ic2Config1201.get().uuEnergyCost());
        progress = computeDisplayProgress(costPerMb);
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
