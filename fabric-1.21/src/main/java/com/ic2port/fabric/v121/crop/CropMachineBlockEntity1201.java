package com.ic2port.fabric.v121.crop;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v121.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v121.item.ChargeableItem1201;
import com.ic2port.fabric.v121.machine.MinerBlockEntity1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;

/**
 * Shared block entity for Crop Harvester (9x9x3 automatic harvest) and Crop Matron (fertilize/hydrate/weed-ex).
 */
public final class CropMachineBlockEntity1201 extends BlockEntity implements SidedInventory, EnergyNodeProvider1201 {
    public static final int INVENTORY_SIZE = 16;
    public static final int HARVESTER_DISCHARGE_SLOT = 15;
    private static final int[] ALL_SLOTS;
    private static final int[] HARVESTER_OUTPUT_SLOTS;
    private static final int[] DISCHARGE_ONLY_SLOTS = { HARVESTER_DISCHARGE_SLOT };
    static {
        ALL_SLOTS = new int[INVENTORY_SIZE];
        for (int i = 0; i < INVENTORY_SIZE; i++) ALL_SLOTS[i] = i;
        HARVESTER_OUTPUT_SLOTS = new int[HARVESTER_DISCHARGE_SLOT];
        for (int i = 0; i < HARVESTER_DISCHARGE_SLOT; i++) HARVESTER_OUTPUT_SLOTS[i] = i;
    }

    private final ItemStack[] slots = new ItemStack[INVENTORY_SIZE];
    private final SingleFluidStorage waterTank = SingleFluidStorage.withFixedCapacity(
            4 * FluidConstants.BUCKET, this::markDirty);
    private final MinerBlockEntity1201.BufferedEnergyNode energyBuffer;
    private int scanCooldown;
    private java.util.UUID owner;

    public CropMachineBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.CROP_MACHINE_ENTITY, pos, state);
        for (int i = 0; i < INVENTORY_SIZE; i++) slots[i] = ItemStack.EMPTY;
        this.energyBuffer = new MinerBlockEntity1201.BufferedEnergyNode(VoltageTier.LV, 4_000L);
    }

    public java.util.UUID ownerUuid() { return owner; }
    public void claim(PlayerEntity player) {
        if (owner == null && player != null) {
            owner = player.getUuid();
            markDirty();
        }
    }

    public boolean isCropMatron() {
        return getCachedState().getBlock() instanceof CropMachineBlock1201 block
                && block.machineId().equals("cropmatron");
    }

    public SingleFluidStorage waterTank() { return waterTank; }

    public Storage<FluidVariant> waterFluidStorage() {
        return new FilteringStorage<>(waterTank) {
            @Override protected boolean canInsert(FluidVariant resource) {
                return resource.isOf(Fluids.WATER);
            }
            @Override protected boolean canExtract(FluidVariant resource) {
                return false;
            }
            @Override public boolean supportsExtraction() {
                return false;
            }
        };
    }

    @Override
    public MinerBlockEntity1201.BufferedEnergyNode energyNode() { return energyBuffer; }

    @Override
    public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }

    public long storedEnergy() { return energyBuffer.stored(); }
    public long energyCapacity() { return energyBuffer.capacity(); }

    public void addEnergy(long eu) {
        energyBuffer.restore(Math.min(4_000L, energyBuffer.stored() + eu));
        markDirty();
    }

    public boolean tryConsume(long amount) {
        return energyBuffer.tryConsume(amount);
    }

    public String statusSummary() {
        if (isCropMatron()) {
            long mb = waterTank.getAmount() * 1000L / FluidConstants.BUCKET;
            return "Crop Matron: " + energyBuffer.stored() + " EU | Water " + mb + " mB";
        }
        return "Crop Harvester: " + energyBuffer.stored() + " EU";
    }

    public static void tick(World world, BlockPos pos, BlockState state, CropMachineBlockEntity1201 entity) {
        if (world.isClient) return;
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        if (!entity.isCropMatron() && !entity.slots[HARVESTER_DISCHARGE_SLOT].isEmpty()) {
            ItemStack st = entity.slots[HARVESTER_DISCHARGE_SLOT];
            if (ChargeableItem1201.isDischargeable(st)
                    && (ChargeableItem1201.capacityOf(st) <= 0L
                    || ChargeableItem1201.tierOf(st).level() <= entity.energyBuffer.tier().level())) {
                long free = Math.max(0L, entity.energyBuffer.capacity() - entity.energyBuffer.stored());
                if (free > 0L) {
                    long pull = ChargeableItem1201.discharge(
                            st, entity.energyBuffer.packetLimit(), free, entity.energyBuffer.capacity());
                    if (pull > 0L) {
                        entity.energyBuffer.restore(entity.energyBuffer.stored() + pull);
                        if (st.isEmpty()) entity.slots[HARVESTER_DISCHARGE_SLOT] = ItemStack.EMPTY;
                        entity.markDirty();
                    }
                }
            }
        }
        if (entity.scanCooldown > 0) {
            entity.scanCooldown--;
            return;
        }
        entity.scanCooldown = 20;
        boolean didWork = entity.isCropMatron() ? entity.tickCropMatron(world, pos) : entity.tickHarvester(world, pos);
        if (state.contains(CropMachineBlock1201.LIT) && state.get(CropMachineBlock1201.LIT) != didWork) {
            world.setBlockState(pos, state.with(CropMachineBlock1201.LIT, didWork), Block.NOTIFY_LISTENERS);
        }
        if (didWork) entity.markDirty();
    }

    public static boolean canAffectPosition(World world, BlockPos targetPos) {
        if (world instanceof net.minecraft.server.world.ServerWorld serverWorld) {
            return com.ic2port.fabric.v121.machine.MinerBlockEntity1201.canMinePosition(serverWorld, targetPos);
        }
        return world.isInBuildLimit(targetPos) && world.isChunkLoaded(targetPos)
                && world.getWorldBorder().contains(targetPos) && world.canSetBlock(targetPos);
    }

    private boolean canAffect(World world, BlockPos targetPos) {
        if (!canAffectPosition(world, targetPos)) return false;
        if (owner != null && world instanceof net.minecraft.server.world.ServerWorld serverWorld) {
            PlayerEntity ownerPlayer = serverWorld.getServer().getPlayerManager().getPlayer(owner);
            if (ownerPlayer != null) {
                return com.ic2port.fabric.v121.Ic2PortFabric1201.checkBlockBreakPermission(
                        serverWorld, ownerPlayer, targetPos,
                        serverWorld.getBlockState(targetPos), serverWorld.getBlockEntity(targetPos));
            }
        }
        return true;
    }

    private boolean tickHarvester(World world, BlockPos origin) {
        boolean worked = false;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    BlockPos targetPos = origin.add(dx, dy, dz);
                    if (!canAffect(world, targetPos)) continue;
                    if (!(world.getBlockEntity(targetPos) instanceof CropBlockEntity1201 crop)) continue;
                    if (!crop.hasCrop() || !crop.state().isMature() || crop.state().isWeed()) continue;
                    if (!tryConsume(100)) return worked;
                    List<ItemStack> drops = crop.harvest();
                    for (ItemStack drop : drops) {
                        int rem = pushToAdjacentOrSelf(world, origin, drop.copy());
                        if (rem > 0) {
                            drop.setCount(rem);
                            Block.dropStack(world, origin.up(), drop);
                        }
                    }
                    worked = true;
                }
            }
        }
        return worked;
    }

    private boolean tickCropMatron(World world, BlockPos origin) {
        boolean worked = false;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    BlockPos targetPos = origin.add(dx, dy, dz);
                    if (!canAffect(world, targetPos)) continue;
                    if (!(world.getBlockEntity(targetPos) instanceof CropBlockEntity1201 crop)) continue;
                    if (crop.hasCrop() && !crop.state().isWeed() && !crop.state().isMature()
                            && crop.fertilizerTicks() <= 20 && energyBuffer.stored() >= 32) {
                        ItemStack fert = consumeSupplyItem("super_fertilizer", "fertilizer", null);
                        if (fert.isEmpty()) fert = consumeSupplyItem(null, null, Items.BONE_MEAL);
                        if (!fert.isEmpty()) {
                            tryConsume(32);
                            boolean isSuper = fert.isOf(ModItems1201.byId("super_fertilizer"));
                            boolean isBoneMeal = fert.isOf(Items.BONE_MEAL);
                            crop.fertilize(isSuper ? 60 : 25, isSuper ? 12000 : (isBoneMeal ? 400 : 1200));
                            worked = true;
                        }
                    }
                    if (crop.hasCrop() && !crop.state().isWeed() && !crop.state().isMature() && crop.hydrationTicks() <= 20
                            && energyBuffer.stored() >= 32) {
                        int hydr = tryUseWaterAmount(250); /* LOW-HYDR */
                        if (hydr > 0) {
                            tryConsume(32);
                            crop.hydrate(hydr);
                            worked = true;
                        }
                    }
                    if (((crop.hasCrop() && !crop.state().isWeed()) || (!crop.hasCrop() && crop.hasCrossStick()))
                            && crop.weedExTicks() <= 20
                            && energyBuffer.stored() >= 32) {
                        ItemStack weedEx = consumeWeedExItem();
                        if (!weedEx.isEmpty()) {
                            boolean isCell = weedEx.isOf(ModItems1201.byId("weed_ex_cell"));
                            boolean isUniCell = !isCell && com.ic2port.fabric.v121.item.FluidCellItem1201.isUniversalCell(weedEx)
                                    && isWeedExFluid(com.ic2port.fabric.v121.item.FluidCellItem1201.fluid(weedEx));
                            int duration = isUniCell
                                    ? Math.min(6000, Math.max(60, com.ic2port.fabric.v121.item.FluidCellItem1201.amountMb(weedEx) * 6))
                                    : 6000;
                            if (isCell || isUniCell) {
                                Item retCell = isUniCell ? weedEx.getItem() : ModItems1201.byId("universal_fluid_cell");
                                if (retCell == null) retCell = ModItems1201.byId("empty_cell");
                                if (retCell != null) {
                                    int rem = pushToAdjacentOrSelf(world, origin, new ItemStack(retCell));
                                    if (rem > 0) Block.dropStack(world, origin.up(), new ItemStack(retCell, rem));
                                }
                            }
                            tryConsume(32);
                            crop.applyWeedEx(duration);
                            worked = true;
                        }
                    }
                }
            }
        }
        return worked;
    }

    private boolean tryUseWater(long millibuckets) { return tryUseWaterAmount(millibuckets) > 0; }
    private int tryUseWaterAmount(long millibuckets) {
        long needed = millibuckets * FluidConstants.BUCKET / 1000L;
        if (waterTank.getResource().getFluid() == Fluids.WATER && waterTank.getAmount() >= needed) {
            try (Transaction tx = Transaction.openOuter()) {
                if (waterTank.extract(FluidVariant.of(Fluids.WATER), needed, tx) == needed) {
                    tx.commit();
                    return 1200;
                }
            }
        }
        Item hydration = ModItems1201.byId("hydration_cell");
        if (hydration != null) {
            for (int i = 0; i < INVENTORY_SIZE; i++) {
                ItemStack s = slots[i];
                if (!s.isEmpty() && s.isOf(hydration)) {
                    if (s.isDamageable()) {
                        s.setDamage(s.getDamage() + 1);
                        if (s.getDamage() >= s.getMaxDamage()) {
                            slots[i] = ItemStack.EMPTY;
                            Item emptyCell = ModItems1201.byId("empty_cell");
                            if (emptyCell != null && world != null) {
                                int rem = pushToAdjacentOrSelf(world, pos, new ItemStack(emptyCell));
                                if (rem > 0) Block.dropStack(world, pos.up(), new ItemStack(emptyCell, rem));
                            }
                        }
                    } else {
                        s.split(1);
                    }
                    markDirty();
                    return 6000;
                }
            }
        }
        return 0;
    }

    private static boolean isWeedExFluid(FluidVariant variant) {
        if (variant == null || variant.isBlank()) return false;
        net.minecraft.util.Identifier id = net.minecraft.registry.Registries.FLUID.getId(variant.getFluid());
        return id != null && "ic2port".equals(id.getNamespace()) && "weed_ex".equals(id.getPath());
    }

    private static boolean isWeedExSupply(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.isOf(ModItems1201.byId("weed_ex"))
                || stack.isOf(ModItems1201.byId("weed_ex_spray"))
                || stack.isOf(ModItems1201.byId("weed_ex_cell"))) {
            return true;
        }
        return com.ic2port.fabric.v121.item.FluidCellItem1201.isUniversalCell(stack)
                && isWeedExFluid(com.ic2port.fabric.v121.item.FluidCellItem1201.fluid(stack))
                && com.ic2port.fabric.v121.item.FluidCellItem1201.amountMb(stack) > 0;
    }

    private ItemStack consumeWeedExItem() {
        ItemStack out = consumeSupplyItem("weed_ex_spray", "weed_ex", null);
        if (!out.isEmpty()) return out;
        out = consumeSupplyItem("weed_ex_cell", null, null);
        if (!out.isEmpty()) return out;
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            ItemStack s = slots[i];
            if (!s.isEmpty() && com.ic2port.fabric.v121.item.FluidCellItem1201.isUniversalCell(s)
                    && isWeedExFluid(com.ic2port.fabric.v121.item.FluidCellItem1201.fluid(s))
                    && com.ic2port.fabric.v121.item.FluidCellItem1201.amountMb(s) > 0) {
                ItemStack split = s.split(1);
                markDirty();
                return split;
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean isSupplyItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.isOf(ModItems1201.byId("fertilizer"))
                || stack.isOf(ModItems1201.byId("super_fertilizer"))
                || stack.isOf(Items.BONE_MEAL)
                || stack.isOf(ModItems1201.byId("hydration_cell"))
                || isWeedExSupply(stack);
    }

    public boolean acceptsSupply(ItemStack stack) {
        return isSupplyItem(stack);
    }

    private ItemStack consumeSupplyItem(String ic2IdA, String ic2IdB, Item vanillaItem) {
        Item a = ic2IdA == null ? null : ModItems1201.byId(ic2IdA);
        Item b = ic2IdB == null ? null : ModItems1201.byId(ic2IdB);
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            ItemStack s = slots[i];
            if (s.isEmpty()) continue;
            if ((a != null && s.isOf(a)) || (b != null && s.isOf(b)) || (vanillaItem != null && s.isOf(vanillaItem))) {
                ItemStack out = s.split(1);
                markDirty();
                return out;
            }
        }
        return ItemStack.EMPTY;
    }

    private int pushToAdjacentOrSelf(World world, BlockPos origin, ItemStack stack) {
        int remaining = stack.getCount();
        for (Direction dir : Direction.values()) {
            BlockPos adjPos = origin.offset(dir);
            if (!world.isChunkLoaded(adjPos)) continue;
            if (world.getBlockEntity(adjPos) instanceof CropMachineBlockEntity1201) continue;
            Inventory inv = com.ic2port.fabric.v121.inventory.BlockInventoryHelper1201.getBlockInventory(world, adjPos);
            if (inv != null) {
                ItemStack copy = stack.copy();
                copy.setCount(remaining);
                remaining = insertIntoTargetInventory(inv, dir.getOpposite(), copy);
                if (remaining <= 0) return 0;
            }
        }
        ItemStack copy = stack.copy();
        copy.setCount(remaining);
        boolean allowEmptyCell = isCropMatron()
                && (copy.isOf(ModItems1201.byId("empty_cell"))
                || (com.ic2port.fabric.v121.item.FluidCellItem1201.isUniversalCell(copy)
                && com.ic2port.fabric.v121.item.FluidCellItem1201.fluid(copy).isBlank()));
        return insertIntoTargetInventory(this, null, copy, allowEmptyCell);
    }

    public int insertIntoInventory(ItemStack stack) {
        return insertIntoTargetInventory(this, null, stack, false);
    }

    private static int insertIntoTargetInventory(Inventory inv, Direction side, ItemStack stack) {
        return insertIntoTargetInventory(inv, side, stack, false);
    }

    private static int insertIntoTargetInventory(Inventory inv, Direction side, ItemStack stack, boolean bypassValidity) {
        int remaining = stack.getCount();
        int[] targetSlots;
        if (side != null && inv instanceof SidedInventory sided) {
            targetSlots = sided.getAvailableSlots(side);
        } else {
            targetSlots = new int[inv.size()];
            for (int i = 0; i < targetSlots.length; i++) targetSlots[i] = i;
        }
        for (int i : targetSlots) {
            if (remaining <= 0 || i < 0 || i >= inv.size()) continue;
            if (inv instanceof CropMachineBlockEntity1201 cm && !cm.isCropMatron() && i == HARVESTER_DISCHARGE_SLOT) continue;
            if (side != null && inv instanceof SidedInventory sided && !sided.canInsert(i, stack, side)) continue;
            if (!bypassValidity && !inv.isValid(i, stack)) continue;
            ItemStack cur = inv.getStack(i);
            if (!cur.isEmpty() && ItemStack.areItemsAndComponentsEqual(cur, stack) && cur.getCount() < cur.getMaxCount()) {
                int add = Math.min(remaining, cur.getMaxCount() - cur.getCount());
                cur.increment(add);
                remaining -= add;
                inv.markDirty();
            }
        }
        for (int i : targetSlots) {
            if (remaining <= 0 || i < 0 || i >= inv.size()) continue;
            if (inv instanceof CropMachineBlockEntity1201 cm && !cm.isCropMatron() && i == HARVESTER_DISCHARGE_SLOT) continue;
            if (side != null && inv instanceof SidedInventory sided && !sided.canInsert(i, stack, side)) continue;
            if (!bypassValidity && !inv.isValid(i, stack)) continue;
            if (inv.getStack(i).isEmpty()) {
                ItemStack placed = stack.copy();
                int add = Math.min(remaining, placed.getMaxCount());
                placed.setCount(add);
                inv.setStack(i, placed);
                remaining -= add;
                inv.markDirty();
            }
        }
        return remaining;
    }

    public void dropInventory() {
        if (world == null || world.isClient) return;
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            ItemStack s = slots[i];
            if (!s.isEmpty()) ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, s.copy());
            slots[i] = ItemStack.EMPTY;
        }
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
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {nbt.putLong("energy", energyBuffer.stored());
        nbt.putInt("scanCooldown", scanCooldown);
        if (owner != null) nbt.putString("owner", owner.toString());
        NbtCompound tankNbt = new NbtCompound();
        com.ic2port.fabric.v121.util.View121.writeTank(waterTank, tankNbt, registryLookup);
        nbt.put("waterTank", tankNbt);
        NbtList list = new NbtList();
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            if (!slots[i].isEmpty()) {
                NbtCompound itemNbt = new NbtCompound();
                itemNbt.putByte("Slot", (byte) i);
                com.ic2port.fabric.v121.util.ItemNbt1206.encodeItemInto(slots[i], itemNbt);
                list.add(itemNbt);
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
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {energyBuffer.restore(com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "energy"));
        scanCooldown = Math.max(0, Math.min(200, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "scanCooldown")));
        owner = null;
        if (nbt.contains("owner")) {
            try { owner = java.util.UUID.fromString(com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "owner")); } catch (IllegalArgumentException ignored) { }
        }
        if (nbt.contains("waterTank")) {
            com.ic2port.fabric.v121.util.View121.readTank(waterTank, com.ic2port.fabric.v121.util.Nbt121.getCompound(nbt, "waterTank"), registryLookup);
            waterTank.amount = Math.max(0L, Math.min(waterTank.getCapacity(), waterTank.amount));
            if (waterTank.amount == 0L || waterTank.variant.isBlank()) {
                waterTank.amount = 0L;
                waterTank.variant = FluidVariant.blank();
            }
        }
        for (int i = 0; i < INVENTORY_SIZE; i++) slots[i] = ItemStack.EMPTY;
        NbtList list = com.ic2port.fabric.v121.util.Nbt121.getList(nbt, "Items", NbtCompound.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound itemNbt = com.ic2port.fabric.v121.util.Nbt121.listCompound(list, i);
            int slot = com.ic2port.fabric.v121.util.Nbt121.getByte(itemNbt, "Slot") & 255;
            if (slot < INVENTORY_SIZE) slots[slot] = com.ic2port.fabric.v121.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, itemNbt);
        }
    }

    @Override public int[] getAvailableSlots(Direction side) {
        if (isCropMatron()) return ALL_SLOTS;
        if (side == Direction.DOWN) return ALL_SLOTS;
        if (side == Direction.UP) return DISCHARGE_ONLY_SLOTS;
        return HARVESTER_OUTPUT_SLOTS;
    }
    @Override public boolean canInsert(int slot, ItemStack stack, Direction dir) {
        if (dir == Direction.DOWN) return false;
        if (isCropMatron()) return acceptsSupply(stack);
        return slot == HARVESTER_DISCHARGE_SLOT && isValid(slot, stack);
    }
    @Override public boolean canExtract(int slot, ItemStack stack, Direction dir) {
        if (isCropMatron()) {
            return stack.isOf(ModItems1201.byId("empty_cell"))
                    || (com.ic2port.fabric.v121.item.FluidCellItem1201.isUniversalCell(stack)
                    && com.ic2port.fabric.v121.item.FluidCellItem1201.fluid(stack).isBlank());
        }
        if (slot == HARVESTER_DISCHARGE_SLOT) {
            return ChargeableItem1201.consumableEnergyOf(stack) == 0L && ChargeableItem1201.charge(stack) == 0L;
        }
        return true;
    }
    @Override public int size() { return INVENTORY_SIZE; }
    @Override public boolean isEmpty() { for (ItemStack s : slots) if (!s.isEmpty()) return false; return true; }
    @Override public ItemStack getStack(int slot) { return (slot < 0 || slot >= INVENTORY_SIZE) ? ItemStack.EMPTY : slots[slot]; }
    @Override public ItemStack removeStack(int slot, int amount) { if (slot < 0 || slot >= INVENTORY_SIZE) return ItemStack.EMPTY; ItemStack out = slots[slot].split(amount); if (!out.isEmpty()) markDirty(); return out; }
    @Override public ItemStack removeStack(int slot) { if (slot < 0 || slot >= INVENTORY_SIZE) return ItemStack.EMPTY; ItemStack out = slots[slot]; slots[slot] = ItemStack.EMPTY; markDirty(); return out; }
    @Override public void setStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= INVENTORY_SIZE) return;
        slots[slot] = stack;
        markDirty();
    }
    @Override public boolean isValid(int slot, ItemStack stack) {
        if (stack.isEmpty() || slot < 0 || slot >= INVENTORY_SIZE) return false;
        if (isCropMatron()) return acceptsSupply(stack);
        if (slot == HARVESTER_DISCHARGE_SLOT) {
            return ChargeableItem1201.isDischargeable(stack)
                    && (ChargeableItem1201.capacityOf(stack) <= 0L
                    || ChargeableItem1201.tierOf(stack).level() <= energyBuffer.tier().level());
        }
        return true;
    }
    @Override public boolean canPlayerUse(PlayerEntity player) {
        return world != null && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public void clear() { for (int i = 0; i < INVENTORY_SIZE; i++) slots[i] = ItemStack.EMPTY; markDirty(); }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
        if (world != null && !world.isClient && !oldState.isOf(world.getBlockState(pos).getBlock())) {
            dropInventory();
        }
        super.onBlockReplaced(pos, oldState);
    }*/
    //? }
}
