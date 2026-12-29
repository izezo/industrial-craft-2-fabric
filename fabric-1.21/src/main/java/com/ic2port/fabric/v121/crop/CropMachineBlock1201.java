package com.ic2port.fabric.v121.crop;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v121.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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
import com.ic2port.fabric.v121.screen.CropMachineScreenHandler1201;
import com.ic2port.fabric.v121.screen.EnergyProperties1201;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Direction;

/**
 * Automated crop machines: Crop Harvester and Crop Matron (cropmatron).
 */
public final class CropMachineBlock1201 extends ModelBlockWithEntity1201 {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;

    private final String machineId;

    public CropMachineBlock1201(String machineId, Settings settings) {
        super(settings);
        this.machineId = machineId;
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(LIT, false));
    }

    public String machineId() { return machineId; }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState()
                .with(FACING, context.getHorizontalPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CropMachineBlockEntity1201(pos, state);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, net.minecraft.entity.LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient && placer instanceof PlayerEntity p
                && world.getBlockEntity(pos) instanceof CropMachineBlockEntity1201 machine) {
            machine.claim(p);
        }
    }

    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !oldState.isOf(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    //? if <1.21.5 {
    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && !moved
                && world.getBlockEntity(pos) instanceof CropMachineBlockEntity1201 entity) {
            entity.dropInventory();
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

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient || type != ModBlocks1201.CROP_MACHINE_ENTITY ? null :
                (w, p, s, entity) -> CropMachineBlockEntity1201.tick(w, p, s, (CropMachineBlockEntity1201) entity);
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
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        if (!world.isClient && !com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (world.isClient) return ActionResult.SUCCESS;
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!(world.getBlockEntity(pos) instanceof CropMachineBlockEntity1201 machine)) return ActionResult.PASS;
        if (machine.ownerUuid() == null) machine.claim(player);

        if (machine.isCropMatron() && held.isOf(Items.WATER_BUCKET)) {
            try (Transaction tx = Transaction.openOuter()) {
                long inserted = machine.waterTank().insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx);
                if (inserted == FluidConstants.BUCKET) {
                    tx.commit();
                    if (!player.isCreative()) player.setStackInHand(hand, new ItemStack(Items.BUCKET));
                    machine.markDirty();
                    return ActionResult.SUCCESS;
                }
            }
        }
        Item waterCell = ModItems1201.byId("water_cell");
        Item uniCell = ModItems1201.byId("universal_fluid_cell");
        boolean isUniWater = uniCell != null && FluidCellItem1201.isUniversalCell(held)
                && FluidCellItem1201.fluid(held).isOf(Fluids.WATER)
                && FluidCellItem1201.amountMb(held) > 0;
        boolean isFixedWater = waterCell != null && held.isOf(waterCell)
                && FluidCellItem1201.fluid(held).isOf(Fluids.WATER);
        if (machine.isCropMatron() && (isFixedWater || isUniWater)) {
            long addDrops = isUniWater
                    ? (long) FluidCellItem1201.amountMb(held) * (FluidConstants.BUCKET / 1000L)
                    : FluidConstants.BUCKET;
            try (Transaction tx = Transaction.openOuter()) {
                long inserted = machine.waterTank().insert(FluidVariant.of(Fluids.WATER), addDrops, tx);
                if (inserted == addDrops) {
                    tx.commit();
                    if (!player.isCreative()) {
                        Item retItem = isUniWater ? held.getItem() : ModItems1201.byId("empty_cell");
                        held.decrement(1);
                        if (retItem != null) player.getInventory().offerOrDrop(new ItemStack(retItem));
                    }
                    machine.markDirty();
                    return ActionResult.SUCCESS;
                }
            }
        }
        if (machine.isCropMatron() && !held.isEmpty() && machine.acceptsSupply(held)) {
            ItemStack copy = held.copy();
            int remaining = machine.insertIntoInventory(copy);
            if (remaining < held.getCount()) {
                if (!player.isCreative()) held.setCount(remaining);
                return ActionResult.SUCCESS;
            }
        } else if (!machine.isCropMatron() && player.isSneaking() && held.isEmpty()) {
            for (int i = 0; i < CropMachineBlockEntity1201.HARVESTER_DISCHARGE_SLOT; i++) {
                ItemStack stack = machine.getStack(i);
                if (!stack.isEmpty()) {
                    player.getInventory().offerOrDrop(stack.copy());
                    machine.setStack(i, ItemStack.EMPTY);
                }
            }
            machine.markDirty();
            return ActionResult.SUCCESS;
        }
        var props = new PropertyDelegate() {
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> EnergyProperties1201.low16(machine.storedEnergy());
                    case 1 -> (int) (machine.waterTank().getAmount() * 1000L / FluidConstants.BUCKET);
                    case 2 -> 4000;
                    case 3 -> machine.isCropMatron() ? 1 : 0;
                    case 4 -> EnergyProperties1201.high16(machine.storedEnergy());
                    case 5 -> EnergyProperties1201.low16(machine.energyCapacity());
                    case 6 -> EnergyProperties1201.high16(machine.energyCapacity());
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) { }
            @Override public int size() { return 7; }
        };
        final boolean fMatron = machine.isCropMatron();
        player.openHandledScreen(new ExtendedScreenHandlerFactory<Boolean>() {
            @Override public Boolean getScreenOpeningData(ServerPlayerEntity sp) {
                return fMatron;
            }
            @Override public Text getDisplayName() { return state.getBlock().getName(); }
            @Override public ScreenHandler createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inv, PlayerEntity p) {
                return new CropMachineScreenHandler1201(syncId, inv, machine, props, fMatron);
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
