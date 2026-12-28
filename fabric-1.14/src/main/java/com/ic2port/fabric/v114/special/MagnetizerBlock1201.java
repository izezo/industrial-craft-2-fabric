package com.ic2port.fabric.v114.special;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v114.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v114.energy.WorldEnergyNetworks1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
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

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new MagnetizerBlockEntity1201();
    }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !com.ic2port.fabric.v114.util.Misc116.isOf(oldState, this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void onBlockRemoved(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onBlockRemoved(state, world, pos, newState, moved);
    }

    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
    }

    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {


        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;


    }


    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (UtilityToolItem1201.isBlockBypassTool(held)) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201 && !player.isSneaking()) {
                return ActionResult.PASS;
            }
            return com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, null)
                    ? ActionResult.SUCCESS : ActionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (world.getBlockEntity(pos) instanceof MagnetizerBlockEntity1201) { MagnetizerBlockEntity1201 mag = (MagnetizerBlockEntity1201) (world.getBlockEntity(pos)); 
            if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, mag)) {
                return ActionResult.FAIL;
            }
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.magnetizer_status",
                    mag.energy.buffer().stored(), mag.energy.buffer().capacity()), true);
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }


    public static final class MagnetizerBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201, net.minecraft.util.Tickable {
        @Override public void tick() {
            if (world == null || world.isClient) return;
            tick(world, pos, this);
        }
        private final BufferedEnergyNode energy = new BufferedEnergyNode(VoltageTier.LV, 10_000);

        public MagnetizerBlockEntity1201() {
            super(ModBlocks1201.MAGNETIZER_ENTITY);
        }

        public static void tick(World world, BlockPos pos, MagnetizerBlockEntity1201 mag) {
            if (world.isClient) return;
            WorldEnergyNetworks1201.get(world).networkFor(pos);
            if (mag.energy.buffer().stored() < 10) return;
            Set<UUID> lifted = new HashSet<>();
            for (Direction d : Direction.Type.HORIZONTAL) {
                BlockPos fencePos = pos.offset(d);
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, fencePos) || !isIronPole(world.getBlockState(fencePos))) continue;
                int minY = fencePos.getY();
                int maxY = fencePos.getY();
                for (int step = 1; step <= 20; step++) {
                    BlockPos upPos = fencePos.up(step);
                    if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, upPos) || !isIronPole(world.getBlockState(upPos))) break;
                    maxY = fencePos.getY() + step;
                }
                for (int step = 1; step <= 20; step++) {
                    BlockPos downPos = fencePos.down(step);
                    if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, downPos) || !isIronPole(world.getBlockState(downPos))) break;
                    minY = fencePos.getY() - step;
                }
                Box poleBox = new Box(fencePos.getX() - 0.1, minY, fencePos.getZ() - 0.1,
                        fencePos.getX() + 1.1, maxY + 1.0, fencePos.getZ() + 1.1);
                for (PlayerEntity player : world.getEntities(PlayerEntity.class,
                        poleBox, p -> !p.isSpectator() && !p.abilities.flying && hasMetalBoots(p))) {
                    if (player.hasVehicle() || player.isFallFlying() || (player.isSneaking() && player.onGround)) continue; /* LOW-MAG */
                    if (!lifted.add(player.getUuid())) continue;
                    if (mag.energy.buffer().stored() < 10) return;
                    if (mag.energy.buffer().extract(10) < 10) return;
                    double dy = player.isSneaking() ? -0.35 : (player.y >= maxY + 0.5 ? 0.0 : 0.35);
                    if (player instanceof net.minecraft.server.network.ServerPlayerEntity && ((net.minecraft.server.network.ServerPlayerEntity) (player)).networkHandler != null) { net.minecraft.server.network.ServerPlayerEntity sp = (net.minecraft.server.network.ServerPlayerEntity) (player); 
                        ((com.ic2port.fabric.v114.mixin.ServerPlayNetworkHandlerAccessor) sp.networkHandler).ic2port$setFloatingTicks(0);
                    }
                    Vec3d vel = player.getVelocity();
                    double vx = MathHelper.clamp(vel.x, -0.35, 0.35);
                    double vz = MathHelper.clamp(vel.z, -0.35, 0.35);
                    player.setVelocity(vx, dy, vz);
                    player.velocityModified = true;
                    player.fallDistance = 0;
                    mag.markDirty();
                }
            }
        }

        private static boolean isIronPole(BlockState state) {
            if (com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.IRON_BARS)) return true;
            String path = Reg119.BLOCK.getId(state.getBlock()).getPath();
            return path.contains("iron_fence");
        }

        public static boolean hasMetalBoots(PlayerEntity player) {
            ItemStack boots = player.getEquippedStack(EquipmentSlot.FEET);
            if (boots.isEmpty()) return false;
            if (com.ic2port.fabric.v114.util.Misc116.isOf(boots, Items.IRON_BOOTS) || com.ic2port.fabric.v114.util.Misc116.isOf(boots, Items.CHAINMAIL_BOOTS)) return true;
            String path = Reg119.ITEM.getId(boots.getItem()).getPath();
            return path.equals("bronze_boots") || path.equals("nano_boots") || path.equals("quantum_boots")
                    || path.equals("static_boots");
        }

        @Override public EnergyNode energyNode() { return energy; }
        @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }

        @Override public CompoundTag toTag(CompoundTag nbt) {
            super.toTag(nbt);
            nbt.putLong("energy", energy.buffer().stored());
        

            return nbt;

        }
        @Override public void fromTag(CompoundTag nbt) {
            super.fromTag(nbt);
            energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), nbt.getLong("energy"))));
        }
    }
}
