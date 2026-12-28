package com.ic2port.fabric.v114.machine;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v114.item.ChainsawItem1201;
import com.ic2port.fabric.v114.item.ElectricHoeItem1201;
import com.ic2port.fabric.v114.item.ElectricToolItem1201;
import com.ic2port.fabric.v114.item.ElectricWrenchItem1201;
import com.ic2port.fabric.v114.item.MiningLaserItem1201;
import com.ic2port.fabric.v114.item.NanoSaberItem1201;
import com.ic2port.fabric.v114.item.TreetapItem1201;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import com.ic2port.fabric.v114.screen.GeneratorScreenHandler1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.container.BlockContext;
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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ItemScatterer;

/** Generic generator block; the generator id selects its core spec. */
public final class GeneratorBlock1201 extends ModelBlockWithEntity1201 {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;

    private final String generatorId;

    public GeneratorBlock1201(String generatorId, Settings settings) {
        super(settings);
        this.generatorId = generatorId;
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(LIT, false));
    }

    public String generatorId() { return generatorId; }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState()
                .with(FACING, context.getPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new GeneratorBlockEntity1201(getDefaultState());
    }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state, net.minecraft.entity.LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient && placer instanceof PlayerEntity
                && world.getBlockEntity(pos) instanceof GeneratorBlockEntity1201) {
            ((GeneratorBlockEntity1201) world.getBlockEntity(pos)).setOwnerUuid(placer.getUuid());
        }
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
                && world.getBlockEntity(pos) instanceof GeneratorBlockEntity1201) { GeneratorBlockEntity1201 generator = (GeneratorBlockEntity1201) (world.getBlockEntity(pos)); 
            ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), generator.takeFuel());
            ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), generator.takeContainer());
            generator.dropExtraSlots(world, pos);
        }
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock())
                || (state.contains(FACING) && newState.contains(FACING) && state.get(FACING) != newState.get(FACING))) {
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
        ItemStack held = player.getStackInHand(hand);
        if (world.isClient) {
            boolean allowClient = "manual_kinetic_generator".equals(generatorId)
                    || !player.isSneaking()
                    || (!held.isEmpty() && held.getItem() instanceof WrenchItem1201);
            return allowClient ? ActionResult.SUCCESS : ActionResult.PASS;
        }
        if (!(world.getBlockEntity(pos) instanceof GeneratorBlockEntity1201)) return ActionResult.PASS;
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        GeneratorBlockEntity1201 generator = (GeneratorBlockEntity1201) world.getBlockEntity(pos);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if ("manual_kinetic_generator".equals(generatorId) && !player.isSneaking()) {
            if (!player.isCreative() && player.getHungerManager().getFoodLevel() <= 6) {
                player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.manual_crank_hungry"), true);
                return ActionResult.FAIL;
            }
            if (!generator.tryManualCrank()) {
                return ActionResult.PASS;
            }
            if (!player.isCreative()) {
                player.addExhaustion(0.25f);
            }
            world.playSound(null, pos, SoundEvents.BLOCK_PISTON_EXTEND,
                    SoundCategory.BLOCKS, 0.4f, 1.25f);
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.manual_crank",
                    generator.kineticNode().buffer()), true);
            return ActionResult.SUCCESS;
        }
        boolean heldIsTool = held.getItem() instanceof ElectricToolItem1201
                || held.getItem() instanceof MiningLaserItem1201
                || held.getItem() instanceof NanoSaberItem1201
                || held.getItem() instanceof ChainsawItem1201
                || held.getItem() instanceof ElectricHoeItem1201
                || held.getItem() instanceof ElectricWrenchItem1201
                || held.getItem() instanceof TreetapItem1201
                || held.getItem() instanceof UtilityToolItem1201;
        if (!player.isSneaking() && !heldIsTool) {
            if ((generator.slotMask() & 2) == 0 && generator.usesFluids() && !held.isEmpty()) {
                ItemStack directResult = generator.interactFluidDirect(held);
                if (!directResult.isEmpty()) {
                    if (!player.abilities.creativeMode) {
                        held.decrement(1);
                        if (held.isEmpty()) player.setStackInHand(hand, directResult);
                        else if (!player.inventory.insertStack(directResult)) player.dropItem(directResult, false);
                    }
                    return ActionResult.SUCCESS;
                }
            }
            int insertedFuel = generator.insertFuelAmount(held);
            if (insertedFuel > 0) {
                if (!player.abilities.creativeMode) held.decrement(insertedFuel);
                return ActionResult.SUCCESS;
            }
        }
        boolean openGui = "manual_kinetic_generator".equals(generatorId)
                ? player.isSneaking()
                : !player.isSneaking();
        if (openGui) {
            ScreenCompat115.openExtended(player, ModBlocks1201.GENERATOR_SCREEN, new ScreenCompat115.ExtendedScreenFactory() {
                @Override public void writeScreenOpeningData(ServerPlayerEntity sp, PacketByteBuf buf) {
                    buf.writeString(generatorId);
                }
                @Override public Text getDisplayName() { return com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock()); }
                @Override public Container createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inventory, PlayerEntity ignored) {
                    return new GeneratorScreenHandler1201(syncId, inventory, generator, generator.properties(),
                            BlockContext.create(world, pos), generatorId);
                }
            });
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    public static void rotateFacing(World world, BlockPos pos, PlayerEntity player) {
        BlockState state = world.getBlockState(pos);
        if (!state.contains(FACING)) return;
        Direction next = player.isSneaking()
                ? state.get(FACING).rotateYCounterclockwise()
                : state.get(FACING).rotateYClockwise();
        world.setBlockState(pos, state.with(FACING, next), 3);
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
