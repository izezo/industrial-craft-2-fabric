package com.ic2port.fabric.v26.machine;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.item.ChainsawItem1201;
import com.ic2port.fabric.v26.item.ElectricHoeItem1201;
import com.ic2port.fabric.v26.item.ElectricToolItem1201;
import com.ic2port.fabric.v26.item.ElectricWrenchItem1201;
import com.ic2port.fabric.v26.item.MiningLaserItem1201;
import com.ic2port.fabric.v26.item.NanoSaberItem1201;
import com.ic2port.fabric.v26.item.TreetapItem1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.screen.GeneratorScreenHandler1201;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;

/** Generic generator block; the generator id selects its core spec. */
public final class GeneratorBlock1201 extends ModelBlockWithEntity1201 {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final String generatorId;

    public GeneratorBlock1201(String generatorId, Properties settings) {
        super(settings);
        this.generatorId = generatorId;
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    public String generatorId() { return generatorId; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(LIT, false);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GeneratorBlockEntity1201(pos, state);
    }

    @Override public void setPlacedBy(Level world, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!world.isClientSide() && placer instanceof Player p
                && world.getBlockEntity(pos) instanceof GeneratorBlockEntity1201 gen) {
            gen.setOwnerUuid(p.getUUID());
        }
    }

    @Override public void onPlace(BlockState state, Level world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onPlace(state, world, pos, oldState, notify);
        if (!world.isClientSide() && (!oldState.is(this)
                || (state.hasProperty(FACING) && oldState.hasProperty(FACING) && state.getValue(FACING) != oldState.getValue(FACING)))) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() || type != ModBlocks1201.GENERATOR_ENTITY ? null :
                (world2, pos2, state2, entity) -> GeneratorBlockEntity1201.tick(
                        world2, pos2, state2, (GeneratorBlockEntity1201) entity);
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
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (world.isClientSide()) {
            boolean allowClient = "manual_kinetic_generator".equals(generatorId)
                    || !player.isShiftKeyDown()
                    || (!held.isEmpty() && held.getItem() instanceof WrenchItem1201);
            return allowClient ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!(world.getBlockEntity(pos) instanceof GeneratorBlockEntity1201)) return InteractionResult.PASS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        GeneratorBlockEntity1201 generator = (GeneratorBlockEntity1201) world.getBlockEntity(pos);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if ("manual_kinetic_generator".equals(generatorId) && !player.isShiftKeyDown()) {
            if (!player.isCreative() && player.getFoodData().getFoodLevel() <= 6) {
                player.sendOverlayMessage(Component.translatable("message.ic2port.manual_crank_hungry"));
                return InteractionResult.FAIL;
            }
            if (!generator.tryManualCrank()) {
                return InteractionResult.PASS;
            }
            if (!player.isCreative()) {
                player.causeFoodExhaustion(0.25f);
            }
            world.playSound(null, pos, SoundEvents.PISTON_EXTEND,
                    SoundSource.BLOCKS, 0.4f, 1.25f);
            player.sendOverlayMessage(Component.translatable("message.ic2port.manual_crank",
                    generator.kineticNode().buffer()));
            return InteractionResult.CONSUME;
        }
        boolean heldIsTool = held.getItem() instanceof ElectricToolItem1201
                || held.getItem() instanceof MiningLaserItem1201
                || held.getItem() instanceof NanoSaberItem1201
                || held.getItem() instanceof ChainsawItem1201
                || held.getItem() instanceof ElectricHoeItem1201
                || held.getItem() instanceof ElectricWrenchItem1201
                || held.getItem() instanceof TreetapItem1201
                || held.getItem() instanceof UtilityToolItem1201;
        if (!player.isShiftKeyDown() && !heldIsTool) {
            if ((generator.slotMask() & 2) == 0 && generator.usesFluids() && !held.isEmpty()) {
                ItemStack directResult = generator.interactFluidDirect(held);
                if (!directResult.isEmpty()) {
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                        if (held.isEmpty()) player.setItemInHand(hand, directResult);
                        else if (!player.getInventory().add(directResult)) com.ic2port.fabric.v26.util.World121.dropItem(player, directResult, false);
                    }
                    return InteractionResult.CONSUME;
                }
            }
            int insertedFuel = generator.insertFuelAmount(held);
            if (insertedFuel > 0) {
                if (!player.getAbilities().instabuild) held.shrink(insertedFuel);
                return InteractionResult.CONSUME;
            }
        }
        boolean openGui = "manual_kinetic_generator".equals(generatorId)
                ? player.isShiftKeyDown()
                : !player.isShiftKeyDown();
        if (openGui) {
            player.openMenu(new ExtendedMenuProvider<String>() {
                @Override public String getScreenOpeningData(ServerPlayer sp) {
                    return generatorId;
                }
                @Override public Component getDisplayName() { return state.getBlock().getName(); }
                @Override public AbstractContainerMenu createMenu(int syncId, net.minecraft.world.entity.player.Inventory inventory, Player ignored) {
                    return new GeneratorScreenHandler1201(syncId, inventory, generator, generator.properties(),
                            ContainerLevelAccess.create(world, pos), generatorId);
                }
            });
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    public static void rotateFacing(Level world, BlockPos pos, Player player) {
        BlockState state = world.getBlockState(pos);
        if (!state.hasProperty(FACING)) return;
        Direction next = player.isShiftKeyDown()
                ? state.getValue(FACING).getCounterClockWise()
                : state.getValue(FACING).getClockWise();
        world.setBlock(pos, state.setValue(FACING, next), Block.UPDATE_ALL);
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
