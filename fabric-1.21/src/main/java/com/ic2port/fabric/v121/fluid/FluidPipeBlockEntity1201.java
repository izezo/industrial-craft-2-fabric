package com.ic2port.fabric.v121.fluid;

import com.ic2port.fabric.v121.ModBlocks1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import java.util.Iterator;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;

/** Transfer-API Fluid Pipe: pulls from upstream tanks/pumps and pushes/equalizes downstream without oscillation. */
public final class FluidPipeBlockEntity1201 extends BlockEntity {
    private static final long PIPE_HYSTERESIS = FluidConstants.BUCKET / 1000L;

    public final SingleFluidStorage buffer = SingleFluidStorage.withFixedCapacity(FluidConstants.BUCKET * 32, this::markDirty);
    private final int[] pushCooldown = new int[6];
    private final int[] externalInputCooldown = new int[6];
    private final String[] pumpCovers = new String[6];
    private String installedPipeId = "";
    private int pipeRateMb = 250;
    private int recentPipeInputMask;
    private int receivedFromPipeTicks;

    public FluidPipeBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.FLUID_PIPE_ENTITY, pos, state);
    }

    public int pipeRateMb() { return pipeRateMb; }
    public String installedPipeId() { return installedPipeId; }
    public String pumpCover(Direction side) { return side == null ? null : pumpCovers[side.ordinal()]; }

    public Storage<FluidVariant> sideStorage(Direction side) {
        if (side == null) return buffer;
        return new Storage<FluidVariant>() {
            @Override public boolean supportsInsertion() { return buffer.supportsInsertion(); }
            @Override public boolean supportsExtraction() { return buffer.supportsExtraction(); }
            @Override public long getVersion() { return buffer.getVersion(); }
            @Override public Iterator<StorageView<FluidVariant>> iterator() { return buffer.iterator(); }

            @Override public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
                long inserted = buffer.insert(resource, maxAmount, transaction);
                if (inserted > 0L) {
                    transaction.addOuterCloseCallback(result -> {
                        if (result.wasCommitted()) {
                            recentPipeInputMask |= (1 << side.ordinal());
                            externalInputCooldown[side.ordinal()] = 10;
                            receivedFromPipeTicks = Math.max(receivedFromPipeTicks, 4);
                        }
                    });
                }
                return inserted;
            }

            @Override public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
                return buffer.extract(resource, maxAmount, transaction);
            }
        };
    }

    public static int rateForPipeItem(String itemPath) {
        return switch (itemPath) {
            case "bronze_pipe_tiny" -> 100;
            case "bronze_pipe_small" -> 250;
            case "bronze_pipe_medium" -> 1000;
            case "bronze_pipe_large" -> 2000;
            case "steel_pipe_tiny" -> 400;
            case "steel_pipe_small" -> 800;
            case "steel_pipe_medium" -> 2000;
            case "steel_pipe_large" -> 4000;
            default -> 0;
        };
    }

    public static int rateForPumpCover(String tier) {
        if (tier == null) return 0;
        return switch (tier) {
            case "lv" -> 500;
            case "mv" -> 2000;
            case "hv" -> 8000;
            case "ev" -> 32000;
            default -> 0;
        };
    }

    public String installPipeTier(String pipeId) {
        int r = rateForPipeItem(pipeId);
        if (r <= 0 || pipeId.equals(installedPipeId)) return null;
        String prev = installedPipeId.isEmpty() ? null : installedPipeId;
        installedPipeId = pipeId;
        pipeRateMb = r;
        syncState();
        return prev;
    }

    public String installPumpCover(Direction side, String coverId) {
        if (side == null || !coverId.startsWith("cover_pump_")) return null;
        String tier = coverId.substring("cover_pump_".length());
        if (rateForPumpCover(tier) <= 0 || tier.equals(pumpCovers[side.ordinal()])) return null;
        String prev = pumpCovers[side.ordinal()] == null ? null : ("cover_pump_" + pumpCovers[side.ordinal()]);
        pumpCovers[side.ordinal()] = tier;
        syncState();
        return prev;
    }

    public String removeCoverOrUpgrade(Direction side) {
        if (side != null && pumpCovers[side.ordinal()] != null) {
            String item = "cover_pump_" + pumpCovers[side.ordinal()];
            pumpCovers[side.ordinal()] = null;
            syncState();
            return item;
        }
        for (int i = 0; i < 6; i++) {
            if (pumpCovers[i] != null) {
                String item = "cover_pump_" + pumpCovers[i];
                pumpCovers[i] = null;
                syncState();
                return item;
            }
        }
        if (!installedPipeId.isEmpty()) {
            String item = installedPipeId;
            installedPipeId = "";
            pipeRateMb = 250;
            syncState();
            return item;
        }
        return null;
    }

    private void syncState() {
        markDirty();
        if (world != null && !world.isClient) {
            BlockState st = getCachedState();
            world.updateListeners(pos, st, st, 3);
        }
    }

    @Override public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override public NbtCompound toInitialChunkDataNbt(net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        return createNbt(registryLookup);
    }

    public void dropUpgrades(World world, BlockPos pos) {
        if (world == null || world.isClient) return;
        for (int i = 0; i < 6; i++) {
            if (pumpCovers[i] != null) {
                var item = Registries.ITEM.get(
                        Identifier.of("ic2port", "cover_pump_" + pumpCovers[i]));
                if (item != Items.AIR) {
                    ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(item));
                }
                pumpCovers[i] = null;
            }
        }
        if (!installedPipeId.isEmpty()) {
            var item = Registries.ITEM.get(Identifier.of("ic2port", installedPipeId));
            if (item != Items.AIR) {
                ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(item));
            }
            installedPipeId = "";
        }
    }

    public static void tick(World world, BlockPos pos, BlockState state, FluidPipeBlockEntity1201 pipe) {
        if (world.isClient) return;
        for (int i = 0; i < 6; i++) {
            if (pipe.pushCooldown[i] > 0) pipe.pushCooldown[i]--;
            if (pipe.externalInputCooldown[i] > 0) pipe.externalInputCooldown[i]--;
        }
        if (pipe.receivedFromPipeTicks > 0) pipe.receivedFromPipeTicks--;

        long stepAmount = (long) pipe.pipeRateMb * FluidConstants.BUCKET / 1000L;
        int pulledMask = 0;
        // Pass 0: attached active pump covers pull aggressively from covered faces
        for (Direction dir : Direction.values()) {
            String coverTier = pipe.pumpCovers[dir.ordinal()];
            if (coverTier == null || pipe.buffer.getAmount() >= pipe.buffer.getCapacity()) continue;
            BlockPos adjPos = pos.offset(dir);
            if (!world.isChunkLoaded(adjPos) || world.getBlockEntity(adjPos) instanceof FluidPipeBlockEntity1201) continue;
            Storage<FluidVariant> adjStorage = FluidStorage.SIDED.find(world, adjPos, dir.getOpposite());
            if (adjStorage == null) continue;
            long coverStep = (long) rateForPumpCover(coverTier) * FluidConstants.BUCKET / 1000L;
            long moved = StorageUtil.move(adjStorage, pipe.buffer,
                    fv -> pipe.buffer.isResourceBlank() || fv.equals(pipe.buffer.variant), coverStep, null);
            if (moved > 0) pulledMask |= (1 << dir.ordinal());
        }

        // Pass 1: pull from the fullest non-pipe neighbor that wasn't recently pushed to
        // Skip passive auto-pull when any pump cover is installed on the pipe (covers explicitly control extraction).
        if (!pipe.hasAnyPumpCover() && pipe.receivedFromPipeTicks <= 0 && pipe.buffer.getAmount() < pipe.buffer.getCapacity()) {
            Direction bestDir = null;
            Storage<FluidVariant> bestStorage = null;
            long bestAmount = 0L;
            for (Direction dir : Direction.values()) {
                if (pipe.pushCooldown[dir.ordinal()] > 0) continue;
                BlockPos adjPos = pos.offset(dir);
                if (!world.isChunkLoaded(adjPos) || world.getBlockEntity(adjPos) instanceof FluidPipeBlockEntity1201) continue;
                Storage<FluidVariant> adjStorage = FluidStorage.SIDED.find(world, adjPos, dir.getOpposite());
                if (adjStorage == null) continue;
                long amt = extractableAmount(adjStorage, pipe.buffer.variant);
                if (amt > bestAmount) {
                    bestAmount = amt;
                    bestDir = dir;
                    bestStorage = adjStorage;
                }
            }
            if (bestDir != null && bestStorage != null) {
                long moved = StorageUtil.move(bestStorage, pipe.buffer,
                        fv -> pipe.buffer.isResourceBlank() || fv.equals(pipe.buffer.variant),
                        stepAmount, null);
                if (moved > 0) pulledMask |= (1 << bestDir.ordinal());
            }
        }

        // Pass 2: equalize along connected FluidPipe chains
        for (Direction dir : Direction.values()) {
            BlockPos adjPos = pos.offset(dir);
            if (!world.isChunkLoaded(adjPos)) continue;
            BlockEntity adjBe = world.getBlockEntity(adjPos);
            if (adjBe instanceof FluidPipeBlockEntity1201 otherPipe) {
                long diff = pipe.buffer.getAmount() - otherPipe.buffer.getAmount();
                long transferAmount = 0L;
                if (diff > PIPE_HYSTERESIS) {
                    transferAmount = diff / 2;
                } else if (diff > 0L && pipe.buffer.getAmount() <= PIPE_HYSTERESIS
                        && pipe.pushCooldown[dir.ordinal()] == 0
                        && hasOtherFluidNeighbor(world, adjPos, dir.getOpposite())) {
                    transferAmount = pipe.buffer.getAmount();
                }
                if (transferAmount > 0L) {
                    long clamped = Math.min(transferAmount, stepAmount);
                    long moved = StorageUtil.move(pipe.buffer, otherPipe.buffer, fv -> true, clamped, null);
                    if (moved > 0) {
                        otherPipe.recentPipeInputMask |= (1 << dir.getOpposite().ordinal());
                        otherPipe.receivedFromPipeTicks = 20;
                        if (diff <= PIPE_HYSTERESIS) {
                            otherPipe.pushCooldown[dir.getOpposite().ordinal()] = 4;
                        }
                    }
                }
            }
        }

        // Pass 3: push downstream to non-pipe storages we didn't just pull from
        if (pipe.buffer.getAmount() > 0) {
            long pushStep = stepAmount;
            for (String ct : pipe.pumpCovers) {
                if (ct != null) {
                    pushStep = Math.max(pushStep, (long) rateForPumpCover(ct) * FluidConstants.BUCKET / 1000L);
                }
            }
            int skipMask = pulledMask | pipe.recentPipeInputMask;
            for (int i = 0; i < 6; i++) {
                if (pipe.pumpCovers[i] != null || pipe.externalInputCooldown[i] > 0) skipMask |= (1 << i);
            }
            for (Direction dir : Direction.values()) {
                if (pipe.buffer.getAmount() <= 0) break;
                if ((skipMask & (1 << dir.ordinal())) != 0) continue;
                BlockPos adjPos = pos.offset(dir);
                if (!world.isChunkLoaded(adjPos) || world.getBlockEntity(adjPos) instanceof FluidPipeBlockEntity1201) continue;
                Storage<FluidVariant> adjStorage = FluidStorage.SIDED.find(world, adjPos, dir.getOpposite());
                if (adjStorage == null) continue;
                long moved = StorageUtil.move(pipe.buffer, adjStorage, fv -> true, pushStep, null);
                if (moved > 0) pipe.pushCooldown[dir.ordinal()] = 10;
            }
        }
        pipe.recentPipeInputMask = 0;
    }

    public boolean hasAnyPumpCover() {
        for (String cover : pumpCovers) {
            if (cover != null) return true;
        }
        return false;
    }

    private static boolean hasOtherFluidNeighbor(World world, BlockPos pipePos, Direction excludeDir) {
        for (Direction d : Direction.values()) {
            if (d == excludeDir) continue;
            BlockPos np = pipePos.offset(d);
            if (!world.isChunkLoaded(np)) continue;
            if (world.getBlockEntity(np) instanceof FluidPipeBlockEntity1201
                    || FluidStorage.SIDED.find(world, np, d.getOpposite()) != null) {
                return true;
            }
        }
        return false;
    }

    private static long extractableAmount(Storage<FluidVariant> storage, FluidVariant current) {
        if (!storage.supportsExtraction()) return 0L;
        long total = 0L;
        try (Transaction tx = Transaction.openOuter()) {
            for (StorageView<FluidVariant> view : storage) {
                if (view.isResourceBlank()) continue;
                if (current != null && !current.isBlank() && !view.getResource().equals(current)) continue;
                long amount = view.getAmount();
                if (amount <= 0L) continue;
                long extracted = storage.extract(view.getResource(), amount, tx);
                if (extracted > 0L) total += extracted;
            }
        }
        return total;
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
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {NbtCompound fluidNbt = new NbtCompound();
        com.ic2port.fabric.v121.util.View121.writeTank(buffer, fluidNbt, registryLookup);
        nbt.put("buffer", fluidNbt);
        if (!installedPipeId.isEmpty()) nbt.putString("pipeId", installedPipeId);
        nbt.putInt("pipeRateMb", pipeRateMb);
        NbtCompound coverNbt = new NbtCompound();
        for (int i = 0; i < 6; i++) {
            if (pumpCovers[i] != null) coverNbt.putString("d" + i, pumpCovers[i]);
        }
        if (!coverNbt.isEmpty()) nbt.put("covers", coverNbt);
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
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {if (nbt.contains("buffer")) {
            com.ic2port.fabric.v121.util.View121.readTank(buffer, com.ic2port.fabric.v121.util.Nbt121.getCompound(nbt, "buffer"), registryLookup);
            buffer.amount = Math.max(0L, Math.min(buffer.getCapacity(), buffer.amount));
            if (buffer.amount == 0L || buffer.variant.isBlank()) {
                buffer.amount = 0L;
                buffer.variant = FluidVariant.blank();
            }
        }
        installedPipeId = com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "pipeId");
        int savedRate = com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "pipeRateMb");
        pipeRateMb = savedRate > 0 ? Math.min(8000, savedRate) : 250;
        NbtCompound coverNbt = com.ic2port.fabric.v121.util.Nbt121.getCompound(nbt, "covers");
        for (int i = 0; i < 6; i++) {
            String t = com.ic2port.fabric.v121.util.Nbt121.getString(coverNbt, "d" + i);
            pumpCovers[i] = t.isEmpty() ? null : t;
        }
    }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
        if (world != null && !world.isClient && !oldState.isOf(world.getBlockState(pos).getBlock())) {
            dropUpgrades(world, pos);
        }
        super.onBlockReplaced(pos, oldState);
    }*/
    //? }
}
