package com.ic2port.fabric.v114.item;

import com.ic2port.fabric.v114.Ic2PortFabric1201;
import com.ic2port.fabric.v114.ModItems1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.PillarBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import com.ic2port.fabric.v114.Ic2Advancements1201;
import com.ic2port.fabric.v114.ModSounds1201;
import com.ic2port.fabric.v114.world.RubberLogBlock1201;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** A renewable survival source of resin; electric taps share battery charging. */
public final class TreetapItem1201 extends ChargeableItem1201 {
    private final boolean electric;
    public TreetapItem1201(boolean electric) {
        super(electric ? new Item.Settings().maxCount(1) : new Item.Settings().maxDamage(16), electric ? 10_000 : 0);
        this.electric = electric;
    }
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, user.getStackInHand(hand));
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        if (player == null) return ActionResult.FAIL;
        BlockState state = world.getBlockState(pos);
        if (context.getSide().getAxis().isVertical()) return ActionResult.PASS;
        boolean isWet = com.ic2port.fabric.v114.util.Misc116.isOf(state, Reg119.BLOCK.get(new Identifier("ic2port:rubber_log_wet")));
        boolean isDry = com.ic2port.fabric.v114.util.Misc116.isOf(state, Reg119.BLOCK.get(new Identifier("ic2port:rubber_log_dry")));
        if (!isWet && !isDry) return ActionResult.PASS;
        if (state.contains(RubberLogBlock1201.FACING)
                && context.getSide() != state.get(RubberLogBlock1201.FACING)) {
            return ActionResult.PASS;
        }
        if (!Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
            return ActionResult.FAIL;
        }
        ItemStack stack = context.getStack();
        if (electric && !player.isCreative() && charge(stack) < 50) return ActionResult.FAIL;
        if (!context.getWorld().isClient) {
            net.minecraft.util.math.Direction dirFacing = state.contains(RubberLogBlock1201.FACING)
                    ? state.get(RubberLogBlock1201.FACING)
                    : context.getSide();
            if (isWet) {
                Block dry = Reg119.BLOCK.get(new Identifier("ic2port:rubber_log_dry"));
                context.getWorld().setBlockState(context.getBlockPos(), dry.getDefaultState()
                        .with(PillarBlock.AXIS, state.get(PillarBlock.AXIS))
                        .with(RubberLogBlock1201.FACING, dirFacing), 3);
                com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, new ItemStack(ModItems1201.byId("resin"), 1 + context.getWorld().random.nextInt(3)));
                if (player instanceof ServerPlayerEntity) { ServerPlayerEntity sp = (ServerPlayerEntity) (player); 
                    Ic2Advancements1201.grant(sp, "acquire_resin");
                }
            } else if (context.getWorld().random.nextInt(5) == 0) {
                Block plain = Reg119.BLOCK.get(new Identifier("ic2port:rubber_log"));
                context.getWorld().setBlockState(context.getBlockPos(), plain.getDefaultState()
                        .with(PillarBlock.AXIS, state.get(PillarBlock.AXIS)), 3);
                com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, new ItemStack(ModItems1201.byId("resin"), 1));
                if (player instanceof ServerPlayerEntity) { ServerPlayerEntity sp = (ServerPlayerEntity) (player); 
                    Ic2Advancements1201.grant(sp, "acquire_resin");
                }
            }
            context.getWorld().playSound(null, context.getBlockPos(), ModSounds1201.TREETAP,
                    SoundCategory.BLOCKS, 0.7f, 1.0f);
            if (electric) {
                if (!player.isCreative()) extract(stack, 50);
            } else if (!player.isCreative()) stack.damage(1, player, p -> p.sendToolBreakStatus(context.getHand()));
        }
        return ActionResult.SUCCESS;
    }
    public boolean isItemBarVisible(ItemStack stack) { return electric || stack.isDamaged(); }
    public int getItemBarStep(ItemStack stack) {
        if (electric) return (int) (charge(stack) * 13 / capacity());
        int max = stack.getMaxDamage();
        return max <= 0 ? 0 : Math.round(13.0f - (float) stack.getDamage() * 13.0f / (float) max);
    }
    public int getItemBarColor(ItemStack stack) {
        if (electric) return 0x4AA3FF;
        float max = Math.max(1.0f, (float) stack.getMaxDamage());
        float frac = Math.max(0.0f, (max - stack.getDamage()) / max);
        return com.ic2port.fabric.v114.util.Misc116.hsvToRgb(frac / 3.0f, 1.0f, 1.0f);
    }
}
