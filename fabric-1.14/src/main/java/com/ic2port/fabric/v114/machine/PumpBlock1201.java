package com.ic2port.fabric.v114.machine;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import com.ic2port.fabric.v114.util.Reg119;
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
import com.ic2port.fabric.v114.item.FluidCellItem1201;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.screen.EnergyProperties1201;
import com.ic2port.fabric.v114.screen.PumpScreenHandler1201;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.SimpleNamedContainerFactory;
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
                .with(FACING, context.getPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new PumpBlockEntity1201();
    }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !com.ic2port.fabric.v114.util.Misc116.isOf(oldState, this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void onBlockRemoved(BlockState state, World world, BlockPos pos,
            BlockState newState, boolean moved) {
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock()) && !moved
                && world.getBlockEntity(pos) instanceof PumpBlockEntity1201) { PumpBlockEntity1201 pump = (PumpBlockEntity1201) (world.getBlockEntity(pos)); 
            pump.dropInventory();
        }
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onBlockRemoved(state, world, pos, newState, moved);
    }

    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos,
            Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
    }


    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {



        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;



    }



    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        if (world.isClient) return ActionResult.SUCCESS;
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof PumpBlockEntity1201)) return ActionResult.PASS; PumpBlockEntity1201 pump = (PumpBlockEntity1201) (world.getBlockEntity(pos)); 
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!held.isEmpty() && com.ic2port.fabric.v114.util.Misc116.isOf(held, Items.BUCKET) && !pump.tank().isResourceBlank()
                && pump.tank().getAmount() >= FluidConstants.BUCKET) {
            Item bucket = Reg119.FLUID.getId(pump.tank().getResource().getFluid()).toString().equals("ic2port:milk")
                    ? Items.MILK_BUCKET
                    : pump.tank().getResource().getFluid().getBucketItem();
            if (bucket != Items.AIR) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (pump.tank().extract(pump.tank().getResource(), FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        ItemStack filled = new ItemStack(bucket);
                        if (!player.abilities.creativeMode) {
                            held.decrement(1);
                            if (held.isEmpty()) player.setStackInHand(hand, filled);
                            else if (!player.inventory.insertStack(filled)) player.dropItem(filled, false);
                        }
                        return ActionResult.SUCCESS;
                    }
                }
            }
        }
        boolean isEmptyCell = !held.isEmpty() && com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("empty_cell"));
        boolean isBlankUniversal = FluidCellItem1201.isUniversalCell(held)
                && FluidCellItem1201.fluid(held).isBlank();
        if (isEmptyCell || isBlankUniversal) {
            ItemStack cur = pump.getInvStack(PumpBlockEntity1201.CELL_INPUT_SLOT);
            int max = Math.min(pump.getInvMaxStackAmount(), held.getMaxCount());
            if (cur.isEmpty() || (com.ic2port.fabric.v114.util.Misc116.canCombine(cur, held) && cur.getCount() < max)) {
                int move = Math.min(held.getCount(), max - (cur.isEmpty() ? 0 : cur.getCount()));
                if (move > 0) {
                    if (cur.isEmpty()) pump.setInvStack(PumpBlockEntity1201.CELL_INPUT_SLOT, com.ic2port.fabric.v114.util.Misc119.copyWithCount(held, move));
                    else { cur.increment(move); pump.markDirty(); }
                    if (!player.abilities.creativeMode) held.decrement(move);
                    return ActionResult.SUCCESS;
                }
            }
        }
        PropertyDelegate props = new PropertyDelegate() {
            @Override public int get(int i) {
                switch (i) {
    case 0:
return EnergyProperties1201.low16(pump.energyNode().storedEnergy());
    case 1:
return (int) (pump.tank().getAmount() * 1000L / FluidConstants.BUCKET);
    case 2:
return 8000;
    case 3:
return EnergyProperties1201.high16(pump.energyNode().storedEnergy());
    case 4:
return EnergyProperties1201.low16(pump.energyNode().capacity());
    case 5:
return EnergyProperties1201.high16(pump.energyNode().capacity());
    case 6:
return (pump.hasWorld() && pump.getCachedState().contains(LIT) && pump.getCachedState().get(LIT)) ? 1 : 0;
    case 7:
return pump.tank().isResourceBlank() ? -1 : Reg119.FLUID.getRawId(pump.tank().getResource().getFluid());
    default:
return 0;
}
            }
            @Override public void set(int i, int v) { }
            @Override public int size() { return 8; }
        };
        player.openContainer(new SimpleNamedContainerFactory(
                (syncId, inv, p) -> new PumpScreenHandler1201(syncId, inv, pump, props),
                com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock())));
        return ActionResult.SUCCESS;
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
