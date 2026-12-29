package com.ic2port.fabric.v114.machine;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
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
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.screen.EnergyProperties1201;
import com.ic2port.fabric.v114.screen.IndustrialWorkbenchScreenHandler1201;
import com.ic2port.fabric.v114.screen.LogisticsScreenHandler1201;
import com.ic2port.fabric.v114.util.ScreenCompat115;
import net.minecraft.util.PacketByteBuf;
import net.minecraft.container.Container;
import net.minecraft.server.network.ServerPlayerEntity;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import net.minecraft.entity.LivingEntity;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.Container;
import net.minecraft.container.SimpleNamedContainerFactory;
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
                .with(FACING, context.getPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state,
            LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient && ("energy_o_mat".equals(machineId) || "chunk_loader".equals(machineId)) && placer instanceof PlayerEntity
                && world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201) { PlayerEntity p = (PlayerEntity) (placer); LogisticsBlockEntity1201 entity = (LogisticsBlockEntity1201) (world.getBlockEntity(pos)); 
            entity.claim(p);
        }
    }

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new LogisticsBlockEntity1201(getDefaultState());
    }

    @Override public boolean hasComparatorOutput(BlockState state) {
        return !"energy_o_mat".equals(machineId) && !"chunk_loader".equals(machineId);
    }

    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        if ("energy_o_mat".equals(machineId) || "chunk_loader".equals(machineId)) return 0;
        if (!(world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201)) return 0;
        LogisticsBlockEntity1201 log = (LogisticsBlockEntity1201) world.getBlockEntity(pos);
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
            ItemStack st = log.getInvStack(i);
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
        if (!world.isClient && (!com.ic2port.fabric.v114.util.Misc116.isOf(oldState, this)
                || (oldState.contains(FACING) && state.contains(FACING) && oldState.get(FACING) != state.get(FACING)))) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void onBlockRemoved(BlockState state, World world, BlockPos pos,
            BlockState newState, boolean moved) {
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock())
                && world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201) { LogisticsBlockEntity1201 entity = (LogisticsBlockEntity1201) (world.getBlockEntity(pos)); 
            entity.releaseForcedChunksFromBreak();
            if (!moved) entity.dropInventory();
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
        if ("industrial_workbench".equals(machineId) && player.isSneaking()) {
            return ActionResult.PASS;
        }
        if (world.isClient) return ActionResult.SUCCESS;
        if (!"energy_o_mat".equals(machineId) && !com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201)) return ActionResult.PASS; LogisticsBlockEntity1201 entity = (LogisticsBlockEntity1201) (world.getBlockEntity(pos)); 
        if ("energy_o_mat".equals(machineId)
                && com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, null)) {
            entity.claim(player);
        }
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            if ("energy_o_mat".equals(machineId)
                    && !entity.ownedBy(player) && !(player.isCreative() && player.allowsPermissionLevel(2))) {
                player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.locked"), true);
                return ActionResult.SUCCESS;
            }
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if ("fluid_distributor".equals(machineId) && player.isSneaking() && held.isEmpty()) {
            entity.setConcentrateMode(!entity.concentrateMode());
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.fluid_distributor",
                    com.ic2port.fabric.v114.util.Text119.translatable(entity.concentrateMode()
                            ? "screen.ic2port.conc_short" : "screen.ic2port.dist_short")), true);
            return ActionResult.SUCCESS;
        }
        if ("energy_o_mat".equals(machineId) && !entity.ownedBy(player)
                && !(player.isCreative() && player.allowsPermissionLevel(2))) {
            if (!held.isEmpty() && entity.tryPurchase(player, held)) {
                player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.energy_o_mat", entity.creditedEu()), true);
                return ActionResult.SUCCESS;
            }
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.energy_o_mat", entity.creditedEu()), true);
            return ActionResult.SUCCESS;
        }
        if ("industrial_workbench".equals(machineId)) {
            if (player.isSneaking()) return ActionResult.PASS;
            player.openContainer(new SimpleNamedContainerFactory(
                    (syncId, inv, p) -> new IndustrialWorkbenchScreenHandler1201(syncId, inv, entity, entity),
                    com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock())));
            return ActionResult.SUCCESS;
        }
        PropertyDelegate props = new PropertyDelegate() {
            @Override public int get(int i) {
                switch (i) {
    case 0:
return EnergyProperties1201.low16(entity.energyNode().storedEnergy());
    case 1:
return (int) (entity.tank().getAmount() * 1000L / FluidConstants.BUCKET);
    case 2:
return "fluid_regulator".equals(machineId)
    ? (entity.fluidRegulatorPerSecond() ? 1 : 0)
    : (entity.concentrateMode() ? 1 : 0);
    case 3:
return entity.regulatorRateMb();
    case 4:
return entity.chunkRadius();
    case 5:
return EnergyProperties1201.high16(entity.energyNode().storedEnergy());
    case 6:
return EnergyProperties1201.low16(entity.energyNode().capacity());
    case 7:
return EnergyProperties1201.high16(entity.energyNode().capacity());
    case 8:
return entity.tank().isResourceBlank() ? 0
    : Reg119.FLUID.getRawId(entity.tank().getResource().getFluid());
    case 9:
return LogisticsScreenHandler1201.idToKind(machineId);
    case 10:
return entity.selectedSortDir();
    case 11:
return entity.defaultDirection();
    case 12:
return (int) (entity.euPerTrade() / 1000L);
    default:
return 0;
}
            }
            @Override public void set(int i, int v) { }
            @Override public int size() { return 13; }
        };
        ScreenCompat115.openExtended(player, ModBlocks1201.LOGISTICS_SCREEN, new ScreenCompat115.ExtendedScreenFactory() {
            @Override public void writeScreenOpeningData(ServerPlayerEntity sp, PacketByteBuf buf) {
                buf.writeString(machineId);
            }
            @Override public Text getDisplayName() { return com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock()); }
            @Override public Container createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inv, PlayerEntity p) {
                return new LogisticsScreenHandler1201(syncId, inv, entity, props, entity, machineId);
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
