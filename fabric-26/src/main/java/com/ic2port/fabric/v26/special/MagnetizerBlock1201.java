package com.ic2port.fabric.v26.special;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v26.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Magnetizer block: lifts players wearing metal boots vertically along adjacent iron fence/bar poles. */
public final class MagnetizerBlock1201 extends ModelBlockWithEntity1201 {
    public MagnetizerBlock1201(Properties settings) { super(settings); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MagnetizerBlockEntity1201(pos, state);
    }

    @Override public void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onPlace(state, world, pos, oldState, notify);
        if (!world.isClientSide() && !oldState.is(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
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
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (UtilityToolItem1201.isBlockBypassTool(held)) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201 && !player.isShiftKeyDown()) {
                return InteractionResult.PASS;
            }
            return com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, null)
                    ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if (world.getBlockEntity(pos) instanceof MagnetizerBlockEntity1201 mag) {
            if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, mag)) {
                return InteractionResult.FAIL;
            }
            player.sendOverlayMessage(Component.translatable("message.ic2port.magnetizer_status",
                    mag.energy.buffer().stored(), mag.energy.buffer().capacity()));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() || type != ModBlocks1201.MAGNETIZER_ENTITY ? null
                : (w, p, s, be) -> MagnetizerBlockEntity1201.tick(w, p, (MagnetizerBlockEntity1201) be);
    }

    public static final class MagnetizerBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201 {
        private final BufferedEnergyNode energy = new BufferedEnergyNode(VoltageTier.LV, 10_000);

        public MagnetizerBlockEntity1201(BlockPos pos, BlockState state) {
            super(ModBlocks1201.MAGNETIZER_ENTITY, pos, state);
        }

        public static void tick(Level world, BlockPos pos, MagnetizerBlockEntity1201 mag) {
            if (world.isClientSide()) return;
            WorldEnergyNetworks1201.get(world).networkFor(pos);
            if (mag.energy.buffer().stored() < 10) return;
            Set<UUID> lifted = new HashSet<>();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos fencePos = pos.relative(d);
                if (!world.hasChunkAt(fencePos) || !isIronPole(world.getBlockState(fencePos))) continue;
                int minY = fencePos.getY();
                int maxY = fencePos.getY();
                for (int step = 1; step <= 20; step++) {
                    BlockPos upPos = fencePos.above(step);
                    if (!world.hasChunkAt(upPos) || !isIronPole(world.getBlockState(upPos))) break;
                    maxY = fencePos.getY() + step;
                }
                for (int step = 1; step <= 20; step++) {
                    BlockPos downPos = fencePos.below(step);
                    if (!world.hasChunkAt(downPos) || !isIronPole(world.getBlockState(downPos))) break;
                    minY = fencePos.getY() - step;
                }
                AABB poleBox = new AABB(fencePos.getX() - 0.1, minY, fencePos.getZ() - 0.1,
                        fencePos.getX() + 1.1, maxY + 1.0, fencePos.getZ() + 1.1);
                for (Player player : world.getEntitiesOfClass(Player.class,
                        poleBox, p -> !p.isSpectator() && !p.getAbilities().flying && hasMetalBoots(p))) {
                    if (player.isPassenger() || player.isFallFlying() || (player.isShiftKeyDown() && player.onGround())) continue; /* LOW-MAG */
                    if (!lifted.add(player.getUUID())) continue;
                    if (mag.energy.buffer().stored() < 10) return;
                    if (mag.energy.buffer().extract(10) < 10) return;
                    double dy = player.isShiftKeyDown() ? -0.35 : (player.getY() >= maxY + 0.5 ? 0.0 : 0.35);
                    if (player instanceof net.minecraft.server.level.ServerPlayer sp && sp.connection != null) {
                        ((com.ic2port.fabric.v26.mixin.ServerPlayNetworkHandlerAccessor) sp.connection).ic2port$setFloatingTicks(0);
                    }
                    Vec3 vel = player.getDeltaMovement();
                    double vx = Math.clamp(vel.x, -0.35, 0.35);
                    double vz = Math.clamp(vel.z, -0.35, 0.35);
                    player.setDeltaMovement(vx, dy, vz);
                    com.ic2port.fabric.v26.util.World121.markVelocityDirty(player);
                    player.fallDistance = 0;
                    mag.setChanged();
                }
            }
        }

        private static boolean isIronPole(BlockState state) {
            if (state.is(Blocks.IRON_BARS)) return true;
            String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            return path.contains("iron_fence");
        }

        public static boolean hasMetalBoots(Player player) {
            ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
            if (boots.isEmpty()) return false;
            if (boots.is(Items.IRON_BOOTS) || boots.is(Items.CHAINMAIL_BOOTS)) return true;
            String path = BuiltInRegistries.ITEM.getKey(boots.getItem()).getPath();
            return path.equals("bronze_boots") || path.equals("nano_boots") || path.equals("quantum_boots")
                    || path.equals("static_boots");
        }

        @Override public EnergyNode energyNode() { return energy; }
        @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }

        @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
            super.saveAdditional(view);
            CompoundTag _ic2Nbt = new CompoundTag();
            writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
            com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
        }
        private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putLong("energy", energy.buffer().stored());
        }
        @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
            super.loadAdditional(view);
            readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
        }
        //? if <26.4 {
        private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "energy"))));
        //? } else {
        /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "energy"))));*///? }
        }
    }
}
