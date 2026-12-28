package com.ic2port.fabric.v26.special;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.world.item.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.*;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.ic2port.fabric.v26.ModSounds1201;
import com.ic2port.fabric.v26.item.ElectricWrenchItem1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;

public final class SpecialMachineBlock1201 extends ModelBlockWithEntity1201 {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SAFE_SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);
    private final boolean safe;

    public SpecialMachineBlock1201(Properties settings) {
        this(settings, false);
    }

    public SpecialMachineBlock1201(Properties settings, boolean safe) {
        //? if <26.3 {
        super(settings.pushReaction(PushReaction.BLOCK));
        //? } else {
        /*super(settings.pushReaction(PushReaction.IMMOVEABLE));*///? }
        this.safe = safe;
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(LIT, false);
    }

    @Override public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return safe ? SAFE_SHAPE : super.getShape(state, world, pos, context);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SpecialMachineBlockEntity1201(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModBlocks1201.SPECIAL_ENTITY, SpecialMachineBlockEntity1201::tick);
    }
    @Override public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!world.isClientSide() && placer instanceof Player player && world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201 machine) machine.claim(player);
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
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof FrequencyTransmitterItem1201
                || held.getItem() instanceof AccessCardItem1201
                || UtilityToolItem1201.isBlockBypassTool(held)) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        if (!(world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201 machine)) return InteractionResult.PASS;
        boolean adminWrench = player.isCreative() && com.ic2port.fabric.v26.util.World121.hasOpPermission(player)
                && player.isShiftKeyDown() && held.getItem() instanceof WrenchItem1201;
        if (machine.isSafe() && machine.ownerUuid() != null && !machine.canAccessSafe(player) && !adminWrench) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.locked"));
            return InteractionResult.CONSUME;
        }
        if (held.getItem() instanceof WrenchItem1201) {
            if (machine.isSafe() || machine.isTrade() || machine.isWirelessTrade()) {
                boolean isElectric = held.getItem() instanceof ElectricWrenchItem1201;
                boolean useLossless = isElectric && player.isShiftKeyDown() && ElectricWrenchItem1201.isLossless(held);
                if (isElectric && !ElectricWrenchItem1201.hasCharge(held, useLossless)) {
                    player.sendOverlayMessage(Component.translatable(
                            "message.ic2port.wrench_needs_eu", ElectricWrenchItem1201.costFor(held, useLossless)));
                    return InteractionResult.CONSUME;
                }
                if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                        world, player, pos, state, machine)) {
                    return InteractionResult.FAIL;
                }
                machine.claim(player);
                if (player.isShiftKeyDown() && (machine.ownedBy(player) || (player.isCreative() && com.ic2port.fabric.v26.util.World121.hasOpPermission(player)))) {
                    ItemStack packed = new ItemStack(this);
                    if (machine.isSafe()) {
                        com.ic2port.fabric.v26.util.ItemNbt1206.setBlockEntityNbt(packed, ModBlocks1201.SPECIAL_ENTITY, machine.saveWithoutMetadata(world.registryAccess()));
                    } else {
                        Containers.dropContents(world, pos, machine);
                    }
                    machine.clearContent(); world.destroyBlock(pos, false, player); Block.popResource(world, pos, packed);
                } else if (!player.isShiftKeyDown() && machine.ownedBy(player) && state.hasProperty(FACING)) {
                    Direction current = state.getValue(FACING);
                    Direction hitSide = hit != null ? hit.getDirection() : null;
                    Direction next = (hitSide != null && hitSide.getAxis().isHorizontal() && hitSide != current)
                            ? hitSide : current.getClockWise();
                    world.setBlock(pos, state.setValue(FACING, next), Block.UPDATE_CLIENTS);
                    EnergyNetworkHooks1201.invalidate(world, pos);
                } else {
                    return InteractionResult.CONSUME;
                }
                world.playSound(null, pos, ModSounds1201.WRENCH,
                        SoundSource.BLOCKS, 0.7f, 1.0f);
                if (isElectric) ElectricWrenchItem1201.consumeUse(held, useLossless);
                else if (!player.isCreative()) held.hurtAndBreak(1, player, com.ic2port.fabric.v26.util.World121.slotForHand(hand));
                return InteractionResult.CONSUME;
            }
            return WrenchItem1201.wrench(world, pos, player, held, hit != null ? hit.getDirection() : null);
        }
        if (machine.ownerUuid() == null && com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, machine)) {
            machine.claim(player);
        }
        if (machine.isSafe() && !machine.canAccessSafe(player)) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.locked"));
            return InteractionResult.CONSUME;
        }
        if (machine.kind().equals("teleporter")) {
            if (!machine.teleport(player)) player.sendOverlayMessage(Component.translatable("message.ic2port.teleporter_status",
                    machine.energy.buffer().stored(), machine.target() == null ? "-" : machine.target().toShortString()));
        } else if (machine.isWirelessTrade()) {
            BlockPos linkPos = machine.target();
            if (linkPos != null && world.hasChunkAt(linkPos)
                    && world.getBlockEntity(linkPos) instanceof SpecialMachineBlockEntity1201 remote
                    && remote.isTrade()) {
                final int fMode = remote.ownedBy(player) ? 1 : 2;
                player.openMenu(new ExtendedMenuProvider<Integer>() {
                    @Override public Integer getScreenOpeningData(ServerPlayer sp) { return fMode; }
                    @Override public Component getDisplayName() { return state.getBlock().getName(); }
                    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player ignored) {
                        return new SpecialScreenHandler1201(id, inv, remote, machine);
                    }
                });
            } else {
                player.sendOverlayMessage(Component.translatable("message.ic2port.wireless_unlinked"));
            }
        } else if (machine.kind().equals("terraformer") && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, machine)) { return InteractionResult.FAIL; }
        else if (machine.isTrade() || machine.kind().equals("terraformer")) {
            final int fMode = machine.isTrade() ? (machine.ownedBy(player) ? 1 : 2) : 0;
            player.openMenu(new ExtendedMenuProvider<Integer>() {
                @Override public Integer getScreenOpeningData(ServerPlayer sp) { return fMode; }
                @Override public Component getDisplayName() { return state.getBlock().getName(); }
                @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player ignored) {
                    return new SpecialScreenHandler1201(id, inv, machine);
                }
            });
        } else {
            player.openMenu(new SimpleMenuProvider((id, inv, ignored) -> {
                if (machine.isSafe()) {
                    return new ChestMenu(MenuType.GENERIC_9x3, id, inv, machine, 3) {
                        @Override public boolean canTakeItemForPickAll(ItemStack stack, net.minecraft.world.inventory.Slot slot) {
                            if (slot.container == machine && !machine.canPlaceItem(slot.getContainerSlot(), stack)) return false;
                            return super.canTakeItemForPickAll(stack, slot);
                        }
                        @Override public void clicked(int slotIndex, int button, net.minecraft.world.inventory.ContainerInput actionType, Player clicker) {
                            if (slotIndex >= 0 && slotIndex < 27) {
                                ItemStack incoming = ItemStack.EMPTY;
                                if (actionType == net.minecraft.world.inventory.ContainerInput.PICKUP
                                        || actionType == net.minecraft.world.inventory.ContainerInput.QUICK_CRAFT) {
                                    incoming = getCarried();
                                } else if (actionType == net.minecraft.world.inventory.ContainerInput.SWAP
                                        && button >= 0 && button < 9) {
                                    incoming = inv.getItem(button);
                                } else if (actionType == net.minecraft.world.inventory.ContainerInput.SWAP
                                        && button == 40) {
                                    incoming = clicker.getOffhandItem();
                                }
                                if (!incoming.isEmpty() && !machine.canPlaceItem(slotIndex, incoming)) {
                                    return;
                                }
                            }
                            super.clicked(slotIndex, button, actionType, clicker);
                        }
                        @Override public ItemStack quickMoveStack(Player mover, int index) {
                            if (index >= 27 && index < slots.size()) {
                                ItemStack moving = slots.get(index).getItem();
                                if (!moving.isEmpty() && !machine.canPlaceItem(0, moving)) {
                                    return ItemStack.EMPTY;
                                }
                            }
                            return super.quickMoveStack(mover, index);
                        }
                    };
                }
                return ChestMenu.threeRows(id, inv, machine);
            }, state.getBlock().getName()));
        }
        return InteractionResult.CONSUME;
    }
    @Override public void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onPlace(state, world, pos, oldState, notify);
        if (!world.isClientSide() && !oldState.is(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }
    @Override public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }
    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block source, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, source, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, source, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block source, BlockPos from, boolean notify) {
        }
}
