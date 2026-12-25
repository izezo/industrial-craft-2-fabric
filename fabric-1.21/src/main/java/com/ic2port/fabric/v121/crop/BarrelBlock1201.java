package com.ic2port.fabric.v121.crop;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.fabric.v121.item.FluidCellItem1201;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import com.ic2port.fabric.v121.recipe.TagRecipeResolver1201;
import net.minecraft.util.ItemScatterer;

/**
 * IC2 Booze Barrel block: brews water + wheat + hops into beer/ale and sugar cane into rum.
 */
public final class BarrelBlock1201 extends ModelBlockWithEntity1201 {
    public BarrelBlock1201(Settings settings) {
        super(settings);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new BarrelBlockEntity1201(pos, state);
    }

    @Override public boolean hasComparatorOutput(BlockState state) { return true; }

    //? if <1.21.9 {
    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) { return comparatorOutput121(state, world, pos); }
    //? } else {
    /*@Override public int getComparatorOutput(BlockState state, World world, BlockPos pos, net.minecraft.util.math.Direction dir) { return comparatorOutput121(state, world, pos); }*/
    //? }
    private int comparatorOutput121(BlockState state, World world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof BarrelBlockEntity1201 barrel && !barrel.brewType().isEmpty()) {
            return Math.max(1, Math.min(15, barrel.ageTicks() * 15 / BarrelBlockEntity1201.MATURE_TICKS));
        }
        return 0;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient || type != ModBlocks1201.BARREL_ENTITY ? null :
                (w, p, s, entity) -> BarrelBlockEntity1201.tick(w, p, s, (BarrelBlockEntity1201) entity);
    }

    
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
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)) return ActionResult.FAIL;
        if (world.isClient) return ActionResult.SUCCESS;
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!(world.getBlockEntity(pos) instanceof BarrelBlockEntity1201 barrel)) return ActionResult.PASS;

        if (held.isOf(Items.WATER_BUCKET) && barrel.addWater(1000)) {
            if (!player.isCreative()) player.setStackInHand(hand, new ItemStack(Items.BUCKET));
            return ActionResult.SUCCESS;
        }
        Item waterCell = ModItems1201.byId("water_cell");
        Item uniCell = ModItems1201.byId("universal_fluid_cell");
        boolean isUniWater = uniCell != null && held.isOf(uniCell)
                && TagRecipeResolver1201.isWater(FluidCellItem1201.fluid(held))
                && FluidCellItem1201.amountMb(held) > 0;
        boolean isFixedWater = waterCell != null && held.isOf(waterCell)
                && TagRecipeResolver1201.isWater(FluidCellItem1201.fluid(held));
        int cellWaterMb = isUniWater ? FluidCellItem1201.amountMb(held) : 1000;
        if ((isFixedWater || isUniWater) && barrel.addWater(cellWaterMb)) {
            if (!player.isCreative()) {
                held.decrement(1);
                Item retItem = isUniWater ? uniCell : ModItems1201.byId("empty_cell");
                if (retItem != null) player.getInventory().offerOrDrop(new ItemStack(retItem));
            }
            return ActionResult.SUCCESS;
        }
        if (held.isOf(Items.WHEAT) && barrel.addWheat()) {
            if (!player.isCreative()) held.decrement(1);
            return ActionResult.SUCCESS;
        }
        if (held.isOf(ModItems1201.byId("hops")) && barrel.addHops()) {
            if (!player.isCreative()) held.decrement(1);
            return ActionResult.SUCCESS;
        }
        if (held.isOf(Items.SUGAR_CANE) && barrel.addSugarCane()) {
            if (!player.isCreative()) held.decrement(1);
            return ActionResult.SUCCESS;
        }
        if (player.isSneaking() && held.isEmpty() && barrel.isSpigotInstalled()) {
            Item treetap = ModItems1201.byId("treetap");
            if (treetap != null) {
                ItemStack tapDrop = new ItemStack(treetap);
                if (barrel.spigotDamage() > 0 && tapDrop.isDamageable()) {
                    tapDrop.setDamage(Math.min(tapDrop.getMaxDamage() - 1, barrel.spigotDamage()));
                }
                player.getInventory().offerOrDrop(tapDrop);
            }
            barrel.setSpigotInstalled(false, 0);
            player.sendMessage(Text.translatable("message.ic2port.barrel_spigot_removed"), true);
            return ActionResult.SUCCESS;
        }
        Item mugEmpty = ModItems1201.byId("mug_empty");
        boolean holdingMug = mugEmpty != null && held.isOf(mugEmpty);
        boolean holdingTap = held.isOf(ModItems1201.byId("treetap"));
        if (holdingTap && !barrel.isSpigotInstalled()) {
            barrel.setSpigotInstalled(true, held.getDamage());
            if (!player.isCreative()) held.decrement(1);
            player.sendMessage(Text.translatable("message.ic2port.barrel_spigot_installed"), true);
            return ActionResult.SUCCESS;
        }
        if (holdingMug) {
            if (!barrel.isSpigotInstalled()) {
                player.sendMessage(Text.translatable("message.ic2port.barrel_needs_spigot"), true);
                return ActionResult.FAIL;
            }
            ItemStack tapped = barrel.tapMug();
            if (!tapped.isEmpty()) {
                if (!player.isCreative()) {
                    held.decrement(1);
                }
                player.getInventory().offerOrDrop(tapped);
                return ActionResult.SUCCESS;
            }
        }
        Text brewLabel;
        if (barrel.brewType().isEmpty()) {
            brewLabel = Text.translatable("message.ic2port.barrel_idle");
        } else {
            Item booze = ModItems1201.byId(barrel.resolveBoozeItemId());
            brewLabel = booze != null ? booze.getName() : Text.translatable("message.ic2port.barrel_idle");
        }
        player.sendMessage(Text.translatable("message.ic2port.barrel_status",
                brewLabel, barrel.waterMb(), barrel.ageTicks(), BarrelBlockEntity1201.MATURE_TICKS, barrel.servings()), true);
        return ActionResult.SUCCESS;
    }

    //? if <1.21.5 {
    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && !world.isClient
                && world.getBlockEntity(pos) instanceof BarrelBlockEntity1201 barrel) {
            dropBarrelOnBreak(world, pos, barrel);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
    //? } else {
    /*@Override
    public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        super.onStateReplaced(state, world, pos, moved);
    }*/
    //? }

    public static void dropBarrelOnBreak(World world, BlockPos pos, BarrelBlockEntity1201 barrel) {
        if (!barrel.isTapped() && barrel.wheatCount() > 0) {
            ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    new ItemStack(Items.WHEAT, barrel.wheatCount()));
        }
        Item hops = ModItems1201.byId("hops");
        if (!barrel.isTapped() && hops != null && barrel.hopsCount() > 0) {
            ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    new ItemStack(hops, barrel.hopsCount()));
        }
        if (barrel.sugarCaneCount() > 0) {
            ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    new ItemStack(Items.SUGAR_CANE, barrel.sugarCaneCount()));
        }
        if (barrel.isSpigotInstalled()) {
            Item treetap = ModItems1201.byId("treetap");
            if (treetap != null) {
                ItemStack tapDrop = new ItemStack(treetap);
                if (barrel.spigotDamage() > 0 && tapDrop.isDamageable()) {
                    tapDrop.setDamage(Math.min(tapDrop.getMaxDamage() - 1, barrel.spigotDamage()));
                }
                ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, tapDrop);
            }
        }
    }
}
