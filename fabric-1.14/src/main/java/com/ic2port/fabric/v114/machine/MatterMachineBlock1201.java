package com.ic2port.fabric.v114.machine;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import com.ic2port.fabric.v114.screen.MatterScreenHandler1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.container.PropertyDelegate;
import com.ic2port.fabric.v114.util.ScreenCompat115;
import net.minecraft.util.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.container.SimpleNamedContainerFactory;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
/* fsu */
import net.minecraft.item.BucketItem;
import net.minecraft.util.math.Direction;

/** World, inventory and menu bindings for the three distinct matter machines. */
public final class MatterMachineBlock1201 extends ModelBlockWithEntity1201 {
    private final String machineId;

    public MatterMachineBlock1201(String machineId, Settings settings) {
        super(settings);
        this.machineId = machineId;
        setDefaultState(getStateManager().getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.NORTH).with(Properties.LIT, false));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(Properties.HORIZONTAL_FACING, Properties.LIT);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(Properties.HORIZONTAL_FACING,
                context.getPlayerFacing().getOpposite()).with(Properties.LIT, false);
    }

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        switch (machineId) {
    case "mass_fabricator":
return new MassFabricatorBlockEntity1201();
    case "scanner":
return new ScannerBlockEntity1201();
    case "replicator":
return new ReplicatorBlockEntity1201();
    default:
throw new IllegalStateException("Unknown matter machine: " + machineId);
}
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
        if (player.getStackInHand(hand).getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, player.getStackInHand(hand), hit.getSide());
        }
        BlockEntity entity = world.getBlockEntity(pos);
        if (!(entity instanceof Inventory)) return ActionResult.PASS; Inventory inventory = (Inventory) (entity); 
        if (player.getStackInHand(hand).getItem() instanceof BucketItem) {
            if (entity instanceof MassFabricatorBlockEntity1201
                    && com.ic2port.fabric.v114.util.Fluid119.interactWithFluidStorage(
                            ((MassFabricatorBlockEntity1201) (entity)).uuStorage(), player, hand)) { MassFabricatorBlockEntity1201 massFab = (MassFabricatorBlockEntity1201) (entity); 
                return ActionResult.SUCCESS;
            }
            if (entity instanceof ReplicatorBlockEntity1201
                    && com.ic2port.fabric.v114.util.Fluid119.interactWithFluidStorage(
                            ((ReplicatorBlockEntity1201) (entity)).uuStorage(), player, hand)) { ReplicatorBlockEntity1201 rep = (ReplicatorBlockEntity1201) (entity); 
                return ActionResult.SUCCESS;
            }
        }
        PropertyDelegate properties;
        int kind;
        if (entity instanceof MassFabricatorBlockEntity1201) { MassFabricatorBlockEntity1201 machine = (MassFabricatorBlockEntity1201) (entity);  properties = machine.properties(); kind = 0; }
        else if (entity instanceof ScannerBlockEntity1201) { ScannerBlockEntity1201 machine = (ScannerBlockEntity1201) (entity);  properties = machine.properties(); kind = 1; }
        else if (entity instanceof ReplicatorBlockEntity1201) { ReplicatorBlockEntity1201 machine = (ReplicatorBlockEntity1201) (entity);  properties = machine.properties(); kind = 2; }
        else return ActionResult.PASS;
        final int fKind = kind;
        final PropertyDelegate fProps = properties;
        ScreenCompat115.openExtended(player, ModBlocks1201.MATTER_SCREEN, new ScreenCompat115.ExtendedScreenFactory() {
            @Override public void writeScreenOpeningData(ServerPlayerEntity sp, PacketByteBuf buf) {
                buf.writeVarInt(fKind);
            }
            @Override public Text getDisplayName() { return com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock()); }
            @Override public net.minecraft.container.Container createMenu(int syncId,
                    net.minecraft.entity.player.PlayerInventory playerInventory, PlayerEntity ignored) {
                return new MatterScreenHandler1201(syncId, playerInventory, inventory, fProps, fKind);
            }
        });
        return ActionResult.SUCCESS;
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
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock()) && !moved && world.getBlockEntity(pos) instanceof Inventory) { Inventory inventory = (Inventory) (world.getBlockEntity(pos)); 
            ItemScatterer.spawn(world, pos, inventory);
            inventory.clear();
        }
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onBlockRemoved(state, world, pos, newState, moved);
    }

    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos,
            Block source, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, source, sourcePos, notify);
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(net.minecraft.state.property.Properties.HORIZONTAL_FACING, rotation.rotate(state.get(net.minecraft.state.property.Properties.HORIZONTAL_FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(net.minecraft.state.property.Properties.HORIZONTAL_FACING)));
    }
}
