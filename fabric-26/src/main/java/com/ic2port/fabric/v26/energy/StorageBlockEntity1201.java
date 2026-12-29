package com.ic2port.fabric.v26.energy;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.core.energy.StorageNode;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import com.ic2port.fabric.v26.screen.EnergyProperties1201;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Generic EU storage block (BatBox, CESU, MFE, MFSU, and Chargepads) driven by
 * {@link StorageCatalog}. Supports 1 directional output face, 5 input faces,
 * 7 redstone modes, armor charging slots, and chargepad player charging.
 */
public final class StorageBlockEntity1201 extends BlockEntity
        implements EnergyNodeProvider1201, WorldlyContainer, Ic2Packets1201.MachineActionHandler {
    public enum RedstoneMode {
        NOTHING,
        EMIT_FULL,
        EMIT_PARTIAL,
        EMIT_PARTIAL_OR_EMPTY,
        EMIT_EMPTY,
        NO_OUTPUT,
        NO_OUTPUT_UNLESS_FULL
    }

    public static final int CHARGE_SLOT = 0;
    public static final int DISCHARGE_SLOT = 1;
    public static final int SIZE = 2;
    private static final int[] SIDED_SLOTS = {0, 1};

    private final ItemStack[] inventory = {ItemStack.EMPTY, ItemStack.EMPTY};
    private final List<ItemStack> legacyArmor = new ArrayList<>();
    private final String storageId;
    private final StorageCatalog.StorageSpec spec;
    private final StorageNode node;
    private final EnergyNode gatedNode = new EnergyNode() {
        @Override public com.ic2port.core.energy.VoltageTier tier() { return node.tier(); }
        @Override public long packetLimit() { return node.packetLimit(); }
        @Override public long inputPacketLimit() { return node.inputPacketLimit(); }
        @Override public long demand() { return node.demand(); }
        @Override public long peekAvailable() { return redstoneAllowsOutput() ? node.peekAvailable() : 0L; }
        @Override public long offer(long requested) { return redstoneAllowsOutput() ? node.offer(requested) : 0L; }
        @Override public long accept(long offered) { return node.accept(offered); }
        @Override public void refund(long amount) { node.refund(amount); }
    };
    private RedstoneMode redstoneMode = RedstoneMode.NOTHING;
    private int lastRedstoneOutput;
    private boolean lastRedstoneAllowedOutput = true;
    private long lastStoredEnergy = -1L;
    private int lastComparatorOutput = -1;
    private final ContainerData properties;

    public StorageBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.STORAGE_ENTITY, pos, state);
        this.storageId = ModBlocks1201.storageId(state);
        this.spec = StorageCatalog.find(storageId);
        if (spec == null) throw new IllegalStateException("unknown storage block: " + storageId);
        this.node = new StorageNode(spec.tier(), spec.capacity());
        this.properties = new ContainerData() {
            private final EnergyProperties1201 energyProps = new EnergyProperties1201(
                    () -> node.buffer().stored(), () -> spec.capacity());

            @Override public int get(int index) {
                if (index < EnergyProperties1201.SIZE) return energyProps.get(index);
                if (index == 8) return redstoneMode.ordinal();
                if (index == 9) return (int) Math.min(Integer.MAX_VALUE, node.packetLimit());
                return 0;
            }
            @Override public void set(int index, int value) { }
            @Override public int getCount() { return 10; }
        };
    }

    public String storageId() { return storageId; }
    public StorageCatalog.StorageSpec spec() { return spec; }
    public RedstoneMode redstoneMode() { return redstoneMode; }

    public Direction outputFacing() {
        BlockState state = getBlockState();
        return state.hasProperty(StorageBlock1201.FACING) ? state.getValue(StorageBlock1201.FACING) : Direction.NORTH;
    }

    public int redstoneOutput() {
        long stored = node.buffer().stored();
        long cap = spec.capacity();
        return switch (redstoneMode) {
            case EMIT_FULL -> stored >= cap ? 15 : 0;
            case EMIT_PARTIAL -> stored > 0 && stored < cap ? 15 : 0;
            case EMIT_PARTIAL_OR_EMPTY -> stored < cap ? 15 : 0;
            case EMIT_EMPTY -> stored == 0 ? 15 : 0;
            default -> 0;
        };
    }

    private boolean redstoneAllowsOutput() {
        if (level == null) return true;
        boolean powered = level.hasNeighborSignal(worldPosition);
        if (redstoneMode == RedstoneMode.NO_OUTPUT) return !powered;
        if (redstoneMode == RedstoneMode.NO_OUTPUT_UNLESS_FULL) {
            return !powered || node.buffer().stored() >= spec.capacity();
        }
        return true;
    }

    private boolean topologyAllowsOutput() {
        if (redstoneMode == RedstoneMode.NO_OUTPUT && level != null) {
            return !level.hasNeighborSignal(worldPosition);
        }
        return true;
    }

    public boolean refreshRedstoneOutput(Level world) {
        if (world == null) return false;
        boolean allowsOut = topologyAllowsOutput();
        if (allowsOut != lastRedstoneAllowedOutput) {
            lastRedstoneAllowedOutput = allowsOut;
            EnergyNetworkHooks1201.invalidate(world, worldPosition);
            CableBlock1201.refreshConnections(world, worldPosition);
            setChanged();
            return true;
        }
        return false;
    }

    @Override public void handleMachineAction(ServerPlayer player, int actionId, int arg) {
        if (actionId == 1) {
            RedstoneMode[] values = RedstoneMode.values();
            redstoneMode = values[(redstoneMode.ordinal() + 1) % values.length];
            lastRedstoneAllowedOutput = topologyAllowsOutput();
            setChanged();
            if (level != null) {
                EnergyNetworkHooks1201.invalidate(level, worldPosition);
                CableBlock1201.refreshConnections(level, worldPosition);
                com.ic2port.fabric.v26.util.World121.updateNeighborsAlways(level, worldPosition, getBlockState().getBlock());
            }
            if (player != null) player.sendOverlayMessage(Component.translatable("screen.ic2port.redstone_mode." + redstoneMode.ordinal()));
        }
    }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putString("storage", storageId);
        nbt.putLong("stored", node.buffer().stored());
        nbt.putInt("redstoneMode", redstoneMode.ordinal());
        for (int slot = 0; slot < SIZE; slot++) {
            if (!inventory[slot].isEmpty()) nbt.put("item" + slot, com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(inventory[slot], registryLookup));
        }
        for (int i = 0; i < legacyArmor.size() && i < 4; i++) {
            ItemStack stack = legacyArmor.get(i);
            if (!stack.isEmpty()) nbt.put("item" + (SIZE + i), com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(stack, registryLookup));
        }
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {node.buffer().setStored(Math.max(0, Math.min(node.buffer().capacity(), com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "stored"))));
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {node.buffer().setStored(Math.max(0, Math.min(node.buffer().capacity(), com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "stored"))));*///? }
        int modeIdx = com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "redstoneMode");
        RedstoneMode[] values = RedstoneMode.values();
        redstoneMode = (modeIdx >= 0 && modeIdx < values.length) ? values[modeIdx] : RedstoneMode.NOTHING;
        for (int slot = 0; slot < SIZE; slot++) {
            inventory[slot] = nbt.contains("item" + slot)
                    ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "item" + slot)) : ItemStack.EMPTY;
        }
        legacyArmor.clear();
        for (int slot = SIZE; slot < 6; slot++) {
            if (nbt.contains("item" + slot)) {
                ItemStack stack = com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "item" + slot));
                if (!stack.isEmpty()) legacyArmor.add(stack);
            }
        }
    }

    @Override public void startOpen(net.minecraft.world.entity.ContainerUser user) {
        if (user instanceof Player player) dropLegacyArmor(player);
    }
    private void dropLegacyArmor(Player player) {
        if (level != null && !level.isClientSide() && !legacyArmor.isEmpty()) {
            for (ItemStack stack : legacyArmor) {
                if (stack.isEmpty()) continue;
                if (!player.getInventory().add(stack) && !stack.isEmpty()) {
                    com.ic2port.fabric.v26.util.World121.dropItem(player, stack, false, false);
                }
            }
            legacyArmor.clear();
            setChanged();
        }
    }

    public void clearLegacyArmor() { legacyArmor.clear(); }

    public void dropLegacyArmor(Level world, BlockPos pos) {
        if (legacyArmor.isEmpty()) return;
        for (ItemStack stack : legacyArmor) {
            if (!stack.isEmpty()) {
                Containers.dropItemStack(world, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
        legacyArmor.clear();
    }

    public StorageNode node() { return node; }
    public ContainerData properties() { return properties; }

    @Override public EnergyNode energyNode() { return gatedNode; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.BUFFER; }
    @Override public boolean isDirectional() { return true; }
    @Override public boolean canEmitTo(Direction side) { return side == outputFacing() && topologyAllowsOutput(); }
    @Override public boolean canAcceptFrom(Direction side) {
        return side != outputFacing() && (!storageId.startsWith("chargepad_") || side != Direction.UP);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, StorageBlockEntity1201 storage) {
        if (world.isClientSide()) return;
        long rate = storage.node.packetLimit();
        boolean changed = false;

        // Charge slot 0
        if (!storage.inventory[CHARGE_SLOT].isEmpty()) {
            long available = storage.node.buffer().stored();
            if (available > 0) {
                long charged = ChargeableItem1201.insert(
                        storage.inventory[CHARGE_SLOT], Math.min(rate, available));
                if (charged > 0) {
                    storage.node.buffer().extract(charged);
                    changed = true;
                }
            }
        }

        // Discharge slot 1
        long free = storage.node.buffer().capacity() - storage.node.buffer().stored();
        if (free > 0 && !storage.inventory[DISCHARGE_SLOT].isEmpty()) {
            long discharged = ChargeableItem1201.discharge(
                    storage.inventory[DISCHARGE_SLOT], rate, free, storage.node.buffer().capacity());
            if (discharged > 0) {
                storage.node.buffer().insert(discharged);
                if (storage.inventory[DISCHARGE_SLOT].isEmpty()) storage.inventory[DISCHARGE_SLOT] = ItemStack.EMPTY;
                changed = true;
            }
        }

        // Chargepad player charging (or redstone-powered discharging) when standing on top
        boolean chargepadLit = false;
        if (storage.storageId.startsWith("chargepad_")) {
            List<Player> players = world.getEntitiesOfClass(Player.class, new AABB(pos.above()),
                    p -> p.isAlive() && !p.isSpectator() && !p.isCreative());
            boolean dischargeMode = storage.redstoneMode == RedstoneMode.NOTHING
                    && world.hasNeighborSignal(pos);
            boolean canCharge = !dischargeMode && storage.redstoneAllowsOutput() && storage.node.buffer().stored() > 0;
            chargepadLit = !players.isEmpty() && (canCharge || (dischargeMode && storage.node.buffer().stored() < storage.spec.capacity()));
            for (Player player : players) {
                boolean transferred = dischargeMode /* LOW-CPAD */
                        ? storage.dischargePlayerInventory(player, rate)
                        : (canCharge && storage.chargePlayerInventory(player, rate));
                if (transferred) {
                    changed = true;
                    if (world instanceof ServerLevel sw && world.getGameTime() % 5 == 0) {
                        sw.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                                pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5,
                                4, 0.25, 0.08, 0.25, 0.02);
                    }
                }
            }
        }
        if (state.hasProperty(StorageBlock1201.LIT) && state.getValue(StorageBlock1201.LIT) != chargepadLit) {
            world.setBlock(pos, state.setValue(StorageBlock1201.LIT, chargepadLit), Block.UPDATE_CLIENTS);
        }

        if (storage.refreshRedstoneOutput(world)) {
            changed = true;
        }
        int rsOut = storage.redstoneOutput();
        if (rsOut != storage.lastRedstoneOutput) {
            storage.lastRedstoneOutput = rsOut;
            com.ic2port.fabric.v26.util.World121.updateNeighborsAlways(world, pos, state.getBlock());
            changed = true;
        }
        long currentStored = storage.node.buffer().stored();
        if (currentStored != storage.lastStoredEnergy) {
            storage.lastStoredEnergy = currentStored;
            storage.setChanged();
        }
        int comparator = com.ic2port.fabric.v26.util.World121.comparatorOutput(state, world, pos, net.minecraft.core.Direction.NORTH);
        if (comparator != storage.lastComparatorOutput) {
            storage.lastComparatorOutput = comparator;
            changed = true;
        }
        if (changed) {
            storage.setChanged();
            world.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
        WorldEnergyNetworks1201.get(world).networkFor(pos);
    }

    private boolean canAcceptTier(ItemStack stack) {
        return !stack.isEmpty() && ChargeableItem1201.tierOf(stack).level() <= node.tier().level();
    }

    private boolean chargePlayerInventory(Player player, long rate) {
        boolean any = false;
        long budget = Math.min(rate, node.buffer().stored());
        for (net.minecraft.world.entity.EquipmentSlot eq : new net.minecraft.world.entity.EquipmentSlot[]{
                net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
            if (budget <= 0) break;
            ItemStack armor = player.getItemBySlot(eq);
            if (!canAcceptTier(armor)) continue;
            long c = ChargeableItem1201.insert(armor, budget);
            if (c > 0) { node.buffer().extract(c); budget -= c; any = true; }
        }
        var inv = player.getInventory();
        for (int i = 0; i < 36 && budget > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!canAcceptTier(stack)) continue;
            long c = ChargeableItem1201.insert(stack, budget);
            if (c > 0) { node.buffer().extract(c); budget -= c; any = true; }
        }
        ItemStack off = player.getOffhandItem();
        if (budget > 0 && canAcceptTier(off)) {
            long c = ChargeableItem1201.insert(off, budget);
            if (c > 0) { node.buffer().extract(c); budget -= c; any = true; }
        }
        return any;
    }

    private boolean dischargePlayerInventory(Player player, long rate) {
        long room = spec.capacity() - node.buffer().stored();
        if (room <= 0) return false;
        long budget = Math.min(rate, room);
        boolean any = false;
        for (net.minecraft.world.entity.EquipmentSlot eq : new net.minecraft.world.entity.EquipmentSlot[]{
                net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
            if (budget <= 0) break;
            ItemStack armor = player.getItemBySlot(eq);
            if (!canAcceptTier(armor)) continue;
            long d = ChargeableItem1201.extract(armor, budget);
            if (d > 0) { node.buffer().insert(d); budget -= d; any = true; }
        }
        var inv = player.getInventory();
        for (int i = 0; i < 36 && budget > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!canAcceptTier(stack)) continue;
            long d = ChargeableItem1201.extract(stack, budget);
            if (d > 0) { node.buffer().insert(d); budget -= d; any = true; }
        }
        ItemStack off = player.getOffhandItem();
        if (budget > 0 && canAcceptTier(off)) {
            long d = ChargeableItem1201.extract(off, budget);
            if (d > 0) { node.buffer().insert(d); budget -= d; any = true; }
        }
        return any;
    }

    @Override public int getContainerSize() { return SIZE; }
    @Override public boolean isEmpty() {
        for (ItemStack stack : inventory) if (!stack.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getItem(int slot) {
        return slot >= 0 && slot < SIZE ? inventory[slot] : ItemStack.EMPTY;
    }
    @Override public ItemStack removeItem(int slot, int amount) {
        if (amount <= 0) return ItemStack.EMPTY;
        ItemStack removed = getItem(slot).split(amount);
        setChanged();
        return removed;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        if (slot >= 0 && slot < SIZE) inventory[slot] = ItemStack.EMPTY;
        setChanged();
        return stack;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        inventory[slot] = stack;
        setChanged();
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE || stack.isEmpty()) return false;
        if (slot == DISCHARGE_SLOT) {
            return ChargeableItem1201.isDischargeable(stack)
                    && (ChargeableItem1201.consumableEnergyOf(stack) > 0
                    || ChargeableItem1201.tierOf(stack).level() <= node.tier().level());
        }
        if (ChargeableItem1201.capacityOf(stack) <= 0) return false;
        return ChargeableItem1201.tierOf(stack).level() <= node.tier().level();
    }
    @Override public boolean stillValid(Player player) {
        return level != null && player.level() == level && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5) <= 64;
    }
    @Override public void clearContent() {
        for (int i = 0; i < SIZE; i++) inventory[i] = ItemStack.EMPTY;
        setChanged();
    }
    @Override public int getMaxStackSize() { return 64; }
    @Override public int[] getSlotsForFace(Direction side) { return side == null ? new int[0] : SIDED_SLOTS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (side == null || side == Direction.DOWN || slot < 0 || slot >= SIZE || !canPlaceItem(slot, stack)) {
            return false;
        }
        if (slot == CHARGE_SLOT) {
            long cap = ChargeableItem1201.capacityOf(stack);
            return cap > 0L && ChargeableItem1201.charge(stack) < cap && inventory[CHARGE_SLOT].isEmpty();
        }
        if (slot == DISCHARGE_SLOT) {
            return ChargeableItem1201.consumableEnergyOf(stack) > 0L || ChargeableItem1201.charge(stack) > 0L;
        }
        return false;
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        long charge = ChargeableItem1201.charge(stack);
        return side != null && ((slot == CHARGE_SLOT && charge == ChargeableItem1201.capacityOf(stack))
                || (slot == DISCHARGE_SLOT && ChargeableItem1201.consumableEnergyOf(stack) == 0 && charge == 0));
    }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            net.minecraft.world.Containers.dropContents(level, pos, this); clearContent(); dropLegacyArmor(level, pos); level.updateNeighbourForOutputSignal(pos, oldState.getBlock());
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
