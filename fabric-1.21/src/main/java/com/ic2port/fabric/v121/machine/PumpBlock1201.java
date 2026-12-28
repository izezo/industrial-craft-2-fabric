package com.ic2port.fabric.v121.machine;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v121.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.fabric.v121.item.FluidCellItem1201;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import com.ic2port.fabric.v121.screen.EnergyProperties1201;
import com.ic2port.fabric.v121.screen.PumpScreenHandler1201;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.util.math.Direction;

/** Fluid Pump block: extracts adjacent/below fluid sources into internal 8-bucket tank & fills cells. */
public final class PumpBlock1201 extends ModelBlockWithEntity1201 {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;

    public PumpBlock1201(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(LIT, false));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState()
                .with(FACING, context.getHorizontalPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new PumpBlockEntity1201(pos, state);
    }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !oldState.isOf(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    //? if <1.21.5 {
    @Override public void onStateReplaced(BlockState state, World world, BlockPos pos,
            BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && !moved
                && world.getBlockEntity(pos) instanceof PumpBlockEntity1201 pump) {
            pump.dropInventory();
        }
        if (!state.isOf(newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
    //? } else {
    /*@Override public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.onStateReplaced(state, world, pos, moved);
    }*/
    //? }

    //? if <1.21.2 {
    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
    }
    //? } else {
    /*@Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, net.minecraft.world.block.WireOrientation wireOrientation, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }*/
    //? }
    private void ic2port$neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient || type != ModBlocks1201.PUMP_ENTITY ? null :
                (w, p, s, entity) -> PumpBlockEntity1201.tick(w, p, s, (PumpBlockEntity1201) entity);
    }

    
    @Override
    protected net.minecraft.util.ItemActionResult onUseWithItem(
            net.minecraft.item.ItemStack held, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        return com.ic2port.fabric.v121.util.Use121.toItemResult(onUse(state, world, pos, player, hand, hit));
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, BlockHitResult hit) {
        return onUse(state, world, pos, player, Hand.MAIN_HAND, hit);
    }
    public ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        if (world.isClient) return ActionResult.SUCCESS;
        if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof PumpBlockEntity1201 pump)) return ActionResult.PASS;
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!held.isEmpty() && held.isOf(Items.BUCKET) && !pump.tank().isResourceBlank()
                && pump.tank().getAmount() >= FluidConstants.BUCKET) {
            Item bucket = Registries.FLUID.getId(pump.tank().getResource().getFluid()).toString().equals("ic2port:milk")
                    ? Items.MILK_BUCKET
                    : pump.tank().getResource().getFluid().getBucketItem();
            if (bucket != Items.AIR) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (pump.tank().extract(pump.tank().getResource(), FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        ItemStack filled = new ItemStack(bucket);
                        if (!player.getAbilities().creativeMode) {
                            held.decrement(1);
                            if (held.isEmpty()) player.setStackInHand(hand, filled);
                            else if (!player.getInventory().insertStack(filled)) player.dropItem(filled, false);
                        }
                        return ActionResult.CONSUME;
                    }
                }
            }
        }
        boolean isEmptyCell = !held.isEmpty() && held.isOf(ModItems1201.byId("empty_cell"));
        boolean isBlankUniversal = FluidCellItem1201.isUniversalCell(held)
                && FluidCellItem1201.fluid(held).isBlank();
        if (isEmptyCell || isBlankUniversal) {
            ItemStack cur = pump.getStack(PumpBlockEntity1201.CELL_INPUT_SLOT);
            int max = Math.min(pump.getMaxCountPerStack(), held.getMaxCount());
            if (cur.isEmpty() || (ItemStack.areItemsAndComponentsEqual(cur, held) && cur.getCount() < max)) {
                int move = Math.min(held.getCount(), max - (cur.isEmpty() ? 0 : cur.getCount()));
                if (move > 0) {
                    if (cur.isEmpty()) pump.setStack(PumpBlockEntity1201.CELL_INPUT_SLOT, held.copyWithCount(move));
                    else { cur.increment(move); pump.markDirty(); }
                    if (!player.getAbilities().creativeMode) held.decrement(move);
                    return ActionResult.CONSUME;
                }
            }
        }
        var props = new PropertyDelegate() {
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> EnergyProperties1201.low16(pump.energyNode().storedEnergy());
                    case 1 -> (int) (pump.tank().getAmount() * 1000L / FluidConstants.BUCKET);
                    case 2 -> 8000;
                    case 3 -> EnergyProperties1201.high16(pump.energyNode().storedEnergy());
                    case 4 -> EnergyProperties1201.low16(pump.energyNode().capacity());
                    case 5 -> EnergyProperties1201.high16(pump.energyNode().capacity());
                    case 6 -> (pump.getCachedState().contains(LIT) && pump.getCachedState().get(LIT)) ? 1 : 0;
                    case 7 -> pump.tank().isResourceBlank() ? -1 : Registries.FLUID.getRawId(pump.tank().getResource().getFluid());
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) { }
            @Override public int size() { return 8; }
        };
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, inv, p) -> new PumpScreenHandler1201(syncId, inv, pump, props),
                state.getBlock().getName()));
        return ActionResult.CONSUME;
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
