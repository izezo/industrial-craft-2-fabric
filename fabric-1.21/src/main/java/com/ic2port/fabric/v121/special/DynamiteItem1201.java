package com.ic2port.fabric.v121.special;

import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;

/** Dynamite throws a primed charge; the sticky variant attaches on block use. */
public final class DynamiteItem1201 extends Item {
    private final boolean sticky;
    public DynamiteItem1201(boolean sticky) { this(sticky, new Settings()); }
    public DynamiteItem1201(boolean sticky, Settings settings) { super(settings); this.sticky = sticky; }
    private static TypedActionResult<ItemStack> throwCharge(World world, PlayerEntity player, Hand hand,
            boolean sticky, boolean underwater) {
        ItemStack stack = player.getStackInHand(hand);
        if (!player.canModifyBlocks()) return TypedActionResult.fail(stack);
        if (!world.isClient) {
            Item item = stack.getItem();
            ExplosiveEntity1201 ent = ExplosiveBlock1201.spawn(world, player.getEyePos().add(player.getRotationVec(1).multiply(.5)),
                    player.getRotationVec(1).multiply(.9), 2, 80, sticky, false, underwater);
            ent.setBlockKind(underwater ? ExplosiveEntity1201.KIND_FLUID_DYNAMITE : ExplosiveEntity1201.KIND_DYNAMITE);
            ent.setPlacer(player);
            if (!player.isCreative()) stack.decrement(1);
            //? if <1.21.2 {
            player.getItemCooldownManager().set(item, 10);
            //? } else {
            /*player.getItemCooldownManager().set(stack, 10);*/
            //? }
        }
        return TypedActionResult.success(stack, world.isClient);
    }
    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        return throwCharge(world, player, hand, sticky, false);
    }
    public static final class Placeable extends BlockItem {
        private final boolean underwater;
        public Placeable(Block block) {
            this(block, new Settings());
        }
        public Placeable(Block block, Settings settings) {
            super(block, settings);
            this.underwater = "fluid_dynamite".equals(Registries.BLOCK.getId(block).getPath());
        }
        @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
            return throwCharge(world, player, hand, false, underwater);
        }
    }
    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        if (!sticky) return ActionResult.PASS;
        World world = context.getWorld();
        PlayerEntity player = context.getPlayer();
        var placePos = context.getBlockPos().offset(context.getSide());
        if (player != null && !com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, placePos)) {
            return ActionResult.FAIL;
        }
        //? if <1.21.2 {
        if (player != null && player.getItemCooldownManager().isCoolingDown(this)) {
        //? } else {
        /*if (player != null && player.getItemCooldownManager().isCoolingDown(context.getStack())) {*/
        //? }
            return ActionResult.PASS;
        }
        if (!world.isClient) {
            Vec3d point = context.getHitPos().add(Vec3d.of(context.getSide().getVector()).multiply(.1));
            ExplosiveEntity1201 ent = ExplosiveBlock1201.spawn(world, point, Vec3d.ZERO, 2, 80, true, true, false);
            ent.setBlockKind(ExplosiveEntity1201.KIND_DYNAMITE);
            if (player != null) {
                ent.setPlacer(player);
                if (!player.isCreative()) context.getStack().decrement(1);
                //? if <1.21.2 {
                player.getItemCooldownManager().set(this, 10);
                //? } else {
                /*player.getItemCooldownManager().set(context.getStack(), 10);*/
                //? }
            } else {
                context.getStack().decrement(1);
            }
        }
        return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
    }
}
