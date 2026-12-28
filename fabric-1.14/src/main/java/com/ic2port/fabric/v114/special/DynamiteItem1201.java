package com.ic2port.fabric.v114.special;

import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.ic2port.fabric.v114.util.Reg119;

/** Dynamite throws a primed charge; the sticky variant attaches on block use. */
public final class DynamiteItem1201 extends Item {
    private final boolean sticky;
    public DynamiteItem1201(boolean sticky) { super(new Settings()); this.sticky = sticky; }
    private static TypedActionResult<ItemStack> throwCharge(World world, PlayerEntity player, Hand hand,
            boolean sticky, boolean underwater) {
        ItemStack stack = player.getStackInHand(hand);
        if (!player.canModifyWorld()) return new TypedActionResult<>(net.minecraft.util.ActionResult.FAIL, stack);
        if (!world.isClient) {
            Item item = stack.getItem();
            ExplosiveEntity1201 ent = ExplosiveBlock1201.spawn(world, new net.minecraft.util.math.Vec3d(player.x, (player.y + player.getStandingEyeHeight()), player.z).add(player.getRotationVec(1).multiply(.5)),
                    player.getRotationVec(1).multiply(.9), 2, 80, sticky, false, underwater);
            ent.setBlockKind(underwater ? ExplosiveEntity1201.KIND_FLUID_DYNAMITE : ExplosiveEntity1201.KIND_DYNAMITE);
            ent.setPlacer(player);
            if (!player.isCreative()) stack.decrement(1);
            player.getItemCooldownManager().set(item, 10);
        }
        return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
    }
    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        return throwCharge(world, player, hand, sticky, false);
    }
    public static final class Placeable extends BlockItem {
        private final boolean underwater;
        public Placeable(Block block) {
            super(block, new Settings());
            this.underwater = "fluid_dynamite".equals(Reg119.BLOCK.getId(block).getPath());
        }
        @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
            return throwCharge(world, player, hand, false, underwater);
        }
    }
    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        if (!sticky) return ActionResult.PASS;
        World world = context.getWorld();
        PlayerEntity player = context.getPlayer();
        net.minecraft.util.math.BlockPos placePos = context.getBlockPos().offset(context.getSide());
        if (player != null && !com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, placePos)) {
            return ActionResult.FAIL;
        }
        if (player != null && player.getItemCooldownManager().isCoolingDown(this)) {
            return ActionResult.PASS;
        }
        if (!world.isClient) {
            Vec3d point = context.getHitPos().add(new Vec3d(context.getSide().getOffsetX(), context.getSide().getOffsetY(), context.getSide().getOffsetZ()).multiply(.1));
            ExplosiveEntity1201 ent = ExplosiveBlock1201.spawn(world, point, Vec3d.ZERO, 2, 80, true, true, false);
            ent.setBlockKind(ExplosiveEntity1201.KIND_DYNAMITE);
            if (player != null) {
                ent.setPlacer(player);
                if (!player.isCreative()) context.getStack().decrement(1);
                player.getItemCooldownManager().set(this, 10);
            } else {
                context.getStack().decrement(1);
            }
        }
        return ActionResult.SUCCESS;
    }
}
