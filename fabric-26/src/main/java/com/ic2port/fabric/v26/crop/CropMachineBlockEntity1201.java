package com.ic2port.fabric.v26.crop;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v26.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.machine.MinerBlockEntity1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;

/**
 * Shared block entity for Crop Harvester (9x9x3 automatic harvest) and Crop Matron (fertilize/hydrate/weed-ex).
 */
public final class CropMachineBlockEntity1201 extends BlockEntity implements WorldlyContainer, EnergyNodeProvider1201 {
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
            4 * FluidConstants.BUCKET, this::setChanged);
    private final MinerBlockEntity1201.BufferedEnergyNode energyBuffer;
    private int scanCooldown;
    private java.util.UUID owner;

    public CropMachineBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.CROP_MACHINE_ENTITY, pos, state);
        for (int i = 0; i < INVENTORY_SIZE; i++) slots[i] = ItemStack.EMPTY;
        this.energyBuffer = new MinerBlockEntity1201.BufferedEnergyNode(VoltageTier.LV, 4_000L);
    }

    public java.util.UUID ownerUuid() { return owner; }
    public void claim(Player player) {
        if (owner == null && player != null) {
            owner = player.getUUID();
            setChanged();
        }
    }

    public boolean isCropMatron() {
        return getBlockState().getBlock() instanceof CropMachineBlock1201 block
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
        setChanged();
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

    public static void tick(Level world, BlockPos pos, BlockState state, CropMachineBlockEntity1201 entity) {
        if (world.isClientSide()) return;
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
                        entity.setChanged();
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
        if (state.hasProperty(CropMachineBlock1201.LIT) && state.getValue(CropMachineBlock1201.LIT) != didWork) {
            world.setBlock(pos, state.setValue(CropMachineBlock1201.LIT, didWork), Block.UPDATE_CLIENTS);
        }
        if (didWork) entity.setChanged();
    }

    public static boolean canAffectPosition(Level world, BlockPos targetPos) {
        if (world instanceof net.minecraft.server.level.ServerLevel serverWorld) {
            return com.ic2port.fabric.v26.machine.MinerBlockEntity1201.canMinePosition(serverWorld, targetPos);
        }
        return world.isInWorldBounds(targetPos) && world.hasChunkAt(targetPos)
                && world.getWorldBorder().isWithinBounds(targetPos) && world.isInWorldBounds(targetPos);
    }

    private boolean canAffect(Level world, BlockPos targetPos) {
        if (!canAffectPosition(world, targetPos)) return false;
        if (owner != null && world instanceof net.minecraft.server.level.ServerLevel serverWorld) {
            Player ownerPlayer = serverWorld.getServer().getPlayerList().getPlayer(owner);
            if (ownerPlayer != null) {
                return com.ic2port.fabric.v26.Ic2PortFabric1201.checkBlockBreakPermission(
                        serverWorld, ownerPlayer, targetPos,
                        serverWorld.getBlockState(targetPos), serverWorld.getBlockEntity(targetPos));
            }
        }
        return true;
    }

    private boolean tickHarvester(Level world, BlockPos origin) {
        boolean worked = false;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    BlockPos targetPos = origin.offset(dx, dy, dz);
                    if (!canAffect(world, targetPos)) continue;
                    if (!(world.getBlockEntity(targetPos) instanceof CropBlockEntity1201 crop)) continue;
                    if (!crop.hasCrop() || !crop.state().isMature() || crop.state().isWeed()) continue;
                    if (!tryConsume(100)) return worked;
                    List<ItemStack> drops = crop.harvest();
                    for (ItemStack drop : drops) {
                        int rem = pushToAdjacentOrSelf(world, origin, drop.copy());
                        if (rem > 0) {
                            drop.setCount(rem);
                            Block.popResource(world, origin.above(), drop);
                        }
                    }
                    worked = true;
                }
            }
        }
        return worked;
    }

    private boolean tickCropMatron(Level world, BlockPos origin) {
        boolean worked = false;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    BlockPos targetPos = origin.offset(dx, dy, dz);
                    if (!canAffect(world, targetPos)) continue;
                    if (!(world.getBlockEntity(targetPos) instanceof CropBlockEntity1201 crop)) continue;
                    if (crop.hasCrop() && !crop.state().isWeed() && !crop.state().isMature()
                            && crop.fertilizerTicks() <= 20 && energyBuffer.stored() >= 32) {
                        ItemStack fert = consumeSupplyItem("super_fertilizer", "fertilizer", null);
                        if (fert.isEmpty()) fert = consumeSupplyItem(null, null, Items.BONE_MEAL);
                        if (!fert.isEmpty()) {
                            tryConsume(32);
                            boolean isSuper = fert.is(ModItems1201.byId("super_fertilizer"));
                            boolean isBoneMeal = fert.is(Items.BONE_MEAL);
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
                            boolean isCell = weedEx.is(ModItems1201.byId("weed_ex_cell"));
                            boolean isUniCell = !isCell && com.ic2port.fabric.v26.item.FluidCellItem1201.isUniversalCell(weedEx)
                                    && isWeedExFluid(com.ic2port.fabric.v26.item.FluidCellItem1201.fluid(weedEx));
                            int duration = isUniCell
                                    ? Math.min(6000, Math.max(60, com.ic2port.fabric.v26.item.FluidCellItem1201.amountMb(weedEx) * 6))
                                    : 6000;
                            if (isCell || isUniCell) {
                                Item retCell = isUniCell ? weedEx.getItem() : ModItems1201.byId("universal_fluid_cell");
                                if (retCell == null) retCell = ModItems1201.byId("empty_cell");
                                if (retCell != null) {
                                    int rem = pushToAdjacentOrSelf(world, origin, new ItemStack(retCell));
                                    if (rem > 0) Block.popResource(world, origin.above(), new ItemStack(retCell, rem));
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
                if (!s.isEmpty() && s.is(hydration)) {
                    if (s.isDamageableItem()) {
                        s.setDamageValue(s.getDamageValue() + 1);
                        if (s.getDamageValue() >= s.getMaxDamage()) {
                            slots[i] = ItemStack.EMPTY;
                            Item emptyCell = ModItems1201.byId("empty_cell");
                            if (emptyCell != null && level != null) {
                                int rem = pushToAdjacentOrSelf(level, worldPosition, new ItemStack(emptyCell));
                                if (rem > 0) Block.popResource(level, worldPosition.above(), new ItemStack(emptyCell, rem));
                            }
                        }
                    } else {
                        s.split(1);
                    }
                    setChanged();
                    return 6000;
                }
            }
        }
        return 0;
    }

    private static boolean isWeedExFluid(FluidVariant variant) {
        if (variant == null || variant.isBlank()) return false;
        net.minecraft.resources.Identifier id = net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(variant.getFluid());
        return id != null && "ic2port".equals(id.getNamespace()) && "weed_ex".equals(id.getPath());
    }

    private static boolean isWeedExSupply(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(ModItems1201.byId("weed_ex"))
                || stack.is(ModItems1201.byId("weed_ex_spray"))
                || stack.is(ModItems1201.byId("weed_ex_cell"))) {
            return true;
        }
        return com.ic2port.fabric.v26.item.FluidCellItem1201.isUniversalCell(stack)
                && isWeedExFluid(com.ic2port.fabric.v26.item.FluidCellItem1201.fluid(stack))
                && com.ic2port.fabric.v26.item.FluidCellItem1201.amountMb(stack) > 0;
    }

    private ItemStack consumeWeedExItem() {
        ItemStack out = consumeSupplyItem("weed_ex_spray", "weed_ex", null);
        if (!out.isEmpty()) return out;
        out = consumeSupplyItem("weed_ex_cell", null, null);
        if (!out.isEmpty()) return out;
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            ItemStack s = slots[i];
            if (!s.isEmpty() && com.ic2port.fabric.v26.item.FluidCellItem1201.isUniversalCell(s)
                    && isWeedExFluid(com.ic2port.fabric.v26.item.FluidCellItem1201.fluid(s))
                    && com.ic2port.fabric.v26.item.FluidCellItem1201.amountMb(s) > 0) {
                ItemStack split = s.split(1);
                setChanged();
                return split;
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean isSupplyItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.is(ModItems1201.byId("fertilizer"))
                || stack.is(ModItems1201.byId("super_fertilizer"))
                || stack.is(Items.BONE_MEAL)
                || stack.is(ModItems1201.byId("hydration_cell"))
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
            if ((a != null && s.is(a)) || (b != null && s.is(b)) || (vanillaItem != null && s.is(vanillaItem))) {
                ItemStack out = s.split(1);
                setChanged();
                return out;
            }
        }
        return ItemStack.EMPTY;
    }

    private int pushToAdjacentOrSelf(Level world, BlockPos origin, ItemStack stack) {
        int remaining = stack.getCount();
        for (Direction dir : Direction.values()) {
            BlockPos adjPos = origin.relative(dir);
            if (!world.hasChunkAt(adjPos)) continue;
            if (world.getBlockEntity(adjPos) instanceof CropMachineBlockEntity1201) continue;
            Container inv = com.ic2port.fabric.v26.inventory.BlockInventoryHelper1201.getBlockInventory(world, adjPos);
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
                && (copy.is(ModItems1201.byId("empty_cell"))
                || (com.ic2port.fabric.v26.item.FluidCellItem1201.isUniversalCell(copy)
                && com.ic2port.fabric.v26.item.FluidCellItem1201.fluid(copy).isBlank()));
        return insertIntoTargetInventory(this, null, copy, allowEmptyCell);
    }

    public int insertIntoInventory(ItemStack stack) {
        return insertIntoTargetInventory(this, null, stack, false);
    }

    private static int insertIntoTargetInventory(Container inv, Direction side, ItemStack stack) {
        return insertIntoTargetInventory(inv, side, stack, false);
    }

    private static int insertIntoTargetInventory(Container inv, Direction side, ItemStack stack, boolean bypassValidity) {
        int remaining = stack.getCount();
        int[] targetSlots;
        if (side != null && inv instanceof WorldlyContainer sided) {
            targetSlots = sided.getSlotsForFace(side);
        } else {
            targetSlots = new int[inv.getContainerSize()];
            for (int i = 0; i < targetSlots.length; i++) targetSlots[i] = i;
        }
        for (int i : targetSlots) {
            if (remaining <= 0 || i < 0 || i >= inv.getContainerSize()) continue;
            if (inv instanceof CropMachineBlockEntity1201 cm && !cm.isCropMatron() && i == HARVESTER_DISCHARGE_SLOT) continue;
            if (side != null && inv instanceof WorldlyContainer sided && !sided.canPlaceItemThroughFace(i, stack, side)) continue;
            if (!bypassValidity && !inv.canPlaceItem(i, stack)) continue;
            ItemStack cur = inv.getItem(i);
            if (!cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, stack) && cur.getCount() < cur.getMaxStackSize()) {
                int add = Math.min(remaining, cur.getMaxStackSize() - cur.getCount());
                cur.grow(add);
                remaining -= add;
                inv.setChanged();
            }
        }
        for (int i : targetSlots) {
            if (remaining <= 0 || i < 0 || i >= inv.getContainerSize()) continue;
            if (inv instanceof CropMachineBlockEntity1201 cm && !cm.isCropMatron() && i == HARVESTER_DISCHARGE_SLOT) continue;
            if (side != null && inv instanceof WorldlyContainer sided && !sided.canPlaceItemThroughFace(i, stack, side)) continue;
            if (!bypassValidity && !inv.canPlaceItem(i, stack)) continue;
            if (inv.getItem(i).isEmpty()) {
                ItemStack placed = stack.copy();
                int add = Math.min(remaining, placed.getMaxStackSize());
                placed.setCount(add);
                inv.setItem(i, placed);
                remaining -= add;
                inv.setChanged();
            }
        }
        return remaining;
    }

    public void dropInventory() {
        if (level == null || level.isClientSide()) return;
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            ItemStack s = slots[i];
            if (!s.isEmpty()) Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, s.copy());
            slots[i] = ItemStack.EMPTY;
        }
    }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putLong("energy", energyBuffer.stored());
        nbt.putInt("scanCooldown", scanCooldown);
        if (owner != null) nbt.putString("owner", owner.toString());
        CompoundTag tankNbt = new CompoundTag();
        com.ic2port.fabric.v26.util.View121.writeTank(waterTank, tankNbt, registryLookup);
        nbt.put("waterTank", tankNbt);
        ListTag list = new ListTag();
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            if (!slots[i].isEmpty()) {
                CompoundTag itemNbt = new CompoundTag();
                itemNbt.putByte("Slot", (byte) i);
                com.ic2port.fabric.v26.util.ItemNbt1206.encodeItemInto(slots[i], itemNbt);
                list.add(itemNbt);
            }
        }
        nbt.put("Items", list);
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {energyBuffer.restore(com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "energy"));
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {energyBuffer.restore(com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "energy"));*///? }
        scanCooldown = Math.max(0, Math.min(200, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "scanCooldown")));
        owner = null;
        if (nbt.contains("owner")) {
            try { owner = java.util.UUID.fromString(com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "owner")); } catch (IllegalArgumentException ignored) { }
        }
        if (nbt.contains("waterTank")) {
            com.ic2port.fabric.v26.util.View121.readTank(waterTank, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "waterTank"), registryLookup);
            waterTank.amount = Math.max(0L, Math.min(waterTank.getCapacity(), waterTank.amount));
            if (waterTank.amount == 0L || waterTank.variant.isBlank()) {
                waterTank.amount = 0L;
                waterTank.variant = FluidVariant.blank();
            }
        }
        for (int i = 0; i < INVENTORY_SIZE; i++) slots[i] = ItemStack.EMPTY;
        ListTag list = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "Items", CompoundTag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag itemNbt = com.ic2port.fabric.v26.util.Nbt121.listCompound(list, i);
            int slot = com.ic2port.fabric.v26.util.Nbt121.getByte(itemNbt, "Slot") & 255;
            if (slot < INVENTORY_SIZE) slots[slot] = com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, itemNbt);
        }
    }

    @Override public int[] getSlotsForFace(Direction side) {
        if (isCropMatron()) return ALL_SLOTS;
        if (side == Direction.DOWN) return ALL_SLOTS;
        if (side == Direction.UP) return DISCHARGE_ONLY_SLOTS;
        return HARVESTER_OUTPUT_SLOTS;
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        if (dir == Direction.DOWN) return false;
        if (isCropMatron()) return acceptsSupply(stack);
        return slot == HARVESTER_DISCHARGE_SLOT && canPlaceItem(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        if (isCropMatron()) {
            return stack.is(ModItems1201.byId("empty_cell"))
                    || (com.ic2port.fabric.v26.item.FluidCellItem1201.isUniversalCell(stack)
                    && com.ic2port.fabric.v26.item.FluidCellItem1201.fluid(stack).isBlank());
        }
        if (slot == HARVESTER_DISCHARGE_SLOT) {
            return ChargeableItem1201.consumableEnergyOf(stack) == 0L && ChargeableItem1201.charge(stack) == 0L;
        }
        return true;
    }
    @Override public int getContainerSize() { return INVENTORY_SIZE; }
    @Override public boolean isEmpty() { for (ItemStack s : slots) if (!s.isEmpty()) return false; return true; }
    @Override public ItemStack getItem(int slot) { return (slot < 0 || slot >= INVENTORY_SIZE) ? ItemStack.EMPTY : slots[slot]; }
    @Override public ItemStack removeItem(int slot, int amount) { if (slot < 0 || slot >= INVENTORY_SIZE) return ItemStack.EMPTY; ItemStack out = slots[slot].split(amount); if (!out.isEmpty()) setChanged(); return out; }
    @Override public ItemStack removeItemNoUpdate(int slot) { if (slot < 0 || slot >= INVENTORY_SIZE) return ItemStack.EMPTY; ItemStack out = slots[slot]; slots[slot] = ItemStack.EMPTY; setChanged(); return out; }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= INVENTORY_SIZE) return;
        slots[slot] = stack;
        setChanged();
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (stack.isEmpty() || slot < 0 || slot >= INVENTORY_SIZE) return false;
        if (isCropMatron()) return acceptsSupply(stack);
        if (slot == HARVESTER_DISCHARGE_SLOT) {
            return ChargeableItem1201.isDischargeable(stack)
                    && (ChargeableItem1201.capacityOf(stack) <= 0L
                    || ChargeableItem1201.tierOf(stack).level() <= energyBuffer.tier().level());
        }
        return true;
    }
    @Override public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }
    @Override public void clearContent() { for (int i = 0; i < INVENTORY_SIZE; i++) slots[i] = ItemStack.EMPTY; setChanged(); }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            dropInventory();
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
