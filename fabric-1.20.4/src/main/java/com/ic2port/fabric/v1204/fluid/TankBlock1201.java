package com.ic2port.fabric.v1204.fluid;

import com.ic2port.fabric.v1204.block.ModelBlockWithEntity1201;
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
import com.ic2port.fabric.v1204.item.UtilityToolItem1201;
import com.ic2port.fabric.v1204.item.WrenchItem1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.block.Block;
import net.minecraft.entity.LivingEntity;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.nbt.NbtCompound;
import java.util.List;

/** Container interaction works with buckets and other Fabric fluid containers. */
public final class TankBlock1201 extends ModelBlockWithEntity1201 {
    private final long buckets;

    public TankBlock1201(Settings settings, long buckets) {
        super(settings);
        this.buckets = buckets;
    }

    public long buckets() { return buckets; }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state,
            LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient && stack.getNbt() != null && stack.getNbt().contains("tank")
                && world.getBlockEntity(pos) instanceof TankBlockEntity1201 entity) {
            entity.tank.readNbt(stack.getNbt().getCompound("tank"));
            entity.tank.amount = Math.max(0, Math.min(entity.capacity(), entity.tank.amount));
            if (entity.tank.amount == 0 || entity.tank.variant.isBlank()) {
                entity.tank.amount = 0;
                entity.tank.variant = FluidVariant.blank();
            }
            entity.markDirty();
            world.updateListeners(pos, state, state, Block.NOTIFY_LISTENERS);
        }
    }

    @Override public List<ItemStack> getDroppedStacks(BlockState state,
            LootContextParameterSet.Builder builder) {
        List<ItemStack> drops = super.getDroppedStacks(state, builder);
        BlockEntity be = builder.getOptional(LootContextParameters.BLOCK_ENTITY);
        if (be instanceof TankBlockEntity1201 entity
                && !entity.tank.isResourceBlank() && entity.tank.getAmount() > 0) {
            NbtCompound contents = new NbtCompound();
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

    @Override public boolean hasComparatorOutput(BlockState state) { return true; }

    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof TankBlockEntity1201 tank) {
            long amt = tank.tank.getAmount();
            long cap = Math.max(1L, tank.capacity());
            return amt > 0L ? (int) Math.min(15L, 1L + (amt * 14L) / cap) : 0;
        }
        return 0;
    }

    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
            Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        ItemStack held = player.getStackInHand(hand);
        if (world.isClient) {
            if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
                return player.isSneaking() ? ActionResult.SUCCESS : ActionResult.PASS;
            }
            return world.getBlockEntity(pos) instanceof TankBlockEntity1201 ? ActionResult.SUCCESS : ActionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!world.isClient && !com.ic2port.fabric.v1204.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof TankBlockEntity1201 entity)) return ActionResult.PASS;
        if (!FluidStorageUtil.interactWithFluidStorage(entity.tank, player, hand)) {
            player.sendMessage(Text.translatable("screen.ic2port.tank_contents",
                    entity.tank.getAmount() * 1000 / FluidConstants.BUCKET,
                    entity.capacity() * 1000 / FluidConstants.BUCKET), true);
        }
        return ActionResult.CONSUME;
    }
}
