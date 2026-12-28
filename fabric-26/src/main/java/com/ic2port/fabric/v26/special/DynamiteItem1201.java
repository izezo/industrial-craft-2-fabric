package com.ic2port.fabric.v26.special;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import net.minecraft.util.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** Dynamite throws a primed charge; the sticky variant attaches on block use. */
public final class DynamiteItem1201 extends Item {
    private final boolean sticky;
    public DynamiteItem1201(boolean sticky) { this(sticky, new Properties()); }
    public DynamiteItem1201(boolean sticky, Properties settings) { super(settings); this.sticky = sticky; }
    private static net.minecraft.world.InteractionResult throwCharge(Level world, Player player, InteractionHand hand,
            boolean sticky, boolean underwater) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.mayBuild()) return com.ic2port.fabric.v26.util.Res121.fail(stack);
        if (!world.isClientSide()) {
            Item item = stack.getItem();
            ExplosiveEntity1201 ent = ExplosiveBlock1201.spawn(world, player.getEyePosition().add(player.getViewVector(1).scale(.5)),
                    player.getViewVector(1).scale(.9), 2, 80, sticky, false, underwater);
            ent.setBlockKind(underwater ? ExplosiveEntity1201.KIND_FLUID_DYNAMITE : ExplosiveEntity1201.KIND_DYNAMITE);
            ent.setPlacer(player);
            if (!player.isCreative()) stack.shrink(1);
            player.getCooldowns().addCooldown(stack, 10);
        }
        return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
    }
    @Override public net.minecraft.world.InteractionResult use(Level world, Player player, InteractionHand hand) {
        return throwCharge(world, player, hand, sticky, false);
    }
    public static final class Placeable extends BlockItem {
        private final boolean underwater;
        public Placeable(Block block) {
            this(block, new Properties());
        }
        public Placeable(Block block, Properties settings) {
            super(block, settings);
            this.underwater = "fluid_dynamite".equals(BuiltInRegistries.BLOCK.getKey(block).getPath());
        }
        @Override public net.minecraft.world.InteractionResult use(Level world, Player player, InteractionHand hand) {
            return throwCharge(world, player, hand, false, underwater);
        }
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        if (!sticky) return InteractionResult.PASS;
        Level world = context.getLevel();
        Player player = context.getPlayer();
        var placePos = context.getClickedPos().relative(context.getClickedFace());
        if (player != null && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, placePos)) {
            return InteractionResult.FAIL;
        }
        if (player != null && player.getCooldowns().isOnCooldown(context.getItemInHand())) {
            return InteractionResult.PASS;
        }
        if (!world.isClientSide()) {
            Vec3 point = context.getClickLocation().add(Vec3.atLowerCornerOf(context.getClickedFace().getUnitVec3i()).scale(.1));
            ExplosiveEntity1201 ent = ExplosiveBlock1201.spawn(world, point, Vec3.ZERO, 2, 80, true, true, false);
            ent.setBlockKind(ExplosiveEntity1201.KIND_DYNAMITE);
            if (player != null) {
                ent.setPlacer(player);
                if (!player.isCreative()) context.getItemInHand().shrink(1);
                player.getCooldowns().addCooldown(context.getItemInHand(), 10);
            } else {
                context.getItemInHand().shrink(1);
            }
        }
        return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
    }
}
