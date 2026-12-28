package com.ic2port.fabric.v26.special;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v26.Ic2DamageTypes1201;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v26.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import com.ic2port.fabric.v26.ModSounds1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;

/** Tesla Coil block: when powered & redstone-activated, zaps nearby unprotected entities. */
public final class TeslaCoilBlock1201 extends ModelBlockWithEntity1201 {
    public TeslaCoilBlock1201(Properties settings) { super(settings); }

    @Override public void setPlacedBy(Level world, BlockPos pos, BlockState state, @org.jetbrains.annotations.Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!world.isClientSide() && placer instanceof Player p && world.getBlockEntity(pos) instanceof TeslaCoilBlockEntity1201 coil) {
            coil.owner = p.getUUID();
            coil.setChanged();
        }
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TeslaCoilBlockEntity1201(pos, state);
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
        if (UtilityToolItem1201.isBlockBypassTool(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (world.isClientSide()) {
            if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201 && !player.isShiftKeyDown()) {
                return InteractionResult.PASS;
            }
            return InteractionResult.SUCCESS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held);
        }
        if (world.getBlockEntity(pos) instanceof TeslaCoilBlockEntity1201 coil) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.tesla_status",
                    coil.energy.buffer().stored(), coil.energy.buffer().capacity(),
                    Component.translatable(world.hasNeighborSignal(pos)
                            ? "message.ic2port.on" : "message.ic2port.off")));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() || type != ModBlocks1201.TESLA_COIL_ENTITY ? null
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

        public static void tick(Level world, BlockPos pos, TeslaCoilBlockEntity1201 coil) {
            if (world.isClientSide()) return;
            WorldEnergyNetworks1201.get(world).networkFor(pos);
            if (!world.hasNeighborSignal(pos)) return;
            if (coil.energy.buffer().stored() < 1) return;
            coil.energy.buffer().extract(1);
            if ((world.getGameTime() & 15L) == 0L) coil.setChanged();
            long stored = coil.energy.buffer().stored();
            if (stored < 400) return;
            if (++coil.cooldown < 10) return;
            coil.cooldown = 0;
            boolean pvpAllowed = !(world instanceof ServerLevel sv) || sv.isPvpAllowed();
            Player ownerPlayer = coil.owner != null && world instanceof ServerLevel sv && sv.getServer() != null
                    ? sv.getServer().getPlayerList().getPlayer(coil.owner) : null;
            List<LivingEntity> targets = world.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(4.0),
                    e -> e.isAlive() && !e.isSpectator() && !e.isInvulnerable()
                            && !(e instanceof ArmorStand) /* R2-BUG-13 */
                            && !(coil.owner != null && coil.owner.equals(e.getUUID()))
                            && !(e instanceof net.minecraft.world.entity.npc.Npc)
                            && !(e instanceof net.minecraft.world.entity.TamableAnimal ta && ta.isTame())
                            && !(e instanceof Player p && (p.isCreative() || !pvpAllowed))
                            && !RadiationStatusEffect1201.hasHazmatProtection(e)
                            && (ownerPlayer != null
                                    ? com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, ownerPlayer, e.blockPosition())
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
                            SoundSource.BLOCKS, 0.65f, 1.1f);
                    zappedAny = true;
                }
                com.ic2port.fabric.v26.util.Damage121.damage(target, world,
                        Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.ELECTRICITY,
                                world.damageSources().lightningBolt()), damage);
                if (world instanceof ServerLevel sw) {
                    Ic2Packets1201.sendLaserBeam(sw,
                            Vec3.atCenterOf(pos).add(0, 0.5, 0),
                            target.getEyePosition(), 0xFF66DDFF);
                    sw.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                            target.getX(), target.getY(0.5), target.getZ(), 8, 0.3, 0.4, 0.3, 0.05);
                }
            }
            if (zappedAny) coil.setChanged();
        }

        @Override public EnergyNode energyNode() { return energy; }
        @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
        public BufferedEnergyNode bufferNode() { return energy; }

        @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
            super.saveAdditional(view);
            CompoundTag _ic2Nbt = new CompoundTag();
            writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
            com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
        }
        private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putLong("energy", energy.buffer().stored());
            nbt.putInt("cooldown", cooldown);
            if (owner != null) com.ic2port.fabric.v26.util.Nbt121.putUuid(nbt, "owner", owner);
        }
        @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
            super.loadAdditional(view);
            readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
        }
        //? if <26.4 {
        private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "energy"))));
        //? } else {
        /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "energy"))));*///? }
            cooldown = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "cooldown"));
            owner = com.ic2port.fabric.v26.util.Nbt121.containsUuid(nbt, "owner") ? com.ic2port.fabric.v26.util.Nbt121.getUuid(nbt, "owner") : null;
        }
    }
}
