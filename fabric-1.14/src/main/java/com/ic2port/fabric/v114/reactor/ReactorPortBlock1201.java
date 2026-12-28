package com.ic2port.fabric.v114.reactor;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.screen.ReactorScreenHandler1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.container.SimpleNamedContainerFactory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;

/** Multiblock shell ports for the 5x5 Fluid Reactor (Fluid Port, Redstone Port, Access Hatch). */
public final class ReactorPortBlock1201 extends ModelBlockWithEntity1201 {
    private final String portId;

    public ReactorPortBlock1201(String portId, Settings settings) {
        super(settings);
        this.portId = portId;
    }

    public String portId() { return portId; }

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new ReactorPortBlockEntity1201();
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
                    if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p)) continue;
                    if (world.getBlockEntity(p) instanceof ReactorBlockEntity1201) {
                        ReactorBlockEntity1201 reactor = (ReactorBlockEntity1201) world.getBlockEntity(p);
                        if (reactor.isFluidReactor()
                                || ReactorBlockEntity1201.isFluidReactorComplete(world, p)) {
                            return reactor;
                        }
                    }
                }
            }
        }
        return null;
    }

    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {


        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;


    }


    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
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
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        BlockPos rPos = reactor.getPos();
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, rPos, world.getBlockState(rPos), reactor)) return ActionResult.FAIL;
        if ("reactor_fluid_port".equals(portId)
                && held.getItem() instanceof com.ic2port.fabric.v114.item.FluidCellItem1201) {
            return ActionResult.PASS;
        }
        if ("reactor_access_hatch".equals(portId)) {
            player.openContainer(new SimpleNamedContainerFactory(
                    (syncId, inventory, ignored) -> new ReactorScreenHandler1201(
                            syncId, inventory, reactor, reactor.properties()),
                    com.ic2port.fabric.v114.util.Misc116.nameOf(ModBlocks1201.REACTOR)));
            return ActionResult.SUCCESS;
        }
        player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.reactor_port_heat",
                reactor.state().heat(), reactor.state().maxHeat(),
                com.ic2port.fabric.v114.util.Text119.translatable(reactor.isFluidReactor()
                        ? "screen.ic2port.reactor_fluid_mode" : "screen.ic2port.reactor_eu_mode")), true);
        return ActionResult.SUCCESS;
    }
}
