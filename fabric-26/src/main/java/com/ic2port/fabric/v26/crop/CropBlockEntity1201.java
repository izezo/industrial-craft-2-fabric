package com.ic2port.fabric.v26.crop;

import com.ic2port.core.crop.CropRegistry;
import com.ic2port.core.crop.CropSpec;
import com.ic2port.core.crop.CropState;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;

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
        if (level != null && !level.isClientSide()) {
            BlockState s = getBlockState();
            level.sendBlockUpdated(worldPosition, s, s, Block.UPDATE_CLIENTS);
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
        setChanged();
        if (level != null) CropBlock1201.syncStage(level, worldPosition);
        syncToClients();
    }
    public boolean hasCrop() { return state != null; }
    public boolean hasCrossStick() { return hasCrossStick; }
    public void setCrossStick(boolean value) { this.hasCrossStick = value;
        if (level != null && !level.isClientSide()) {
            BlockState st = level.getBlockState(worldPosition);
            if (st.getBlock() instanceof CropBlock1201 && st.getValue(CropBlock1201.CROSS) != value) {
                level.setBlock(worldPosition, st.setValue(CropBlock1201.CROSS, value), 3);
            }
        }
        setChanged(); syncToClients(); }
    public int fertilizerTicks() { return fertilizerTicks; }
    public int hydrationTicks() { return hydrationTicks; }
    public int weedExTicks() { return weedExTicks; }

    public void fertilize(int nutrientBoost, int growthBoostTicks) {
        if (state == null) return;
        state.fertilize(nutrientBoost);
        state.hydrate();
        fertilizerTicks = Math.max(fertilizerTicks, growthBoostTicks);
        setChanged();
    }

    public void hydrate(int boostTicks) {
        if (state != null) state.hydrate();
        hydrationTicks = Math.max(hydrationTicks, boostTicks);
        setChanged();
    }

    public void applyWeedEx(int ticks) {
        weedExTicks = Math.max(weedExTicks, ticks);
        if (state != null) state.applyWeedEx(ticks);
        setChanged();
    }

    public static void tick(Level world, BlockPos pos, BlockState blockState, CropBlockEntity1201 entity) {
        if (world.isClientSide()) return;
        if (blockState.hasProperty(CropBlock1201.CROSS) && blockState.getValue(CropBlock1201.CROSS) != entity.hasCrossStick) {
            world.setBlock(pos, blockState.setValue(CropBlock1201.CROSS, entity.hasCrossStick), 3);
        }
        if (world.getGameTime() % 20 != 0) return;

        boolean dirty = false;
        if (entity.weedExTicks > 0) {
            entity.weedExTicks = Math.max(0, entity.weedExTicks - 20);
            dirty = true;
        }
        if (entity.hydrationTicks > 0) {
            entity.hydrationTicks = Math.max(0, entity.hydrationTicks - 20);
            dirty = true;
        }

        int lightLevel = Math.max(world.getMaxLocalRawBrightness(pos), world.getMaxLocalRawBrightness(pos.above()));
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
            if (dirty) entity.setChanged();
            if (grew) CropBlock1201.syncStage(world, pos);
            if (wasWeed != entity.state.isWeed() || wasMature != entity.state.isMature()) {
                com.ic2port.fabric.v26.util.World121.updateNeighborsAlways(world, pos, blockState.getBlock());
            }
            if (grew || wasWeed != entity.state.isWeed() || wasMature != entity.state.isMature()) {
                entity.syncToClients();
            }
        } else if (dirty) {
            entity.setChanged();
        }

        // Cross-breeding check (every 20 ticks; Weed-EX suppresses weeds, not cross-breeding)
        if (entity.hasCrossStick && entity.random.nextInt(100) < 5) {
            entity.attemptCrossBreed(world, pos);
        }
    }

    public static int computeHumidity(Level world, BlockPos pos, boolean hydrated) {
        int score = hydrated ? 60 : 20;
        BlockState soil = world.getBlockState(pos.below());
        if (soil.hasProperty(FarmlandBlock.MOISTURE)) {
            score += soil.getValue(FarmlandBlock.MOISTURE) * 5;
        }
        if (world.isRainingAt(pos.above())) score += 20;
        return Math.min(100, score);
    }

    public static int computeAirQuality(Level world, BlockPos pos) {
        int score = Math.max(10, Math.min(70, (pos.getY() - 30) / 2));
        int open = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos checkPos = pos.offset(dx, 0, dz);
                if (world.hasChunkAt(checkPos) && world.isEmptyBlock(checkPos)) open++;
            }
        }
        return Math.min(100, score + open * 5);
    }

    public static boolean hasRequiredUnderSoil(Level world, BlockPos pos, String cropId, int stage) {
        if (cropId == null || stage < 4) return true;
        String needle = null;
        if (cropId.equals("ferru")) needle = "iron";
        else if (cropId.equals("aurel")) needle = "gold";
        else if (cropId.equals("cyprium")) needle = "copper";
        else if (cropId.equals("stannum")) needle = "tin";
        else if (cropId.equals("argentum")) needle = "silver";
        else if (cropId.equals("plumbum")) needle = "lead";
        else if (cropId.equals("bobs_yer_uncle_ranks_berry")) needle = "emerald";
        else if (cropId.equals("red_wheat")) return world.hasNeighborSignal(pos) || world.hasNeighborSignal(pos.below());
        if (needle == null) return true;
        for (int dy = 2; dy <= 4; dy++) {
            Block b = world.getBlockState(pos.below(dy)).getBlock();
            String path = BuiltInRegistries.BLOCK.getKey(b).getPath();
            if (path.contains(needle) && (path.contains("ore") || path.contains("block")
                    || ("cyprium".equals(cropId) && (path.contains("oxidized_copper") || path.contains("weathered_copper")
                    || path.contains("exposed_copper") || path.contains("cut_copper"))))) {
                return true;
            }
        }
        return false;
    }

    private void spreadWeeds(Level world, BlockPos pos) {
        for (BlockPos adj : getAdjacentPositions(pos)) {
            if (!world.hasChunkAt(adj)) continue;
            if (world.getBlockEntity(adj) instanceof CropBlockEntity1201 neighbor && neighbor.weedExTicks <= 0) {
                if (!neighbor.hasCrop() && neighbor.hasCrossStick()) {
                    neighbor.setCrossStick(false);
                    neighbor.setState(new CropState("wheat", 0, 1, 1, 1, 50, 100));
                    return;
                } else if (neighbor.hasCrop() && !neighbor.state().isWeed()
                        && random.nextInt(40) > neighbor.state().resistance()) {
                    neighbor.state().addWeedLevel(35);
                    neighbor.setChanged();
                    BlockState nState = world.getBlockState(adj);
                    world.sendBlockUpdated(adj, nState, nState, Block.UPDATE_ALL);
                    com.ic2port.fabric.v26.util.World121.updateNeighborsAlways(world, adj, nState.getBlock());
                    return;
                }
            }
        }
    }

    private void attemptCrossBreed(Level world, BlockPos pos) {
        if (state != null) return;  // Already has a crop

        List<CropState> neighbors = new ArrayList<CropState>();
        for (BlockPos neighborPos : getAdjacentPositions(pos)) {
            if (!world.hasChunkAt(neighborPos)) continue;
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
            world.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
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
                Item item = BuiltInRegistries.ITEM.getValue(id);
                if (item != Items.AIR) {
                    int remaining = multiplier;
                    int maxStack = Math.max(1, item.getDefaultMaxStackSize());
                    while (remaining > 0) {
                        int count = Math.min(remaining, maxStack);
                        drops.add(new ItemStack(item, count));
                        remaining -= count;
                    }
                }
            }
        }

        if (level != null) CropBlock1201.syncStage(level, worldPosition);

        setChanged();
        syncToClients();
        return drops;
    }

    /**
     * Remove the crop entirely.
     */
    public void removeCrop() {
        boolean wasRedWheat = state != null && "red_wheat".equals(state.cropId());
        state = null;
        setChanged();
        if (level != null) {
            CropBlock1201.syncStage(level, worldPosition);
            if (wasRedWheat) com.ic2port.fabric.v26.util.World121.updateNeighborsAlways(level, worldPosition, getBlockState().getBlock());
        }
        syncToClients();
    }

    public ItemStack seedBag() {
        if (state == null) return ItemStack.EMPTY;
        ItemStack seed = new ItemStack(ModItems1201.byId("crop_seed_bag"));
        com.ic2port.fabric.v26.util.ItemNbt1206.update(seed, data -> {
            data.putString("crop", state.cropId());
            data.putInt("growth", state.growth());
            data.putInt("gain", state.gain());
            data.putInt("resistance", state.resistance());
            if (state.scanLevel() > 0) data.putInt("scan", state.scanLevel());
        });
        return seed;
    }

    //? if <26.4 {
    @Override public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registryLookup) { return saveWithoutMetadata(registryLookup); }
    //? } else {
    /*@Override public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registryLookup) { return saveWithoutMetadata(registryLookup); }*///? }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putBoolean("hasCrossStick", hasCrossStick);
        nbt.putInt("fertilizerTicks", fertilizerTicks);
        nbt.putInt("hydrationTicks", hydrationTicks);
        nbt.putInt("weedExTicks", weedExTicks);
        if (state != null) {
            CompoundTag cropNbt = new CompoundTag();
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

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {hasCrossStick = com.ic2port.fabric.v26.util.Nbt121.getBoolean(nbt, "hasCrossStick");
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {hasCrossStick = com.ic2port.fabric.v26.util.Nbt121.getBoolean(nbt, "hasCrossStick");*///? }
        fertilizerTicks = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "fertilizerTicks"));
        hydrationTicks = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "hydrationTicks"));
        weedExTicks = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "weedExTicks"));
        if (nbt.contains("crop")) {
            CompoundTag cropNbt = com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "crop");
            state = new CropState(
                com.ic2port.fabric.v26.util.Nbt121.getString(cropNbt, "id"),
                com.ic2port.fabric.v26.util.Nbt121.getInt(cropNbt, "stage"),
                com.ic2port.fabric.v26.util.Nbt121.getInt(cropNbt, "growth"),
                com.ic2port.fabric.v26.util.Nbt121.getInt(cropNbt, "gain"),
                com.ic2port.fabric.v26.util.Nbt121.getInt(cropNbt, "resistance"),
                com.ic2port.fabric.v26.util.Nbt121.getInt(cropNbt, "nutrients"),
                com.ic2port.fabric.v26.util.Nbt121.getInt(cropNbt, "weedLevel")
            );
            state.setEnvironment(com.ic2port.fabric.v26.util.Nbt121.getInt(cropNbt, "humidity"), 0, com.ic2port.fabric.v26.util.Nbt121.getInt(cropNbt, "airQuality"));
            if (com.ic2port.fabric.v26.util.Nbt121.getInt(cropNbt, "weedExTicks") > 0) state.restoreWeedExTicks(com.ic2port.fabric.v26.util.Nbt121.getInt(cropNbt, "weedExTicks"));
            if (weedExTicks > state.weedExTicks()) state.restoreWeedExTicks(weedExTicks);
            state.setScanLevel(com.ic2port.fabric.v26.util.Nbt121.getInt(cropNbt, "scan"));
        } else {
            state = null;
        }
        if (level != null && level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            CropBlock1201.dropCropOnBreak(level, pos, this);
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
