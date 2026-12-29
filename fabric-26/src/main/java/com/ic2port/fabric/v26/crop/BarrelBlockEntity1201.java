package com.ic2port.fabric.v26.crop;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import com.ic2port.fabric.v26.recipe.TagRecipeResolver1201;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;

/**
 * IC2 Barrel block entity: ferments beer/ale (water + wheat + hops) and rum (water + sugar cane).
 */
public final class BarrelBlockEntity1201 extends BlockEntity {
    public static final int MATURE_TICKS = 600;
    private static final int MAX_WATER_MB = 16_000;

    private final SingleFluidStorage waterTank = SingleFluidStorage.withFixedCapacity(
            16 * FluidConstants.BUCKET, this::setChanged);
    private int wheatCount;
    private int hopsCount;
    private int sugarCaneCount;
    private int ageTicks;
    private int servings;
    private int batchWaterMb;
    private String brewType = "";
    private boolean spigotInstalled;
    private int spigotDamage;
    private ItemStack spigotStack = ItemStack.EMPTY;
    private boolean tapped;

    public BarrelBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.BARREL_ENTITY, pos, state);
    }

    public boolean isSpigotInstalled() { return spigotInstalled; }
    public boolean isTapped() { return tapped; }
    public int spigotDamage() { return spigotDamage; }
    public void setSpigotInstalled(boolean installed) {
        setSpigotInstalled(installed, 0, ItemStack.EMPTY);
    }
    public void setSpigotInstalled(boolean installed, int damage) {
        setSpigotInstalled(installed, damage, ItemStack.EMPTY);
    }
    public void setSpigotInstalled(boolean installed, int damage, ItemStack source) {
        this.spigotInstalled = installed;
        this.spigotDamage = installed ? Math.max(0, damage) : 0;
        if (installed && source != null && !source.isEmpty()) {
            ItemStack copy = source.copy();
            copy.setCount(1);
            this.spigotStack = copy;
        } else {
            this.spigotStack = ItemStack.EMPTY;
        }
        setChanged();
    }
    public ItemStack createSpigotDrop() {
        if (!spigotStack.isEmpty()) {
            return spigotStack.copy();
        }
        Item treetap = ModItems1201.byId("treetap");
        if (treetap == null) return ItemStack.EMPTY;
        ItemStack tapDrop = new ItemStack(treetap);
        if (spigotDamage > 0 && tapDrop.isDamageableItem()) {
            tapDrop.setDamageValue(Math.min(tapDrop.getMaxDamage() - 1, spigotDamage));
        }
        return tapDrop;
    }

    public SingleFluidStorage waterTank() { return waterTank; }

    public Storage<FluidVariant> waterFluidStorage() {
        return new FilteringStorage<>(waterTank) {
            @Override protected boolean canInsert(FluidVariant resource) {
                return TagRecipeResolver1201.isWater(resource)
                        && sugarCaneCount == 0
                        && !tapped
                        && servings == 0;
            }
            @Override protected boolean canExtract(FluidVariant resource) {
                return false;
            }
            @Override public long insert(FluidVariant resource, long maxAmount,
                    TransactionContext transaction) {
                long inserted = super.insert(resource, maxAmount, transaction);
                if (inserted > 0) {
                    if (transaction != null) transaction.addOuterCloseCallback(result -> {
                        if (result.wasCommitted()) {
                            ageTicks = 0;
                            servings = 0;
                            batchWaterMb = 0;
                            tapped = false;
                            updateBrewState();
                            setChanged();
                        }
                    });
                }
                return inserted;
            }
        };
    }
    public int wheatCount() { return wheatCount; }
    public int hopsCount() { return hopsCount; }
    public int sugarCaneCount() { return sugarCaneCount; }
    public String brewType() { return brewType; }
    public int ageTicks() { return ageTicks; }
    public int servings() { return servings; }

    public int waterMb() {
        return (int) (waterTank.getAmount() * 1000L / FluidConstants.BUCKET);
    }

    public boolean addWater(int mb) {
        if (sugarCaneCount > 0 || tapped || servings > 0) return false;
        if (waterMb() + mb > MAX_WATER_MB) return false;
        long droplets = mb * FluidConstants.BUCKET / 1000L;
        FluidVariant existing = waterTank.getResource();
        FluidVariant insertVariant = (!existing.isBlank() && TagRecipeResolver1201.isWater(existing))
                ? existing : FluidVariant.of(Fluids.WATER);
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = waterTank.insert(insertVariant, droplets, tx);
            if (inserted == droplets) {
                tx.commit();
                ageTicks = 0;
                servings = 0;
                batchWaterMb = 0;
                tapped = false;
                updateBrewState();
                setChanged();
                return true;
            }
        }
        return false;
    }

    public boolean addWheat() {
        if (wheatCount >= 64 || sugarCaneCount > 0 || tapped) return false;
        wheatCount++;
        ageTicks = 0;
        servings = 0;
        batchWaterMb = 0;
        tapped = false;
        updateBrewState();
        setChanged();
        return true;
    }

    public boolean addHops() {
        if (hopsCount >= 64 || sugarCaneCount > 0 || tapped) return false;
        hopsCount++;
        ageTicks = 0;
        servings = 0;
        batchWaterMb = 0;
        tapped = false;
        updateBrewState();
        setChanged();
        return true;
    }

    public boolean addSugarCane() {
        if (sugarCaneCount >= 64 || waterMb() > 0 || wheatCount > 0 || hopsCount > 0 || tapped || servings > 0) return false;
        sugarCaneCount++;
        ageTicks = 0;
        servings = 0;
        batchWaterMb = 0;
        tapped = false;
        updateBrewState();
        setChanged();
        return true;
    }

    private void updateBrewState() {
        if (waterMb() >= 250 && wheatCount > 0 && hopsCount > 0 && sugarCaneCount == 0) {
            brewType = "beer";
        } else if (waterMb() == 0 && sugarCaneCount > 0 && wheatCount == 0 && hopsCount == 0) {
            brewType = "rum";
        } else {
            brewType = "";
        }
    }

    public void forceAgeTicks(int ticks) {
        ageTicks = Math.max(ageTicks, ticks);
        updateServingsFromIngredients();
        setChanged();
    }

    private void updateServingsFromIngredients() {
        if (ageTicks >= MATURE_TICKS && servings == 0 && !brewType.isEmpty()) {
            if ("rum".equals(brewType)) {
                servings = Math.max(1, Math.min(64, sugarCaneCount));
            } else if (waterMb() >= 250) {
                int curWater = waterMb();
                int maxServings = Math.max(1, Math.min(64, curWater / 250));
                servings = maxServings;
                batchWaterMb = curWater;
            }
        }
    }

    public String resolveBoozeItemId() {
        if ("rum".equals(brewType)) return "booze_mug_rum";
        int timeLevel = ageTicks / MATURE_TICKS;
        int effectiveWaterMb = batchWaterMb > 0 ? batchWaterMb : waterMb();
        if (timeLevel >= 6 && wheatCount >= 4 && hopsCount >= 4) return "booze_mug_dragon_blood";
        if (timeLevel >= 4 && wheatCount >= Math.max(2, hopsCount * 2)) return "booze_mug_black_stuff";
        if (timeLevel >= 3 && wheatCount >= 2 && hopsCount >= 2) return "booze_mug_brew";
        if (wheatCount > hopsCount * 2) return "booze_mug_ale";
        if (timeLevel < 2 && wheatCount <= 1 && hopsCount <= 1 && effectiveWaterMb >= 2000) return "booze_mug_youngster";
        return "booze_mug_beer";
    }

    public ItemStack tapMug() {
        updateServingsFromIngredients();
        if (servings <= 0 || brewType.isEmpty()) return ItemStack.EMPTY;
        String itemId = resolveBoozeItemId();
        Item item = ModItems1201.byId(itemId);
        if (item == null) return ItemStack.EMPTY;

        int capturedAge = ageTicks;
        servings--;
        if ("rum".equals(brewType)) {
            tapped = true;
            if (sugarCaneCount > 0) sugarCaneCount--;
        } else {
            tapped = true;
            long drain = Math.min(waterTank.getAmount(), 250L * FluidConstants.BUCKET / 1000L);
            if (drain > 0) {
                try (Transaction tx = Transaction.openOuter()) {
                    FluidVariant res = waterTank.getResource();
                    if (!res.isBlank()) {
                        waterTank.extract(res, drain, tx);
                        tx.commit();
                    }
                }
            }
        }
        if (servings == 0) {
            if (waterTank.getAmount() > 0L) {
                try (Transaction tx = Transaction.openOuter()) {
                    FluidVariant res = waterTank.getResource();
                    if (!res.isBlank()) {
                        waterTank.extract(res, waterTank.getAmount(), tx);
                        tx.commit();
                    }
                }
            }
            brewType = "";
            wheatCount = 0;
            hopsCount = 0;
            sugarCaneCount = 0;
            ageTicks = 0;
            batchWaterMb = 0;
            tapped = false;
        }
        setChanged();
        ItemStack out = new ItemStack(item);
        com.ic2port.fabric.v26.util.ItemNbt1206.putInt(out, "brewTicks", capturedAge);
        return out;
    }

    public String statusSummary() {
        return "Barrel: " + (brewType.isEmpty() ? "idle" : brewType)
                + " | Water=" + waterMb() + "mB | Age=" + ageTicks + "/" + MATURE_TICKS
                + " | Servings=" + servings;
    }

    public static void tick(Level world, BlockPos pos, BlockState state, BarrelBlockEntity1201 entity) {
        if (world.isClientSide()) return;
        entity.updateBrewState();
        if (!entity.tapped && !entity.brewType.isEmpty() && ("rum".equals(entity.brewType) || entity.waterMb() >= 250)) {
            entity.ageTicks++;
            entity.updateServingsFromIngredients();
            if (entity.ageTicks % 20 == 0) entity.setChanged();
        }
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
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {CompoundTag tankNbt = new CompoundTag();
        com.ic2port.fabric.v26.util.View121.writeTank(waterTank, tankNbt, registryLookup);
        nbt.put("waterTank", tankNbt);
        nbt.putInt("wheat", wheatCount);
        nbt.putInt("hops", hopsCount);
        nbt.putInt("sugarCane", sugarCaneCount);
        nbt.putInt("ageTicks", ageTicks);
        nbt.putInt("servings", servings);
        nbt.putInt("batchWaterMb", batchWaterMb);
        nbt.putString("brewType", brewType);
        nbt.putBoolean("spigot", spigotInstalled);
        nbt.putInt("spigotDamage", spigotDamage);
        if (!spigotStack.isEmpty()) {
            CompoundTag tapNbt = new CompoundTag();
            com.ic2port.fabric.v26.util.ItemNbt1206.encodeItemInto(spigotStack, tapNbt);
            nbt.put("spigotStack", tapNbt);
        }
        nbt.putBoolean("tapped", tapped);
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {if (nbt.contains("waterTank")) {
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {if (nbt.contains("waterTank")) {*///? }
            com.ic2port.fabric.v26.util.View121.readTank(waterTank, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "waterTank"), registryLookup);
            waterTank.amount = Math.max(0L, Math.min(waterTank.getCapacity(), waterTank.amount));
            if (waterTank.amount == 0L || waterTank.variant.isBlank()) {
                waterTank.amount = 0L;
                waterTank.variant = FluidVariant.blank();
            }
        }
        wheatCount = Math.max(0, Math.min(64, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "wheat")));
        hopsCount = Math.max(0, Math.min(64, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "hops")));
        sugarCaneCount = Math.max(0, Math.min(64, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "sugarCane")));
        ageTicks = Math.max(0, Math.min(10_000_000, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "ageTicks")));
        servings = Math.max(0, Math.min(64, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "servings")));
        batchWaterMb = Math.max(0, Math.min(32_000, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "batchWaterMb")));
        brewType = com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "brewType");
        spigotInstalled = com.ic2port.fabric.v26.util.Nbt121.getBoolean(nbt, "spigot");
        spigotDamage = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "spigotDamage"));
        spigotStack = nbt.contains("spigotStack")
                ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "spigotStack"))
                : ItemStack.EMPTY;
        tapped = com.ic2port.fabric.v26.util.Nbt121.getBoolean(nbt, "tapped");
    }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            BarrelBlock1201.dropBarrelOnBreak(level, pos, this);
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
