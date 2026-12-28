package com.ic2port.fabric.v26.machine;

import com.ic2port.fabric.v26.ModBlocks1201;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;

/** A fuel furnace with its own registered entity; uses vanilla smelting recipes. */
public final class IronFurnaceBlock1201 extends AbstractFurnaceBlock {
    //? if <26.3 {
    public static final com.mojang.serialization.MapCodec<IronFurnaceBlock1201> CODEC = simpleCodec(IronFurnaceBlock1201::new);
    //? }
    public IronFurnaceBlock1201(Properties settings) { super(settings); }
    //? if <26.3 {
    @Override protected com.mojang.serialization.MapCodec<? extends AbstractFurnaceBlock> codec() { return CODEC; }
    //? }
    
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
        ItemStack held = player.getItemInHand(hand);
        if (UtilityToolItem1201.isBlockBypassTool(held)) return InteractionResult.PASS;
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            if (world.isClientSide()) return InteractionResult.SUCCESS;
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if (!world.isClientSide() && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        return super.useWithoutItem(state, world, pos, player, hit);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new IronFurnaceBlockEntity1201(pos, state); }
    @Override protected void openContainer(Level world, BlockPos pos, Player player) {
        if (world.getBlockEntity(pos) instanceof IronFurnaceBlockEntity1201 furnace) player.openMenu(furnace);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModBlocks1201.IRON_FURNACE_ENTITY, IronFurnaceBlockEntity1201::tick);
    }
    @Override public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        double d = pos.getX() + 0.5;
        double e = pos.getY();
        double f = pos.getZ() + 0.5;
        if (random.nextDouble() < 0.08) {
            world.playLocalSound(d, e, f, SoundEvents.FURNACE_FIRE_CRACKLE,
                    SoundSource.BLOCKS, 0.2f, 1.0f, false);
        }
        Direction dir = state.getValue(FACING);
        Direction.Axis axis = dir.getAxis();
        double h = random.nextDouble() * 0.6 - 0.3;
        double i = axis == Direction.Axis.X ? dir.getStepX() * 0.52 : h;
        double j = random.nextDouble() * 6.0 / 16.0;
        double k = axis == Direction.Axis.Z ? dir.getStepZ() * 0.52 : h;
        world.addParticle(ParticleTypes.SMOKE, d + i, e + j, f + k, 0.0, 0.0, 0.0);
        world.addParticle(ParticleTypes.FLAME, d + i, e + j, f + k, 0.0, 0.0, 0.0);
    }
}
