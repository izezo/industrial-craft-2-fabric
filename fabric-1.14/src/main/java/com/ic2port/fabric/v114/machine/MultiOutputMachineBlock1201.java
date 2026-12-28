package com.ic2port.fabric.v114.machine;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import com.ic2port.fabric.v114.screen.OreProcessorScreenHandler1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.container.Container;
import net.minecraft.container.SimpleNamedContainerFactory;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import com.ic2port.fabric.v114.util.ScreenCompat115;
import net.minecraft.util.PacketByteBuf;
import net.minecraft.container.Container;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.item.FluidCellItem1201;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.screen.MultiOutputScreenHandler1201;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Items;

/** Multi-output processing machine block (Ore Washing Plant, Thermal Centrifuge). */
public final class MultiOutputMachineBlock1201 extends ModelBlockWithEntity1201 {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;

    private final String machineId;

    public MultiOutputMachineBlock1201(String machineId, Settings settings) {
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
        return new MultiOutputMachineBlockEntity1201(getDefaultState());
    }

    @Override public boolean hasComparatorOutput(BlockState state) { return true; }

    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof MultiOutputMachineBlockEntity1201) {
            MultiOutputMachineBlockEntity1201 m = (MultiOutputMachineBlockEntity1201) (world.getBlockEntity(pos));
            int[] slots = {
                    MultiOutputMachineBlockEntity1201.INPUT_SLOT,
                    MultiOutputMachineBlockEntity1201.PRIMARY_OUTPUT,
                    MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_1,
                    MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_2
            };
            float fill = 0f;
            for (int slot : slots) {
                ItemStack s = m.getInvStack(slot);
                if (!s.isEmpty()) fill += (float) s.getCount() / Math.max(1, s.getMaxCount());
            }
            return fill <= 0f ? 0 : Math.min(15, 1 + (int) Math.floor(fill / slots.length * 14f));
        }
        return 0;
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
                && world.getBlockEntity(pos) instanceof MultiOutputMachineBlockEntity1201) { MultiOutputMachineBlockEntity1201 entity = (MultiOutputMachineBlockEntity1201) (world.getBlockEntity(pos)); 
            entity.dropInventory();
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
        if (!(world.getBlockEntity(pos) instanceof MultiOutputMachineBlockEntity1201)) return ActionResult.PASS;
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        MultiOutputMachineBlockEntity1201 machine = (MultiOutputMachineBlockEntity1201) world.getBlockEntity(pos);
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        boolean isUniversalWater = !held.isEmpty()
                && com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("universal_fluid_cell"))
                && com.ic2port.fabric.v114.util.Misc116.isOf(FluidCellItem1201.fluid(held), Fluids.WATER)
                && FluidCellItem1201.amountMb(held) > 0;
        boolean isFluidCellWater = !held.isEmpty()
                && com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("fluid_cell"))
                && com.ic2port.fabric.v114.util.Misc116.isOf(FluidCellItem1201.fluid(held), Fluids.WATER)
                && FluidCellItem1201.amountMb(held) > 0;
        if (!held.isEmpty() && "ore_washer".equals(machineId)
                && (com.ic2port.fabric.v114.util.Misc116.isOf(held, Items.WATER_BUCKET)
                || com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("water_cell"))
                || isUniversalWater
                || isFluidCellWater)) {
            try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
                long addDrops = (isUniversalWater || isFluidCellWater)
                        ? (long) FluidCellItem1201.amountMb(held) * (FluidConstants.BUCKET / 1000L)
                        : FluidConstants.BUCKET;
                long inserted = machine.waterTank().insert(
                        FluidVariant.of(Fluids.WATER),
                        addDrops, tx);
                if (inserted == addDrops) {
                    tx.commit();
                    if (!player.abilities.creativeMode) {
                        ItemStack replacement = com.ic2port.fabric.v114.util.Misc116.isOf(held, Items.WATER_BUCKET)
                                ? new ItemStack(Items.BUCKET)
                                : isUniversalWater
                                ? new ItemStack(ModItems1201.byId("universal_fluid_cell"))
                                : isFluidCellWater
                                ? new ItemStack(ModItems1201.byId("fluid_cell"))
                                : new ItemStack(ModItems1201.byId("empty_cell"));
                        held.decrement(1);
                        if (held.isEmpty()) player.setStackInHand(hand, replacement);
                        else if (!player.inventory.insertStack(replacement)) player.dropItem(replacement, false);
                    }
                    return ActionResult.SUCCESS;
                }
            }
        }
        if (held.isEmpty() && !player.isSneaking()) {
            ScreenCompat115.openExtended(player, ModBlocks1201.MULTI_OUTPUT_SCREEN, new ScreenCompat115.ExtendedScreenFactory() {
                @Override public void writeScreenOpeningData(ServerPlayerEntity sp, PacketByteBuf buf) {
                    buf.writeString(machineId);
                }
                @Override public Text getDisplayName() { return com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock()); }
                @Override public Container createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inventory, PlayerEntity ignored) {
                    return new MultiOutputScreenHandler1201(syncId, inventory, machine, machine.properties(), machineId);
                }
            });
            return ActionResult.SUCCESS;
        }
        if (!held.isEmpty() && machine.isValidInvStack(MultiOutputMachineBlockEntity1201.INPUT_SLOT, held)) {
            ItemStack current = machine.getInvStack(MultiOutputMachineBlockEntity1201.INPUT_SLOT);
            if (current.isEmpty() || (com.ic2port.fabric.v114.util.Misc116.canCombine(current, held)
                    && current.getCount() < Math.min(machine.getInvMaxStackAmount(), current.getMaxCount()))) {
                int max = Math.min(machine.getInvMaxStackAmount(), held.getMaxCount());
                int space = max - (current.isEmpty() ? 0 : current.getCount());
                int moved = Math.min(space, held.getCount());
                if (moved > 0) {
                    if (current.isEmpty()) {
                        machine.setInvStack(MultiOutputMachineBlockEntity1201.INPUT_SLOT, com.ic2port.fabric.v114.util.Misc119.copyWithCount(held, moved));
                    } else {
                        current.increment(moved);
                        machine.markDirty();
                    }
                    if (!player.abilities.creativeMode) held.decrement(moved);
                    return ActionResult.SUCCESS;
                }
            }
        }
        if (!held.isEmpty() && machine.isValidInvStack(MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START, held)) {
            int upgradeEnd = MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START
                    + MultiOutputMachineBlockEntity1201.UPGRADE_SLOTS;
            for (int slot = MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START; slot < upgradeEnd; slot++) {
                if (machine.getInvStack(slot).isEmpty()) {
                    machine.setInvStack(slot, com.ic2port.fabric.v114.util.Misc119.copyWithCount(held, 1));
                    if (!player.abilities.creativeMode) held.decrement(1);
                    return ActionResult.SUCCESS;
                }
            }
        }
        if (player.isSneaking()) {
            // Extract from output slots
            for (int slot = MultiOutputMachineBlockEntity1201.PRIMARY_OUTPUT;
                    slot <= MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_2; slot++) {
                ItemStack product = machine.takeInvStack(slot, 1);
                if (!product.isEmpty()) {
                    if (!player.inventory.insertStack(product)) player.dropItem(product, false);
                    return ActionResult.SUCCESS;
                }
            }
            return ActionResult.PASS;
        }
        ScreenCompat115.openExtended(player, ModBlocks1201.MULTI_OUTPUT_SCREEN, new ScreenCompat115.ExtendedScreenFactory() {
            @Override public void writeScreenOpeningData(ServerPlayerEntity sp, PacketByteBuf buf) {
                buf.writeString(machineId);
            }
            @Override public Text getDisplayName() { return com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock()); }
            @Override public Container createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inventory, PlayerEntity ignored) {
                return new MultiOutputScreenHandler1201(syncId, inventory, machine, machine.properties(), machineId);
            }
        });
        return ActionResult.SUCCESS;
    }

    public static void rotateFacing(World world, BlockPos pos, PlayerEntity player) {
        BlockState state = world.getBlockState(pos);
        if (!state.contains(FACING)) return;
        Direction next = player.isSneaking()
                ? state.get(FACING).rotateYCounterclockwise()
                : state.get(FACING).rotateYClockwise();
        world.setBlockState(pos, state.with(FACING, next), 2);
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
