package com.ic2port.fabric.v121.special;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModSounds1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import com.ic2port.fabric.v121.config.Ic2Config1201;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.explosion.Explosion;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** IC2 Nuke block with configurable explosive/fuel payload GUI and dynamic blast scaling. */
public final class NukeBlock1201 extends ExplosiveBlock1201 implements BlockEntityProvider {
    private record WorldPos(RegistryKey<World> dim, BlockPos pos) { }
    private record ChainPayload(float power, int radiationRange, @org.jetbrains.annotations.Nullable UUID placer, long createdAtTick) { }
    private static final Map<WorldPos, ChainPayload> CHAIN_PAYLOADS =
            new ConcurrentHashMap<>();

    public NukeBlock1201(Settings settings) {
        super(settings, 16.0f, 300);
    }

    public static void clearAllState() {
        CHAIN_PAYLOADS.clear();
    }

    public static void clearWorld(World world) {
        if (world == null) return;
        RegistryKey<World> dim = world.getRegistryKey();
        CHAIN_PAYLOADS.entrySet().removeIf(e -> java.util.Objects.equals(e.getKey().dim(), dim));
    }

    public static boolean hasPendingChainPayload(World world, BlockPos pos) {
        if (world == null || world.isClient || pos == null) return false;
        ChainPayload cached = CHAIN_PAYLOADS.get(new WorldPos(world.getRegistryKey(), pos.toImmutable()));
        return cached != null && Math.abs(world.getTime() - cached.createdAtTick()) <= 40L;
    }

    public static void prepareChainDetonation(World world, BlockPos pos) {
        if (world == null || world.isClient || pos == null) return;
        if (!com.ic2port.fabric.v121.config.Ic2Config1201.get().enableNuke()) return;
        if (world.getBlockEntity(pos) instanceof NukeBlockEntity1201 nuke) {
            float power = nuke.computeBlastPower();
            if (power >= 0.0f) {
                long nowTick = world.getTime();
                CHAIN_PAYLOADS.entrySet().removeIf(e -> Math.abs(nowTick - e.getValue().createdAtTick()) > 40L);
                CHAIN_PAYLOADS.put(new WorldPos(world.getRegistryKey(), pos.toImmutable()), new ChainPayload(power, nuke.computeRadiationRange(), nuke.placerUuid(), nowTick));
            }
        }
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state,
            @org.jetbrains.annotations.Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient && placer instanceof PlayerEntity p
                && world.getBlockEntity(pos) instanceof NukeBlockEntity1201 nuke) {
            nuke.setPlacerUuid(p.getUuid());
        }
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new NukeBlockEntity1201(pos, state);
    }

    @Override
    public boolean prime(World world, BlockPos pos, boolean chain) {
        return prime(world, pos, chain, null);
    }

    @Override
    public boolean prime(World world, BlockPos pos, boolean chain,
            @org.jetbrains.annotations.Nullable PlayerEntity actor) {
        if (world.isClient || !world.getBlockState(pos).isOf(this)
                || !Ic2Config1201.get().enableNuke()) return false;
        if (actor != null && !com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                world, actor, pos, world.getBlockState(pos), world.getBlockEntity(pos))) {
            return false;
        }
        ChainPayload payload = computeAndClearNuke(world, pos);
        if (payload.power() < 0.0f) return false;
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        int fuse = chain ? 20 + world.random.nextInt(30) : 300;
        ExplosiveEntity1201 entity = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world);
        entity.setPosition(Vec3d.ofBottomCenter(pos));
        entity.setVelocity(Vec3d.ZERO);
        entity.configureNuke(payload.power(), fuse, payload.radiationRange());
        if (actor != null) {
            entity.setPlacer(actor);
        } else if (payload.placer() != null) {
            entity.setPlacerUuid(payload.placer());
        }
        world.spawnEntity(entity);
        world.playSound(null, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                net.minecraft.sound.SoundEvents.ENTITY_TNT_PRIMED, net.minecraft.sound.SoundCategory.BLOCKS, 1, 1);
        return true;
    }

    //? if <1.21.2 {
    @Override
    public void onDestroyedByExplosion(World world, BlockPos pos, Explosion explosion) {
        if (world.isClient || !Ic2Config1201.get().enableNuke()) return;
        ChainPayload payload = computeAndClearNuke(world, pos);
        if (payload.power() < 0.0f) return;
        int fuse = 20 + world.random.nextInt(30);
        ExplosiveEntity1201 entity = spawn(world, Vec3d.ofBottomCenter(pos), Vec3d.ZERO, payload.power(),
                fuse, false, false, false);
        entity.configureNuke(payload.power(), fuse, payload.radiationRange());
        UUID chainPlacer = ExplosiveBlock1201.CHAIN_PLACER.get();
        entity.setPlacerUuid(chainPlacer != null ? chainPlacer : payload.placer());
    }
    //? } else {
    /*@Override
    public void onDestroyedByExplosion(net.minecraft.server.world.ServerWorld world, BlockPos pos, Explosion explosion) {
        if (!Ic2Config1201.get().enableNuke()) return;
        ChainPayload payload = computeAndClearNuke(world, pos);
        if (payload.power() < 0.0f) return;
        int fuse = 20 + world.random.nextInt(30);
        ExplosiveEntity1201 entity = spawn(world, Vec3d.ofBottomCenter(pos), Vec3d.ZERO, payload.power(),
                fuse, false, false, false);
        entity.configureNuke(payload.power(), fuse, payload.radiationRange());
        UUID chainPlacer = ExplosiveBlock1201.CHAIN_PLACER.get();
        entity.setPlacerUuid(chainPlacer != null ? chainPlacer : payload.placer());
    }*/
    //? }

    private ChainPayload computeAndClearNuke(World world, BlockPos pos) {
        float limit = Math.max(0.0f, Ic2Config1201.get().nukeExplosionPowerLimit());
        ChainPayload cached = CHAIN_PAYLOADS.remove(new WorldPos(world.getRegistryKey(), pos.toImmutable()));
        if (cached != null && Math.abs(world.getTime() - cached.createdAtTick()) <= 40L) {
            if (cached.power() >= 0.0f && world.getBlockEntity(pos) instanceof NukeBlockEntity1201 nuke) {
                nuke.clear();
            }
            return new ChainPayload(cached.power() < 0.0f ? -1.0f : Math.min(limit, cached.power()),
                    cached.radiationRange(), cached.placer(), cached.createdAtTick());
        }
        float blastPower = -1.0f;
        int radRange = 0;
        UUID placer = null;
        if (world.getBlockEntity(pos) instanceof NukeBlockEntity1201 nuke) {
            blastPower = nuke.computeBlastPower();
            radRange = nuke.computeRadiationRange();
            placer = nuke.placerUuid();
            if (blastPower >= 0.0f) {
                nuke.clear();
            }
        }
        return new ChainPayload(blastPower, radRange, placer, world.getTime());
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
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            if (world.isClient) return player.isSneaking() ? ActionResult.SUCCESS : ActionResult.PASS;
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (held.isOf(Items.FLINT_AND_STEEL) || held.isOf(Items.FIRE_CHARGE)) {
            return super.onUse(state, world, pos, player, hand, hit);
        }
        if (hand == Hand.MAIN_HAND && held.isEmpty()) {
            ItemStack off = player.getStackInHand(Hand.OFF_HAND);
            if (off.isOf(Items.FLINT_AND_STEEL) || off.isOf(Items.FIRE_CHARGE)) {
                return super.onUse(state, world, pos, player, Hand.OFF_HAND, hit);
            }
        }
        if (!world.isClient && world.getBlockEntity(pos) instanceof NamedScreenHandlerFactory factory) {
            if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) {
                return ActionResult.FAIL;
            }
            player.openHandledScreen(factory);
        }
        return ActionResult.SUCCESS;
    }

    //? if <1.21.5 {
    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof NukeBlockEntity1201 nuke) {
            if (hasPendingChainPayload(world, pos)) {
                nuke.clear();
            } else {
                ItemScatterer.spawn(world, pos, nuke);
            }
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
    //? } else {
    /*@Override public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        super.onStateReplaced(state, world, pos, moved);
    }*/
    //? }
}
