package com.ic2port.fabric.v1206.machine;

import com.ic2port.fabric.v1206.screen.OreProcessorScreenHandler1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.fabric.v1206.item.UtilityToolItem1201;

/** Access hatch for the 3x3x3 Coke Kiln multiblock; opening it delegates to the nearby Coke Kiln controller GUI. */
public final class CokeKilnHatchBlock1201 extends Block {
    public CokeKilnHatchBlock1201(Settings settings) {
        super(settings);
    }

    public static ProcessingMachineBlockEntity1201 findController(World world, BlockPos pos) {
        if (world == null || pos == null) return null;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos p = pos.add(dx, dy, dz);
                    if (!world.isChunkLoaded(p)) continue;
                    if (world.getBlockEntity(p) instanceof ProcessingMachineBlockEntity1201 machine
                            && "coke_kiln".equals(machine.machineId())
                            && ProcessingMachineBlockEntity1201.isPartOfAssembledCokeKiln(world, p, pos)) {
                        return machine;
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
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        if (world.isClient) return findController(world, pos) != null ? ActionResult.SUCCESS : ActionResult.PASS;
        Block controller = Registries.BLOCK.get(new Identifier("ic2port:coke_kiln"));
        ProcessingMachineBlockEntity1201 machine = findController(world, pos);
        if (machine != null) {
            if (!com.ic2port.fabric.v1206.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))
                    || !com.ic2port.fabric.v1206.Ic2PortFabric1201.canModifyWorld(world, player, machine.getPos(), world.getBlockState(machine.getPos()), machine)) return ActionResult.FAIL;
            player.openHandledScreen(new ExtendedScreenHandlerFactory<String>() {
                @Override public String getScreenOpeningData(ServerPlayerEntity sp) {
                    return "coke_kiln";
                }
                @Override public net.minecraft.text.Text getDisplayName() { return controller.getName(); }
                @Override public ScreenHandler createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inv, PlayerEntity ignored) {
                    return new OreProcessorScreenHandler1201(syncId, inv, machine, machine.properties(), "coke_kiln");
                }
            });
            return ActionResult.CONSUME;
        }
        return ActionResult.PASS;
    }
}
