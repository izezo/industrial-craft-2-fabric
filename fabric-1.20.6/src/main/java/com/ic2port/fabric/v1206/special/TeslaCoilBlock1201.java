package com.ic2port.fabric.v1206.special;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v1206.Ic2DamageTypes1201;
import com.ic2port.fabric.v1206.ModBlocks1201;
import com.ic2port.fabric.v1206.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v1206.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v1206.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v1206.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v1206.radiation.RadiationStatusEffect1201;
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
import com.ic2port.fabric.v1206.ModSounds1201;
import com.ic2port.fabric.v1206.item.UtilityToolItem1201;
import com.ic2port.fabric.v1206.item.WrenchItem1201;
import com.ic2port.fabric.v1206.network.Ic2Packets1201;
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

    @Override public void onPlaced(World world, BlockPos pos, BlockState state, @org.jetbrains.annotations.Nullable LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient && placer instanceof PlayerEntity p && world.getBlockEntity(pos) instanceof TeslaCoilBlockEntity1201 coil) {
            coil.owner = p.getUuid();
            coil.markDirty();
        }
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new TeslaCoilBlockEntity1201(pos, state);
    }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !oldState.isOf(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
    }

    
    @Override
    protected net.minecraft.util.ItemActionResult onUseWithItem(
            net.minecraft.item.ItemStack held, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        return switch (onUse(state, world, pos, player, hand, hit)) {
            case PASS -> net.minecraft.util.ItemActionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            case SUCCESS, SUCCESS_NO_ITEM_USED -> net.minecraft.util.ItemActionResult.SUCCESS;
            case CONSUME -> net.minecraft.util.ItemActionResult.CONSUME;
            case CONSUME_PARTIAL -> net.minecraft.util.ItemActionResult.CONSUME_PARTIAL;
            case FAIL -> net.minecraft.util.ItemActionResult.FAIL;
        };
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, BlockHitResult hit) {
        return onUse(state, world, pos, player, Hand.MAIN_HAND, hit);
    }
    public ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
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
        if (world.getBlockEntity(pos) instanceof TeslaCoilBlockEntity1201 coil) {
            player.sendMessage(Text.translatable("message.ic2port.tesla_status",
                    coil.energy.buffer().stored(), coil.energy.buffer().capacity(),
                    Text.translatable(world.isReceivingRedstonePower(pos)
                            ? "message.ic2port.on" : "message.ic2port.off")), true);
            return ActionResult.CONSUME;
        }
        return ActionResult.PASS;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient || type != ModBlocks1201.TESLA_COIL_ENTITY ? null
                : (w, p, s, be) -> TeslaCoilBlockEntity1201.tick(w, p, (TeslaCoilBlockEntity1201) be);
    }

    public static final class TeslaCoilBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201 {
        private final BufferedEnergyNode energy = new BufferedEnergyNode(VoltageTier.MV, 10_000);
        private int cooldown;
        @org.jetbrains.annotations.Nullable
        private java.util.UUID owner;

        public TeslaCoilBlockEntity1201(BlockPos pos, BlockState state) {
            super(ModBlocks1201.TESLA_COIL_ENTITY, pos, state);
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
            PlayerEntity ownerPlayer = coil.owner != null && world instanceof ServerWorld sv && sv.getServer() != null
                    ? sv.getServer().getPlayerManager().getPlayer(coil.owner) : null;
            List<LivingEntity> targets = world.getEntitiesByClass(LivingEntity.class, new Box(pos).expand(4.0),
                    e -> e.isAlive() && !e.isSpectator() && !e.isInvulnerable()
                            && !(e instanceof ArmorStandEntity) /* R2-BUG-13 */
                            && !(coil.owner != null && coil.owner.equals(e.getUuid()))
                            && !(e instanceof net.minecraft.entity.passive.VillagerEntity)
                            && !(e instanceof net.minecraft.entity.passive.TameableEntity ta && ta.isTamed())
                            && !(e instanceof PlayerEntity p && (p.isCreative() || (world instanceof ServerWorld sv && !sv.getServer().isPvpEnabled())))
                            && !RadiationStatusEffect1201.hasHazmatProtection(e)
                            && (ownerPlayer != null
                                    ? com.ic2port.fabric.v1206.Ic2PortFabric1201.canModifyWorld(world, ownerPlayer, e.getBlockPos())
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
                        world.getDamageSources().lightningBolt()), damage);
                if (world instanceof ServerWorld sw) {
                    Ic2Packets1201.sendLaserBeam(sw,
                            Vec3d.ofCenter(pos).add(0, 0.5, 0),
                            target.getEyePos(), 0xFF66DDFF);
                    sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK,
                            target.getX(), target.getBodyY(0.5), target.getZ(), 8, 0.3, 0.4, 0.3, 0.05);
                }
            }
            if (zappedAny) coil.markDirty();
        }

        @Override public EnergyNode energyNode() { return energy; }
        @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
        public BufferedEnergyNode bufferNode() { return energy; }

        @Override protected void writeNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
            super.writeNbt(nbt, registryLookup);
            nbt.putLong("energy", energy.buffer().stored());
            nbt.putInt("cooldown", cooldown);
            if (owner != null) nbt.putUuid("owner", owner);
        }
        @Override public void readNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
            super.readNbt(nbt, registryLookup);
            energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), nbt.getLong("energy"))));
            cooldown = Math.max(0, nbt.getInt("cooldown"));
            owner = nbt.containsUuid("owner") ? nbt.getUuid("owner") : null;
        }
    }
}
