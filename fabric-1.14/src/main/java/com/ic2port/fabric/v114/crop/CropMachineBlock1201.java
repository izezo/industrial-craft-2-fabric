package com.ic2port.fabric.v114.crop;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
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
import com.ic2port.fabric.v114.item.FluidCellItem1201;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.screen.CropMachineScreenHandler1201;
import com.ic2port.fabric.v114.screen.EnergyProperties1201;
import com.ic2port.fabric.v114.util.ScreenCompat115;
import net.minecraft.util.PacketByteBuf;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.Container;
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
                .with(FACING, context.getPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override
    public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new CropMachineBlockEntity1201();
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, net.minecraft.entity.LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient && placer instanceof PlayerEntity && world.getBlockEntity(pos) instanceof CropMachineBlockEntity1201) {
            ((CropMachineBlockEntity1201) world.getBlockEntity(pos)).claim((PlayerEntity) placer);
        }
    }

    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !com.ic2port.fabric.v114.util.Misc116.isOf(oldState, this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override
    public void onBlockRemoved(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock()) && !moved
                && world.getBlockEntity(pos) instanceof CropMachineBlockEntity1201) { CropMachineBlockEntity1201 entity = (CropMachineBlockEntity1201) (world.getBlockEntity(pos)); 
            entity.dropInventory();
        }
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onBlockRemoved(state, world, pos, newState, moved);
    }

    @Override
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
    }


    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {



        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;



    }



    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        if (!world.isClient && !com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (world.isClient) return ActionResult.SUCCESS;
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!(world.getBlockEntity(pos) instanceof CropMachineBlockEntity1201)) return ActionResult.PASS; CropMachineBlockEntity1201 machine = (CropMachineBlockEntity1201) (world.getBlockEntity(pos));
        if (machine.ownerUuid() == null) machine.claim(player);

        if (machine.isCropMatron() && com.ic2port.fabric.v114.util.Misc116.isOf(held, Items.WATER_BUCKET)) {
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
                && com.ic2port.fabric.v114.util.Misc116.isOf(FluidCellItem1201.fluid(held), Fluids.WATER)
                && FluidCellItem1201.amountMb(held) > 0;
        boolean isFixedWater = waterCell != null && com.ic2port.fabric.v114.util.Misc116.isOf(held, waterCell)
                && com.ic2port.fabric.v114.util.Misc116.isOf(FluidCellItem1201.fluid(held), Fluids.WATER);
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
                        if (retItem != null) com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, new ItemStack(retItem));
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
                ItemStack stack = machine.getInvStack(i);
                if (!stack.isEmpty()) {
                    com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, stack.copy());
                    machine.setInvStack(i, ItemStack.EMPTY);
                }
            }
            machine.markDirty();
            return ActionResult.SUCCESS;
        }
        PropertyDelegate props = new PropertyDelegate() {
            @Override public int get(int i) {
                switch (i) {
    case 0:
return EnergyProperties1201.low16(machine.storedEnergy());
    case 1:
return (int) (machine.waterTank().getAmount() * 1000L / FluidConstants.BUCKET);
    case 2:
return 4000;
    case 3:
return machine.isCropMatron() ? 1 : 0;
    case 4:
return EnergyProperties1201.high16(machine.storedEnergy());
    case 5:
return EnergyProperties1201.low16(machine.energyCapacity());
    case 6:
return EnergyProperties1201.high16(machine.energyCapacity());
    default:
return 0;
}
            }
            @Override public void set(int i, int v) { }
            @Override public int size() { return 7; }
        };
        final boolean fMatron = machine.isCropMatron();
        ScreenCompat115.openExtended(player, ModBlocks1201.CROP_MACHINE_SCREEN, new ScreenCompat115.ExtendedScreenFactory() {
            @Override public void writeScreenOpeningData(ServerPlayerEntity sp, PacketByteBuf buf) {
                buf.writeBoolean(fMatron);
            }
            @Override public Text getDisplayName() { return com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock()); }
            @Override public Container createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inv, PlayerEntity p) {
                return new CropMachineScreenHandler1201(syncId, inv, machine, props, fMatron);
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
