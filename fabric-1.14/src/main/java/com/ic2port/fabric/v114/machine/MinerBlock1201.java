package com.ic2port.fabric.v114.machine;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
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
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.screen.EnergyProperties1201;
import com.ic2port.fabric.v114.screen.MinerScreenHandler1201;
import net.minecraft.container.PropertyDelegate;
import com.ic2port.fabric.v114.util.ScreenCompat115;
import net.minecraft.util.PacketByteBuf;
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
                .with(FACING, context.getPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new MinerBlockEntity1201(getDefaultState());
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
                && world.getBlockEntity(pos) instanceof MinerBlockEntity1201) { MinerBlockEntity1201 miner = (MinerBlockEntity1201) (world.getBlockEntity(pos)); 
            miner.dropInventory();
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
        if (!(world.getBlockEntity(pos) instanceof MinerBlockEntity1201)) return ActionResult.PASS; MinerBlockEntity1201 miner = (MinerBlockEntity1201) (world.getBlockEntity(pos)); 
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!held.isEmpty() && !"advanced_miner".equals(machineId)) {
            int before = held.getCount();
            for (int slot : new int[]{MinerBlockEntity1201.DRILL_SLOT, MinerBlockEntity1201.SCANNER_SLOT,
                    MinerBlockEntity1201.PIPE_SLOT}) {
                if (miner.isValidInvStack(slot, held) && miner.insertIntoSlot(slot, held) > 0) {
                    if (player.abilities.creativeMode) held.setCount(before);
                    return ActionResult.SUCCESS;
                }
            }
        }
        if (player.isSneaking() && "advanced_miner".equals(machineId)) {
            miner.setSilkTouch(!miner.silkTouch());
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.miner_silk",
                    com.ic2port.fabric.v114.util.Text119.translatable(miner.silkTouch() ? "message.ic2port.on" : "message.ic2port.off")), true);
            return ActionResult.SUCCESS;
        }
        PropertyDelegate props = new PropertyDelegate() {
            @Override public int get(int i) {
                switch (i) {
    case 0:
return EnergyProperties1201.low16(miner.energyNode().storedEnergy());
    case 1:
return miner.currentY();
    case 2:
return miner.silkTouch() ? 1 : 0;
    case 3:
return miner.blacklistFilter() ? 1 : 0;
    case 4:
return "advanced_miner".equals(machineId) ? 1 : 0;
    case 5:
return EnergyProperties1201.high16(miner.energyNode().storedEnergy());
    case 6:
return EnergyProperties1201.low16(miner.energyNode().capacity());
    case 7:
return EnergyProperties1201.high16(miner.energyNode().capacity());
    default:
return 0;
}
            }
            @Override public void set(int i, int v) { }
            @Override public int size() { return 8; }
        };
        final boolean fAdv = "advanced_miner".equals(machineId);
        ScreenCompat115.openExtended(player, ModBlocks1201.MINER_SCREEN, new ScreenCompat115.ExtendedScreenFactory() {
            @Override public void writeScreenOpeningData(ServerPlayerEntity sp, PacketByteBuf buf) {
                buf.writeBoolean(fAdv);
            }
            @Override public Text getDisplayName() { return com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock()); }
            @Override public net.minecraft.container.Container createMenu(int syncId,
                    net.minecraft.entity.player.PlayerInventory inv, PlayerEntity p) {
                return new MinerScreenHandler1201(syncId, inv, miner, props, miner, fAdv);
            }
        });
        return ActionResult.SUCCESS;
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
