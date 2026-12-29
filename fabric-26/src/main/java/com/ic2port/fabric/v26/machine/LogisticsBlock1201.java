package com.ic2port.fabric.v26.machine;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.screen.EnergyProperties1201;
import com.ic2port.fabric.v26.screen.IndustrialWorkbenchScreenHandler1201;
import com.ic2port.fabric.v26.screen.LogisticsScreenHandler1201;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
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

/** Shared block for logistics, fluid control, crafting automation, Energy-O-Mat, and Chunk Loader. */
public final class LogisticsBlock1201 extends ModelBlockWithEntity1201 {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final String machineId;

    public LogisticsBlock1201(String machineId, Properties settings) {
        super(settings);
        this.machineId = machineId;
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    public String machineId() { return machineId; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(LIT, false);
    }

    @Override public void setPlacedBy(Level world, BlockPos pos, BlockState state,
            LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!world.isClientSide() && ("energy_o_mat".equals(machineId) || "chunk_loader".equals(machineId)) && placer instanceof Player p
                && world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201 entity) {
            entity.claim(p);
        }
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LogisticsBlockEntity1201(pos, state);
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) {
        return !"energy_o_mat".equals(machineId) && !"chunk_loader".equals(machineId);
    }

    @Override public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, net.minecraft.core.Direction dir) { return comparatorOutput121(state, world, pos); }
    private int comparatorOutput121(BlockState state, Level world, BlockPos pos) {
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
            ItemStack st = log.getItem(i);
            if (!st.isEmpty()) {
                fillRatio += (float) st.getCount() / (float) Math.max(1, st.getMaxStackSize());
                filled++;
            }
        }
        return filled > 0 ? Math.min(15, 1 + (int) Math.floor(fillRatio / (float) count * 14.0f)) : 0;
    }

    @Override public void onPlace(BlockState state, Level world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onPlace(state, world, pos, oldState, notify);
        if (!world.isClientSide() && (!oldState.is(this)
                || (oldState.hasProperty(FACING) && state.hasProperty(FACING) && oldState.getValue(FACING) != state.getValue(FACING)))) {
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
        return world.isClientSide() || type != ModBlocks1201.LOGISTICS_ENTITY ? null :
                (w, p, s, entity) -> LogisticsBlockEntity1201.tick(w, p, s, (LogisticsBlockEntity1201) entity);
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
        if ("industrial_workbench".equals(machineId) && player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        if (!"energy_o_mat".equals(machineId) && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201 entity)) return InteractionResult.PASS;
        if ("energy_o_mat".equals(machineId)
                && com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, null)) {
            entity.claim(player);
        }
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            if ("energy_o_mat".equals(machineId)
                    && !entity.ownedBy(player) && !(player.isCreative() && com.ic2port.fabric.v26.util.World121.hasOpPermission(player))) {
                player.sendOverlayMessage(Component.translatable("message.ic2port.locked"));
                return InteractionResult.CONSUME;
            }
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if ("fluid_distributor".equals(machineId) && player.isShiftKeyDown() && held.isEmpty()) {
            entity.setConcentrateMode(!entity.concentrateMode());
            player.sendOverlayMessage(Component.translatable("message.ic2port.fluid_distributor",
                    Component.translatable(entity.concentrateMode()
                            ? "screen.ic2port.conc_short" : "screen.ic2port.dist_short")));
            return InteractionResult.CONSUME;
        }
        if ("energy_o_mat".equals(machineId) && !entity.ownedBy(player)
                && !(player.isCreative() && com.ic2port.fabric.v26.util.World121.hasOpPermission(player))) {
            if (!held.isEmpty() && entity.tryPurchase(player, held)) {
                player.sendOverlayMessage(Component.translatable("message.ic2port.energy_o_mat", entity.creditedEu()));
                return InteractionResult.CONSUME;
            }
            player.sendOverlayMessage(Component.translatable("message.ic2port.energy_o_mat", entity.creditedEu()));
            return InteractionResult.CONSUME;
        }
        if ("industrial_workbench".equals(machineId)) {
            if (player.isShiftKeyDown()) return InteractionResult.PASS;
            player.openMenu(new SimpleMenuProvider(
                    (syncId, inv, p) -> new IndustrialWorkbenchScreenHandler1201(syncId, inv, entity, entity),
                    state.getBlock().getName()));
            return InteractionResult.CONSUME;
        }
        var props = new ContainerData() {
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
                            : BuiltInRegistries.FLUID.getId(entity.tank().getResource().getFluid());
                    case 9 -> LogisticsScreenHandler1201.idToKind(machineId);
                    case 10 -> entity.selectedSortDir();
                    case 11 -> entity.defaultDirection();
                    case 12 -> (int) (entity.euPerTrade() / 1000L);
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) { }
            @Override public int getCount() { return 13; }
        };
        player.openMenu(new ExtendedMenuProvider<String>() {
            @Override public String getScreenOpeningData(ServerPlayer sp) {
                return machineId;
            }
            @Override public Component getDisplayName() { return state.getBlock().getName(); }
            @Override public AbstractContainerMenu createMenu(int syncId, net.minecraft.world.entity.player.Inventory inv, Player p) {
                return new LogisticsScreenHandler1201(syncId, inv, entity, props, entity, machineId);
            }
        });
        return InteractionResult.CONSUME;
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
