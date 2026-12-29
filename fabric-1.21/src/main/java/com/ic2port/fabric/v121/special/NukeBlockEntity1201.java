package com.ic2port.fabric.v121.special;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.config.Ic2Config1201;
import com.ic2port.fabric.v121.screen.NukeScreenHandler1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.Arrays;
import java.util.UUID;

/** Block entity matching original nuke.xml & TileEntityNuke (1 inside fuel slot + 1 shared outside iTNT slot). */
public final class NukeBlockEntity1201 extends BlockEntity implements net.minecraft.inventory.SidedInventory, NamedScreenHandlerFactory {
    private static final int[] ALL_SLOTS = {0, 1};
    public static final int FUEL_SLOT = 0;
    public static final int EXPLOSIVE_SLOT = 1;
    public static final int SIZE = 2;

    private record PayloadMetrics(float power, int radiationRange) { }

    private final ItemStack[] inventory = new ItemStack[SIZE];
    @org.jetbrains.annotations.Nullable
    private UUID placerUuid;
    private final PropertyDelegate properties = new PropertyDelegate() {
        @Override public int get(int index) {
            PayloadMetrics metrics = computePayload();
            return switch (index) {
                case 0 -> Math.max(0, Math.round(metrics.power()));
                case 1 -> metrics.radiationRange();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int size() { return 2; }
    };

    public NukeBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.NUKE_ENTITY, pos, state);
        Arrays.fill(inventory, ItemStack.EMPTY);
    }

    @org.jetbrains.annotations.Nullable
    public UUID placerUuid() { return placerUuid; }

    public void setPlacerUuid(@org.jetbrains.annotations.Nullable UUID uuid) {
        this.placerUuid = uuid;
        markDirty();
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
            String path = Registries.ITEM.getId(fuel.getItem()).getPath();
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
        var id = Registries.ITEM.getId(stack.getItem());
        if (!"ic2port".equals(id.getNamespace())) return false;
        String path = id.getPath();
        return "industrial_tnt".equals(path) || "itnt".equals(path);
    }

    public static boolean isNuclearFuel(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var id = Registries.ITEM.getId(stack.getItem());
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
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {NbtList list = new NbtList();
        for (int i = 0; i < SIZE; i++) {
            NbtCompound entry = new NbtCompound();
            entry.putByte("Slot", (byte) i);
            if (!inventory[i].isEmpty()) com.ic2port.fabric.v121.util.ItemNbt1206.encodeItemInto(inventory[i], entry);
            list.add(entry);
        }
        nbt.put("Items", list);
        if (placerUuid != null) com.ic2port.fabric.v121.util.Nbt121.putUuid(nbt, "placer", placerUuid);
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
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {Arrays.fill(inventory, ItemStack.EMPTY);
        placerUuid = com.ic2port.fabric.v121.util.Nbt121.containsUuid(nbt, "placer") ? com.ic2port.fabric.v121.util.Nbt121.getUuid(nbt, "placer") : null;
        NbtList list = com.ic2port.fabric.v121.util.Nbt121.getList(nbt, "Items", 10);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound entry = com.ic2port.fabric.v121.util.Nbt121.listCompound(list, i);
            int slot = com.ic2port.fabric.v121.util.Nbt121.getByte(entry, "Slot") & 255;
            if (!entry.contains("id")) continue;
            ItemStack loaded = com.ic2port.fabric.v121.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, entry);
            if (slot < SIZE) {
                inventory[slot] = loaded;
            } else if (slot < 9 && isExplosiveItem(loaded)) {
                if (inventory[EXPLOSIVE_SLOT].isEmpty()) {
                    inventory[EXPLOSIVE_SLOT] = loaded;
                } else if (ItemStack.areItemsAndComponentsEqual(inventory[EXPLOSIVE_SLOT], loaded)) {
                    int merged = Math.min(inventory[EXPLOSIVE_SLOT].getMaxCount(),
                            inventory[EXPLOSIVE_SLOT].getCount() + loaded.getCount());
                    inventory[EXPLOSIVE_SLOT].setCount(merged);
                }
            }
        }
    }

    @Override public Text getDisplayName() { return Text.translatable("block.ic2port.nuke"); }
    @Override public ScreenHandler createMenu(int syncId, PlayerInventory inv, PlayerEntity player) {
        return new NukeScreenHandler1201(syncId, inv, this, properties);
    }

    @Override public int size() { return SIZE; }
    @Override public boolean isEmpty() {
        for (ItemStack s : inventory) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getStack(int slot) { return slot >= 0 && slot < SIZE ? inventory[slot] : ItemStack.EMPTY; }
    @Override public ItemStack removeStack(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0 || inventory[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack out = inventory[slot].split(amount);
        if (inventory[slot].isEmpty()) inventory[slot] = ItemStack.EMPTY;
        markDirty();
        return out;
    }
    @Override public ItemStack removeStack(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack out = inventory[slot];
        inventory[slot] = ItemStack.EMPTY;
        markDirty();
        return out;
    }
    @Override public void setStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        inventory[slot] = stack;
        if (stack.getCount() > getMaxCountPerStack()) stack.setCount(getMaxCountPerStack());
        markDirty();
    }
    @Override public boolean canPlayerUse(PlayerEntity player) {
        return world != null && com.ic2port.fabric.v121.util.World121.entityWorld(player) == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public boolean isValid(int slot, ItemStack stack) {
        if (slot == FUEL_SLOT) return isNuclearFuel(stack);
        if (slot == EXPLOSIVE_SLOT) return isExplosiveItem(stack);
        return false;
    }
    @Override public int[] getAvailableSlots(net.minecraft.util.math.Direction side) { return ALL_SLOTS; }
    @Override public boolean canInsert(int slot, ItemStack stack, net.minecraft.util.math.Direction dir) { return isValid(slot, stack); }
    @Override public boolean canExtract(int slot, ItemStack stack, net.minecraft.util.math.Direction dir) { return dir != null && dir == net.minecraft.util.math.Direction.DOWN; }
    @Override public void clear() { Arrays.fill(inventory, ItemStack.EMPTY); markDirty(); }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
        if (world != null && !world.isClient && !oldState.isOf(world.getBlockState(pos).getBlock())) {
            if (NukeBlock1201.hasPendingChainPayload(world, pos)) {
                clear();
            } else {
                net.minecraft.util.ItemScatterer.spawn(world, pos, this); clear();
            }
        }
        super.onBlockReplaced(pos, oldState);
    }*/
    //? }
}
