package com.ic2port.fabric.v121.crop;

import com.ic2port.core.crop.CropRegistry;
import com.ic2port.core.crop.CropSpec;
import com.ic2port.core.crop.CropState;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;

/**
 * Crop block entity: stores crop state and handles growth/cross-breeding.
 */
public final class CropBlockEntity1201 extends BlockEntity {
    private CropState state;
    private boolean hasCrossStick;
    private int fertilizerTicks;
    private int hydrationTicks;
    private int weedExTicks;
    private boolean suppressDrops;
    private final Random random = new Random();

    public CropBlockEntity1201(BlockPos pos, BlockState blockState) {
        super(ModBlocks1201.CROP_ENTITY, pos, blockState);
        this.state = null;
        this.hasCrossStick = false;
    }

    private void syncToClients() {
        if (world != null && !world.isClient) {
            BlockState s = getCachedState();
            world.updateListeners(pos, s, s, Block.NOTIFY_LISTENERS);
        }
    }
    public void syncState() { syncToClients(); }
    public boolean shouldSuppressDrops() { return suppressDrops; }
    public void setSuppressDrops(boolean suppress) { this.suppressDrops = suppress; }

    public CropState state() { return state; }
    public void setState(CropState state) {
        this.state = state;
        if (this.state != null && this.weedExTicks > this.state.weedExTicks()) {
            this.state.restoreWeedExTicks(this.weedExTicks);
        }
        markDirty();
        if (world != null) CropBlock1201.syncStage(world, pos);
        syncToClients();
    }
    public boolean hasCrop() { return state != null; }
    public boolean hasCrossStick() { return hasCrossStick; }
    public void setCrossStick(boolean value) { this.hasCrossStick = value;
        if (world != null && !world.isClient) {
            BlockState st = world.getBlockState(pos);
            if (st.getBlock() instanceof CropBlock1201 && st.get(CropBlock1201.CROSS) != value) {
                world.setBlockState(pos, st.with(CropBlock1201.CROSS, value), 3);
            }
        }
        markDirty(); syncToClients(); }
    public int fertilizerTicks() { return fertilizerTicks; }
    public int hydrationTicks() { return hydrationTicks; }
    public int weedExTicks() { return weedExTicks; }

    public void fertilize(int nutrientBoost, int growthBoostTicks) {
        if (state == null) return;
        state.fertilize(nutrientBoost);
        state.hydrate();
        fertilizerTicks = Math.max(fertilizerTicks, growthBoostTicks);
        markDirty();
    }

    public void hydrate(int boostTicks) {
        if (state != null) state.hydrate();
        hydrationTicks = Math.max(hydrationTicks, boostTicks);
        markDirty();
    }

    public void applyWeedEx(int ticks) {
        weedExTicks = Math.max(weedExTicks, ticks);
        if (state != null) state.applyWeedEx(ticks);
        markDirty();
    }

    public static void tick(World world, BlockPos pos, BlockState blockState, CropBlockEntity1201 entity) {
        if (world.isClient) return;
        if (blockState.contains(CropBlock1201.CROSS) && blockState.get(CropBlock1201.CROSS) != entity.hasCrossStick) {
            world.setBlockState(pos, blockState.with(CropBlock1201.CROSS, entity.hasCrossStick), 3);
        }
        if (world.getTime() % 20 != 0) return;

        boolean dirty = false;
        if (entity.weedExTicks > 0) {
            entity.weedExTicks = Math.max(0, entity.weedExTicks - 20);
            dirty = true;
        }
        if (entity.hydrationTicks > 0) {
            entity.hydrationTicks = Math.max(0, entity.hydrationTicks - 20);
            dirty = true;
        }

        int lightLevel = Math.max(world.getLightLevel(pos), world.getLightLevel(pos.up()));
        int envHumidity = computeHumidity(world, pos, entity.hydrationTicks > 0);
        int envAirQuality = computeAirQuality(world, pos);
        if (entity.state != null) {
            boolean wasWeed = entity.state.isWeed();
            boolean wasMature = entity.state.isMature();
            int prevNutrients = entity.state.nutrients();
            int prevWeed = entity.state.weedLevel();
            int prevHumidity = entity.state.humidity();
            int prevAir = entity.state.airQuality();
            int prevWeedEx = entity.state.weedExTicks();
            boolean soilOk = hasRequiredUnderSoil(world, pos, entity.state.cropId(), entity.state.growthStage());
            boolean grew = entity.state.tick(entity.fertilizerTicks > 0, lightLevel, envHumidity, envAirQuality, soilOk);
            if (entity.fertilizerTicks > 0) {
                entity.fertilizerTicks = Math.max(0, entity.fertilizerTicks - 20);
                dirty = true;
            }
            if (entity.state.isWeed() && entity.random.nextInt(100) < 20) {
                entity.spreadWeeds(world, pos);
            }
            if (grew || entity.state.nutrients() != prevNutrients || entity.state.weedLevel() != prevWeed
                    || entity.state.humidity() != prevHumidity || entity.state.airQuality() != prevAir
                    || entity.state.weedExTicks() != prevWeedEx) {
                dirty = true;
            }
            if (dirty) entity.markDirty();
            if (grew) CropBlock1201.syncStage(world, pos);
            if (wasWeed != entity.state.isWeed() || wasMature != entity.state.isMature()) {
                com.ic2port.fabric.v121.util.World121.updateNeighborsAlways(world, pos, blockState.getBlock());
            }
            if (grew || wasWeed != entity.state.isWeed() || wasMature != entity.state.isMature()) {
                entity.syncToClients();
            }
        } else if (dirty) {
            entity.markDirty();
        }

        // Cross-breeding check (every 20 ticks; Weed-EX suppresses weeds, not cross-breeding)
        if (entity.hasCrossStick && entity.random.nextInt(100) < 5) {
            entity.attemptCrossBreed(world, pos);
        }
    }

    public static int computeHumidity(World world, BlockPos pos, boolean hydrated) {
        int score = hydrated ? 60 : 20;
        BlockState soil = world.getBlockState(pos.down());
        if (soil.contains(FarmlandBlock.MOISTURE)) {
            score += soil.get(FarmlandBlock.MOISTURE) * 5;
        }
        if (world.hasRain(pos.up())) score += 20;
        return Math.min(100, score);
    }

    public static int computeAirQuality(World world, BlockPos pos) {
        int score = Math.max(10, Math.min(70, (pos.getY() - 30) / 2));
        int open = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos checkPos = pos.add(dx, 0, dz);
                if (world.isChunkLoaded(checkPos) && world.isAir(checkPos)) open++;
            }
        }
        return Math.min(100, score + open * 5);
    }

    public static boolean hasRequiredUnderSoil(World world, BlockPos pos, String cropId, int stage) {
        if (cropId == null || stage < 4) return true;
        String needle = null;
        if (cropId.equals("ferru")) needle = "iron";
        else if (cropId.equals("aurel")) needle = "gold";
        else if (cropId.equals("cyprium")) needle = "copper";
        else if (cropId.equals("stannum")) needle = "tin";
        else if (cropId.equals("argentum")) needle = "silver";
        else if (cropId.equals("plumbum")) needle = "lead";
        else if (cropId.equals("bobs_yer_uncle_ranks_berry")) needle = "emerald";
        else if (cropId.equals("red_wheat")) return world.isReceivingRedstonePower(pos) || world.isReceivingRedstonePower(pos.down());
        if (needle == null) return true;
        for (int dy = 2; dy <= 4; dy++) {
            Block b = world.getBlockState(pos.down(dy)).getBlock();
            String path = Registries.BLOCK.getId(b).getPath();
            if (path.contains(needle) && (path.contains("ore") || path.contains("block")
                    || ("cyprium".equals(cropId) && (path.contains("oxidized_copper") || path.contains("weathered_copper")
                    || path.contains("exposed_copper") || path.contains("cut_copper"))))) {
                return true;
            }
        }
        return false;
    }

    private void spreadWeeds(World world, BlockPos pos) {
        for (BlockPos adj : getAdjacentPositions(pos)) {
            if (!world.isChunkLoaded(adj)) continue;
            if (world.getBlockEntity(adj) instanceof CropBlockEntity1201 neighbor && neighbor.weedExTicks <= 0) {
                if (!neighbor.hasCrop() && neighbor.hasCrossStick()) {
                    neighbor.setCrossStick(false);
                    neighbor.setState(new CropState("wheat", 0, 1, 1, 1, 50, 100));
                    return;
                } else if (neighbor.hasCrop() && !neighbor.state().isWeed()
                        && random.nextInt(40) > neighbor.state().resistance()) {
                    neighbor.state().addWeedLevel(35);
                    neighbor.markDirty();
                    BlockState nState = world.getBlockState(adj);
                    world.updateListeners(adj, nState, nState, Block.NOTIFY_ALL);
                    com.ic2port.fabric.v121.util.World121.updateNeighborsAlways(world, adj, nState.getBlock());
                    return;
                }
            }
        }
    }

    private void attemptCrossBreed(World world, BlockPos pos) {
        if (state != null) return;  // Already has a crop

        List<CropState> neighbors = new ArrayList<CropState>();
        for (BlockPos neighborPos : getAdjacentPositions(pos)) {
            if (!world.isChunkLoaded(neighborPos)) continue;
            BlockEntity be = world.getBlockEntity(neighborPos);
            if (be instanceof CropBlockEntity1201 crop && crop.state != null && crop.state.isMature()) {
                neighbors.add(crop.state);
            }
        }

        if (neighbors.size() >= 2) {
            CropState parent1 = neighbors.remove(random.nextInt(neighbors.size()));
            CropState parent2 = neighbors.get(random.nextInt(neighbors.size()));
            setCrossStick(false);
            setState(CropState.crossBreed(parent1, parent2, random));
            world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
        }
    }

    private List<BlockPos> getAdjacentPositions(BlockPos center) {
        List<BlockPos> positions = new ArrayList<BlockPos>();
        positions.add(center.north());
        positions.add(center.south());
        positions.add(center.east());
        positions.add(center.west());
        return positions;
    }

    /**
     * Harvest the crop. Returns drops.
     */
    public List<ItemStack> harvest() {
        List<ItemStack> drops = new ArrayList<ItemStack>();
        if (state == null || !state.isMature()) return drops;

        CropSpec spec = CropRegistry.find(state.cropId());
        if (spec == null) return drops;

        int multiplier = state.harvest();
        for (String dropId : spec.drops()) {
            Identifier id = Identifier.tryParse(dropId);
            if (id != null) {
                Item item = Registries.ITEM.get(id);
                if (item != Items.AIR) {
                    int remaining = multiplier;
                    int maxStack = Math.max(1, item.getMaxCount());
                    while (remaining > 0) {
                        int count = Math.min(remaining, maxStack);
                        drops.add(new ItemStack(item, count));
                        remaining -= count;
                    }
                }
            }
        }

        if (world != null) CropBlock1201.syncStage(world, pos);

        markDirty();
        syncToClients();
        return drops;
    }

    /**
     * Remove the crop entirely.
     */
    public void removeCrop() {
        boolean wasRedWheat = state != null && "red_wheat".equals(state.cropId());
        state = null;
        markDirty();
        if (world != null) {
            CropBlock1201.syncStage(world, pos);
            if (wasRedWheat) com.ic2port.fabric.v121.util.World121.updateNeighborsAlways(world, pos, getCachedState().getBlock());
        }
        syncToClients();
    }

    public ItemStack seedBag() {
        if (state == null) return ItemStack.EMPTY;
        ItemStack seed = new ItemStack(ModItems1201.byId("crop_seed_bag"));
        com.ic2port.fabric.v121.util.ItemNbt1206.update(seed, data -> {
            data.putString("crop", state.cropId());
            data.putInt("growth", state.growth());
            data.putInt("gain", state.gain());
            data.putInt("resistance", state.resistance());
            if (state.scanLevel() > 0) data.putInt("scan", state.scanLevel());
        });
        return seed;
    }

    @Override public NbtCompound toInitialChunkDataNbt(net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) { return createNbt(registryLookup); }
    @Override public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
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
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {nbt.putBoolean("hasCrossStick", hasCrossStick);
        nbt.putInt("fertilizerTicks", fertilizerTicks);
        nbt.putInt("hydrationTicks", hydrationTicks);
        nbt.putInt("weedExTicks", weedExTicks);
        if (state != null) {
            NbtCompound cropNbt = new NbtCompound();
            cropNbt.putString("id", state.cropId());
            cropNbt.putInt("stage", state.growthStage());
            cropNbt.putInt("growth", state.growth());
            cropNbt.putInt("gain", state.gain());
            cropNbt.putInt("resistance", state.resistance());
            cropNbt.putInt("nutrients", state.nutrients());
            cropNbt.putInt("weedLevel", state.weedLevel());
            cropNbt.putInt("humidity", state.humidity());
            cropNbt.putInt("airQuality", state.airQuality());
            cropNbt.putInt("weedExTicks", state.weedExTicks());
            cropNbt.putInt("scan", state.scanLevel());
            nbt.put("crop", cropNbt);
        }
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
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {hasCrossStick = com.ic2port.fabric.v121.util.Nbt121.getBoolean(nbt, "hasCrossStick");
        fertilizerTicks = Math.max(0, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "fertilizerTicks"));
        hydrationTicks = Math.max(0, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "hydrationTicks"));
        weedExTicks = Math.max(0, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "weedExTicks"));
        if (nbt.contains("crop")) {
            NbtCompound cropNbt = com.ic2port.fabric.v121.util.Nbt121.getCompound(nbt, "crop");
            state = new CropState(
                com.ic2port.fabric.v121.util.Nbt121.getString(cropNbt, "id"),
                com.ic2port.fabric.v121.util.Nbt121.getInt(cropNbt, "stage"),
                com.ic2port.fabric.v121.util.Nbt121.getInt(cropNbt, "growth"),
                com.ic2port.fabric.v121.util.Nbt121.getInt(cropNbt, "gain"),
                com.ic2port.fabric.v121.util.Nbt121.getInt(cropNbt, "resistance"),
                com.ic2port.fabric.v121.util.Nbt121.getInt(cropNbt, "nutrients"),
                com.ic2port.fabric.v121.util.Nbt121.getInt(cropNbt, "weedLevel")
            );
            state.setEnvironment(com.ic2port.fabric.v121.util.Nbt121.getInt(cropNbt, "humidity"), 0, com.ic2port.fabric.v121.util.Nbt121.getInt(cropNbt, "airQuality"));
            if (com.ic2port.fabric.v121.util.Nbt121.getInt(cropNbt, "weedExTicks") > 0) state.restoreWeedExTicks(com.ic2port.fabric.v121.util.Nbt121.getInt(cropNbt, "weedExTicks"));
            if (weedExTicks > state.weedExTicks()) state.restoreWeedExTicks(weedExTicks);
            state.setScanLevel(com.ic2port.fabric.v121.util.Nbt121.getInt(cropNbt, "scan"));
        } else {
            state = null;
        }
        if (world != null && world.isClient) {
            world.updateListeners(pos, getCachedState(), getCachedState(), Block.REDRAW_ON_MAIN_THREAD);
        }
    }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
        if (world != null && !world.isClient && !oldState.isOf(world.getBlockState(pos).getBlock())) {
            CropBlock1201.dropCropOnBreak(world, pos, this);
        }
        super.onBlockReplaced(pos, oldState);
    }*/
    //? }
}
