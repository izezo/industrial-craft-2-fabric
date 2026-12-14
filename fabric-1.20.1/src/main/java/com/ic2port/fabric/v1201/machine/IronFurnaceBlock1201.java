package com.ic2port.fabric.v1201.machine;

import com.ic2port.fabric.v1201.ModBlocks1201;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A fuel furnace with its own registered entity; uses vanilla smelting recipes. */
public final class IronFurnaceBlock1201 extends AbstractFurnaceBlock {
    public IronFurnaceBlock1201(Settings settings) { super(settings); }
    @Override public net.minecraft.util.ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, net.minecraft.util.Hand hand, net.minecraft.util.hit.BlockHitResult hit) {
        net.minecraft.item.ItemStack held = player.getStackInHand(hand);
        if (com.ic2port.fabric.v1201.item.UtilityToolItem1201.isBlockBypassTool(held)) return net.minecraft.util.ActionResult.PASS;
        if (!held.isEmpty() && held.getItem() instanceof com.ic2port.fabric.v1201.item.WrenchItem1201) {
            if (world.isClient) return net.minecraft.util.ActionResult.SUCCESS;
            return com.ic2port.fabric.v1201.item.WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        return super.onUse(state, world, pos, player, hand, hit);
    }
    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) { return new IronFurnaceBlockEntity1201(pos, state); }
    @Override protected void openScreen(World world, BlockPos pos, PlayerEntity player) {
        if (world.getBlockEntity(pos) instanceof IronFurnaceBlockEntity1201 furnace) player.openHandledScreen(furnace);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? null : checkType(type, ModBlocks1201.IRON_FURNACE_ENTITY, IronFurnaceBlockEntity1201::tick);
    }
    @Override public void randomDisplayTick(BlockState state, World world, BlockPos pos, net.minecraft.util.math.random.Random random) {
        if (!state.get(LIT)) return;
        double d = pos.getX() + 0.5;
        double e = pos.getY();
        double f = pos.getZ() + 0.5;
        if (random.nextDouble() < 0.1) {
            world.playSound(d, e, f, net.minecraft.sound.SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE,
                    net.minecraft.sound.SoundCategory.BLOCKS, 1.0f, 1.0f, false);
        }
        net.minecraft.util.math.Direction dir = state.get(FACING);
        net.minecraft.util.math.Direction.Axis axis = dir.getAxis();
        double h = random.nextDouble() * 0.6 - 0.3;
        double i = axis == net.minecraft.util.math.Direction.Axis.X ? dir.getOffsetX() * 0.52 : h;
        double j = random.nextDouble() * 6.0 / 16.0;
        double k = axis == net.minecraft.util.math.Direction.Axis.Z ? dir.getOffsetZ() * 0.52 : h;
        world.addParticle(net.minecraft.particle.ParticleTypes.SMOKE, d + i, e + j, f + k, 0.0, 0.0, 0.0);
        world.addParticle(net.minecraft.particle.ParticleTypes.FLAME, d + i, e + j, f + k, 0.0, 0.0, 0.0);
    }
}
