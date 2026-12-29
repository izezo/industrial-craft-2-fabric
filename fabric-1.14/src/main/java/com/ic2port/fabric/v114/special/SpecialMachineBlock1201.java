package com.ic2port.fabric.v114.special;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.EntityContext;
import net.minecraft.entity.LivingEntity;
import com.ic2port.fabric.v114.util.ScreenCompat115;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.*;
import net.minecraft.util.PacketByteBuf;
import net.minecraft.container.*;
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
import com.ic2port.fabric.v114.ModSounds1201;
import com.ic2port.fabric.v114.item.ElectricWrenchItem1201;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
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
        super(settings);
        this.safe = safe;
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(LIT, false));
    }

    @Override
    @SuppressWarnings("deprecation")
    public PistonBehavior getPistonBehavior(BlockState state) {
        return PistonBehavior.BLOCK;
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getPlayerFacing().getOpposite()).with(LIT, false);
    }

    @Override public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override public BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, EntityContext context) {
        return safe ? SAFE_SHAPE : super.getOutlineShape(state, world, pos, context);
    }
    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) { return new SpecialMachineBlockEntity1201(getDefaultState()); }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!world.isClient && placer instanceof PlayerEntity && world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201) { PlayerEntity player = (PlayerEntity) (placer); SpecialMachineBlockEntity1201 machine = (SpecialMachineBlockEntity1201) (world.getBlockEntity(pos)); machine.claim(player); }
    }
    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {

        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;

    }

    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (held.getItem() instanceof FrequencyTransmitterItem1201
                || held.getItem() instanceof AccessCardItem1201
                || UtilityToolItem1201.isBlockBypassTool(held)) {
            return ActionResult.PASS;
        }
        if (world.isClient) return ActionResult.SUCCESS;
        if (!(world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201)) return ActionResult.PASS;
        SpecialMachineBlockEntity1201 machine = (SpecialMachineBlockEntity1201) world.getBlockEntity(pos);
        boolean isWrench = held.getItem() instanceof WrenchItem1201;
        boolean adminWrench = player.isCreative() && player.allowsPermissionLevel(2)
                && player.isSneaking() && isWrench;
        if (machine.ownerUuid() == null
                && com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, machine)) {
            machine.claim(player);
        }
        if (machine.isSafe() && !machine.canAccessSafe(player) && !adminWrench) { player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.locked"), true); return ActionResult.SUCCESS; }
        if (isWrench) {
            if (machine.isSafe() || machine.isTrade() || machine.isWirelessTrade()) {
                boolean isElectric = held.getItem() instanceof ElectricWrenchItem1201;
                boolean useLossless = isElectric && player.isSneaking() && ElectricWrenchItem1201.isLossless(held);
                if (isElectric && !ElectricWrenchItem1201.hasCharge(held, useLossless)) {
                    player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable(
                            "message.ic2port.wrench_needs_eu", ElectricWrenchItem1201.costFor(held, useLossless)), true);
                    return ActionResult.SUCCESS;
                }
                if (player.isSneaking() && (machine.ownedBy(player) || (player.isCreative() && player.allowsPermissionLevel(2)))) {
                    if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                            world, player, pos, state, machine)) {
                        return ActionResult.FAIL;
                    }
                    ItemStack packed = new ItemStack(this);
                    if (machine.isSafe()) {
                        net.minecraft.nbt.CompoundTag _beNbt = machine.toTag(new net.minecraft.nbt.CompoundTag());
                        _beNbt.remove("x"); _beNbt.remove("y"); _beNbt.remove("z"); _beNbt.remove("id");
                        com.ic2port.fabric.v114.util.Misc116.setBlockEntityNbt(packed, ModBlocks1201.SPECIAL_ENTITY, _beNbt);
                    } else {
                        ItemScatterer.spawn(world, pos, machine);
                    }
                    machine.clear(); world.breakBlock(pos, false); Block.dropStack(world, pos, packed);
                } else if (!player.isSneaking() && machine.ownedBy(player) && state.contains(FACING)) {
                    if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                            world, player, pos, state, machine)) {
                        return ActionResult.FAIL;
                    }
                    Direction current = state.get(FACING);
                    Direction hitSide = hit != null ? hit.getSide() : null;
                    Direction next = (hitSide != null && hitSide.getAxis().isHorizontal() && hitSide != current)
                            ? hitSide : current.rotateYClockwise();
                    world.setBlockState(pos, state.with(FACING, next), 2);
                    EnergyNetworkHooks1201.invalidate(world, pos);
                } else {
                    return ActionResult.SUCCESS;
                }
                world.playSound(null, pos, ModSounds1201.WRENCH,
                        SoundCategory.BLOCKS, 0.7f, 1.0f);
                if (isElectric) ElectricWrenchItem1201.consumeUse(held, useLossless);
                else if (!player.isCreative()) held.damage(1, player, p -> p.sendToolBreakStatus(hand));
                return ActionResult.SUCCESS;
            }
            return WrenchItem1201.wrench(world, pos, player, held, hit != null ? hit.getSide() : null);
        }
        if (machine.kind().equals("teleporter")) {
            if (!machine.teleport(player)) player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.teleporter_status",
                    machine.energy.buffer().stored(), machine.target() == null ? "-" : com.ic2port.fabric.v114.util.Misc116.shortPos(machine.target())), true);
        } else if (machine.isWirelessTrade()) {
            BlockPos linkPos = machine.target();
            if (linkPos != null && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, linkPos)
                    && world.getBlockEntity(linkPos) instanceof SpecialMachineBlockEntity1201
                    && ((SpecialMachineBlockEntity1201) (world.getBlockEntity(linkPos))).isTrade()) { SpecialMachineBlockEntity1201 remote = (SpecialMachineBlockEntity1201) (world.getBlockEntity(linkPos)); 
                final int fMode = remote.ownedBy(player) ? 1 : 2;
                ScreenCompat115.openExtended(player, ModBlocks1201.SPECIAL_SCREEN, new ScreenCompat115.ExtendedScreenFactory() {
                    @Override public void writeScreenOpeningData(ServerPlayerEntity sp, PacketByteBuf buf) { buf.writeVarInt(fMode); }
                    @Override public Text getDisplayName() { return com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock()); }
                    @Override public Container createMenu(int id, PlayerInventory inv, PlayerEntity ignored) {
                        return new SpecialScreenHandler1201(id, inv, remote, machine);
                    }
                });
            } else {
                player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.wireless_unlinked"), true);
            }
        } else if (machine.kind().equals("terraformer") && !com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, machine)) { return ActionResult.FAIL; }
        else if (machine.isTrade() || machine.kind().equals("terraformer")) {
            final int fMode = machine.isTrade() ? (machine.ownedBy(player) ? 1 : 2) : 0;
            ScreenCompat115.openExtended(player, ModBlocks1201.SPECIAL_SCREEN, new ScreenCompat115.ExtendedScreenFactory() {
                @Override public void writeScreenOpeningData(ServerPlayerEntity sp, PacketByteBuf buf) { buf.writeVarInt(fMode); }
                @Override public Text getDisplayName() { return com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock()); }
                @Override public Container createMenu(int id, PlayerInventory inv, PlayerEntity ignored) {
                    return new SpecialScreenHandler1201(id, inv, machine);
                }
            });
        } else {
            player.openContainer(new SimpleNamedContainerFactory((id, inv, ignored) -> {
                if (machine.isSafe()) {
                    return new GenericContainer(ContainerType.GENERIC_9X3, id, inv, machine, 3) {
                        @Override public boolean canInsertIntoSlot(ItemStack stack, net.minecraft.container.Slot slot) {
                            if (slot.inventory == machine && !machine.isValidInvStack(slot.id, stack)) return false;
                            return super.canInsertIntoSlot(stack, slot);
                        }
                        @Override public ItemStack onSlotClick(int slotIndex, int button, net.minecraft.container.SlotActionType actionType, PlayerEntity clicker) {
                            if (slotIndex >= 0 && slotIndex < 27) {
                                ItemStack incoming = ItemStack.EMPTY;
                                if (actionType == net.minecraft.container.SlotActionType.PICKUP
                                        || actionType == net.minecraft.container.SlotActionType.QUICK_CRAFT) {
                                    incoming = clicker.inventory.getCursorStack();
                                } else if (actionType == net.minecraft.container.SlotActionType.SWAP
                                        && button >= 0 && button < 9) {
                                    incoming = inv.getInvStack(button);
                                } else if (actionType == net.minecraft.container.SlotActionType.SWAP
                                        && button == 40) {
                                    incoming = clicker.getOffHandStack();
                                }
                                if (!incoming.isEmpty() && !machine.isValidInvStack(slotIndex, incoming)) {
                                    return ItemStack.EMPTY;
                                }
                            }
                            return super.onSlotClick(slotIndex, button, actionType, clicker);
                        }
                        @Override public ItemStack transferSlot(PlayerEntity mover, int index) {
                            if (index >= 27 && index < slots.size()) {
                                ItemStack moving = slots.get(index).getStack();
                                if (!moving.isEmpty() && !machine.isValidInvStack(0, moving)) {
                                    return ItemStack.EMPTY;
                                }
                            }
                            return super.transferSlot(mover, index);
                        }
                    };
                }
                return GenericContainer.createGeneric9x3(id, inv, machine);
            }, com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock())));
        }
        return ActionResult.SUCCESS;
    }
    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !com.ic2port.fabric.v114.util.Misc116.isOf(oldState, this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }
    @Override public void onBlockRemoved(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, next.getBlock())) {
            if (world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201) { SpecialMachineBlockEntity1201 machine = (SpecialMachineBlockEntity1201) (world.getBlockEntity(pos));  ItemScatterer.spawn(world, pos, machine); machine.clear(); }
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onBlockRemoved(state, world, pos, next, moved);
    }
    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block source, BlockPos from, boolean notify) {
        super.neighborUpdate(state, world, pos, source, from, notify);
    }
}
