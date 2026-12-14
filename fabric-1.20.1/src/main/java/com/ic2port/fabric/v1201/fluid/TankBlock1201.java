package com.ic2port.fabric.v1201.fluid;

import com.ic2port.fabric.v1201.block.ModelBlockWithEntity1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Container interaction works with buckets and other Fabric fluid containers. */
public final class TankBlock1201 extends ModelBlockWithEntity1201 {
    private final long buckets;

    public TankBlock1201(Settings settings, long buckets) {
        super(settings);
        this.buckets = buckets;
    }

    public long buckets() { return buckets; }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state,
            net.minecraft.entity.LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient && stack.getNbt() != null && stack.getNbt().contains("tank")
                && world.getBlockEntity(pos) instanceof TankBlockEntity1201 entity) {
            entity.tank.readNbt(stack.getNbt().getCompound("tank"));
            entity.tank.amount = Math.max(0, Math.min(entity.capacity(), entity.tank.amount));
            if (entity.tank.amount == 0 || entity.tank.variant.isBlank()) {
                entity.tank.amount = 0;
                entity.tank.variant = net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.blank();
            }
            entity.markDirty();
            world.updateListeners(pos, state, state, net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }

    @Override public java.util.List<ItemStack> getDroppedStacks(BlockState state,
            net.minecraft.loot.context.LootContextParameterSet.Builder builder) {
        java.util.List<ItemStack> drops = super.getDroppedStacks(state, builder);
        BlockEntity be = builder.getOptional(net.minecraft.loot.context.LootContextParameters.BLOCK_ENTITY);
        if (be instanceof TankBlockEntity1201 entity
                && !entity.tank.isResourceBlank() && entity.tank.getAmount() > 0) {
            net.minecraft.nbt.NbtCompound contents = new net.minecraft.nbt.NbtCompound();
            entity.tank.writeNbt(contents);
            for (ItemStack drop : drops) {
                if (drop.isOf(this.asItem())) {
                    drop.getOrCreateNbt().put("tank", contents.copy());
                }
            }
        }
        return drops;
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new TankBlockEntity1201(pos, state);
    }

    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
            Hand hand, BlockHitResult hit) {
        if (com.ic2port.fabric.v1201.item.UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        if (world.isClient) return ActionResult.SUCCESS;
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof com.ic2port.fabric.v1201.item.WrenchItem1201) {
            return com.ic2port.fabric.v1201.item.WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!(world.getBlockEntity(pos) instanceof TankBlockEntity1201 entity)) return ActionResult.PASS;
        if (!FluidStorageUtil.interactWithFluidStorage(entity.tank, player, hand)) {
            player.sendMessage(Text.translatable("screen.ic2port.tank_contents",
                    entity.tank.getAmount() * 1000 / FluidConstants.BUCKET,
                    entity.capacity() * 1000 / FluidConstants.BUCKET), true);
        }
        return ActionResult.CONSUME;
    }
}
