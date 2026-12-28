package com.ic2port.fabric.v121.machine;

import com.ic2port.fabric.v121.ModBlocks1201;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

/** A fuel furnace with its own registered entity; uses vanilla smelting recipes. */
public final class IronFurnaceBlock1201 extends AbstractFurnaceBlock {
    public static final com.mojang.serialization.MapCodec<IronFurnaceBlock1201> CODEC = createCodec(IronFurnaceBlock1201::new);
    public IronFurnaceBlock1201(Settings settings) { super(settings); }
    @Override protected com.mojang.serialization.MapCodec<? extends AbstractFurnaceBlock> getCodec() { return CODEC; }
    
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
        ItemStack held = player.getStackInHand(hand);
        if (UtilityToolItem1201.isBlockBypassTool(held)) return ActionResult.PASS;
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            if (world.isClient) return ActionResult.SUCCESS;
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
            return ActionResult.FAIL;
        }
        return super.onUse(state, world, pos, player, hit);
    }
    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) { return new IronFurnaceBlockEntity1201(pos, state); }
    @Override protected void openScreen(World world, BlockPos pos, PlayerEntity player) {
        if (world.getBlockEntity(pos) instanceof IronFurnaceBlockEntity1201 furnace) player.openHandledScreen(furnace);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? null : validateTicker(type, ModBlocks1201.IRON_FURNACE_ENTITY, IronFurnaceBlockEntity1201::tick);
    }
    @Override public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!state.get(LIT)) return;
        double d = pos.getX() + 0.5;
        double e = pos.getY();
        double f = pos.getZ() + 0.5;
        if (random.nextDouble() < 0.08) {
            //? if <1.21.5 {
            world.playSound(d, e, f, SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE,
                    SoundCategory.BLOCKS, 0.2f, 1.0f, false);
            //? } else {
            /*world.playSoundClient(d, e, f, SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE,
                    SoundCategory.BLOCKS, 0.2f, 1.0f, false);*/
            //? }
        }
        Direction dir = state.get(FACING);
        Direction.Axis axis = dir.getAxis();
        double h = random.nextDouble() * 0.6 - 0.3;
        double i = axis == Direction.Axis.X ? dir.getOffsetX() * 0.52 : h;
        double j = random.nextDouble() * 6.0 / 16.0;
        double k = axis == Direction.Axis.Z ? dir.getOffsetZ() * 0.52 : h;
        //? if <1.21.5 {
        world.addParticle(ParticleTypes.SMOKE, d + i, e + j, f + k, 0.0, 0.0, 0.0);
        world.addParticle(ParticleTypes.FLAME, d + i, e + j, f + k, 0.0, 0.0, 0.0);
        //? } else {
        /*world.addParticleClient(ParticleTypes.SMOKE, d + i, e + j, f + k, 0.0, 0.0, 0.0);
        world.addParticleClient(ParticleTypes.FLAME, d + i, e + j, f + k, 0.0, 0.0, 0.0);*/
        //? }
    }
}
