package com.ic2port.fabric.v114.crop;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v114.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v114.item.ChargeableItem1201;
import com.ic2port.fabric.v114.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import com.ic2port.fabric.v114.fluid.compat.SingleFluidStorage;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.List;
import com.ic2port.fabric.v114.fluid.compat.Storage;
import com.ic2port.fabric.v114.fluid.compat.FilteringStorage;

/**
 * Shared block entity for Crop Harvester (9x9x3 automatic harvest) and Crop Matron (fertilize/hydrate/weed-ex).
 */
public final class CropMachineBlockEntity1201 extends BlockEntity implements SidedInventory, EnergyNodeProvider1201, net.minecraft.util.Tickable{
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }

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

    public CropMachineBlockEntity1201() {
        super(ModBlocks1201.CROP_MACHINE_ENTITY);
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
        return hasWorld() && getCachedState().getBlock() instanceof CropMachineBlock1201
                && ((CropMachineBlock1201) getCachedState().getBlock()).machineId().equals("cropmatron");
    }

    public SingleFluidStorage waterTank() { return waterTank; }

    public Storage<FluidVariant> waterFluidStorage() {
        return new FilteringStorage<FluidVariant>(waterTank) {
            @Override protected boolean canInsert(FluidVariant resource) {
                return com.ic2port.fabric.v114.util.Misc116.isOf(resource, Fluids.WATER);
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
            world.setBlockState(pos, state.with(CropMachineBlock1201.LIT, didWork), 2);
        }
        if (didWork) entity.markDirty();
    }

    public static boolean canAffectPosition(World world, BlockPos targetPos) {
        if (world instanceof net.minecraft.server.world.ServerWorld) { net.minecraft.server.world.ServerWorld serverWorld = (net.minecraft.server.world.ServerWorld) (world); 
            return com.ic2port.fabric.v114.machine.MinerBlockEntity1201.canMinePosition(serverWorld, targetPos);
        }
        return !net.minecraft.world.World.isHeightInvalid(targetPos) && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, targetPos)
                && world.getWorldBorder().contains(targetPos) && world.canSetBlock(targetPos);
    }

    private boolean canAffect(World world, BlockPos targetPos) {
        if (!canAffectPosition(world, targetPos)) return false;
        if (owner != null && world instanceof net.minecraft.server.world.ServerWorld) {
            net.minecraft.server.world.ServerWorld serverWorld = (net.minecraft.server.world.ServerWorld) world;
            PlayerEntity ownerPlayer = serverWorld.getServer().getPlayerManager().getPlayer(owner);
            if (ownerPlayer != null) {
                return com.ic2port.fabric.v114.Ic2PortFabric1201.checkBlockBreakPermission(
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
                    if (!(world.getBlockEntity(targetPos) instanceof CropBlockEntity1201)) continue; CropBlockEntity1201 crop = (CropBlockEntity1201) (world.getBlockEntity(targetPos)); 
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
                    if (!(world.getBlockEntity(targetPos) instanceof CropBlockEntity1201)) continue; CropBlockEntity1201 crop = (CropBlockEntity1201) (world.getBlockEntity(targetPos)); 
                    if (crop.hasCrop() && !crop.state().isWeed() && !crop.state().isMature()
                            && crop.fertilizerTicks() <= 20 && energyBuffer.stored() >= 32) {
                        ItemStack fert = consumeSupplyItem("super_fertilizer", "fertilizer", null);
                        if (fert.isEmpty()) fert = consumeSupplyItem(null, null, Items.BONE_MEAL);
                        if (!fert.isEmpty()) {
                            tryConsume(32);
                            boolean isSuper = com.ic2port.fabric.v114.util.Misc116.isOf(fert, ModItems1201.byId("super_fertilizer"));
                            boolean isBoneMeal = com.ic2port.fabric.v114.util.Misc116.isOf(fert, Items.BONE_MEAL);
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
                            boolean isCell = com.ic2port.fabric.v114.util.Misc116.isOf(weedEx, ModItems1201.byId("weed_ex_cell"));
                            boolean isUniCell = !isCell && com.ic2port.fabric.v114.item.FluidCellItem1201.isUniversalCell(weedEx)
                                    && isWeedExFluid(com.ic2port.fabric.v114.item.FluidCellItem1201.fluid(weedEx));
                            int duration = isUniCell
                                    ? Math.min(6000, Math.max(60, com.ic2port.fabric.v114.item.FluidCellItem1201.amountMb(weedEx) * 6))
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
                if (!s.isEmpty() && com.ic2port.fabric.v114.util.Misc116.isOf(s, hydration)) {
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
        net.minecraft.util.Identifier id = com.ic2port.fabric.v114.util.Reg119.FLUID.getId(variant.getFluid());
        return id != null && "ic2port".equals(id.getNamespace()) && "weed_ex".equals(id.getPath());
    }

    private static boolean isWeedExSupply(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("weed_ex"))
                || com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("weed_ex_spray"))
                || com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("weed_ex_cell"))) {
            return true;
        }
        return com.ic2port.fabric.v114.item.FluidCellItem1201.isUniversalCell(stack)
                && isWeedExFluid(com.ic2port.fabric.v114.item.FluidCellItem1201.fluid(stack))
                && com.ic2port.fabric.v114.item.FluidCellItem1201.amountMb(stack) > 0;
    }

    private ItemStack consumeWeedExItem() {
        ItemStack out = consumeSupplyItem("weed_ex_spray", "weed_ex", null);
        if (!out.isEmpty()) return out;
        out = consumeSupplyItem("weed_ex_cell", null, null);
        if (!out.isEmpty()) return out;
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            ItemStack s = slots[i];
            if (!s.isEmpty() && com.ic2port.fabric.v114.item.FluidCellItem1201.isUniversalCell(s)
                    && isWeedExFluid(com.ic2port.fabric.v114.item.FluidCellItem1201.fluid(s))
                    && com.ic2port.fabric.v114.item.FluidCellItem1201.amountMb(s) > 0) {
                ItemStack split = s.split(1);
                markDirty();
                return split;
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean isSupplyItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("fertilizer"))
                || com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("super_fertilizer"))
                || com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.BONE_MEAL)
                || com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("hydration_cell"))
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
            if ((a != null && com.ic2port.fabric.v114.util.Misc116.isOf(s, a)) || (b != null && com.ic2port.fabric.v114.util.Misc116.isOf(s, b)) || (vanillaItem != null && com.ic2port.fabric.v114.util.Misc116.isOf(s, vanillaItem))) {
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
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adjPos)) continue;
            if (world.getBlockEntity(adjPos) instanceof CropMachineBlockEntity1201) continue;
            Inventory inv = com.ic2port.fabric.v114.inventory.BlockInventoryHelper1201.getBlockInventory(world, adjPos);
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
                && (com.ic2port.fabric.v114.util.Misc116.isOf(copy, ModItems1201.byId("empty_cell"))
                || (com.ic2port.fabric.v114.item.FluidCellItem1201.isUniversalCell(copy)
                && com.ic2port.fabric.v114.item.FluidCellItem1201.fluid(copy).isBlank()));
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
        if (side != null && inv instanceof SidedInventory) { SidedInventory sided = (SidedInventory) (inv); 
            targetSlots = sided.getInvAvailableSlots(side);
        } else {
            targetSlots = new int[inv.getInvSize()];
            for (int i = 0; i < targetSlots.length; i++) targetSlots[i] = i;
        }
        for (int i : targetSlots) {
            if (remaining <= 0 || i < 0 || i >= inv.getInvSize()) continue;
            if (inv instanceof CropMachineBlockEntity1201 && !((CropMachineBlockEntity1201) (inv)).isCropMatron() && i == HARVESTER_DISCHARGE_SLOT) { CropMachineBlockEntity1201 cm = (CropMachineBlockEntity1201) (inv); continue; }
            if (side != null && inv instanceof SidedInventory && !((SidedInventory) (inv)).canInsertInvStack(i, stack, side)) { SidedInventory sided = (SidedInventory) (inv); continue; }
            if (!bypassValidity && !inv.isValidInvStack(i, stack)) continue;
            ItemStack cur = inv.getInvStack(i);
            if (!cur.isEmpty() && com.ic2port.fabric.v114.util.Misc116.canCombine(cur, stack) && cur.getCount() < cur.getMaxCount()) {
                int add = Math.min(remaining, cur.getMaxCount() - cur.getCount());
                cur.increment(add);
                remaining -= add;
                inv.markDirty();
            }
        }
        for (int i : targetSlots) {
            if (remaining <= 0 || i < 0 || i >= inv.getInvSize()) continue;
            if (inv instanceof CropMachineBlockEntity1201 && !((CropMachineBlockEntity1201) (inv)).isCropMatron() && i == HARVESTER_DISCHARGE_SLOT) { CropMachineBlockEntity1201 cm = (CropMachineBlockEntity1201) (inv); continue; }
            if (side != null && inv instanceof SidedInventory && !((SidedInventory) (inv)).canInsertInvStack(i, stack, side)) { SidedInventory sided = (SidedInventory) (inv); continue; }
            if (!bypassValidity && !inv.isValidInvStack(i, stack)) continue;
            if (inv.getInvStack(i).isEmpty()) {
                ItemStack placed = stack.copy();
                int add = Math.min(remaining, placed.getMaxCount());
                placed.setCount(add);
                inv.setInvStack(i, placed);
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

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        nbt.putLong("energy", energyBuffer.stored());
        nbt.putInt("scanCooldown", scanCooldown);
        if (owner != null) nbt.putString("owner", owner.toString());
        CompoundTag tankNbt = new CompoundTag();
        waterTank.toTag(tankNbt);
        nbt.put("waterTank", tankNbt);
        ListTag list = new ListTag();
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            if (!slots[i].isEmpty()) {
                CompoundTag itemNbt = new CompoundTag();
                itemNbt.putByte("Slot", (byte) i);
                slots[i].toTag(itemNbt);
                list.add(itemNbt);
            }
        }
        nbt.put("Items", list);
    

        return nbt;

    }

    @Override
    public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        energyBuffer.restore(nbt.getLong("energy"));
        scanCooldown = Math.max(0, Math.min(200, nbt.getInt("scanCooldown")));
        owner = null;
        if (nbt.contains("owner")) {
            try { owner = java.util.UUID.fromString(nbt.getString("owner")); } catch (IllegalArgumentException ignored) { }
        }
        if (nbt.contains("waterTank")) {
            waterTank.readNbt(nbt.getCompound("waterTank"));
            waterTank.amount = Math.max(0L, Math.min(waterTank.getCapacity(), waterTank.amount));
            if (waterTank.amount == 0L || waterTank.variant.isBlank()) {
                waterTank.amount = 0L;
                waterTank.variant = FluidVariant.blank();
            }
        }
        for (int i = 0; i < INVENTORY_SIZE; i++) slots[i] = ItemStack.EMPTY;
        ListTag list = nbt.getList("Items", net.fabricmc.fabric.api.util.NbtType.COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag itemNbt = list.getCompound(i);
            int slot = itemNbt.getByte("Slot") & 255;
            if (slot < INVENTORY_SIZE) slots[slot] = ItemStack.fromTag(itemNbt);
        }
    }

    @Override public int[] getInvAvailableSlots(Direction side) {
        if (isCropMatron()) return ALL_SLOTS;
        if (side == Direction.DOWN) return ALL_SLOTS;
        if (side == Direction.UP) return DISCHARGE_ONLY_SLOTS;
        return HARVESTER_OUTPUT_SLOTS;
    }
    @Override public boolean canInsertInvStack(int slot, ItemStack stack, Direction dir) {
        if (dir == Direction.DOWN) return false;
        if (isCropMatron()) return acceptsSupply(stack);
        return slot == HARVESTER_DISCHARGE_SLOT && isValidInvStack(slot, stack);
    }
    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction dir) {
        if (isCropMatron()) {
            return com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("empty_cell"))
                    || (com.ic2port.fabric.v114.item.FluidCellItem1201.isUniversalCell(stack)
                    && com.ic2port.fabric.v114.item.FluidCellItem1201.fluid(stack).isBlank());
        }
        if (slot == HARVESTER_DISCHARGE_SLOT) {
            return ChargeableItem1201.consumableEnergyOf(stack) == 0L && ChargeableItem1201.charge(stack) == 0L;
        }
        return true;
    }
    @Override public int getInvSize() { return INVENTORY_SIZE; }
    @Override public boolean isInvEmpty() { for (ItemStack s : slots) if (!s.isEmpty()) return false; return true; }
    @Override public ItemStack getInvStack(int slot) { return (slot < 0 || slot >= INVENTORY_SIZE) ? ItemStack.EMPTY : slots[slot]; }
    @Override public ItemStack takeInvStack(int slot, int amount) { if (slot < 0 || slot >= INVENTORY_SIZE) return ItemStack.EMPTY; ItemStack out = slots[slot].split(amount); if (!out.isEmpty()) markDirty(); return out; }
    @Override public ItemStack removeInvStack(int slot) { if (slot < 0 || slot >= INVENTORY_SIZE) return ItemStack.EMPTY; ItemStack out = slots[slot]; slots[slot] = ItemStack.EMPTY; markDirty(); return out; }
    @Override public void setInvStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= INVENTORY_SIZE) return;
        slots[slot] = stack;
        markDirty();
    }
    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
        if (stack.isEmpty() || slot < 0 || slot >= INVENTORY_SIZE) return false;
        if (isCropMatron()) return acceptsSupply(stack);
        if (slot == HARVESTER_DISCHARGE_SLOT) {
            return ChargeableItem1201.isDischargeable(stack)
                    && (ChargeableItem1201.capacityOf(stack) <= 0L
                    || ChargeableItem1201.tierOf(stack).level() <= energyBuffer.tier().level());
        }
        return true;
    }
    @Override public boolean canPlayerUseInv(PlayerEntity player) {
        return world != null && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public void clear() { for (int i = 0; i < INVENTORY_SIZE; i++) slots[i] = ItemStack.EMPTY; markDirty(); }
}
