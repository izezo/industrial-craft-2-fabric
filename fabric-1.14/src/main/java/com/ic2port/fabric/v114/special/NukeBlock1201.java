package com.ic2port.fabric.v114.special;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModSounds1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.container.NameableContainerFactory;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.config.Ic2Config1201;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import net.minecraft.entity.LivingEntity;

import net.minecraft.world.explosion.Explosion;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** IC2 Nuke block with configurable explosive/fuel payload GUI and dynamic blast scaling. */
public final class NukeBlock1201 extends ExplosiveBlock1201 implements BlockEntityProvider {
    private static final class WorldPos {
    private final net.minecraft.world.dimension.DimensionType dim;
    private final BlockPos pos;
    private WorldPos(net.minecraft.world.dimension.DimensionType dim, BlockPos pos) {
        this.dim = dim;
        this.pos = pos;
    }
    public net.minecraft.world.dimension.DimensionType dim() { return this.dim; }
    public BlockPos pos() { return this.pos; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof WorldPos)) return false;
        WorldPos that = (WorldPos) o;
        return java.util.Objects.equals(this.dim, that.dim) && java.util.Objects.equals(this.pos, that.pos);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.dim, this.pos); }
    @Override public String toString() { return "WorldPos[dim=" + this.dim + ", pos=" + this.pos + "]"; }
}
    private static final class ChainPayload {
    private final float power;
    private final int radiationRange;
    private final UUID placer;
    private final long createdAtTick;
    private ChainPayload(float power, int radiationRange, UUID placer, long createdAtTick) {
        this.power = power;
        this.radiationRange = radiationRange;
        this.placer = placer;
        this.createdAtTick = createdAtTick;
    }
    public float power() { return this.power; }
    public int radiationRange() { return this.radiationRange; }
    public UUID placer() { return this.placer; }
    public long createdAtTick() { return this.createdAtTick; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChainPayload)) return false;
        ChainPayload that = (ChainPayload) o;
        return java.util.Objects.equals(this.power, that.power) && java.util.Objects.equals(this.radiationRange, that.radiationRange) && java.util.Objects.equals(this.placer, that.placer);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.power, this.radiationRange, this.placer); }
    @Override public String toString() { return "ChainPayload[power=" + this.power + ", radiationRange=" + this.radiationRange + ", placer=" + this.placer + "]"; }
}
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
        net.minecraft.world.dimension.DimensionType dim = world.getDimension().getType();
        CHAIN_PAYLOADS.entrySet().removeIf(e -> java.util.Objects.equals(e.getKey().dim(), dim));
    }

    public static boolean hasPendingChainPayload(World world, BlockPos pos) {
        if (world == null || world.isClient || pos == null) return false;
        ChainPayload cached = CHAIN_PAYLOADS.get(new WorldPos(world.getDimension().getType(), pos.toImmutable()));
        return cached != null && Math.abs(world.getTime() - cached.createdAtTick()) <= 40L;
    }

    public static void prepareChainDetonation(World world, BlockPos pos) {
        if (world == null || world.isClient || pos == null) return;
        if (!com.ic2port.fabric.v114.config.Ic2Config1201.get().enableNuke()) return;
        if (world.getBlockEntity(pos) instanceof NukeBlockEntity1201) { NukeBlockEntity1201 nuke = (NukeBlockEntity1201) (world.getBlockEntity(pos)); 
            float power = nuke.computeBlastPower();
            if (power >= 0.0f) {
                long nowTick = world.getTime();
                CHAIN_PAYLOADS.entrySet().removeIf(e -> Math.abs(nowTick - e.getValue().createdAtTick()) > 40L);
                CHAIN_PAYLOADS.put(new WorldPos(world.getDimension().getType(), pos.toImmutable()), new ChainPayload(power, nuke.computeRadiationRange(), nuke.placerUuid(), nowTick));
            }
        }
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state,
            @org.jetbrains.annotations.Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient && placer instanceof PlayerEntity
                && world.getBlockEntity(pos) instanceof NukeBlockEntity1201) { PlayerEntity p = (PlayerEntity) (placer); NukeBlockEntity1201 nuke = (NukeBlockEntity1201) (world.getBlockEntity(pos)); 
            nuke.setPlacerUuid(p.getUuid());
        }
    }

    @Override
    public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new NukeBlockEntity1201();
    }

    @Override
    public boolean prime(World world, BlockPos pos, boolean chain) {
        return prime(world, pos, chain, null);
    }

    @Override
    public boolean prime(World world, BlockPos pos, boolean chain,
            @org.jetbrains.annotations.Nullable PlayerEntity actor) {
        if (world.isClient || !com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(pos), this)
                || !Ic2Config1201.get().enableNuke()) return false;
        if (actor != null && !com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                world, actor, pos, world.getBlockState(pos), world.getBlockEntity(pos))) {
            return false;
        }
        ChainPayload payload = computeAndClearNuke(world, pos);
        if (payload.power() < 0.0f) return false;
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        int fuse = chain ? 20 + world.random.nextInt(30) : 300;
        ExplosiveEntity1201 entity = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world);
        com.ic2port.fabric.v114.util.Misc116.setPos(entity, com.ic2port.fabric.v114.util.Misc116.ofBottomCenter(pos));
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

    @Override
    public void onDestroyedByExplosion(World world, BlockPos pos, Explosion explosion) {
        if (world.isClient || !Ic2Config1201.get().enableNuke()) return;
        ChainPayload payload = computeAndClearNuke(world, pos);
        if (payload.power() < 0.0f) return;
        int fuse = 20 + world.random.nextInt(30);
        ExplosiveEntity1201 entity = spawn(world, com.ic2port.fabric.v114.util.Misc116.ofBottomCenter(pos), Vec3d.ZERO, payload.power(),
                fuse, false, false, false);
        entity.configureNuke(payload.power(), fuse, payload.radiationRange());
        UUID chainPlacer = ExplosiveBlock1201.CHAIN_PLACER.get();
        entity.setPlacerUuid(chainPlacer != null ? chainPlacer : payload.placer());
    }

    private ChainPayload computeAndClearNuke(World world, BlockPos pos) {
        float limit = Math.max(0.0f, Ic2Config1201.get().nukeExplosionPowerLimit());
        ChainPayload cached = CHAIN_PAYLOADS.remove(new WorldPos(world.getDimension().getType(), pos.toImmutable()));
        if (cached != null && Math.abs(world.getTime() - cached.createdAtTick()) <= 40L) {
            if (cached.power() >= 0.0f && world.getBlockEntity(pos) instanceof NukeBlockEntity1201) {
                ((NukeBlockEntity1201) world.getBlockEntity(pos)).clear();
            }
            return new ChainPayload(cached.power() < 0.0f ? -1.0f : Math.min(limit, cached.power()),
                    cached.radiationRange(), cached.placer(), cached.createdAtTick());
        }
        float blastPower = -1.0f;
        int radRange = 0;
        UUID placer = null;
        if (world.getBlockEntity(pos) instanceof NukeBlockEntity1201) { NukeBlockEntity1201 nuke = (NukeBlockEntity1201) (world.getBlockEntity(pos)); 
            blastPower = nuke.computeBlastPower();
            radRange = nuke.computeRadiationRange();
            placer = nuke.placerUuid();
            if (blastPower >= 0.0f) {
                nuke.clear();
            }
        }
        return new ChainPayload(blastPower, radRange, placer, world.getTime());
    }

    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {


        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;


    }


    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (UtilityToolItem1201.isBlockBypassTool(held)) {
            return ActionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            if (world.isClient) return player.isSneaking() ? ActionResult.SUCCESS : ActionResult.PASS;
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (com.ic2port.fabric.v114.util.Misc116.isOf(held, Items.FLINT_AND_STEEL) || com.ic2port.fabric.v114.util.Misc116.isOf(held, Items.FIRE_CHARGE)) {
            return super.onUse(state, world, pos, player, hand, hit);
        }
        if (!world.isClient && world.getBlockEntity(pos) instanceof NameableContainerFactory) { NameableContainerFactory factory = (NameableContainerFactory) (world.getBlockEntity(pos)); 
            if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) {
                return ActionResult.FAIL;
            }
            player.openContainer(factory);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void onBlockRemoved(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock()) && world.getBlockEntity(pos) instanceof NukeBlockEntity1201) { NukeBlockEntity1201 nuke = (NukeBlockEntity1201) (world.getBlockEntity(pos)); 
            if (hasPendingChainPayload(world, pos)) {
                nuke.clear();
            } else {
                ItemScatterer.spawn(world, pos, nuke);
            }
        }
        super.onBlockRemoved(state, world, pos, newState, moved);
    }
}
