package com.ic2port.fabric.v26.machine;

import com.ic2port.fabric.v26.screen.OreProcessorScreenHandler1201;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;

/** Access hatch for the 3x3x3 Coke Kiln multiblock; opening it delegates to the nearby Coke Kiln controller GUI. */
public final class CokeKilnHatchBlock1201 extends Block {
    public CokeKilnHatchBlock1201(Properties settings) {
        super(settings);
    }

    public static ProcessingMachineBlockEntity1201 findController(Level world, BlockPos pos) {
        if (world == null || pos == null) return null;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos p = pos.offset(dx, dy, dz);
                    if (!world.hasChunkAt(p)) continue;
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
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) return findController(world, pos) != null ? InteractionResult.SUCCESS : InteractionResult.PASS;
        Block controller = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:coke_kiln"));
        ProcessingMachineBlockEntity1201 machine = findController(world, pos);
        if (machine != null) {
            if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))
                    || !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, machine.getBlockPos(), world.getBlockState(machine.getBlockPos()), machine)) return InteractionResult.FAIL;
            player.openMenu(new ExtendedMenuProvider<String>() {
                @Override public String getScreenOpeningData(ServerPlayer sp) {
                    return "coke_kiln";
                }
                @Override public net.minecraft.network.chat.Component getDisplayName() { return controller.getName(); }
                @Override public AbstractContainerMenu createMenu(int syncId, net.minecraft.world.entity.player.Inventory inv, Player ignored) {
                    return new OreProcessorScreenHandler1201(syncId, inv, machine, machine.properties(), "coke_kiln");
                }
            });
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }
}
