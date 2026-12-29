package com.ic2port.fabric.v26.special;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.screen.NukeScreenHandler1201;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Block entity matching original nuke.xml & TileEntityNuke (1 inside fuel slot + 1 shared outside iTNT slot). */
public final class NukeBlockEntity1201 extends BlockEntity implements net.minecraft.world.WorldlyContainer, MenuProvider {
    private static final int[] ALL_SLOTS = {0, 1};
    public static final int FUEL_SLOT = 0;
    public static final int EXPLOSIVE_SLOT = 1;
    public static final int SIZE = 2;

    private record PayloadMetrics(float power, int radiationRange) { }

    private final ItemStack[] inventory = new ItemStack[SIZE];
    @org.jetbrains.annotations.Nullable
    private UUID placerUuid;
    private final ContainerData properties = new ContainerData() {
        @Override public int get(int index) {
            PayloadMetrics metrics = computePayload();
            return switch (index) {
                case 0 -> Math.max(0, Math.round(metrics.power()));
                case 1 -> metrics.radiationRange();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 2; }
    };

    public NukeBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.NUKE_ENTITY, pos, state);
        Arrays.fill(inventory, ItemStack.EMPTY);
    }

    @org.jetbrains.annotations.Nullable
    public UUID placerUuid() { return placerUuid; }

    public void setPlacerUuid(@org.jetbrains.annotations.Nullable UUID uuid) {
        this.placerUuid = uuid;
        setChanged();
    }

    private PayloadMetrics computePayload() {
        ItemStack outsideStack = inventory[EXPLOSIVE_SLOT];
        if (!isExplosiveItem(outsideStack)) {
            return new PayloadMetrics(-1.0f, 0);
        }
        int outside = outsideStack.getCount();
        double power = 5.0 * Math.pow(outside, 1.0 / 3.0);
        int radRange = 0;
        ItemStack fuel = inventory[FUEL_SLOT];
        if (isNuclearFuel(fuel)) {
            int inside = fuel.getCount();
            String path = BuiltInRegistries.ITEM.getKey(fuel.getItem()).getPath();
            switch (path) {
                case "uranium_238" -> radRange = outside;
                case "uranium_block" -> radRange = outside * 6;
                case "small_uranium_235", "tiny_uranium_235" -> {
                    radRange = outside * 2;
                    if (outside >= 64) power += (1.0 / 18.0) * Math.pow(inside, 1.6);
                }
                case "uranium_235" -> {
                    radRange = outside * 2;
                    if (outside >= 32) power += 0.5 * Math.pow(inside, 1.4);
                }
                case "small_plutonium", "tiny_plutonium" -> {
                    radRange = outside * 3;
                    if (outside >= 32) power += (1.0 / 18.0) * Math.pow(inside, 2.0);
                }
                case "plutonium" -> {
                    radRange = outside * 4;
                    if (outside >= 16) power += 0.5 * Math.pow(inside, 1.8);
                }
                default -> {
                    if (path.contains("mox")) {
                        radRange = outside * 3;
                        if (outside >= 16) power += 0.4 * Math.pow(inside, 1.6);
                    } else {
                        radRange = outside * 2;
                        if (outside >= 32) power += 0.5 * Math.pow(inside, 1.4);
                    }
                }
            }
        }
        float limit = Math.max(0.0f, Ic2Config1201.get().nukeExplosionPowerLimit());
        return new PayloadMetrics((float) Math.min(power, limit), Math.min(128, radRange));
    }

    public float computeBlastPower() {
        return computePayload().power();
    }

    public int computeRadiationRange() {
        return computePayload().radiationRange();
    }

    public static boolean isExplosiveItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!"ic2port".equals(id.getNamespace())) return false;
        String path = id.getPath();
        return "industrial_tnt".equals(path) || "itnt".equals(path);
    }

    public static boolean isNuclearFuel(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!"ic2port".equals(id.getNamespace())) return false;
        String path = id.getPath();
        return path.equals("uranium_block") || path.equals("uranium_238")
                || path.equals("small_uranium_235") || path.equals("tiny_uranium_235")
                || path.equals("uranium_235") || path.equals("uranium_pellet")
                || path.equals("small_plutonium") || path.equals("tiny_plutonium")
                || path.equals("plutonium")
                || path.equals("mox_fuel") || path.equals("mox_pellet")
                || path.equals("mox_nuclear_fuel") || path.equals("enriched_uranium_nuclear_fuel")
                || path.equals("uranium_fuel_ingot") || path.equals("mox_fuel_ingot")
                || path.equals("uranium_fuel_rod") || path.equals("dual_uranium_fuel_rod")
                || path.equals("quad_uranium_fuel_rod") || path.equals("mox_fuel_rod")
                || path.equals("dual_mox_fuel_rod") || path.equals("quad_mox_fuel_rod");
    }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {ListTag list = new ListTag();
        for (int i = 0; i < SIZE; i++) {
            CompoundTag entry = new CompoundTag();
            entry.putByte("Slot", (byte) i);
            if (!inventory[i].isEmpty()) com.ic2port.fabric.v26.util.ItemNbt1206.encodeItemInto(inventory[i], entry);
            list.add(entry);
        }
        nbt.put("Items", list);
        if (placerUuid != null) com.ic2port.fabric.v26.util.Nbt121.putUuid(nbt, "placer", placerUuid);
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {Arrays.fill(inventory, ItemStack.EMPTY);
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {Arrays.fill(inventory, ItemStack.EMPTY);*///? }
        placerUuid = com.ic2port.fabric.v26.util.Nbt121.containsUuid(nbt, "placer") ? com.ic2port.fabric.v26.util.Nbt121.getUuid(nbt, "placer") : null;
        ListTag list = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "Items", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = com.ic2port.fabric.v26.util.Nbt121.listCompound(list, i);
            int slot = com.ic2port.fabric.v26.util.Nbt121.getByte(entry, "Slot") & 255;
            if (!entry.contains("id")) continue;
            ItemStack loaded = com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, entry);
            if (slot < SIZE) {
                inventory[slot] = loaded;
            } else if (slot < 9 && isExplosiveItem(loaded)) {
                if (inventory[EXPLOSIVE_SLOT].isEmpty()) {
                    inventory[EXPLOSIVE_SLOT] = loaded;
                } else if (ItemStack.isSameItemSameComponents(inventory[EXPLOSIVE_SLOT], loaded)) {
                    int merged = Math.min(inventory[EXPLOSIVE_SLOT].getMaxStackSize(),
                            inventory[EXPLOSIVE_SLOT].getCount() + loaded.getCount());
                    inventory[EXPLOSIVE_SLOT].setCount(merged);
                }
            }
        }
    }

    @Override public Component getDisplayName() { return Component.translatable("block.ic2port.nuke"); }
    @Override public AbstractContainerMenu createMenu(int syncId, Inventory inv, Player player) {
        return new NukeScreenHandler1201(syncId, inv, this, properties);
    }

    @Override public int getContainerSize() { return SIZE; }
    @Override public boolean isEmpty() {
        for (ItemStack s : inventory) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getItem(int slot) { return slot >= 0 && slot < SIZE ? inventory[slot] : ItemStack.EMPTY; }
    @Override public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0 || inventory[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack out = inventory[slot].split(amount);
        if (inventory[slot].isEmpty()) inventory[slot] = ItemStack.EMPTY;
        setChanged();
        return out;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack out = inventory[slot];
        inventory[slot] = ItemStack.EMPTY;
        setChanged();
        return out;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        inventory[slot] = stack;
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }
    @Override public boolean stillValid(Player player) {
        return level != null && player.level() == level && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == FUEL_SLOT) return isNuclearFuel(stack);
        if (slot == EXPLOSIVE_SLOT) return isExplosiveItem(stack);
        return false;
    }
    @Override public int[] getSlotsForFace(net.minecraft.core.Direction side) { return ALL_SLOTS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, net.minecraft.core.Direction dir) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, net.minecraft.core.Direction dir) { return dir != null && dir == net.minecraft.core.Direction.DOWN; }
    @Override public void clearContent() { Arrays.fill(inventory, ItemStack.EMPTY); setChanged(); }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            if (NukeBlock1201.hasPendingChainPayload(level, pos)) {
                clearContent();
            } else {
                net.minecraft.world.Containers.dropContents(level, pos, this); clearContent();
            }
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
