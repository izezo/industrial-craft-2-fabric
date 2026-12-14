package com.ic2port.fabric.v1201.special;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v1201.ModBlocks1201;
import com.ic2port.fabric.v1201.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v1201.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v1201.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v1201.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.List;

/** Tesla Coil block: when powered & redstone-activated, zaps nearby unprotected entities. */
public final class TeslaCoilBlock1201 extends ModelBlockWithEntity1201 {
    public TeslaCoilBlock1201(Settings settings) { super(settings); }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new TeslaCoilBlockEntity1201(pos, state);
    }

    @Override public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
        EnergyNetworkHooks1201.invalidate(world, pos);
    }

    @Override public net.minecraft.util.ActionResult onUse(BlockState state, World world, BlockPos pos,
            net.minecraft.entity.player.PlayerEntity player, net.minecraft.util.Hand hand, net.minecraft.util.hit.BlockHitResult hit) {
        if (com.ic2port.fabric.v1201.item.UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return net.minecraft.util.ActionResult.PASS;
        }
        if (world.isClient) return net.minecraft.util.ActionResult.SUCCESS;
        net.minecraft.item.ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof com.ic2port.fabric.v1201.item.WrenchItem1201) {
            return com.ic2port.fabric.v1201.item.WrenchItem1201.wrench(world, pos, player, held);
        }
        if (world.getBlockEntity(pos) instanceof TeslaCoilBlockEntity1201 coil) {
            player.sendMessage(net.minecraft.text.Text.translatable("message.ic2port.tesla_status",
                    coil.energy.buffer().stored(), coil.energy.buffer().capacity(),
                    net.minecraft.text.Text.translatable(world.isReceivingRedstonePower(pos)
                            ? "message.ic2port.on" : "message.ic2port.off")), true);
            return net.minecraft.util.ActionResult.CONSUME;
        }
        return net.minecraft.util.ActionResult.PASS;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient || type != ModBlocks1201.TESLA_COIL_ENTITY ? null
                : (w, p, s, be) -> TeslaCoilBlockEntity1201.tick(w, p, (TeslaCoilBlockEntity1201) be);
    }

    public static final class TeslaCoilBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201 {
        private final BufferedEnergyNode energy = new BufferedEnergyNode(VoltageTier.MV, 10_000);
        private int cooldown;

        public TeslaCoilBlockEntity1201(BlockPos pos, BlockState state) {
            super(ModBlocks1201.TESLA_COIL_ENTITY, pos, state);
        }

        public static void tick(World world, BlockPos pos, TeslaCoilBlockEntity1201 coil) {
            if (world.isClient) return;
            WorldEnergyNetworks1201.get(world).networkFor(pos);
            if (!world.isReceivingRedstonePower(pos)) return;
            if (coil.energy.buffer().stored() < 1) return;
            coil.energy.buffer().extract(1);
            coil.markDirty();
            long stored = coil.energy.buffer().stored();
            if (stored < 400) return;
            if (++coil.cooldown < 10) return;
            coil.cooldown = 0;
            List<LivingEntity> targets = world.getEntitiesByClass(LivingEntity.class, new Box(pos).expand(4.0),
                    e -> e.isAlive() && !e.isSpectator()
                            && !(e instanceof net.minecraft.entity.decoration.ArmorStandEntity)
                            && !(e instanceof net.minecraft.entity.player.PlayerEntity p && p.isCreative())
                            && !RadiationStatusEffect1201.hasHazmatProtection(e));
            float damage = Math.max(1.0f, (float) stored / 400.0f);
            long zapCost = Math.min(stored, 5_000L);
            if (!targets.isEmpty() && coil.energy.buffer().extract(zapCost) > 0) {
                world.playSound(null, pos, com.ic2port.fabric.v1201.ModSounds1201.ELECTROSHOCK,
                        net.minecraft.sound.SoundCategory.BLOCKS, 0.9f, 1.1f);
                for (LivingEntity target : targets) {
                    target.damage(world.getDamageSources().lightningBolt(), damage);
                    if (world instanceof net.minecraft.server.world.ServerWorld sw) {
                        com.ic2port.fabric.v1201.network.Ic2Packets1201.sendLaserBeam(sw,
                                net.minecraft.util.math.Vec3d.ofCenter(pos).add(0, 0.5, 0),
                                target.getEyePos(), 0xFF66DDFF);
                        sw.spawnParticles(net.minecraft.particle.ParticleTypes.ELECTRIC_SPARK,
                                target.getX(), target.getBodyY(0.5), target.getZ(), 8, 0.3, 0.4, 0.3, 0.05);
                    }
                }
                coil.markDirty();
            }
        }

        @Override public EnergyNode energyNode() { return energy; }
        @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
        public BufferedEnergyNode bufferNode() { return energy; }

        @Override protected void writeNbt(NbtCompound nbt) {
            super.writeNbt(nbt);
            nbt.putLong("energy", energy.buffer().stored());
        }
        @Override public void readNbt(NbtCompound nbt) {
            super.readNbt(nbt);
            energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), nbt.getLong("energy"))));
        }
    }
}
