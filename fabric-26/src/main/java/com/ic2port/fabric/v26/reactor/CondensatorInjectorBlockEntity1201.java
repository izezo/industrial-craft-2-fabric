package com.ic2port.fabric.v26.reactor;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.reactor.ComponentState;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.core.reactor.ReactorLayout;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v26.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v26.screen.CondensatorInjectorScreenHandler1201;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.ic2port.fabric.v26.recipe.TagRecipeResolver1201;
import com.ic2port.fabric.v26.screen.EnergyProperties1201;

/**
 * Reactor Condensator Injector (rci_rsh / rci_lzh): supplies Redstone or Lapis
 * automatically to repair matching condensators inside an adjacent Nuclear Reactor.
 */
public final class CondensatorInjectorBlockEntity1201 extends BlockEntity
        implements WorldlyContainer, MenuProvider, EnergyNodeProvider1201 {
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

    private final ContainerData properties = new ContainerData() {
        @Override public int get(int index) {
            if (index == 0) return EnergyProperties1201.low16(repairedTotal);
            if (index == 1) return "rci_lzh".equals(injectorId) ? 1 : 0;
            if (index == 2) return EnergyProperties1201.high16(repairedTotal);
            if (index == 3) return EnergyProperties1201.low16(energy.buffer().stored());
            if (index == 4) return EnergyProperties1201.high16(energy.buffer().stored());
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 5; }
    };

    public CondensatorInjectorBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.RCI_ENTITY, pos, state);
        this.injectorId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        Arrays.fill(inventory, ItemStack.EMPTY);
    }

    public String injectorId() { return injectorId; }
    public int repairedTotal() { return repairedTotal; }

    public Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(CondensatorInjectorBlock1201.FACING)
                ? state.getValue(CondensatorInjectorBlock1201.FACING) : Direction.NORTH;
    }

    @Override public EnergyNode energyNode() { return energy; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean isDirectional() { return true; }
    @Override public boolean canEmitTo(Direction side) { return false; }
    @Override public boolean canAcceptFrom(Direction side) { return side != facing().getOpposite(); }

    public static void tick(Level world, BlockPos pos, BlockState state, CondensatorInjectorBlockEntity1201 rci) {
        if (world.isClientSide()) return;
        if (rci.activeTicks > 0) rci.activeTicks--;
        if (++rci.tickCounter >= 20) {
            rci.tickCounter = 0;
            if (rci.tryRepairAdjacentReactor(world, pos)) {
                rci.activeTicks = 40;
            }
        }
        if (state.hasProperty(CondensatorInjectorBlock1201.LIT)) {
            boolean lit = rci.activeTicks > 0;
            if (state.getValue(CondensatorInjectorBlock1201.LIT) != lit) {
                world.setBlock(pos, state.setValue(CondensatorInjectorBlock1201.LIT, lit), Block.UPDATE_CLIENTS);
            }
        }
        WorldEnergyNetworks1201.get(world).networkFor(pos);
    }

    public boolean tryRepairAdjacentReactor(Level world, BlockPos pos) {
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
            reactor.setChanged();
            setChanged();
        }
        return repairedAny;
    }

    private int consumeReagent(boolean lzh, int maxDmg) {
        for (int i = 0; i < SIZE; i++) {
            ItemStack st = inventory[i];
            if (st.isEmpty()) continue;
            int value = 0;
            if (!lzh) {
                if (st.is(Items.REDSTONE_BLOCK) || st.is(TagRecipeResolver1201.ITEM_REDSTONE_BLOCK)) {
                    value = maxDmg;
                } else if (st.is(Items.REDSTONE) || st.is(TagRecipeResolver1201.ITEM_REDSTONE)
                        || st.is(TagRecipeResolver1201.ITEM_REDSTONE_FLAT)) {
                    value = 10_000;
                }
            } else {
                if (st.is(Items.LAPIS_BLOCK) || st.is(TagRecipeResolver1201.ITEM_LAPIS_BLOCK)) {
                    value = maxDmg;
                } else if (st.is(Items.LAPIS_LAZULI) || st.is(TagRecipeResolver1201.ITEM_LAPIS_GEM)
                        || st.is(TagRecipeResolver1201.ITEM_LAPIS_DUST)
                        || st.is(TagRecipeResolver1201.ITEM_LAPIS_DUST_FLAT)) {
                    value = 40_000;
                } else if (st.is(Items.REDSTONE_BLOCK) || st.is(TagRecipeResolver1201.ITEM_REDSTONE_BLOCK)) {
                    value = 45_000;
                } else if (st.is(Items.REDSTONE) || st.is(TagRecipeResolver1201.ITEM_REDSTONE)
                        || st.is(TagRecipeResolver1201.ITEM_REDSTONE_FLAT)) {
                    value = 5_000;
                }
            }
            if (value > 0) {
                st.shrink(1);
                if (st.isEmpty()) inventory[i] = ItemStack.EMPTY;
                return value;
            }
        }
        return 0;
    }

    private static ReactorBlockEntity1201 findTargetReactor(Level world, BlockPos pos, Direction targetDir) {
        BlockPos adj = pos.relative(targetDir);
        if (!world.hasChunkAt(adj)) return null;
        BlockEntity be = world.getBlockEntity(adj);
        if (be instanceof ReactorBlockEntity1201 r) return r;
        if (be instanceof ReactorPortBlockEntity1201) {
            ReactorBlockEntity1201 core = ReactorPortBlock1201.findCoreReactor(world, adj);
            if (core != null) return core;
        }
        if (be instanceof ReactorChamberBlockEntity1201) {
            for (Direction cd : Direction.values()) {
                BlockPos core = adj.relative(cd);
                if (world.hasChunkAt(core) && world.getBlockEntity(core) instanceof ReactorBlockEntity1201 r2) {
                    return r2;
                }
            }
        }
        return null;
    }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putLong("stored", energy.buffer().stored());
        nbt.putInt("repairedTotal", repairedTotal);
        ListTag list = new ListTag();
        for (int i = 0; i < SIZE; i++) {
            if (!inventory[i].isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putByte("Slot", (byte) i);
                com.ic2port.fabric.v26.util.ItemNbt1206.encodeItemInto(inventory[i], entry);
                list.add(entry);
            }
        }
        nbt.put("Items", list);
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {energy.buffer().setStored(Math.max(0L, Math.min(EU_CAPACITY, com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "stored"))));
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {energy.buffer().setStored(Math.max(0L, Math.min(EU_CAPACITY, com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "stored"))));*///? }
        repairedTotal = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "repairedTotal"));
        Arrays.fill(inventory, ItemStack.EMPTY);
        ListTag list = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "Items", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = com.ic2port.fabric.v26.util.Nbt121.listCompound(list, i);
            int slot = com.ic2port.fabric.v26.util.Nbt121.getByte(entry, "Slot") & 255;
            if (slot < SIZE && entry.contains("id")) inventory[slot] = com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, entry);
        }
    }

    @Override public Component getDisplayName() { return Component.translatable("block.ic2port." + injectorId); }
    @Override public AbstractContainerMenu createMenu(int syncId, Inventory inv, Player player) {
        return new CondensatorInjectorScreenHandler1201(syncId, inv, this, properties);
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
    @Override public void clearContent() { Arrays.fill(inventory, ItemStack.EMPTY); setChanged(); }
    @Override public int[] getSlotsForFace(Direction side) { return ALL_SLOTS; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (stack.isEmpty() || slot < 0 || slot >= SIZE) return false;
        return isRepairItem("rci_lzh".equals(injectorId), stack);
    }

    public static boolean isRepairItem(boolean isLzh, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (isLzh) {
            return stack.is(Items.LAPIS_BLOCK)
                    || stack.is(TagRecipeResolver1201.ITEM_LAPIS_BLOCK)
                    || stack.is(Items.LAPIS_LAZULI)
                    || stack.is(TagRecipeResolver1201.ITEM_LAPIS_GEM)
                    || stack.is(TagRecipeResolver1201.ITEM_LAPIS_DUST)
                    || stack.is(TagRecipeResolver1201.ITEM_LAPIS_DUST_FLAT)
                    || stack.is(Items.REDSTONE_BLOCK)
                    || stack.is(TagRecipeResolver1201.ITEM_REDSTONE_BLOCK)
                    || stack.is(Items.REDSTONE)
                    || stack.is(TagRecipeResolver1201.ITEM_REDSTONE)
                    || stack.is(TagRecipeResolver1201.ITEM_REDSTONE_FLAT);
        }
        return stack.is(Items.REDSTONE_BLOCK)
                || stack.is(TagRecipeResolver1201.ITEM_REDSTONE_BLOCK)
                || stack.is(Items.REDSTONE)
                || stack.is(TagRecipeResolver1201.ITEM_REDSTONE)
                || stack.is(TagRecipeResolver1201.ITEM_REDSTONE_FLAT);
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            net.minecraft.world.Containers.dropContents(level, pos, this); clearContent();
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
