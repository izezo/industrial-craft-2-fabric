package com.ic2port.fabric.v26.machine;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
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
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.screen.EnergyProperties1201;
import com.ic2port.fabric.v26.screen.PumpScreenHandler1201;

/** Fluid Pump block: extracts adjacent/below fluid sources into internal 8-bucket tank & fills cells. */
public final class PumpBlock1201 extends ModelBlockWithEntity1201 {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public PumpBlock1201(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(LIT, false);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PumpBlockEntity1201(pos, state);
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
        return world.isClientSide() || type != ModBlocks1201.PUMP_ENTITY ? null :
                (w, p, s, entity) -> PumpBlockEntity1201.tick(w, p, s, (PumpBlockEntity1201) entity);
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
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof PumpBlockEntity1201 pump)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if (!held.isEmpty() && held.is(Items.BUCKET) && !pump.tank().isResourceBlank()
                && pump.tank().getAmount() >= FluidConstants.BUCKET) {
            Item bucket = BuiltInRegistries.FLUID.getKey(pump.tank().getResource().getFluid()).toString().equals("ic2port:milk")
                    ? Items.MILK_BUCKET
                    : com.ic2port.fabric.v26.util.World121.bucketItemOf(pump.tank().getResource().getFluid());
            if (bucket != Items.AIR) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (pump.tank().extract(pump.tank().getResource(), FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        ItemStack filled = new ItemStack(bucket);
                        if (!player.getAbilities().instabuild) {
                            held.shrink(1);
                            if (held.isEmpty()) player.setItemInHand(hand, filled);
                            else if (!player.getInventory().add(filled)) com.ic2port.fabric.v26.util.World121.dropItem(player, filled, false);
                        }
                        return InteractionResult.CONSUME;
                    }
                }
            }
        }
        boolean isEmptyCell = !held.isEmpty() && held.is(ModItems1201.byId("empty_cell"));
        boolean isBlankUniversal = FluidCellItem1201.isUniversalCell(held)
                && FluidCellItem1201.fluid(held).isBlank();
        if (isEmptyCell || isBlankUniversal) {
            ItemStack cur = pump.getItem(PumpBlockEntity1201.CELL_INPUT_SLOT);
            int max = Math.min(pump.getMaxStackSize(), held.getMaxStackSize());
            if (cur.isEmpty() || (ItemStack.isSameItemSameComponents(cur, held) && cur.getCount() < max)) {
                int move = Math.min(held.getCount(), max - (cur.isEmpty() ? 0 : cur.getCount()));
                if (move > 0) {
                    if (cur.isEmpty()) pump.setItem(PumpBlockEntity1201.CELL_INPUT_SLOT, held.copyWithCount(move));
                    else { cur.grow(move); pump.setChanged(); }
                    if (!player.getAbilities().instabuild) held.shrink(move);
                    return InteractionResult.CONSUME;
                }
            }
        }
        var props = new ContainerData() {
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> EnergyProperties1201.low16(pump.energyNode().storedEnergy());
                    case 1 -> (int) (pump.tank().getAmount() * 1000L / FluidConstants.BUCKET);
                    case 2 -> 8000;
                    case 3 -> EnergyProperties1201.high16(pump.energyNode().storedEnergy());
                    case 4 -> EnergyProperties1201.low16(pump.energyNode().capacity());
                    case 5 -> EnergyProperties1201.high16(pump.energyNode().capacity());
                    case 6 -> (pump.getBlockState().hasProperty(LIT) && pump.getBlockState().getValue(LIT)) ? 1 : 0;
                    case 7 -> pump.tank().isResourceBlank() ? -1 : BuiltInRegistries.FLUID.getId(pump.tank().getResource().getFluid());
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) { }
            @Override public int getCount() { return 8; }
        };
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new PumpScreenHandler1201(syncId, inv, pump, props),
                state.getBlock().getName()));
        return InteractionResult.CONSUME;
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
