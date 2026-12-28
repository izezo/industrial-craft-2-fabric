package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.Ic2Advancements1201;
import com.ic2port.fabric.v26.ModSounds1201;
import com.ic2port.fabric.v26.world.RubberLogBlock1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A renewable survival source of resin; electric taps share battery charging. */
public final class TreetapItem1201 extends ChargeableItem1201 {
    private final boolean electric;
    public TreetapItem1201(boolean electric) {
        this(electric, electric ? new Item.Properties().stacksTo(1) : new Item.Properties().durability(16));
    }
    public TreetapItem1201(boolean electric, Item.Properties settings) {
        super(settings, electric ? 10_000 : 0);
        this.electric = electric;
    }
    @Override
    public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        return com.ic2port.fabric.v26.util.Res121.pass(user.getItemInHand(hand));
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        BlockState state = world.getBlockState(pos);
        if (context.getClickedFace().getAxis().isVertical()) return InteractionResult.PASS;
        boolean isWet = state.is(BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:rubber_log_wet")));
        boolean isDry = state.is(BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:rubber_log_dry")));
        if (!isWet && !isDry) return InteractionResult.PASS;
        if (state.hasProperty(RubberLogBlock1201.FACING)
                && context.getClickedFace() != state.getValue(RubberLogBlock1201.FACING)) {
            return InteractionResult.PASS;
        }
        if (!Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClientSide() ? null : world.getBlockEntity(pos))) {
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        if (electric && !player.isCreative() && charge(stack) < 50) return InteractionResult.FAIL;
        if (!context.getLevel().isClientSide()) {
            var dirFacing = state.hasProperty(RubberLogBlock1201.FACING)
                    ? state.getValue(RubberLogBlock1201.FACING)
                    : context.getClickedFace();
            if (isWet) {
                Block dry = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:rubber_log_dry"));
                context.getLevel().setBlock(context.getClickedPos(), dry.defaultBlockState()
                        .setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS))
                        .setValue(RubberLogBlock1201.FACING, dirFacing), Block.UPDATE_ALL);
                com.ic2port.fabric.v26.util.World121.giveBack(player, new ItemStack(ModItems1201.byId("resin"), 1 + context.getLevel().getRandom().nextInt(3)));
                if (player instanceof ServerPlayer sp) {
                    Ic2Advancements1201.grant(sp, "acquire_resin");
                }
            } else if (context.getLevel().getRandom().nextInt(5) == 0) {
                Block plain = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:rubber_log"));
                context.getLevel().setBlock(context.getClickedPos(), plain.defaultBlockState()
                        .setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)), Block.UPDATE_ALL);
                com.ic2port.fabric.v26.util.World121.giveBack(player, new ItemStack(ModItems1201.byId("resin"), 1));
                if (player instanceof ServerPlayer sp) {
                    Ic2Advancements1201.grant(sp, "acquire_resin");
                }
            }
            context.getLevel().playSound(null, context.getClickedPos(), ModSounds1201.TREETAP,
                    SoundSource.BLOCKS, 0.7f, 1.0f);
            if (electric) {
                if (!player.isCreative()) extract(stack, 50);
            } else if (!player.isCreative()) stack.hurtAndBreak(1, player, com.ic2port.fabric.v26.util.World121.slotForHand(context.getHand()));
        }
        return com.ic2port.fabric.v26.util.Use121.success(context.getLevel().isClientSide());
    }
    @Override public boolean isBarVisible(ItemStack stack) { return electric || stack.isDamaged(); }
    @Override public int getBarWidth(ItemStack stack) {
        if (electric) return (int) (charge(stack) * 13 / capacity());
        int max = stack.getMaxDamage();
        return max <= 0 ? 0 : Math.round(13.0f - (float) stack.getDamageValue() * 13.0f / (float) max);
    }
    @Override public int getBarColor(ItemStack stack) {
        if (electric) return 0x4AA3FF;
        float max = Math.max(1.0f, (float) stack.getMaxDamage());
        float frac = Math.max(0.0f, (max - stack.getDamageValue()) / max);
        return Mth.hsvToRgb(frac / 3.0f, 1.0f, 1.0f);
    }
}
