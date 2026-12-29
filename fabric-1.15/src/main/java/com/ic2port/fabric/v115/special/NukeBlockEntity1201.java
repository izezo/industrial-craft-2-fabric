package com.ic2port.fabric.v115.special;

import com.ic2port.fabric.v115.ModBlocks1201;
import com.ic2port.fabric.v115.config.Ic2Config1201;
import com.ic2port.fabric.v115.screen.NukeScreenHandler1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import com.ic2port.fabric.v115.util.Reg119;
import net.minecraft.container.NameableContainerFactory;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.Container;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.Arrays;
import java.util.UUID;

/** Block entity matching original nuke.xml & TileEntityNuke (1 inside fuel slot + 1 shared outside iTNT slot). */
public final class NukeBlockEntity1201 extends BlockEntity implements net.minecraft.inventory.SidedInventory, NameableContainerFactory {
    private static final int[] ALL_SLOTS = {0, 1};
    public static final int FUEL_SLOT = 0;
    public static final int EXPLOSIVE_SLOT = 1;
    public static final int SIZE = 2;

    private static final class PayloadMetrics {
    private final float power;
    private final int radiationRange;
    private PayloadMetrics(float power, int radiationRange) {
        this.power = power;
        this.radiationRange = radiationRange;
    }
    public float power() { return this.power; }
    public int radiationRange() { return this.radiationRange; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PayloadMetrics)) return false;
        PayloadMetrics that = (PayloadMetrics) o;
        return java.util.Objects.equals(this.power, that.power) && java.util.Objects.equals(this.radiationRange, that.radiationRange);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.power, this.radiationRange); }
    @Override public String toString() { return "PayloadMetrics[power=" + this.power + ", radiationRange=" + this.radiationRange + "]"; }
}

    private final ItemStack[] inventory = new ItemStack[SIZE];
    @org.jetbrains.annotations.Nullable
    private UUID placerUuid;
    private final PropertyDelegate properties = new PropertyDelegate() {
        @Override public int get(int index) {
            PayloadMetrics metrics = computePayload();
            switch (index) {
    case 0:
return Math.max(0, Math.round(metrics.power()));
    case 1:
return metrics.radiationRange();
    default:
return 0;
}
        }
        @Override public void set(int index, int value) { }
        @Override public int size() { return 2; }
    };

    public NukeBlockEntity1201() {
        super(ModBlocks1201.NUKE_ENTITY);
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
            String path = Reg119.ITEM.getId(fuel.getItem()).getPath();
            switch (path) {
    case "uranium_238":
        radRange = outside;
        break;
    case "uranium_block":
        radRange = outside * 6;
        break;
    case "small_uranium_235":
    case "tiny_uranium_235":
        {
            radRange = outside * 2;
                    if (outside >= 64) power += (1.0 / 18.0) * Math.pow(inside, 1.6);
        }
        break;
    case "uranium_235":
        {
            radRange = outside * 2;
                    if (outside >= 32) power += 0.5 * Math.pow(inside, 1.4);
        }
        break;
    case "small_plutonium":
    case "tiny_plutonium":
        {
            radRange = outside * 3;
                    if (outside >= 32) power += (1.0 / 18.0) * Math.pow(inside, 2.0);
        }
        break;
    case "plutonium":
        {
            radRange = outside * 4;
                    if (outside >= 16) power += 0.5 * Math.pow(inside, 1.8);
        }
        break;
    default:
        {
            if (path.contains("mox")) {
                        radRange = outside * 3;
                        if (outside >= 16) power += 0.4 * Math.pow(inside, 1.6);
                    } else {
                        radRange = outside * 2;
                        if (outside >= 32) power += 0.5 * Math.pow(inside, 1.4);
                    }
        }
        break;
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
        net.minecraft.util.Identifier id = Reg119.ITEM.getId(stack.getItem());
        if (!"ic2port".equals(id.getNamespace())) return false;
        String path = id.getPath();
        return "industrial_tnt".equals(path) || "itnt".equals(path);
    }

    public static boolean isNuclearFuel(ItemStack stack) {
        if (stack.isEmpty()) return false;
        net.minecraft.util.Identifier id = Reg119.ITEM.getId(stack.getItem());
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

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        ListTag list = new ListTag();
        for (int i = 0; i < SIZE; i++) {
            CompoundTag entry = new CompoundTag();
            entry.putByte("Slot", (byte) i);
            if (!inventory[i].isEmpty()) inventory[i].toTag(entry);
            list.add(entry);
        }
        nbt.put("Items", list);
        if (placerUuid != null) nbt.putUuid("placer", placerUuid);
    

        return nbt;

    }

    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        Arrays.fill(inventory, ItemStack.EMPTY);
        placerUuid = nbt.containsUuid("placer") ? nbt.getUuid("placer") : null;
        ListTag list = nbt.getList("Items", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            if (!entry.contains("id")) continue;
            ItemStack loaded = ItemStack.fromTag(entry);
            if (slot < SIZE) {
                inventory[slot] = loaded;
            } else if (slot < 9 && isExplosiveItem(loaded)) {
                if (inventory[EXPLOSIVE_SLOT].isEmpty()) {
                    inventory[EXPLOSIVE_SLOT] = loaded;
                } else if (com.ic2port.fabric.v115.util.Misc116.canCombine(inventory[EXPLOSIVE_SLOT], loaded)) {
                    int merged = Math.min(inventory[EXPLOSIVE_SLOT].getMaxCount(),
                            inventory[EXPLOSIVE_SLOT].getCount() + loaded.getCount());
                    inventory[EXPLOSIVE_SLOT].setCount(merged);
                }
            }
        }
    }

    @Override public Text getDisplayName() { return com.ic2port.fabric.v115.util.Text119.translatable("block.ic2port.nuke"); }
    @Override public Container createMenu(int syncId, PlayerInventory inv, PlayerEntity player) {
        return new NukeScreenHandler1201(syncId, inv, this, properties);
    }

    @Override public int getInvSize() { return SIZE; }
    @Override public boolean isInvEmpty() {
        for (ItemStack s : inventory) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getInvStack(int slot) { return slot >= 0 && slot < SIZE ? inventory[slot] : ItemStack.EMPTY; }
    @Override public ItemStack takeInvStack(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0 || inventory[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack out = inventory[slot].split(amount);
        if (inventory[slot].isEmpty()) inventory[slot] = ItemStack.EMPTY;
        markDirty();
        return out;
    }
    @Override public ItemStack removeInvStack(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack out = inventory[slot];
        inventory[slot] = ItemStack.EMPTY;
        markDirty();
        return out;
    }
    @Override public void setInvStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        inventory[slot] = stack;
        if (stack.getCount() > getInvMaxStackAmount()) stack.setCount(getInvMaxStackAmount());
        markDirty();
    }
    @Override public boolean canPlayerUseInv(PlayerEntity player) {
        return world != null && player.world == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
        if (slot == FUEL_SLOT) return isNuclearFuel(stack);
        if (slot == EXPLOSIVE_SLOT) return isExplosiveItem(stack);
        return false;
    }
    @Override public int[] getInvAvailableSlots(net.minecraft.util.math.Direction side) { return ALL_SLOTS; }
    @Override public boolean canInsertInvStack(int slot, ItemStack stack, net.minecraft.util.math.Direction dir) { return isValidInvStack(slot, stack); }
    @Override public boolean canExtractInvStack(int slot, ItemStack stack, net.minecraft.util.math.Direction dir) { return dir != null && dir == net.minecraft.util.math.Direction.DOWN; }
    @Override public void clear() { Arrays.fill(inventory, ItemStack.EMPTY); markDirty(); }
}
