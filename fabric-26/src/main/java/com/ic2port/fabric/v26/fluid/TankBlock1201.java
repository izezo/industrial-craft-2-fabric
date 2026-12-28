package com.ic2port.fabric.v26.fluid;

import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import java.util.List;

/** Container interaction works with buckets and other Fabric fluid containers. */
public final class TankBlock1201 extends ModelBlockWithEntity1201 {
    private final long buckets;

    public TankBlock1201(Properties settings, long buckets) {
        super(settings);
        this.buckets = buckets;
    }

    public long buckets() { return buckets; }

    @Override public void setPlacedBy(Level world, BlockPos pos, BlockState state,
            LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!world.isClientSide() && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("tank")
                && world.getBlockEntity(pos) instanceof TankBlockEntity1201 entity) {
            com.ic2port.fabric.v26.util.View121.readTank(entity.tank, com.ic2port.fabric.v26.util.Nbt121.getCompound(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "tank"), world.registryAccess());
            entity.tank.amount = Math.max(0, Math.min(entity.capacity(), entity.tank.amount));
            if (entity.tank.amount == 0 || entity.tank.variant.isBlank()) {
                entity.tank.amount = 0;
                entity.tank.variant = FluidVariant.blank();
            }
            entity.setChanged();
            world.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override public List<ItemStack> getDrops(BlockState state,
            LootParams.Builder builder) {
        List<ItemStack> drops = super.getDrops(state, builder);
        BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof TankBlockEntity1201 entity
                && !entity.tank.isResourceBlank() && entity.tank.getAmount() > 0) {
            CompoundTag contents = new CompoundTag();
            com.ic2port.fabric.v26.util.View121.writeTank(entity.tank, contents, entity.getLevel() != null ? entity.getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
            for (ItemStack drop : drops) {
                if (drop.is(this.asItem())) {
                    com.ic2port.fabric.v26.util.ItemNbt1206.put(drop, "tank", contents.copy());
                }
            }
        }
        return drops;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TankBlockEntity1201(pos, state);
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, net.minecraft.core.Direction dir) { return comparatorOutput121(state, world, pos); }
    private int comparatorOutput121(BlockState state, Level world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof TankBlockEntity1201 tank) {
            long amt = tank.tank.getAmount();
            long cap = Math.max(1L, tank.capacity());
            return amt > 0L ? (int) Math.min(15L, 1L + (amt * 14L) / cap) : 0;
        }
        return 0;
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
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (world.isClientSide()) {
            if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
                return player.isShiftKeyDown() ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
            return world.getBlockEntity(pos) instanceof TankBlockEntity1201 ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if (!world.isClientSide() && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof TankBlockEntity1201 entity)) return InteractionResult.PASS;
        if (!FluidStorageUtil.interactWithFluidStorage(entity.tank, player, hand)) {
            player.sendOverlayMessage(Component.translatable("screen.ic2port.tank_contents",
                    entity.tank.getAmount() * 1000 / FluidConstants.BUCKET,
                    entity.capacity() * 1000 / FluidConstants.BUCKET));
        }
        return InteractionResult.CONSUME;
    }
}
