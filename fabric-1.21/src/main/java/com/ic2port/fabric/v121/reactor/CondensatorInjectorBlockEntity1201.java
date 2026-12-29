package com.ic2port.fabric.v121.reactor;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.reactor.ComponentState;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.core.reactor.ReactorLayout;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v121.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v121.screen.CondensatorInjectorScreenHandler1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.Arrays;
import com.ic2port.fabric.v121.recipe.TagRecipeResolver1201;
import com.ic2port.fabric.v121.screen.EnergyProperties1201;
import net.minecraft.block.Block;

/**
 * Reactor Condensator Injector (rci_rsh / rci_lzh): supplies Redstone or Lapis
 * automatically to repair matching condensators inside an adjacent Nuclear Reactor.
 */
public final class CondensatorInjectorBlockEntity1201 extends BlockEntity
        implements SidedInventory, NamedScreenHandlerFactory, EnergyNodeProvider1201 {
    public static final int SIZE = 9;
    public static final long EU_CAPACITY = 48_000L;
    public static final long EU_PER_REPAIR = 1_000L;
    private static final int[] ALL_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};

    private final String injectorId;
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

    public CondensatorInjectorBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.RCI_ENTITY, pos, state);
        this.injectorId = Registries.BLOCK.getId(state.getBlock()).getPath();
        Arrays.fill(inventory, ItemStack.EMPTY);
    }

    public String injectorId() { return injectorId; }
    public int repairedTotal() { return repairedTotal; }

    public Direction facing() {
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
                world.setBlockState(pos, state.with(CondensatorInjectorBlock1201.LIT, lit), Block.NOTIFY_LISTENERS);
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
                if (st.isOf(Items.REDSTONE_BLOCK) || st.isIn(TagRecipeResolver1201.ITEM_REDSTONE_BLOCK)) {
                    value = maxDmg;
                } else if (st.isOf(Items.REDSTONE) || st.isIn(TagRecipeResolver1201.ITEM_REDSTONE)
                        || st.isIn(TagRecipeResolver1201.ITEM_REDSTONE_FLAT)) {
                    value = 10_000;
                }
            } else {
                if (st.isOf(Items.LAPIS_BLOCK) || st.isIn(TagRecipeResolver1201.ITEM_LAPIS_BLOCK)) {
                    value = maxDmg;
                } else if (st.isOf(Items.LAPIS_LAZULI) || st.isIn(TagRecipeResolver1201.ITEM_LAPIS_GEM)
                        || st.isIn(TagRecipeResolver1201.ITEM_LAPIS_DUST)
                        || st.isIn(TagRecipeResolver1201.ITEM_LAPIS_DUST_FLAT)) {
                    value = 40_000;
                } else if (st.isOf(Items.REDSTONE_BLOCK) || st.isIn(TagRecipeResolver1201.ITEM_REDSTONE_BLOCK)) {
                    value = 45_000;
                } else if (st.isOf(Items.REDSTONE) || st.isIn(TagRecipeResolver1201.ITEM_REDSTONE)
                        || st.isIn(TagRecipeResolver1201.ITEM_REDSTONE_FLAT)) {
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
        if (!world.isChunkLoaded(adj)) return null;
        BlockEntity be = world.getBlockEntity(adj);
        if (be instanceof ReactorBlockEntity1201 r) return r;
        if (be instanceof ReactorPortBlockEntity1201) {
            ReactorBlockEntity1201 core = ReactorPortBlock1201.findCoreReactor(world, adj);
            if (core != null) return core;
        }
        if (be instanceof ReactorChamberBlockEntity1201) {
            for (Direction cd : Direction.values()) {
                BlockPos core = adj.offset(cd);
                if (world.isChunkLoaded(core) && world.getBlockEntity(core) instanceof ReactorBlockEntity1201 r2) {
                    return r2;
                }
            }
        }
        return null;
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
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {nbt.putLong("stored", energy.buffer().stored());
        nbt.putInt("repairedTotal", repairedTotal);
        NbtList list = new NbtList();
        for (int i = 0; i < SIZE; i++) {
            if (!inventory[i].isEmpty()) {
                NbtCompound entry = new NbtCompound();
                entry.putByte("Slot", (byte) i);
                com.ic2port.fabric.v121.util.ItemNbt1206.encodeItemInto(inventory[i], entry);
                list.add(entry);
            }
        }
        nbt.put("Items", list);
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
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {energy.buffer().setStored(Math.max(0L, Math.min(EU_CAPACITY, com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "stored"))));
        repairedTotal = Math.max(0, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "repairedTotal"));
        Arrays.fill(inventory, ItemStack.EMPTY);
        NbtList list = com.ic2port.fabric.v121.util.Nbt121.getList(nbt, "Items", 10);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound entry = com.ic2port.fabric.v121.util.Nbt121.listCompound(list, i);
            int slot = com.ic2port.fabric.v121.util.Nbt121.getByte(entry, "Slot") & 255;
            if (slot < SIZE && entry.contains("id")) inventory[slot] = com.ic2port.fabric.v121.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, entry);
        }
    }

    @Override public Text getDisplayName() { return Text.translatable("block.ic2port." + injectorId); }
    @Override public ScreenHandler createMenu(int syncId, PlayerInventory inv, PlayerEntity player) {
        return new CondensatorInjectorScreenHandler1201(syncId, inv, this, properties);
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
    @Override public void clear() { Arrays.fill(inventory, ItemStack.EMPTY); markDirty(); }
    @Override public int[] getAvailableSlots(Direction side) { return ALL_SLOTS; }
    @Override public boolean isValid(int slot, ItemStack stack) {
        if (stack.isEmpty() || slot < 0 || slot >= SIZE) return false;
        return isRepairItem("rci_lzh".equals(injectorId), stack);
    }

    public static boolean isRepairItem(boolean isLzh, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (isLzh) {
            return stack.isOf(Items.LAPIS_BLOCK)
                    || stack.isIn(TagRecipeResolver1201.ITEM_LAPIS_BLOCK)
                    || stack.isOf(Items.LAPIS_LAZULI)
                    || stack.isIn(TagRecipeResolver1201.ITEM_LAPIS_GEM)
                    || stack.isIn(TagRecipeResolver1201.ITEM_LAPIS_DUST)
                    || stack.isIn(TagRecipeResolver1201.ITEM_LAPIS_DUST_FLAT)
                    || stack.isOf(Items.REDSTONE_BLOCK)
                    || stack.isIn(TagRecipeResolver1201.ITEM_REDSTONE_BLOCK)
                    || stack.isOf(Items.REDSTONE)
                    || stack.isIn(TagRecipeResolver1201.ITEM_REDSTONE)
                    || stack.isIn(TagRecipeResolver1201.ITEM_REDSTONE_FLAT);
        }
        return stack.isOf(Items.REDSTONE_BLOCK)
                || stack.isIn(TagRecipeResolver1201.ITEM_REDSTONE_BLOCK)
                || stack.isOf(Items.REDSTONE)
                || stack.isIn(TagRecipeResolver1201.ITEM_REDSTONE)
                || stack.isIn(TagRecipeResolver1201.ITEM_REDSTONE_FLAT);
    }
    @Override public boolean canInsert(int slot, ItemStack stack, Direction side) {
        return isValid(slot, stack);
    }
    @Override public boolean canExtract(int slot, ItemStack stack, Direction side) { return false; }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
        if (world != null && !world.isClient && !oldState.isOf(world.getBlockState(pos).getBlock())) {
            net.minecraft.util.ItemScatterer.spawn(world, pos, this); clear();
        }
        super.onBlockReplaced(pos, oldState);
    }*/
    //? }
}
