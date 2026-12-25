package com.ic2port.fabric.v26.special;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModSounds1201;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** IC2 Nuke block with configurable explosive/fuel payload GUI and dynamic blast scaling. */
public final class NukeBlock1201 extends ExplosiveBlock1201 implements EntityBlock {
    private record WorldPos(ResourceKey<Level> dim, BlockPos pos) { }
    private record ChainPayload(float power, int radiationRange, @org.jetbrains.annotations.Nullable UUID placer) { }
    private static final Map<WorldPos, ChainPayload> CHAIN_PAYLOADS =
            new ConcurrentHashMap<>();

    public NukeBlock1201(Properties settings) {
        super(settings, 16.0f, 300);
    }

    public static void clearAllState() {
        CHAIN_PAYLOADS.clear();
    }

    public static void prepareChainDetonation(Level world, BlockPos pos) {
        if (world == null || world.isClientSide() || pos == null) return;
        if (!com.ic2port.fabric.v26.config.Ic2Config1201.get().enableNuke()) return;
        if (world.getBlockEntity(pos) instanceof NukeBlockEntity1201 nuke) {
            float power = nuke.computeBlastPower();
            if (power >= 0.0f) {
                CHAIN_PAYLOADS.put(new WorldPos(world.dimension(), pos.immutable()),
                        new ChainPayload(power, nuke.computeRadiationRange(), nuke.placerUuid()));
                nuke.clearContent();
            }
        }
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state,
            @org.jetbrains.annotations.Nullable LivingEntity placer, ItemStack itemStack) {
        super.setPlacedBy(world, pos, state, placer, itemStack);
        if (!world.isClientSide() && placer instanceof Player p
                && world.getBlockEntity(pos) instanceof NukeBlockEntity1201 nuke) {
            nuke.setPlacerUuid(p.getUUID());
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NukeBlockEntity1201(pos, state);
    }

    @Override
    public boolean prime(Level world, BlockPos pos, boolean chain) {
        return prime(world, pos, chain, null);
    }

    @Override
    public boolean prime(Level world, BlockPos pos, boolean chain,
            @org.jetbrains.annotations.Nullable Player actor) {
        if (world.isClientSide() || !world.getBlockState(pos).is(this)
                || !Ic2Config1201.get().enableNuke()) return false;
        ChainPayload payload = computeAndClearNuke(world, pos);
        if (payload.power() < 0.0f) return false;
        world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        int fuse = chain ? 20 + world.getRandom().nextInt(30) : 300;
        ExplosiveEntity1201 entity = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world);
        entity.setPos(Vec3.atBottomCenterOf(pos));
        entity.setDeltaMovement(Vec3.ZERO);
        entity.configureNuke(payload.power(), fuse, payload.radiationRange());
        if (payload.placer() != null) {
            entity.setPlacerUuid(payload.placer());
        } else if (actor != null) {
            entity.setPlacer(actor);
        }
        world.addFreshEntity(entity);
        world.playSound(null, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                net.minecraft.sounds.SoundEvents.TNT_PRIMED, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
        return true;
    }

    @Override
    public void wasExploded(net.minecraft.server.level.ServerLevel world, BlockPos pos, Explosion explosion) {
        if (!Ic2Config1201.get().enableNuke()) return;
        ChainPayload payload = computeAndClearNuke(world, pos);
        if (payload.power() < 0.0f) return;
        int fuse = 20 + world.getRandom().nextInt(30);
        ExplosiveEntity1201 entity = spawn(world, Vec3.atBottomCenterOf(pos), Vec3.ZERO, payload.power(),
                fuse, false, false, false);
        entity.configureNuke(payload.power(), fuse, payload.radiationRange());
        entity.setPlacerUuid(payload.placer());
    }

    private ChainPayload computeAndClearNuke(Level world, BlockPos pos) {
        float limit = Math.max(0.0f, Ic2Config1201.get().nukeExplosionPowerLimit());
        ChainPayload cached = CHAIN_PAYLOADS.remove(new WorldPos(world.dimension(), pos.immutable()));
        if (cached != null) {
            return new ChainPayload(cached.power() < 0.0f ? -1.0f : Math.min(limit, cached.power()),
                    cached.radiationRange(), cached.placer());
        }
        float blastPower = -1.0f;
        int radRange = 0;
        UUID placer = null;
        if (world.getBlockEntity(pos) instanceof NukeBlockEntity1201 nuke) {
            blastPower = nuke.computeBlastPower();
            radRange = nuke.computeRadiationRange();
            placer = nuke.placerUuid();
            if (blastPower >= 0.0f) {
                nuke.clearContent();
            }
        }
        return new ChainPayload(blastPower, radRange, placer);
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
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            if (world.isClientSide()) return player.isShiftKeyDown() ? InteractionResult.SUCCESS : InteractionResult.PASS;
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if (held.is(Items.FLINT_AND_STEEL) || held.is(Items.FIRE_CHARGE)) {
            return super.useWithoutItem(state, world, pos, player, hit);
        }
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof MenuProvider factory) {
            if (!player.mayBuild() || !world.mayInteract(player, pos)) {
                return InteractionResult.FAIL;
            }
            player.openMenu(factory);
        }
        return InteractionResult.SUCCESS;
    }

    @Override public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }
}
