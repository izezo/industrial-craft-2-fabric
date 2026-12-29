package com.ic2port.fabric.v114.reactor;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.reactor.ComponentState;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.core.reactor.ReactorLayout;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v114.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v114.screen.CondensatorInjectorScreenHandler1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.container.NameableContainerFactory;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.Container;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.Arrays;
import com.ic2port.fabric.v114.recipe.TagRecipeResolver1201;
import com.ic2port.fabric.v114.screen.EnergyProperties1201;
import net.minecraft.block.Block;

/**
 * Reactor Condensator Injector (rci_rsh / rci_lzh): supplies Redstone or Lapis
 * automatically to repair matching condensators inside an adjacent Nuclear Reactor.
 */
public final class CondensatorInjectorBlockEntity1201 extends BlockEntity implements SidedInventory, NameableContainerFactory, EnergyNodeProvider1201, net.minecraft.util.Tickable{
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }

    public static final int SIZE = 9;
    public static final long EU_CAPACITY = 48_000L;
    public static final long EU_PER_REPAIR = 1_000L;
    private static final int[] ALL_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};

    private String injectorId;
    private final BufferedEnergyNode energy = new BufferedEnergyNode(VoltageTier.MV, EU_CAPACITY);
    private final ItemStack[] inventory = new ItemStack[SIZE];
    private int tickCounter;
    private int repairedTotal;
    private int activeTicks;

    private final PropertyDelegate properties = new PropertyDelegate() {
        @Override public int get(int index) {
            if (index == 0) return EnergyProperties1201.low16(repairedTotal);
            if (index == 1) return "rci_lzh".equals(injectorId) ? 1 : 0;
            if (index == 2) return EnergyProperties1201.high16(repairedTotal);
            if (index == 3) return EnergyProperties1201.low16(energy.buffer().stored());
            if (index == 4) return EnergyProperties1201.high16(energy.buffer().stored());
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int size() { return 5; }
    };

    public CondensatorInjectorBlockEntity1201() { this(ModBlocks1201.blockById("rci_lzh").getDefaultState()); }
    public CondensatorInjectorBlockEntity1201(BlockState state) {
        super(ModBlocks1201.RCI_ENTITY);
        this.injectorId = Reg119.BLOCK.getId(state.getBlock()).getPath();
        Arrays.fill(inventory, ItemStack.EMPTY);
    }

    public String injectorId() { return injectorId; }
    public int repairedTotal() { return repairedTotal; }

    public Direction facing() {
        if (!hasWorld()) return Direction.NORTH;
        BlockState state = getCachedState();
        return state.contains(CondensatorInjectorBlock1201.FACING)
                ? state.get(CondensatorInjectorBlock1201.FACING) : Direction.NORTH;
    }

    @Override public EnergyNode energyNode() { return energy; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean isDirectional() { return true; }
    @Override public boolean canEmitTo(Direction side) { return false; }
    @Override public boolean canAcceptFrom(Direction side) { return side != facing().getOpposite(); }

    public static void tick(World world, BlockPos pos, BlockState state, CondensatorInjectorBlockEntity1201 rci) {
        if (world.isClient) return;
        if (rci.activeTicks > 0) rci.activeTicks--;
        if (++rci.tickCounter >= 20) {
            rci.tickCounter = 0;
            if (rci.tryRepairAdjacentReactor(world, pos)) {
                rci.activeTicks = 40;
            }
        }
        if (state.contains(CondensatorInjectorBlock1201.LIT)) {
            boolean lit = rci.activeTicks > 0;
            if (state.get(CondensatorInjectorBlock1201.LIT) != lit) {
                world.setBlockState(pos, state.with(CondensatorInjectorBlock1201.LIT, lit), 2);
            }
        }
        WorldEnergyNetworks1201.get(world).networkFor(pos);
    }

    public boolean tryRepairAdjacentReactor(World world, BlockPos pos) {
        if (energy.buffer().stored() < EU_PER_REPAIR) return false;
        ReactorBlockEntity1201 reactor = findTargetReactor(world, pos, facing().getOpposite());
        if (reactor == null) return false;
        boolean lzh = "rci_lzh".equals(injectorId);
        String targetComp = lzh ? "lzh_condensator" : "rsh_condensator";
        ReactorComponents.Component compDef = ReactorComponents.find(targetComp);
        int maxDmg = compDef != null && compDef.maxDamage() > 0 ? compDef.maxDamage() : (lzh ? 100_000 : 20_000);
        ReactorLayout layout = reactor.layout();
        boolean repairedAny = false;
        for (int slot = 0; slot < ReactorLayout.SLOTS; slot++) {
            if (!layout.isSlotActive(slot) || !targetComp.equals(layout.get(slot))) continue;
            ComponentState cs = layout.getState(slot);
            if (cs == null) continue;
            long wear = (long) cs.damage() + cs.storedHeat();
            if (wear * 100L <= (long) maxDmg * 85L) continue;
            if (energy.buffer().stored() < EU_PER_REPAIR) break;
            int repairBudget = consumeReagent(lzh, maxDmg);
            if (repairBudget <= 0) break;
            energy.buffer().extract(EU_PER_REPAIR);
            long curHeat = cs.storedHeat();
            long healHeat = Math.min(curHeat, repairBudget);
            int curDmg = cs.damage();
            int healDmg = Math.min(curDmg, (int) (repairBudget - healHeat));
            int healed = (int) Math.min(Integer.MAX_VALUE - repairedTotal, healHeat + healDmg);
            repairedTotal += healed;
            cs.restore(curDmg - healDmg, curHeat - healHeat);
            repairedAny = true;
        }
        if (repairedAny) {
            reactor.markDirty();
            markDirty();
        }
        return repairedAny;
    }

    private int consumeReagent(boolean lzh, int maxDmg) {
        for (int i = 0; i < SIZE; i++) {
            ItemStack st = inventory[i];
            if (st.isEmpty()) continue;
            int value = 0;
            if (!lzh) {
                if (com.ic2port.fabric.v114.util.Misc116.isOf(st, Items.REDSTONE_BLOCK) || com.ic2port.fabric.v114.util.Misc116.isIn(st, TagRecipeResolver1201.ITEM_REDSTONE_BLOCK)) {
                    value = maxDmg;
                } else if (com.ic2port.fabric.v114.util.Misc116.isOf(st, Items.REDSTONE) || com.ic2port.fabric.v114.util.Misc116.isIn(st, TagRecipeResolver1201.ITEM_REDSTONE)
                        || com.ic2port.fabric.v114.util.Misc116.isIn(st, TagRecipeResolver1201.ITEM_REDSTONE_FLAT)) {
                    value = 10_000;
                }
            } else {
                if (com.ic2port.fabric.v114.util.Misc116.isOf(st, Items.LAPIS_BLOCK) || com.ic2port.fabric.v114.util.Misc116.isIn(st, TagRecipeResolver1201.ITEM_LAPIS_BLOCK)) {
                    value = maxDmg;
                } else if (com.ic2port.fabric.v114.util.Misc116.isOf(st, Items.LAPIS_LAZULI) || com.ic2port.fabric.v114.util.Misc116.isIn(st, TagRecipeResolver1201.ITEM_LAPIS_GEM)
                        || com.ic2port.fabric.v114.util.Misc116.isIn(st, TagRecipeResolver1201.ITEM_LAPIS_DUST)
                        || com.ic2port.fabric.v114.util.Misc116.isIn(st, TagRecipeResolver1201.ITEM_LAPIS_DUST_FLAT)) {
                    value = 40_000;
                } else if (com.ic2port.fabric.v114.util.Misc116.isOf(st, Items.REDSTONE_BLOCK) || com.ic2port.fabric.v114.util.Misc116.isIn(st, TagRecipeResolver1201.ITEM_REDSTONE_BLOCK)) {
                    value = 45_000;
                } else if (com.ic2port.fabric.v114.util.Misc116.isOf(st, Items.REDSTONE) || com.ic2port.fabric.v114.util.Misc116.isIn(st, TagRecipeResolver1201.ITEM_REDSTONE)
                        || com.ic2port.fabric.v114.util.Misc116.isIn(st, TagRecipeResolver1201.ITEM_REDSTONE_FLAT)) {
                    value = 5_000;
                }
            }
            if (value > 0) {
                st.decrement(1);
                if (st.isEmpty()) inventory[i] = ItemStack.EMPTY;
                return value;
            }
        }
        return 0;
    }

    private static ReactorBlockEntity1201 findTargetReactor(World world, BlockPos pos, Direction targetDir) {
        BlockPos adj = pos.offset(targetDir);
        if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj)) return null;
        BlockEntity be = world.getBlockEntity(adj);
        if (be instanceof ReactorBlockEntity1201) { ReactorBlockEntity1201 r = (ReactorBlockEntity1201) (be); return r; }
        if (be instanceof ReactorPortBlockEntity1201) {
            ReactorBlockEntity1201 core = ReactorPortBlock1201.findCoreReactor(world, adj);
            if (core != null) return core;
        }
        if (be instanceof ReactorChamberBlockEntity1201) {
            for (Direction cd : Direction.values()) {
                BlockPos core = adj.offset(cd);
                if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, core) && world.getBlockEntity(core) instanceof ReactorBlockEntity1201) { ReactorBlockEntity1201 r2 = (ReactorBlockEntity1201) (world.getBlockEntity(core)); 
                    return r2;
                }
            }
        }
        return null;
    }

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        if (injectorId != null) nbt.putString("injectorId", injectorId);
        nbt.putLong("stored", energy.buffer().stored());
        nbt.putInt("repairedTotal", repairedTotal);
        ListTag list = new ListTag();
        for (int i = 0; i < SIZE; i++) {
            if (!inventory[i].isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putByte("Slot", (byte) i);
                inventory[i].toTag(entry);
                list.add(entry);
            }
        }
        nbt.put("Items", list);
    

        return nbt;

    }

    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        BlockState state = hasWorld() ? getCachedState() : null;
        if (state != null) {
            this.injectorId = Reg119.BLOCK.getId(state.getBlock()).getPath();
        } else if (nbt.contains("injectorId")) {
            this.injectorId = nbt.getString("injectorId");
        }
        energy.buffer().setStored(Math.max(0L, Math.min(EU_CAPACITY, nbt.getLong("stored"))));
        repairedTotal = Math.max(0, nbt.getInt("repairedTotal"));
        Arrays.fill(inventory, ItemStack.EMPTY);
        ListTag list = nbt.getList("Items", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot < SIZE && entry.contains("id")) inventory[slot] = ItemStack.fromTag(entry);
        }
    }

    @Override public Text getDisplayName() { return com.ic2port.fabric.v114.util.Text119.translatable("block.ic2port." + injectorId); }
    @Override public Container createMenu(int syncId, PlayerInventory inv, PlayerEntity player) {
        return new CondensatorInjectorScreenHandler1201(syncId, inv, this, properties);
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
    @Override public void clear() { Arrays.fill(inventory, ItemStack.EMPTY); markDirty(); }
    @Override public int[] getInvAvailableSlots(Direction side) { return ALL_SLOTS; }
    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
        if (stack.isEmpty() || slot < 0 || slot >= SIZE) return false;
        return isRepairItem("rci_lzh".equals(injectorId), stack);
    }

    public static boolean isRepairItem(boolean isLzh, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (isLzh) {
            return com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.LAPIS_BLOCK)
                    || com.ic2port.fabric.v114.util.Misc116.isIn(stack, TagRecipeResolver1201.ITEM_LAPIS_BLOCK)
                    || com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.LAPIS_LAZULI)
                    || com.ic2port.fabric.v114.util.Misc116.isIn(stack, TagRecipeResolver1201.ITEM_LAPIS_GEM)
                    || com.ic2port.fabric.v114.util.Misc116.isIn(stack, TagRecipeResolver1201.ITEM_LAPIS_DUST)
                    || com.ic2port.fabric.v114.util.Misc116.isIn(stack, TagRecipeResolver1201.ITEM_LAPIS_DUST_FLAT)
                    || com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.REDSTONE_BLOCK)
                    || com.ic2port.fabric.v114.util.Misc116.isIn(stack, TagRecipeResolver1201.ITEM_REDSTONE_BLOCK)
                    || com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.REDSTONE)
                    || com.ic2port.fabric.v114.util.Misc116.isIn(stack, TagRecipeResolver1201.ITEM_REDSTONE)
                    || com.ic2port.fabric.v114.util.Misc116.isIn(stack, TagRecipeResolver1201.ITEM_REDSTONE_FLAT);
        }
        return com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.REDSTONE_BLOCK)
                || com.ic2port.fabric.v114.util.Misc116.isIn(stack, TagRecipeResolver1201.ITEM_REDSTONE_BLOCK)
                || com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.REDSTONE)
                || com.ic2port.fabric.v114.util.Misc116.isIn(stack, TagRecipeResolver1201.ITEM_REDSTONE)
                || com.ic2port.fabric.v114.util.Misc116.isIn(stack, TagRecipeResolver1201.ITEM_REDSTONE_FLAT);
    }
    @Override public boolean canInsertInvStack(int slot, ItemStack stack, Direction side) {
        return isValidInvStack(slot, stack);
    }
    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction side) { return false; }
}
