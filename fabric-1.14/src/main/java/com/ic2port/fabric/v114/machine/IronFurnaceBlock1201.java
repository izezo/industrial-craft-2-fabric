package com.ic2port.fabric.v114.machine;

import com.ic2port.fabric.v114.ModBlocks1201;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Direction;
/*mc-rng*/import java.util.Random;

/** A fuel furnace with its own registered entity; uses vanilla smelting recipes. */
public final class IronFurnaceBlock1201 extends AbstractFurnaceBlock {
    public IronFurnaceBlock1201(Settings settings) { super(settings); }
    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {

        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;

    }

    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (UtilityToolItem1201.isBlockBypassTool(held)) return ActionResult.PASS;
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            if (world.isClient) return ActionResult.SUCCESS;
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
            return ActionResult.FAIL;
        }
        return super.activate(state, world, pos, player, hand, hit) ? ActionResult.SUCCESS : ActionResult.PASS;
    }
    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) { return new IronFurnaceBlockEntity1201(); }
    @Override protected void openContainer(World world, BlockPos pos, PlayerEntity player) {
        if (world.getBlockEntity(pos) instanceof IronFurnaceBlockEntity1201) { IronFurnaceBlockEntity1201 furnace = (IronFurnaceBlockEntity1201) (world.getBlockEntity(pos)); player.openContainer(furnace); }
    }

    @Override public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!state.get(LIT)) return;
        double d = pos.getX() + 0.5;
        double e = pos.getY();
        double f = pos.getZ() + 0.5;
        if (random.nextDouble() < 0.08) {
            world.playSound(d, e, f, SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE,
                    SoundCategory.BLOCKS, 0.2f, 1.0f, false);
        }
        Direction dir = state.get(FACING);
        Direction.Axis axis = dir.getAxis();
        double h = random.nextDouble() * 0.6 - 0.3;
        double i = axis == Direction.Axis.X ? dir.getOffsetX() * 0.52 : h;
        double j = random.nextDouble() * 6.0 / 16.0;
        double k = axis == Direction.Axis.Z ? dir.getOffsetZ() * 0.52 : h;
        world.addParticle(ParticleTypes.SMOKE, d + i, e + j, f + k, 0.0, 0.0, 0.0);
        world.addParticle(ParticleTypes.FLAME, d + i, e + j, f + k, 0.0, 0.0, 0.0);
    }
}
