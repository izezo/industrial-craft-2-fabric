package com.ic2port.fabric.v121.machine;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v121.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import com.ic2port.fabric.v121.screen.MatterScreenHandler1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.screen.PropertyDelegate;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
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
                context.getHorizontalPlayerFacing().getOpposite()).with(Properties.LIT, false);
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return switch (machineId) {
            case "mass_fabricator" -> new MassFabricatorBlockEntity1201(pos, state);
            case "scanner" -> new ScannerBlockEntity1201(pos, state);
            case "replicator" -> new ReplicatorBlockEntity1201(pos, state);
            default -> throw new IllegalStateException("Unknown matter machine: " + machineId);
        };
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient) return null;
        boolean supported = switch (machineId) {
            case "mass_fabricator" -> type == ModBlocks1201.MASS_FABRICATOR_ENTITY;
            case "scanner" -> type == ModBlocks1201.SCANNER_ENTITY;
            case "replicator" -> type == ModBlocks1201.REPLICATOR_ENTITY;
            default -> false;
        };
        if (!supported) return null;
        return (w, p, s, entity) -> {
            if (entity instanceof MassFabricatorBlockEntity1201 machine) MassFabricatorBlockEntity1201.tick(w, p, s, machine);
            else if (entity instanceof ScannerBlockEntity1201 machine) ScannerBlockEntity1201.tick(w, p, s, machine);
            else if (entity instanceof ReplicatorBlockEntity1201 machine) ReplicatorBlockEntity1201.tick(w, p, s, machine);
        };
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
        if (player.getStackInHand(hand).getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, player.getStackInHand(hand), hit.getSide());
        }
        BlockEntity entity = world.getBlockEntity(pos);
        if (!(entity instanceof Inventory inventory)) return ActionResult.PASS;
        if (player.getStackInHand(hand).getItem() instanceof BucketItem) {
            if (entity instanceof MassFabricatorBlockEntity1201 massFab
                    && FluidStorageUtil.interactWithFluidStorage(
                            massFab.uuStorage(), player, hand)) {
                return ActionResult.CONSUME;
            }
            if (entity instanceof ReplicatorBlockEntity1201 rep
                    && FluidStorageUtil.interactWithFluidStorage(
                            rep.uuStorage(), player, hand)) {
                return ActionResult.CONSUME;
            }
        }
        PropertyDelegate properties;
        int kind;
        if (entity instanceof MassFabricatorBlockEntity1201 machine) { properties = machine.properties(); kind = 0; }
        else if (entity instanceof ScannerBlockEntity1201 machine) { properties = machine.properties(); kind = 1; }
        else if (entity instanceof ReplicatorBlockEntity1201 machine) { properties = machine.properties(); kind = 2; }
        else return ActionResult.PASS;
        final int fKind = kind;
        final PropertyDelegate fProps = properties;
        player.openHandledScreen(new ExtendedScreenHandlerFactory<Integer>() {
            @Override public Integer getScreenOpeningData(ServerPlayerEntity sp) {
                return fKind;
            }
            @Override public Text getDisplayName() { return state.getBlock().getName(); }
            @Override public net.minecraft.screen.ScreenHandler createMenu(int syncId,
                    net.minecraft.entity.player.PlayerInventory playerInventory, PlayerEntity ignored) {
                return new MatterScreenHandler1201(syncId, playerInventory, inventory, fProps, fKind);
            }
        });
        return ActionResult.CONSUME;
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
        if (!state.isOf(newState.getBlock()) && !moved && world.getBlockEntity(pos) instanceof Inventory inventory) {
            ItemScatterer.spawn(world, pos, inventory);
            inventory.clear();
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
    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block source, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, source, sourcePos, notify);
        ic2port$neighborUpdate(state, world, pos, source, sourcePos, notify);
    }
    //? } else {
    /*@Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block source, net.minecraft.world.block.WireOrientation wireOrientation, boolean notify) {
        super.neighborUpdate(state, world, pos, source, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, source, pos, notify);
    }*/
    //? }
    private void ic2port$neighborUpdate(BlockState state, World world, BlockPos pos, Block source, BlockPos sourcePos, boolean notify) {
        }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(net.minecraft.state.property.Properties.HORIZONTAL_FACING, rotation.rotate(state.get(net.minecraft.state.property.Properties.HORIZONTAL_FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(net.minecraft.state.property.Properties.HORIZONTAL_FACING)));
    }
}
