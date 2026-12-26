package com.ic2port.fabric.v116.crop;

import com.ic2port.fabric.v116.ModBlocks1201;
import com.ic2port.fabric.v116.ModItems1201;
import com.ic2port.fabric.v116.block.ModelBlockWithEntity1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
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
import com.ic2port.fabric.v116.item.FluidCellItem1201;
import com.ic2port.fabric.v116.item.UtilityToolItem1201;
import com.ic2port.fabric.v116.item.WrenchItem1201;
import com.ic2port.fabric.v116.recipe.TagRecipeResolver1201;
import net.minecraft.util.ItemScatterer;

/**
 * IC2 Booze Barrel block: brews water + wheat + hops into beer/ale and sugar cane into rum.
 */
public final class BarrelBlock1201 extends ModelBlockWithEntity1201 {
    public BarrelBlock1201(Settings settings) {
        super(settings);
    }

    @Override
    public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new BarrelBlockEntity1201();
    }

    @Override public boolean hasComparatorOutput(BlockState state) { return true; }

    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof BarrelBlockEntity1201 && !((BarrelBlockEntity1201) (world.getBlockEntity(pos))).brewType().isEmpty()) { BarrelBlockEntity1201 barrel = (BarrelBlockEntity1201) (world.getBlockEntity(pos)); 
            return Math.max(1, Math.min(15, barrel.ageTicks() * 15 / BarrelBlockEntity1201.MATURE_TICKS));
        }
        return 0;
    }


    @Override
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
        if (!(world.getBlockEntity(pos) instanceof BarrelBlockEntity1201)) return ActionResult.PASS; BarrelBlockEntity1201 barrel = (BarrelBlockEntity1201) (world.getBlockEntity(pos)); 

        if (com.ic2port.fabric.v116.util.Misc116.isOf(held, Items.WATER_BUCKET) && barrel.addWater(1000)) {
            if (!player.isCreative()) player.setStackInHand(hand, new ItemStack(Items.BUCKET));
            return ActionResult.SUCCESS;
        }
        Item waterCell = ModItems1201.byId("water_cell");
        Item uniCell = ModItems1201.byId("universal_fluid_cell");
        boolean isUniWater = uniCell != null && com.ic2port.fabric.v116.util.Misc116.isOf(held, uniCell)
                && TagRecipeResolver1201.isWater(FluidCellItem1201.fluid(held))
                && FluidCellItem1201.amountMb(held) > 0;
        boolean isFixedWater = waterCell != null && com.ic2port.fabric.v116.util.Misc116.isOf(held, waterCell)
                && TagRecipeResolver1201.isWater(FluidCellItem1201.fluid(held));
        int cellWaterMb = isUniWater ? FluidCellItem1201.amountMb(held) : 1000;
        if ((isFixedWater || isUniWater) && barrel.addWater(cellWaterMb)) {
            if (!player.isCreative()) {
                held.decrement(1);
                Item retItem = isUniWater ? uniCell : ModItems1201.byId("empty_cell");
                if (retItem != null) com.ic2port.fabric.v116.util.Misc116.offerOrDrop(player.inventory, new ItemStack(retItem));
            }
            return ActionResult.SUCCESS;
        }
        if (com.ic2port.fabric.v116.util.Misc116.isOf(held, Items.WHEAT) && barrel.addWheat()) {
            if (!player.isCreative()) held.decrement(1);
            return ActionResult.SUCCESS;
        }
        if (com.ic2port.fabric.v116.util.Misc116.isOf(held, ModItems1201.byId("hops")) && barrel.addHops()) {
            if (!player.isCreative()) held.decrement(1);
            return ActionResult.SUCCESS;
        }
        if (com.ic2port.fabric.v116.util.Misc116.isOf(held, Items.SUGAR_CANE) && barrel.addSugarCane()) {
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
                player.inventory.offerOrDrop(world, tapDrop);
            }
            barrel.setSpigotInstalled(false, 0);
            player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.barrel_spigot_removed"), true);
            return ActionResult.SUCCESS;
        }
        Item mugEmpty = ModItems1201.byId("mug_empty");
        boolean holdingMug = mugEmpty != null && com.ic2port.fabric.v116.util.Misc116.isOf(held, mugEmpty);
        boolean holdingTap = com.ic2port.fabric.v116.util.Misc116.isOf(held, ModItems1201.byId("treetap"));
        if (holdingTap && !barrel.isSpigotInstalled()) {
            barrel.setSpigotInstalled(true, held.getDamage());
            if (!player.isCreative()) held.decrement(1);
            player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.barrel_spigot_installed"), true);
            return ActionResult.SUCCESS;
        }
        if (holdingMug) {
            if (!barrel.isSpigotInstalled()) {
                player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.barrel_needs_spigot"), true);
                return ActionResult.FAIL;
            }
            ItemStack tapped = barrel.tapMug();
            if (!tapped.isEmpty()) {
                if (!player.isCreative()) {
                    held.decrement(1);
                }
                player.inventory.offerOrDrop(world, tapped);
                return ActionResult.SUCCESS;
            }
        }
        Text brewLabel;
        if (barrel.brewType().isEmpty()) {
            brewLabel = com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.barrel_idle");
        } else {
            Item booze = ModItems1201.byId(barrel.resolveBoozeItemId());
            brewLabel = booze != null ? com.ic2port.fabric.v116.util.Misc116.nameOf(booze) : com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.barrel_idle");
        }
        player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.barrel_status",
                brewLabel, barrel.waterMb(), barrel.ageTicks(), BarrelBlockEntity1201.MATURE_TICKS, barrel.servings()), true);
        return ActionResult.SUCCESS;
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!com.ic2port.fabric.v116.util.Misc116.isOf(state, newState.getBlock()) && !world.isClient
                && world.getBlockEntity(pos) instanceof BarrelBlockEntity1201) { BarrelBlockEntity1201 barrel = (BarrelBlockEntity1201) (world.getBlockEntity(pos)); 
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
        super.onStateReplaced(state, world, pos, newState, moved);
    }
}
