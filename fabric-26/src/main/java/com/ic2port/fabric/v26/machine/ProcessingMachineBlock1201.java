package com.ic2port.fabric.v26.machine;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.screen.OreProcessorScreenHandler1201;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;

/** Generic processing machine block; the machine id selects its core spec. */
public final class ProcessingMachineBlock1201 extends ModelBlockWithEntity1201 {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final String machineId;

    public ProcessingMachineBlock1201(String machineId, Properties settings) {
        super(settings);
        this.machineId = machineId;
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    public String machineId() { return machineId; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(LIT, false);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ProcessingMachineBlockEntity1201(pos, state);
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, net.minecraft.core.Direction dir) { return comparatorOutput121(state, world, pos); }
    private int comparatorOutput121(BlockState state, Level world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof ProcessingMachineBlockEntity1201 m) {
            int flags = ProcessingMachineBlockEntity1201.auxSlotFlagsFor(machineId);
            int slots = 0;
            float fill = 0f;
            int[] checked = {
                    ProcessingMachineBlockEntity1201.INPUT_SLOT,
                    ProcessingMachineBlockEntity1201.OUTPUT_SLOT,
                    ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT,
                    ProcessingMachineBlockEntity1201.AUX_OUTPUT_SLOT
            };
            boolean[] active = {
                    (flags & 32) == 0,
                    (flags & 32) == 0,
                    (flags & 1) != 0,
                    (flags & 2) != 0
            };
            for (int i = 0; i < checked.length; i++) {
                if (!active[i]) continue;
                slots++;
                ItemStack s = m.getItem(checked[i]);
                if (!s.isEmpty()) fill += (float) s.getCount() / Math.max(1, s.getMaxStackSize());
            }
            if (slots == 0 && m.hasFluidTanks()) {
                long cap = m.fluidTank().getCapacity();
                return cap <= 0L || m.fluidTank().getAmount() <= 0L ? 0
                        : Math.min(15, 1 + (int) (m.fluidTank().getAmount() * 14L / cap));
            }
            return fill <= 0f || slots == 0 ? 0 : Math.min(15, 1 + (int) Math.floor(fill / slots * 14f));
        }
        return 0;
    }

    @Override public void onPlace(BlockState state, Level world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onPlace(state, world, pos, oldState, notify);
        if (!world.isClientSide() && !oldState.is(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() || type != ModBlocks1201.PROCESSING_ENTITY ? null :
                (world2, pos2, state2, entity) -> ProcessingMachineBlockEntity1201.tick(
                        world2, pos2, state2, (ProcessingMachineBlockEntity1201) entity);
    }

    
    @Override
    protected net.minecraft.world.InteractionResult useItemOn(
            net.minecraft.world.item.ItemStack held, BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        return com.ic2port.fabric.v26.util.Use121.toItemResult(onUse(state, world, pos, player, hand, hit));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos,
            Player player, BlockHitResult hit) {
        return onUse(state, world, pos, player, InteractionHand.MAIN_HAND, hit);
    }
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        if (!(world.getBlockEntity(pos) instanceof ProcessingMachineBlockEntity1201)) return InteractionResult.PASS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        ProcessingMachineBlockEntity1201 machine = (ProcessingMachineBlockEntity1201) world.getBlockEntity(pos);
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if (!held.isEmpty() && (held.getItem() instanceof BucketItem
                || held.is(Items.MILK_BUCKET)
                || (held.getItem() instanceof com.ic2port.fabric.v26.item.FluidCellItem1201
                        && ("fermenter".equals(machineId) || "electrolyzer".equals(machineId)
                                || "condenser".equals(machineId) || "solar_distiller".equals(machineId)
                                || "coke_kiln".equals(machineId) || "liquid_heat_exchanger".equals(machineId)
                                || "canner".equals(machineId) || "fluid_bottler".equals(machineId)
                                || "blast_furnace".equals(machineId) || "uu_assembly_bench".equals(machineId))))
                && machine.interactBucket(player, hand)) {
            return InteractionResult.CONSUME;
        }
        if (held.isEmpty() && !player.isShiftKeyDown()) {
            player.openMenu(new ExtendedMenuProvider<String>() {
                @Override public String getScreenOpeningData(ServerPlayer sp) {
                    return machineId;
                }
                @Override public Component getDisplayName() { return state.getBlock().getName(); }
                @Override public AbstractContainerMenu createMenu(int syncId, net.minecraft.world.entity.player.Inventory inventory, Player ignored) {
                    return new OreProcessorScreenHandler1201(syncId, inventory, machine, machine.properties(), machineId);
                }
            });
            return InteractionResult.CONSUME;
        }
        if (!held.isEmpty() && machine.canPlaceItem(ProcessingMachineBlockEntity1201.INPUT_SLOT, held)) {
            int moved = machine.insertInput(player.getAbilities().instabuild ? held.copy() : held);
            if (moved > 0) {
                return InteractionResult.CONSUME;
            }
        }
        if (!held.isEmpty() && machine.canPlaceItem(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START, held)) {
            for (int slot = ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START;
                    slot < ProcessingMachineBlockEntity1201.UPGRADE_SLOT_END; slot++) {
                if (machine.getItem(slot).isEmpty()) {
                    machine.setItem(slot, held.copyWithCount(1));
                    if (!player.getAbilities().instabuild) held.shrink(1);
                    return InteractionResult.CONSUME;
                }
            }
        }
        if (!held.isEmpty() && machine.canPlaceItem(ProcessingMachineBlockEntity1201.TOOL_SLOT, held)) {
            ItemStack current = machine.getItem(ProcessingMachineBlockEntity1201.TOOL_SLOT);
            int max = "liquid_heat_exchanger".equals(machineId) ? 10
                    : ("condenser".equals(machineId) ? 4 : Math.min(held.getMaxStackSize(), 64));
            if (current.isEmpty() || (ItemStack.isSameItemSameComponents(current, held) && current.getCount() < max)) {
                int moved = Math.min(held.getCount(), max - (current.isEmpty() ? 0 : current.getCount()));
                if (moved > 0) {
                    if (current.isEmpty()) machine.setItem(ProcessingMachineBlockEntity1201.TOOL_SLOT, held.copyWithCount(moved));
                    else { current.grow(moved); machine.setChanged(); }
                    if (!player.getAbilities().instabuild) held.shrink(moved);
                    return InteractionResult.CONSUME;
                }
            }
        }
        if (!held.isEmpty() && machine.canPlaceItem(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, held)) {
            ItemStack current = machine.getItem(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT);
            if (current.isEmpty() || (ItemStack.isSameItemSameComponents(current, held) && current.getCount() < current.getMaxStackSize())) {
                int max = Math.min(machine.getMaxStackSize(), held.getMaxStackSize());
                int moved = Math.min(held.getCount(), max - (current.isEmpty() ? 0 : current.getCount()));
                if (moved > 0) {
                    if (current.isEmpty()) machine.setItem(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, held.copyWithCount(moved));
                    else { current.grow(moved); machine.setChanged(); }
                    if (!player.getAbilities().instabuild) held.shrink(moved);
                    return InteractionResult.CONSUME;
                }
            }
        }
        if (player.isShiftKeyDown()) {
            ItemStack product = machine.collectOutput(1);
            if (!product.isEmpty()) {
                if (!player.getInventory().add(product)) com.ic2port.fabric.v26.util.World121.dropItem(player, product, false);
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        }
        player.openMenu(new ExtendedMenuProvider<String>() {
            @Override public String getScreenOpeningData(ServerPlayer sp) {
                return machineId;
            }
            @Override public Component getDisplayName() { return state.getBlock().getName(); }
            @Override public AbstractContainerMenu createMenu(int syncId, net.minecraft.world.entity.player.Inventory inventory, Player ignored) {
                return new OreProcessorScreenHandler1201(syncId, inventory, machine, machine.properties(), machineId);
            }
        });
        return InteractionResult.CONSUME;
    }

    public static void rotateFacing(Level world, BlockPos pos, Player player) {
        BlockState state = world.getBlockState(pos);
        if (!state.hasProperty(FACING)) return;
        Direction next = player.isShiftKeyDown()
                ? state.getValue(FACING).getCounterClockWise()
                : state.getValue(FACING).getClockWise();
        world.setBlock(pos, state.setValue(FACING, next), Block.UPDATE_CLIENTS);
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
