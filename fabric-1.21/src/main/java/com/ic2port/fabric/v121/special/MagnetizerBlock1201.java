package com.ic2port.fabric.v121.special;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v121.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v121.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v121.energy.WorldEnergyNetworks1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.MathHelper;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Magnetizer block: lifts players wearing metal boots vertically along adjacent iron fence/bar poles. */
public final class MagnetizerBlock1201 extends ModelBlockWithEntity1201 {
    public MagnetizerBlock1201(Settings settings) { super(settings); }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new MagnetizerBlockEntity1201(pos, state);
    }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !oldState.isOf(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    //? if <1.21.5 {
    @Override public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
    //? } else {
    /*@Override public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.onStateReplaced(state, world, pos, moved);
    }*/
    //? }

    //? if <1.21.2 {
    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
    }
    //? } else {
    /*@Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, net.minecraft.world.block.WireOrientation wireOrientation, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }*/
    //? }
    private void ic2port$neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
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
    public ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (UtilityToolItem1201.isBlockBypassTool(held)) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201 && !player.isSneaking()) {
                return ActionResult.PASS;
            }
            return com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, null)
                    ? ActionResult.SUCCESS : ActionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (world.getBlockEntity(pos) instanceof MagnetizerBlockEntity1201 mag) {
            if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, mag)) {
                return ActionResult.FAIL;
            }
            player.sendMessage(Text.translatable("message.ic2port.magnetizer_status",
                    mag.energy.buffer().stored(), mag.energy.buffer().capacity()), true);
            return ActionResult.CONSUME;
        }
        return ActionResult.PASS;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient || type != ModBlocks1201.MAGNETIZER_ENTITY ? null
                : (w, p, s, be) -> MagnetizerBlockEntity1201.tick(w, p, (MagnetizerBlockEntity1201) be);
    }

    public static final class MagnetizerBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201 {
        private final BufferedEnergyNode energy = new BufferedEnergyNode(VoltageTier.LV, 10_000);

        public MagnetizerBlockEntity1201(BlockPos pos, BlockState state) {
            super(ModBlocks1201.MAGNETIZER_ENTITY, pos, state);
        }

        public static void tick(World world, BlockPos pos, MagnetizerBlockEntity1201 mag) {
            if (world.isClient) return;
            WorldEnergyNetworks1201.get(world).networkFor(pos);
            if (mag.energy.buffer().stored() < 10) return;
            Set<UUID> lifted = new HashSet<>();
            for (Direction d : Direction.Type.HORIZONTAL) {
                BlockPos fencePos = pos.offset(d);
                if (!world.isChunkLoaded(fencePos) || !isIronPole(world.getBlockState(fencePos))) continue;
                int minY = fencePos.getY();
                int maxY = fencePos.getY();
                for (int step = 1; step <= 20; step++) {
                    BlockPos upPos = fencePos.up(step);
                    if (!world.isChunkLoaded(upPos) || !isIronPole(world.getBlockState(upPos))) break;
                    maxY = fencePos.getY() + step;
                }
                for (int step = 1; step <= 20; step++) {
                    BlockPos downPos = fencePos.down(step);
                    if (!world.isChunkLoaded(downPos) || !isIronPole(world.getBlockState(downPos))) break;
                    minY = fencePos.getY() - step;
                }
                Box poleBox = new Box(fencePos.getX() - 0.1, minY, fencePos.getZ() - 0.1,
                        fencePos.getX() + 1.1, maxY + 1.0, fencePos.getZ() + 1.1);
                for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class,
                        poleBox, p -> !p.isSpectator() && !p.getAbilities().flying && hasMetalBoots(p))) {
                    if (player.hasVehicle() || player.isFallFlying() || (player.isSneaking() && player.isOnGround())) continue; /* LOW-MAG */
                    if (!lifted.add(player.getUuid())) continue;
                    if (mag.energy.buffer().stored() < 10) return;
                    if (mag.energy.buffer().extract(10) < 10) return;
                    double dy = player.isSneaking() ? -0.35 : (player.getY() >= maxY + 0.5 ? 0.0 : 0.35);
                    if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp && sp.networkHandler != null) {
                        ((com.ic2port.fabric.v121.mixin.ServerPlayNetworkHandlerAccessor) sp.networkHandler).ic2port$setFloatingTicks(0);
                    }
                    Vec3d vel = player.getVelocity();
                    double vx = MathHelper.clamp(vel.x, -0.35, 0.35);
                    double vz = MathHelper.clamp(vel.z, -0.35, 0.35);
                    player.setVelocity(vx, dy, vz);
                    com.ic2port.fabric.v121.util.World121.markVelocityDirty(player);
                    player.fallDistance = 0;
                    mag.markDirty();
                }
            }
        }

        private static boolean isIronPole(BlockState state) {
            if (state.isOf(Blocks.IRON_BARS)) return true;
            String path = Registries.BLOCK.getId(state.getBlock()).getPath();
            return path.contains("iron_fence");
        }

        public static boolean hasMetalBoots(PlayerEntity player) {
            ItemStack boots = player.getEquippedStack(EquipmentSlot.FEET);
            if (boots.isEmpty()) return false;
            if (boots.isOf(Items.IRON_BOOTS) || boots.isOf(Items.CHAINMAIL_BOOTS)) return true;
            String path = Registries.ITEM.getId(boots.getItem()).getPath();
            return path.equals("bronze_boots") || path.equals("nano_boots") || path.equals("quantum_boots")
                    || path.equals("static_boots");
        }

        @Override public EnergyNode energyNode() { return energy; }
        @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }

        //? if <1.21.6 {
        @Override protected void writeNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
            super.writeNbt(nbt, registryLookup);
            writeIc2Nbt(nbt, registryLookup);
        }
        //? } else {
        /*@Override protected void writeData(net.minecraft.storage.WriteView view) {
            super.writeData(view);
            NbtCompound _ic2Nbt = new NbtCompound();
            writeIc2Nbt(_ic2Nbt, getWorld() != null ? getWorld().getRegistryManager() : com.ic2port.fabric.v121.util.ItemNbt1206.registries());
            com.ic2port.fabric.v121.util.View121.putAll(view, _ic2Nbt);
        }*/
        //? }
        private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {nbt.putLong("energy", energy.buffer().stored());
        }
        //? if <1.21.6 {
        @Override public void readNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
            super.readNbt(nbt, registryLookup);
            readIc2Nbt(nbt, registryLookup);
        }
        //? } else {
        /*@Override protected void readData(net.minecraft.storage.ReadView view) {
            super.readData(view);
            readIc2Nbt(com.ic2port.fabric.v121.util.View121.toNbt(view), view.getRegistries());
        }*/
        //? }
        private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "energy"))));
        }
    }
}
