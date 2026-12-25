package com.ic2port.fabric.v26.crop;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.recipe.TagRecipeResolver1201;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * IC2 Booze Barrel block: brews water + wheat + hops into beer/ale and sugar cane into rum.
 */
public final class BarrelBlock1201 extends ModelBlockWithEntity1201 {
    public BarrelBlock1201(Properties settings) {
        super(settings);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BarrelBlockEntity1201(pos, state);
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, net.minecraft.core.Direction dir) { return comparatorOutput121(state, world, pos); }
    private int comparatorOutput121(BlockState state, Level world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof BarrelBlockEntity1201 barrel && !barrel.brewType().isEmpty()) {
            return Math.max(1, Math.min(15, barrel.ageTicks() * 15 / BarrelBlockEntity1201.MATURE_TICKS));
        }
        return 0;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() || type != ModBlocks1201.BARREL_ENTITY ? null :
                (w, p, s, entity) -> BarrelBlockEntity1201.tick(w, p, s, (BarrelBlockEntity1201) entity);
    }

    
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
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        if (!player.mayBuild() || !world.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if (!(world.getBlockEntity(pos) instanceof BarrelBlockEntity1201 barrel)) return InteractionResult.PASS;

        if (held.is(Items.WATER_BUCKET) && barrel.addWater(1000)) {
            if (!player.isCreative()) player.setItemInHand(hand, new ItemStack(Items.BUCKET));
            return InteractionResult.SUCCESS;
        }
        Item waterCell = ModItems1201.byId("water_cell");
        Item uniCell = ModItems1201.byId("universal_fluid_cell");
        boolean isUniWater = uniCell != null && held.is(uniCell)
                && TagRecipeResolver1201.isWater(FluidCellItem1201.fluid(held))
                && FluidCellItem1201.amountMb(held) > 0;
        boolean isFixedWater = waterCell != null && held.is(waterCell)
                && TagRecipeResolver1201.isWater(FluidCellItem1201.fluid(held));
        int cellWaterMb = isUniWater ? FluidCellItem1201.amountMb(held) : 1000;
        if ((isFixedWater || isUniWater) && barrel.addWater(cellWaterMb)) {
            if (!player.isCreative()) {
                held.shrink(1);
                Item retItem = isUniWater ? uniCell : ModItems1201.byId("empty_cell");
                if (retItem != null) com.ic2port.fabric.v26.util.World121.giveBack(player, new ItemStack(retItem));
            }
            return InteractionResult.SUCCESS;
        }
        if (held.is(Items.WHEAT) && barrel.addWheat()) {
            if (!player.isCreative()) held.shrink(1);
            return InteractionResult.SUCCESS;
        }
        if (held.is(ModItems1201.byId("hops")) && barrel.addHops()) {
            if (!player.isCreative()) held.shrink(1);
            return InteractionResult.SUCCESS;
        }
        if (held.is(Items.SUGAR_CANE) && barrel.addSugarCane()) {
            if (!player.isCreative()) held.shrink(1);
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown() && held.isEmpty() && barrel.isSpigotInstalled()) {
            Item treetap = ModItems1201.byId("treetap");
            if (treetap != null) {
                ItemStack tapDrop = new ItemStack(treetap);
                if (barrel.spigotDamage() > 0 && tapDrop.isDamageableItem()) {
                    tapDrop.setDamageValue(Math.min(tapDrop.getMaxDamage() - 1, barrel.spigotDamage()));
                }
                com.ic2port.fabric.v26.util.World121.giveBack(player, tapDrop);
            }
            barrel.setSpigotInstalled(false, 0);
            player.sendOverlayMessage(Component.translatable("message.ic2port.barrel_spigot_removed"));
            return InteractionResult.SUCCESS;
        }
        Item mugEmpty = ModItems1201.byId("mug_empty");
        boolean holdingMug = mugEmpty != null && held.is(mugEmpty);
        boolean holdingTap = held.is(ModItems1201.byId("treetap"));
        if (holdingTap && !barrel.isSpigotInstalled()) {
            barrel.setSpigotInstalled(true, held.getDamageValue());
            if (!player.isCreative()) held.shrink(1);
            player.sendOverlayMessage(Component.translatable("message.ic2port.barrel_spigot_installed"));
            return InteractionResult.SUCCESS;
        }
        if (holdingMug) {
            if (!barrel.isSpigotInstalled()) {
                player.sendOverlayMessage(Component.translatable("message.ic2port.barrel_needs_spigot"));
                return InteractionResult.FAIL;
            }
            ItemStack tapped = barrel.tapMug();
            if (!tapped.isEmpty()) {
                if (!player.isCreative()) {
                    held.shrink(1);
                }
                com.ic2port.fabric.v26.util.World121.giveBack(player, tapped);
                return InteractionResult.SUCCESS;
            }
        }
        Component brewLabel;
        if (barrel.brewType().isEmpty()) {
            brewLabel = Component.translatable("message.ic2port.barrel_idle");
        } else {
            Item booze = ModItems1201.byId(barrel.resolveBoozeItemId());
            brewLabel = booze != null ? booze.getName(new ItemStack(booze)) : Component.translatable("message.ic2port.barrel_idle");
        }
        player.sendOverlayMessage(Component.translatable("message.ic2port.barrel_status",
                brewLabel, barrel.waterMb(), barrel.ageTicks(), BarrelBlockEntity1201.MATURE_TICKS, barrel.servings()));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    public static void dropBarrelOnBreak(Level world, BlockPos pos, BarrelBlockEntity1201 barrel) {
        if (!barrel.isTapped() && barrel.wheatCount() > 0) {
            Containers.dropItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    new ItemStack(Items.WHEAT, barrel.wheatCount()));
        }
        Item hops = ModItems1201.byId("hops");
        if (!barrel.isTapped() && hops != null && barrel.hopsCount() > 0) {
            Containers.dropItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    new ItemStack(hops, barrel.hopsCount()));
        }
        if (barrel.sugarCaneCount() > 0) {
            Containers.dropItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    new ItemStack(Items.SUGAR_CANE, barrel.sugarCaneCount()));
        }
        if (barrel.isSpigotInstalled()) {
            Item treetap = ModItems1201.byId("treetap");
            if (treetap != null) {
                ItemStack tapDrop = new ItemStack(treetap);
                if (barrel.spigotDamage() > 0 && tapDrop.isDamageableItem()) {
                    tapDrop.setDamageValue(Math.min(tapDrop.getMaxDamage() - 1, barrel.spigotDamage()));
                }
                Containers.dropItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, tapDrop);
            }
        }
    }
}
