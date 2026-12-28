package com.ic2port.fabric.v114.special;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v114.Ic2DamageTypes1201;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v114.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v114.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.List;
import com.ic2port.fabric.v114.ModSounds1201;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import com.ic2port.fabric.v114.network.Ic2Packets1201;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;

/** Tesla Coil block: when powered & redstone-activated, zaps nearby unprotected entities. */
public final class TeslaCoilBlock1201 extends ModelBlockWithEntity1201 {
    public TeslaCoilBlock1201(Settings settings) { super(settings); }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state, @org.jetbrains.annotations.Nullable net.minecraft.entity.LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient && placer instanceof PlayerEntity && world.getBlockEntity(pos) instanceof TeslaCoilBlockEntity1201) {
            ((TeslaCoilBlockEntity1201) world.getBlockEntity(pos)).owner = placer.getUuid();
            world.getBlockEntity(pos).markDirty();
        }
    }

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new TeslaCoilBlockEntity1201();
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
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        ItemStack held = player.getStackInHand(hand);
        if (world.isClient) {
            if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201 && !player.isSneaking()) {
                return ActionResult.PASS;
            }
            return ActionResult.SUCCESS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held);
        }
        if (world.getBlockEntity(pos) instanceof TeslaCoilBlockEntity1201) { TeslaCoilBlockEntity1201 coil = (TeslaCoilBlockEntity1201) (world.getBlockEntity(pos)); 
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.tesla_status",
                    coil.energy.buffer().stored(), coil.energy.buffer().capacity(),
                    com.ic2port.fabric.v114.util.Text119.translatable(world.isReceivingRedstonePower(pos)
                            ? "message.ic2port.on" : "message.ic2port.off")), true);
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }


    public static final class TeslaCoilBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201, net.minecraft.util.Tickable {
        @Override public void tick() {
            if (world == null || world.isClient) return;
            tick(world, pos, this);
        }
        private final BufferedEnergyNode energy = new BufferedEnergyNode(VoltageTier.MV, 10_000);
        private int cooldown;
        @org.jetbrains.annotations.Nullable
        private java.util.UUID owner;

        public TeslaCoilBlockEntity1201() {
            super(ModBlocks1201.TESLA_COIL_ENTITY);
        }

        public static void tick(World world, BlockPos pos, TeslaCoilBlockEntity1201 coil) {
            if (world.isClient) return;
            WorldEnergyNetworks1201.get(world).networkFor(pos);
            if (!world.isReceivingRedstonePower(pos)) return;
            if (coil.energy.buffer().stored() < 1) return;
            coil.energy.buffer().extract(1);
            if ((world.getTime() & 15L) == 0L) coil.markDirty();
            long stored = coil.energy.buffer().stored();
            if (stored < 400) return;
            if (++coil.cooldown < 10) return;
            coil.cooldown = 0;
            PlayerEntity ownerPlayer = coil.owner != null && world instanceof ServerWorld && ((ServerWorld) world).getServer() != null
                    ? ((ServerWorld) world).getServer().getPlayerManager().getPlayer(coil.owner) : null;
            List<LivingEntity> targets = world.getEntities(LivingEntity.class, new Box(pos).expand(4.0),
                    e -> e.isAlive() && !e.isSpectator() && !e.isInvulnerable()
                            && !(e instanceof ArmorStandEntity) /* R2-BUG-13 */
                            && !(coil.owner != null && coil.owner.equals(e.getUuid()))
                            && !(e instanceof net.minecraft.entity.passive.VillagerEntity)
                            && !(e instanceof net.minecraft.entity.passive.TameableEntity && ((net.minecraft.entity.passive.TameableEntity) e).isTamed())
                            && !(e instanceof PlayerEntity && (((PlayerEntity) e).isCreative() || (world instanceof ServerWorld && !((ServerWorld) world).getServer().isPvpEnabled())))
                            && !RadiationStatusEffect1201.hasHazmatProtection(e)
                            && (ownerPlayer != null
                                    ? com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, ownerPlayer, e.getBlockPos())
                                    : !ExplosiveBlock1201.hasClaimModLoaded()));
            if (targets.isEmpty()) return;
            int maxTargets = (int) Math.min(targets.size(), stored / 400L);
            long zapCost = Math.min(5_000L, stored / maxTargets);
            float damage = Math.max(1.0f, (float) zapCost / 400.0f);
            boolean zappedAny = false;
            for (int i = 0; i < maxTargets; i++) {
                LivingEntity target = targets.get(i);
                if (coil.energy.buffer().stored() < zapCost || coil.energy.buffer().extract(zapCost) <= 0) break;
                if (!zappedAny) {
                    world.playSound(null, pos, ModSounds1201.ELECTROSHOCK,
                            SoundCategory.BLOCKS, 0.65f, 1.1f);
                    zappedAny = true;
                }
                target.damage(Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.ELECTRICITY,
                        com.ic2port.fabric.v114.util.Damage119.lightningBolt(world)), damage);
                if (world instanceof ServerWorld) { ServerWorld sw = (ServerWorld) (world); 
                    Ic2Packets1201.sendLaserBeam(sw,
                            com.ic2port.fabric.v114.util.Misc116.ofCenter(pos).add(0, 0.5, 0),
                            new net.minecraft.util.math.Vec3d(target.x, (target.y + target.getStandingEyeHeight()), target.z), 0xFF66DDFF);
                    sw.spawnParticles(ParticleTypes.CRIT,
                            target.x, (target.y + target.getHeight() * 0.5), target.z, 8, 0.3, 0.4, 0.3, 0.05);
                }
            }
            if (zappedAny) coil.markDirty();
        }

        @Override public EnergyNode energyNode() { return energy; }
        @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
        public BufferedEnergyNode bufferNode() { return energy; }

        @Override public CompoundTag toTag(CompoundTag nbt) {
            super.toTag(nbt);
            nbt.putLong("energy", energy.buffer().stored());
            nbt.putInt("cooldown", cooldown);
            if (owner != null) nbt.putUuid("owner", owner);
        

            return nbt;

        }
        @Override public void fromTag(CompoundTag nbt) {
            super.fromTag(nbt);
            energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), nbt.getLong("energy"))));
            cooldown = Math.max(0, nbt.getInt("cooldown"));
            owner = nbt.containsUuid("owner") ? nbt.getUuid("owner") : null;
        }
    }
}
