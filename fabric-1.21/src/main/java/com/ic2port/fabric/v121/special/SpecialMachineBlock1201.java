package com.ic2port.fabric.v121.special;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v121.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.LivingEntity;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.*;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import com.ic2port.fabric.v121.ModSounds1201;
import com.ic2port.fabric.v121.item.ElectricWrenchItem1201;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.BooleanProperty;

public final class SpecialMachineBlock1201 extends ModelBlockWithEntity1201 {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;
    private static final VoxelShape SAFE_SHAPE = Block.createCuboidShape(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);
    private final boolean safe;

    public SpecialMachineBlock1201(Settings settings) {
        this(settings, false);
    }

    public SpecialMachineBlock1201(Settings settings, boolean safe) {
        super(settings.pistonBehavior(PistonBehavior.BLOCK));
        this.safe = safe;
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(LIT, false));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite()).with(LIT, false);
    }

    @Override public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override public BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return safe ? SAFE_SHAPE : super.getOutlineShape(state, world, pos, context);
    }
    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) { return new SpecialMachineBlockEntity1201(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? null : validateTicker(type, ModBlocks1201.SPECIAL_ENTITY, SpecialMachineBlockEntity1201::tick);
    }
    @Override public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!world.isClient && placer instanceof PlayerEntity player && world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201 machine) machine.claim(player);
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
        ItemStack held = player.getStackInHand(hand);
        if (held.getItem() instanceof FrequencyTransmitterItem1201
                || held.getItem() instanceof AccessCardItem1201
                || UtilityToolItem1201.isBlockBypassTool(held)) {
            return ActionResult.PASS;
        }
        if (world.isClient) return ActionResult.SUCCESS;
        if (!(world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201 machine)) return ActionResult.PASS;
        boolean adminWrench = player.isCreative() && com.ic2port.fabric.v121.util.World121.hasOpPermission(player)
                && player.isSneaking() && held.getItem() instanceof WrenchItem1201;
        if (machine.isSafe() && machine.ownerUuid() != null && !machine.canAccessSafe(player) && !adminWrench) {
            player.sendMessage(Text.translatable("message.ic2port.locked"), true);
            return ActionResult.CONSUME;
        }
        if (held.getItem() instanceof WrenchItem1201) {
            if (machine.isSafe() || machine.isTrade() || machine.isWirelessTrade()) {
                boolean isElectric = held.getItem() instanceof ElectricWrenchItem1201;
                boolean useLossless = isElectric && player.isSneaking() && ElectricWrenchItem1201.isLossless(held);
                if (isElectric && !ElectricWrenchItem1201.hasCharge(held, useLossless)) {
                    player.sendMessage(Text.translatable(
                            "message.ic2port.wrench_needs_eu", ElectricWrenchItem1201.costFor(held, useLossless)), true);
                    return ActionResult.CONSUME;
                }
                if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                        world, player, pos, state, machine)) {
                    return ActionResult.FAIL;
                }
                machine.claim(player);
                if (player.isSneaking() && (machine.ownedBy(player) || (player.isCreative() && com.ic2port.fabric.v121.util.World121.hasOpPermission(player)))) {
                    ItemStack packed = new ItemStack(this);
                    if (machine.isSafe()) {
                        com.ic2port.fabric.v121.util.ItemNbt1206.setBlockEntityNbt(packed, ModBlocks1201.SPECIAL_ENTITY, machine.createNbt(world.getRegistryManager()));
                    } else {
                        ItemScatterer.spawn(world, pos, machine);
                    }
                    machine.clear(); world.breakBlock(pos, false, player); Block.dropStack(world, pos, packed);
                } else if (!player.isSneaking() && machine.ownedBy(player) && state.contains(FACING)) {
                    Direction current = state.get(FACING);
                    Direction hitSide = hit != null ? hit.getSide() : null;
                    Direction next = (hitSide != null && hitSide.getAxis().isHorizontal() && hitSide != current)
                            ? hitSide : current.rotateYClockwise();
                    world.setBlockState(pos, state.with(FACING, next), Block.NOTIFY_LISTENERS);
                    EnergyNetworkHooks1201.invalidate(world, pos);
                } else {
                    return ActionResult.CONSUME;
                }
                world.playSound(null, pos, ModSounds1201.WRENCH,
                        SoundCategory.BLOCKS, 0.7f, 1.0f);
                if (isElectric) ElectricWrenchItem1201.consumeUse(held, useLossless);
                else if (!player.isCreative()) held.damage(1, player, com.ic2port.fabric.v121.util.World121.slotForHand(hand));
                return ActionResult.CONSUME;
            }
            return WrenchItem1201.wrench(world, pos, player, held, hit != null ? hit.getSide() : null);
        }
        if (machine.ownerUuid() == null && com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, machine)) {
            machine.claim(player);
        }
        if (machine.isSafe() && !machine.canAccessSafe(player)) {
            player.sendMessage(Text.translatable("message.ic2port.locked"), true);
            return ActionResult.CONSUME;
        }
        if (machine.kind().equals("teleporter")) {
            if (!machine.teleport(player)) player.sendMessage(Text.translatable("message.ic2port.teleporter_status",
                    machine.energy.buffer().stored(), machine.target() == null ? "-" : machine.target().toShortString()), true);
        } else if (machine.isWirelessTrade()) {
            BlockPos linkPos = machine.target();
            if (linkPos != null && world.isChunkLoaded(linkPos)
                    && world.getBlockEntity(linkPos) instanceof SpecialMachineBlockEntity1201 remote
                    && remote.isTrade()) {
                final int fMode = remote.ownedBy(player) ? 1 : 2;
                player.openHandledScreen(new ExtendedScreenHandlerFactory<Integer>() {
                    @Override public Integer getScreenOpeningData(ServerPlayerEntity sp) { return fMode; }
                    @Override public Text getDisplayName() { return state.getBlock().getName(); }
                    @Override public ScreenHandler createMenu(int id, PlayerInventory inv, PlayerEntity ignored) {
                        return new SpecialScreenHandler1201(id, inv, remote, machine);
                    }
                });
            } else {
                player.sendMessage(Text.translatable("message.ic2port.wireless_unlinked"), true);
            }
        } else if (machine.kind().equals("terraformer") && !com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, machine)) { return ActionResult.FAIL; }
        else if (machine.isTrade() || machine.kind().equals("terraformer")) {
            final int fMode = machine.isTrade() ? (machine.ownedBy(player) ? 1 : 2) : 0;
            player.openHandledScreen(new ExtendedScreenHandlerFactory<Integer>() {
                @Override public Integer getScreenOpeningData(ServerPlayerEntity sp) { return fMode; }
                @Override public Text getDisplayName() { return state.getBlock().getName(); }
                @Override public ScreenHandler createMenu(int id, PlayerInventory inv, PlayerEntity ignored) {
                    return new SpecialScreenHandler1201(id, inv, machine);
                }
            });
        } else {
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory((id, inv, ignored) -> {
                if (machine.isSafe()) {
                    return new GenericContainerScreenHandler(ScreenHandlerType.GENERIC_9X3, id, inv, machine, 3) {
                        @Override public boolean canInsertIntoSlot(ItemStack stack, net.minecraft.screen.slot.Slot slot) {
                            if (slot.inventory == machine && !machine.isValid(slot.getIndex(), stack)) return false;
                            return super.canInsertIntoSlot(stack, slot);
                        }
                        @Override public void onSlotClick(int slotIndex, int button, net.minecraft.screen.slot.SlotActionType actionType, PlayerEntity clicker) {
                            if (slotIndex >= 0 && slotIndex < 27) {
                                ItemStack incoming = ItemStack.EMPTY;
                                if (actionType == net.minecraft.screen.slot.SlotActionType.PICKUP
                                        || actionType == net.minecraft.screen.slot.SlotActionType.QUICK_CRAFT) {
                                    incoming = getCursorStack();
                                } else if (actionType == net.minecraft.screen.slot.SlotActionType.SWAP
                                        && button >= 0 && button < 9) {
                                    incoming = inv.getStack(button);
                                } else if (actionType == net.minecraft.screen.slot.SlotActionType.SWAP
                                        && button == 40) {
                                    incoming = clicker.getOffHandStack();
                                }
                                if (!incoming.isEmpty() && !machine.isValid(slotIndex, incoming)) {
                                    return;
                                }
                            }
                            super.onSlotClick(slotIndex, button, actionType, clicker);
                        }
                        @Override public ItemStack quickMove(PlayerEntity mover, int index) {
                            if (index >= 27 && index < slots.size()) {
                                ItemStack moving = slots.get(index).getStack();
                                if (!moving.isEmpty() && !machine.isValid(0, moving)) {
                                    return ItemStack.EMPTY;
                                }
                            }
                            return super.quickMove(mover, index);
                        }
                    };
                }
                return GenericContainerScreenHandler.createGeneric9x3(id, inv, machine);
            }, state.getBlock().getName()));
        }
        return ActionResult.CONSUME;
    }
    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !oldState.isOf(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }
    //? if <1.21.5 {
    @Override public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!state.isOf(next.getBlock())) {
            if (world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201 machine) { ItemScatterer.spawn(world, pos, machine); machine.clear(); }
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onStateReplaced(state, world, pos, next, moved);
    }
    //? } else {
    /*@Override public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.onStateReplaced(state, world, pos, moved);
    }*/
    //? }
    //? if <1.21.2 {
    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block source, BlockPos from, boolean notify) {
        super.neighborUpdate(state, world, pos, source, from, notify);
        ic2port$neighborUpdate(state, world, pos, source, from, notify);
    }
    //? } else {
    /*@Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block source, net.minecraft.world.block.WireOrientation wireOrientation, boolean notify) {
        super.neighborUpdate(state, world, pos, source, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, source, pos, notify);
    }*/
    //? }
    private void ic2port$neighborUpdate(BlockState state, World world, BlockPos pos, Block source, BlockPos from, boolean notify) {
        }
}
