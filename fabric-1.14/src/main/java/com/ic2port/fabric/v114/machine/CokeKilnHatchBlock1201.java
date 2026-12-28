package com.ic2port.fabric.v114.machine;

import com.ic2port.fabric.v114.screen.OreProcessorScreenHandler1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.container.SimpleNamedContainerFactory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.util.ScreenCompat115;
import net.minecraft.util.PacketByteBuf;
import net.minecraft.container.Container;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;

/** Access hatch for the 3x3x3 Coke Kiln multiblock; opening it delegates to the nearby Coke Kiln controller GUI. */
public final class CokeKilnHatchBlock1201 extends Block {
    public CokeKilnHatchBlock1201(Settings settings) {
        super(settings);
    }

    @Override public net.minecraft.block.piston.PistonBehavior getPistonBehavior(BlockState state) { return net.minecraft.block.piston.PistonBehavior.BLOCK; }

    public static ProcessingMachineBlockEntity1201 findController(World world, BlockPos pos) {
        if (world == null || pos == null) return null;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos p = pos.add(dx, dy, dz);
                    if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p)) continue;
                    if (world.getBlockEntity(p) instanceof ProcessingMachineBlockEntity1201
                            && "coke_kiln".equals(((ProcessingMachineBlockEntity1201) (world.getBlockEntity(p))).machineId())
                            && ProcessingMachineBlockEntity1201.isPartOfAssembledCokeKiln(world, p, pos)) {
                        return (ProcessingMachineBlockEntity1201) (world.getBlockEntity(p));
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
        if (world.isClient) return findController(world, pos) != null ? ActionResult.SUCCESS : ActionResult.PASS;
        Block controller = Reg119.BLOCK.get(new Identifier("ic2port:coke_kiln"));
        ProcessingMachineBlockEntity1201 machine = findController(world, pos);
        if (machine != null) {
            if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))
                    || !com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, machine.getPos(), world.getBlockState(machine.getPos()), machine)) return ActionResult.FAIL;
            ScreenCompat115.openExtended(player, ModBlocks1201.ORE_PROCESSOR_SCREEN, new ScreenCompat115.ExtendedScreenFactory() {
                @Override public void writeScreenOpeningData(ServerPlayerEntity sp, PacketByteBuf buf) {
                    buf.writeString("coke_kiln");
                }
                @Override public net.minecraft.text.Text getDisplayName() { return com.ic2port.fabric.v114.util.Misc116.nameOf(controller); }
                @Override public Container createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inv, PlayerEntity ignored) {
                    return new OreProcessorScreenHandler1201(syncId, inv, machine, machine.properties(), "coke_kiln");
                }
            });
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }
}
