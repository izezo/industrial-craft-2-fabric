package com.ic2port.fabric.v121.machine;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v121.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import com.ic2port.fabric.v121.screen.EnergyProperties1201;
import com.ic2port.fabric.v121.screen.MinerScreenHandler1201;
import net.minecraft.screen.PropertyDelegate;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;

/** Mining machine block for standard Miner and Advanced Miner. */
public final class MinerBlock1201 extends ModelBlockWithEntity1201 {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;

    private final String machineId;

    public MinerBlock1201(String machineId, Settings settings) {
        super(settings);
        this.machineId = machineId;
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(LIT, false));
    }

    public String machineId() { return machineId; }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState()
                .with(FACING, context.getHorizontalPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new MinerBlockEntity1201(pos, state);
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
                && world.getBlockEntity(pos) instanceof MinerBlockEntity1201 miner) {
            miner.dropInventory();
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
        return world.isClient || type != ModBlocks1201.MINER_ENTITY ? null :
                (w, p, s, entity) -> MinerBlockEntity1201.tick(w, p, s, (MinerBlockEntity1201) entity);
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
        if (!(world.getBlockEntity(pos) instanceof MinerBlockEntity1201 miner)) return ActionResult.PASS;
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!held.isEmpty() && !"advanced_miner".equals(machineId)) {
            int before = held.getCount();
            for (int slot : new int[]{MinerBlockEntity1201.DRILL_SLOT, MinerBlockEntity1201.SCANNER_SLOT,
                    MinerBlockEntity1201.PIPE_SLOT}) {
                if (miner.isValid(slot, held) && miner.insertIntoSlot(slot, held) > 0) {
                    if (player.getAbilities().creativeMode) held.setCount(before);
                    return ActionResult.CONSUME;
                }
            }
        }
        if (player.isSneaking() && "advanced_miner".equals(machineId)) {
            miner.setSilkTouch(!miner.silkTouch());
            player.sendMessage(Text.translatable("message.ic2port.miner_silk",
                    Text.translatable(miner.silkTouch() ? "message.ic2port.on" : "message.ic2port.off")), true);
            return ActionResult.CONSUME;
        }
        var props = new PropertyDelegate() {
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> EnergyProperties1201.low16(miner.energyNode().storedEnergy());
                    case 1 -> miner.currentY();
                    case 2 -> miner.silkTouch() ? 1 : 0;
                    case 3 -> miner.blacklistFilter() ? 1 : 0;
                    case 4 -> "advanced_miner".equals(machineId) ? 1 : 0;
                    case 5 -> EnergyProperties1201.high16(miner.energyNode().storedEnergy());
                    case 6 -> EnergyProperties1201.low16(miner.energyNode().capacity());
                    case 7 -> EnergyProperties1201.high16(miner.energyNode().capacity());
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) { }
            @Override public int size() { return 8; }
        };
        final boolean fAdv = "advanced_miner".equals(machineId);
        player.openHandledScreen(new ExtendedScreenHandlerFactory<Boolean>() {
            @Override public Boolean getScreenOpeningData(ServerPlayerEntity sp) {
                return fAdv;
            }
            @Override public Text getDisplayName() { return state.getBlock().getName(); }
            @Override public net.minecraft.screen.ScreenHandler createMenu(int syncId,
                    net.minecraft.entity.player.PlayerInventory inv, PlayerEntity p) {
                return new MinerScreenHandler1201(syncId, inv, miner, props, miner, fAdv);
            }
        });
        return ActionResult.CONSUME;
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
