package com.ic2port.fabric.v114.energy;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import com.ic2port.fabric.v114.screen.StorageScreenHandler1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.entity.EntityContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.container.BlockContext;
import net.minecraft.container.SimpleNamedContainerFactory;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.config.Ic2Config1201;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;
import java.util.List;

/** Generic EU storage block (BatBox, CESU, MFE, MFSU, Chargepads). */
public final class StorageBlock1201 extends BlockWithEntity {
    public static final DirectionProperty FACING = Properties.FACING;
    public static final BooleanProperty LIT = Properties.LIT;
    private static final VoxelShape CHARGEPAD_SHAPE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 15.0, 16.0);
    private final String storageId;

    public StorageBlock1201(String storageId, Settings settings) {
        super(settings);
        this.storageId = storageId;
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(LIT, false));
    }

    public String storageId() { return storageId; }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        Direction facing = storageId.startsWith("chargepad_")
                ? context.getPlayerFacing().getOpposite()
                : context.getPlayerLookDirection().getOpposite();
        return getDefaultState().with(FACING, facing).with(LIT, false);
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, EntityContext context) {
        return storageId.startsWith("chargepad_") ? CHARGEPAD_SHAPE : super.getOutlineShape(state, world, pos, context);
    }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient && stack.getTag() != null && stack.getTag().contains("stored")
                && world.getBlockEntity(pos) instanceof StorageBlockEntity1201) { StorageBlockEntity1201 storage = (StorageBlockEntity1201) (world.getBlockEntity(pos)); 
            storage.node().buffer().setStored(Math.max(0,
                    Math.min(storage.spec().capacity(), stack.getTag().getLong("stored"))));
            storage.markDirty();
        }
    }

    @Override public List<ItemStack> getDroppedStacks(BlockState state,
            LootContext.Builder builder) {
        List<ItemStack> drops = super.getDroppedStacks(state, builder);
        BlockEntity be = builder.getNullable(LootContextParameters.BLOCK_ENTITY);
        if (be instanceof StorageBlockEntity1201) { StorageBlockEntity1201 storage = (StorageBlockEntity1201) (be); 
            long stored = storage.node().buffer().stored();
            long retained = Math.round(stored * Ic2Config1201.get().energyRetainedInStorageBlockDrops());
            if (retained > 0) {
                for (ItemStack drop : drops) {
                    if (com.ic2port.fabric.v114.util.Misc116.isOf(drop, this.asItem())) {
                        drop.getOrCreateTag().putLong("stored", retained);
                    }
                }
            }
        }
        return drops;
    }

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new StorageBlockEntity1201(getDefaultState());
    }

    @Override public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }

    @Override public boolean emitsRedstonePower(BlockState state) { return !storageId.startsWith("chargepad_"); }

    @Override public int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        if (world.getBlockEntity(pos) instanceof StorageBlockEntity1201) { StorageBlockEntity1201 storage = (StorageBlockEntity1201) (world.getBlockEntity(pos)); 
            return storage.redstoneOutput();
        }
        return 0;
    }

    @Override public boolean hasComparatorOutput(BlockState state) { return true; }

    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof StorageBlockEntity1201) { StorageBlockEntity1201 storage = (StorageBlockEntity1201) (world.getBlockEntity(pos)); 
            long stored = storage.node().buffer().stored();
            long cap = Math.max(1L, storage.node().buffer().capacity());
            return stored > 0L ? (int) Math.min(15L, 1L + (stored * 14L) / cap) : 0;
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
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock()) && world.getBlockEntity(pos) instanceof StorageBlockEntity1201) { StorageBlockEntity1201 storage = (StorageBlockEntity1201) (world.getBlockEntity(pos)); 
            ItemScatterer.spawn(world, pos, storage);
            storage.dropLegacyArmor(world, pos);
            world.updateHorizontalAdjacent(pos, this);
        }
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock()) || state.get(FACING) != newState.get(FACING)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onBlockRemoved(state, world, pos, newState, moved);
    }

    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos,
            Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
        if (!world.isClient && world.getBlockEntity(pos) instanceof StorageBlockEntity1201) { StorageBlockEntity1201 storage = (StorageBlockEntity1201) (world.getBlockEntity(pos)); 
            storage.refreshRedstoneOutput(world);
        }
    }

    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {


        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;


    }


    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        ItemStack held = player.getStackInHand(hand);
        if (com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("upgrade_kit_mfsu"))) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return (!player.isSneaking() || (!held.isEmpty() && held.getItem() instanceof WrenchItem1201))
                    ? ActionResult.SUCCESS : ActionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (player.isSneaking()) return ActionResult.PASS;
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof StorageBlockEntity1201)) return ActionResult.PASS; StorageBlockEntity1201 storage = (StorageBlockEntity1201) (world.getBlockEntity(pos)); 
        player.openContainer(new SimpleNamedContainerFactory(
                (syncId, inventory, ignored) -> new StorageScreenHandler1201(
                        syncId, inventory, storage, storage.properties(), BlockContext.create(world, pos),
                        storage.spec().capacity(), false),
                com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock())));
        return ActionResult.SUCCESS;
    }


    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
