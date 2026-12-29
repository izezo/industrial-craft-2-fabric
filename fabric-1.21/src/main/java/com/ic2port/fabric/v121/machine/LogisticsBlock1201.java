package com.ic2port.fabric.v121.machine;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v121.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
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
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import com.ic2port.fabric.v121.screen.EnergyProperties1201;
import com.ic2port.fabric.v121.screen.IndustrialWorkbenchScreenHandler1201;
import com.ic2port.fabric.v121.screen.LogisticsScreenHandler1201;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.util.math.Direction;

/** Shared block for logistics, fluid control, crafting automation, Energy-O-Mat, and Chunk Loader. */
public final class LogisticsBlock1201 extends ModelBlockWithEntity1201 {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;

    private final String machineId;

    public LogisticsBlock1201(String machineId, Settings settings) {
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
                .with(FACING, context.getHorizontalPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state,
            LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient && ("energy_o_mat".equals(machineId) || "chunk_loader".equals(machineId)) && placer instanceof PlayerEntity p
                && world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201 entity) {
            entity.claim(p);
        }
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new LogisticsBlockEntity1201(pos, state);
    }

    @Override public boolean hasComparatorOutput(BlockState state) {
        return !"energy_o_mat".equals(machineId) && !"chunk_loader".equals(machineId);
    }

    //? if <1.21.9 {
    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) { return comparatorOutput121(state, world, pos); }
    //? } else {
    /*@Override public int getComparatorOutput(BlockState state, World world, BlockPos pos, net.minecraft.util.math.Direction dir) { return comparatorOutput121(state, world, pos); }*/
    //? }
    private int comparatorOutput121(BlockState state, World world, BlockPos pos) {
        if ("energy_o_mat".equals(machineId) || "chunk_loader".equals(machineId)) return 0;
        if (!(world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201 log)) return 0;
        if (log.tank().getAmount() > 0L) {
            long amt = log.tank().getAmount();
            long cap = Math.max(1L, log.tank().getCapacity());
            return (int) Math.min(15L, 1L + (amt * 14L) / cap);
        }
        int start = 0;
        int end = 0;
        if ("sorting_machine".equals(machineId) || "weighted_item_distributor".equals(machineId)) {
            start = 0; end = 9;
        } else if ("batch_crafter".equals(machineId)) {
            start = 9; end = 19;
        } else if ("item_buffer".equals(machineId) || "industrial_workbench".equals(machineId)) {
            start = 0; end = 27;
        } else {
            return 0;
        }
        int count = end - start;
        int filled = 0;
        float fillRatio = 0.0f;
        for (int i = start; i < end; i++) {
            ItemStack st = log.getStack(i);
            if (!st.isEmpty()) {
                fillRatio += (float) st.getCount() / (float) Math.max(1, st.getMaxCount());
                filled++;
            }
        }
        return filled > 0 ? Math.min(15, 1 + (int) Math.floor(fillRatio / (float) count * 14.0f)) : 0;
    }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && (!oldState.isOf(this)
                || (oldState.contains(FACING) && state.contains(FACING) && oldState.get(FACING) != state.get(FACING)))) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    //? if <1.21.5 {
    @Override public void onStateReplaced(BlockState state, World world, BlockPos pos,
            BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock())
                && world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201 entity) {
            entity.releaseForcedChunksFromBreak();
            if (!moved) entity.dropInventory();
        }
        if (!state.isOf(newState.getBlock())
                || (state.contains(FACING) && newState.contains(FACING) && state.get(FACING) != newState.get(FACING))) {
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

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient || type != ModBlocks1201.LOGISTICS_ENTITY ? null :
                (w, p, s, entity) -> LogisticsBlockEntity1201.tick(w, p, s, (LogisticsBlockEntity1201) entity);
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
        if ("industrial_workbench".equals(machineId) && player.isSneaking()) {
            return ActionResult.PASS;
        }
        if (world.isClient) return ActionResult.SUCCESS;
        if (!"energy_o_mat".equals(machineId) && !com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201 entity)) return ActionResult.PASS;
        if ("energy_o_mat".equals(machineId)
                && com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, null)) {
            entity.claim(player);
        }
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            if ("energy_o_mat".equals(machineId)
                    && !entity.ownedBy(player) && !(player.isCreative() && com.ic2port.fabric.v121.util.World121.hasOpPermission(player))) {
                player.sendMessage(Text.translatable("message.ic2port.locked"), true);
                return ActionResult.CONSUME;
            }
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if ("fluid_distributor".equals(machineId) && player.isSneaking() && held.isEmpty()) {
            entity.setConcentrateMode(!entity.concentrateMode());
            player.sendMessage(Text.translatable("message.ic2port.fluid_distributor",
                    Text.translatable(entity.concentrateMode()
                            ? "screen.ic2port.conc_short" : "screen.ic2port.dist_short")), true);
            return ActionResult.CONSUME;
        }
        if ("energy_o_mat".equals(machineId) && !entity.ownedBy(player)
                && !(player.isCreative() && com.ic2port.fabric.v121.util.World121.hasOpPermission(player))) {
            if (!held.isEmpty() && entity.tryPurchase(player, held)) {
                player.sendMessage(Text.translatable("message.ic2port.energy_o_mat", entity.creditedEu()), true);
                return ActionResult.CONSUME;
            }
            player.sendMessage(Text.translatable("message.ic2port.energy_o_mat", entity.creditedEu()), true);
            return ActionResult.CONSUME;
        }
        if ("industrial_workbench".equals(machineId)) {
            if (player.isSneaking()) return ActionResult.PASS;
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, inv, p) -> new IndustrialWorkbenchScreenHandler1201(syncId, inv, entity, entity),
                    state.getBlock().getName()));
            return ActionResult.CONSUME;
        }
        var props = new PropertyDelegate() {
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> EnergyProperties1201.low16(entity.energyNode().storedEnergy());
                    case 1 -> (int) (entity.tank().getAmount() * 1000L / FluidConstants.BUCKET);
                    case 2 -> "fluid_regulator".equals(machineId)
                            ? (entity.fluidRegulatorPerSecond() ? 1 : 0)
                            : (entity.concentrateMode() ? 1 : 0);
                    case 3 -> entity.regulatorRateMb();
                    case 4 -> entity.chunkRadius();
                    case 5 -> EnergyProperties1201.high16(entity.energyNode().storedEnergy());
                    case 6 -> EnergyProperties1201.low16(entity.energyNode().capacity());
                    case 7 -> EnergyProperties1201.high16(entity.energyNode().capacity());
                    case 8 -> entity.tank().isResourceBlank() ? 0
                            : Registries.FLUID.getRawId(entity.tank().getResource().getFluid());
                    case 9 -> LogisticsScreenHandler1201.idToKind(machineId);
                    case 10 -> entity.selectedSortDir();
                    case 11 -> entity.defaultDirection();
                    case 12 -> (int) (entity.euPerTrade() / 1000L);
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) { }
            @Override public int size() { return 13; }
        };
        player.openHandledScreen(new ExtendedScreenHandlerFactory<String>() {
            @Override public String getScreenOpeningData(ServerPlayerEntity sp) {
                return machineId;
            }
            @Override public Text getDisplayName() { return state.getBlock().getName(); }
            @Override public ScreenHandler createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inv, PlayerEntity p) {
                return new LogisticsScreenHandler1201(syncId, inv, entity, props, entity, machineId);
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
