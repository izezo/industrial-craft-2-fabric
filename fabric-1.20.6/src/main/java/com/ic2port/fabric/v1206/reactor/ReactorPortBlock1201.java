package com.ic2port.fabric.v1206.reactor;

import com.ic2port.fabric.v1206.ModBlocks1201;
import com.ic2port.fabric.v1206.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v1206.screen.ReactorScreenHandler1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.fabric.v1206.item.UtilityToolItem1201;
import com.ic2port.fabric.v1206.item.WrenchItem1201;

/** Multiblock shell ports for the 5x5 Fluid Reactor (Fluid Port, Redstone Port, Access Hatch). */
public final class ReactorPortBlock1201 extends ModelBlockWithEntity1201 {
    private final String portId;

    public ReactorPortBlock1201(String portId, Settings settings) {
        super(settings);
        this.portId = portId;
    }

    public String portId() { return portId; }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new ReactorPortBlockEntity1201(pos, state);
    }

    @Override public boolean hasComparatorOutput(BlockState state) { return true; }

    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        ReactorBlockEntity1201 reactor = findCoreReactor(world, pos);
        if (reactor == null || !reactor.isFluidReactor()) return 0;
        long heat = reactor.state().heat();
        long maxHeat = Math.max(1L, reactor.state().maxHeat());
        return heat > 0L ? (int) Math.min(15L, 1L + (heat * 14L) / maxHeat) : 0;
    }

    public static ReactorBlockEntity1201 findCoreReactor(World world, BlockPos portPos) {
        if (world == null) return null;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) != 2) continue;
                    BlockPos p = portPos.add(dx, dy, dz);
                    if (!world.isChunkLoaded(p)) continue;
                    if (world.getBlockEntity(p) instanceof ReactorBlockEntity1201 reactor
                            && (reactor.isFluidReactor()
                                    || ReactorBlockEntity1201.isFluidReactorComplete(world, p))) {
                        return reactor;
                    }
                }
            }
        }
        return null;
    }

    
    @Override
    protected net.minecraft.util.ItemActionResult onUseWithItem(
            net.minecraft.item.ItemStack held, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        return switch (onUse(state, world, pos, player, hand, hit)) {
            case PASS -> net.minecraft.util.ItemActionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            case SUCCESS, SUCCESS_NO_ITEM_USED -> net.minecraft.util.ItemActionResult.SUCCESS;
            case CONSUME -> net.minecraft.util.ItemActionResult.CONSUME;
            case CONSUME_PARTIAL -> net.minecraft.util.ItemActionResult.CONSUME_PARTIAL;
            case FAIL -> net.minecraft.util.ItemActionResult.FAIL;
        };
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
        ItemStack held = player.getStackInHand(hand);
        if (player.isSneaking() && !held.isEmpty() && !(held.getItem() instanceof WrenchItem1201)) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) return ActionResult.SUCCESS;
            ReactorBlockEntity1201 clientReactor = findCoreReactor(world, pos);
            return (clientReactor != null && clientReactor.isFluidReactor()) ? ActionResult.SUCCESS : ActionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        ReactorBlockEntity1201 reactor = findCoreReactor(world, pos);
        if (reactor == null || !reactor.isFluidReactor()) return ActionResult.PASS;
        if (!com.ic2port.fabric.v1206.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        BlockPos rPos = reactor.getPos();
        if (!com.ic2port.fabric.v1206.Ic2PortFabric1201.canModifyWorld(world, player, rPos, world.getBlockState(rPos), reactor)) return ActionResult.FAIL;
        if ("reactor_fluid_port".equals(portId)
                && held.getItem() instanceof com.ic2port.fabric.v1206.item.FluidCellItem1201) {
            return ActionResult.PASS;
        }
        if ("reactor_access_hatch".equals(portId)) {
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, inventory, ignored) -> new ReactorScreenHandler1201(
                            syncId, inventory, reactor, reactor.properties()),
                    ModBlocks1201.REACTOR.getName()));
            return ActionResult.CONSUME;
        }
        player.sendMessage(Text.translatable("message.ic2port.reactor_port_heat",
                reactor.state().heat(), reactor.state().maxHeat(),
                Text.translatable(reactor.isFluidReactor()
                        ? "screen.ic2port.reactor_fluid_mode" : "screen.ic2port.reactor_eu_mode")), true);
        return ActionResult.CONSUME;
    }
}
