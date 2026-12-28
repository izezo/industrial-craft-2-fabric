package com.ic2port.fabric.v26.special;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.ic2port.fabric.v26.ModSounds1201;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.item.ElectricWrenchItem1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Registered primed explosive; fuse, strength, radiation range and defusal match IC2. */
public final class ExplosiveEntity1201 extends PrimedTnt {
    public static final byte KIND_ITNT = 0;
    public static final byte KIND_NUKE = 1;
    public static final byte KIND_DYNAMITE = 2;
    public static final byte KIND_FLUID_DYNAMITE = 3;

    private static final EntityDataAccessor<Boolean> TRACKED_STICKY =
            SynchedEntityData.defineId(ExplosiveEntity1201.class,
                    EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> TRACKED_STUCK =
            SynchedEntityData.defineId(ExplosiveEntity1201.class,
                    EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> TRACKED_KIND =
            SynchedEntityData.defineId(ExplosiveEntity1201.class,
                    EntityDataSerializers.BYTE);

    private float power = 4;
    private boolean sticky;
    private boolean stuck;
    private boolean underwater;
    private byte blockKind = KIND_ITNT;
    private int radiationRange = 0;
    @org.jetbrains.annotations.Nullable
    private UUID placerUuid;
    @org.jetbrains.annotations.Nullable
    private Player placerRef;

    public ExplosiveEntity1201(EntityType<? extends PrimedTnt> type, Level world) { super(type, world); }

    @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TRACKED_STICKY, false);
        builder.define(TRACKED_STUCK, false);
        builder.define(TRACKED_KIND, KIND_ITNT);
    }

    public void configure(float strength, int fuse, boolean stickyFlag) {
        configure(strength, fuse, stickyFlag, stickyFlag, false);
    }

    public void configure(float strength, int fuse, boolean stickyFlag, boolean stuckFlag, boolean underwaterFlag) {
        power = Float.isFinite(strength) ? Math.max(0.0f, strength) : 0.0f;
        setFuse(fuse);
        sticky = stickyFlag;
        stuck = stuckFlag;
        underwater = underwaterFlag;
        this.entityData.set(TRACKED_STICKY, stickyFlag);
        this.entityData.set(TRACKED_STUCK, stuckFlag);
    }

    public void configureNuke(float strength, int fuse, int radRange) {
        configure(strength, fuse, false, false, false);
        this.radiationRange = Math.max(0, radRange);
        setBlockKind(KIND_NUKE);
    }

    public float power() { return power; }
    public boolean sticky() { return com.ic2port.fabric.v26.util.World121.entityWorld(this).isClientSide() ? this.entityData.get(TRACKED_STICKY) : sticky; }
    public boolean stuck() { return com.ic2port.fabric.v26.util.World121.entityWorld(this).isClientSide() ? this.entityData.get(TRACKED_STUCK) : stuck; }
    public boolean underwater() { return underwater; }
    public byte blockKind() { return com.ic2port.fabric.v26.util.World121.entityWorld(this).isClientSide() ? this.entityData.get(TRACKED_KIND) : blockKind; }
    public void setBlockKind(byte kind) {
        this.blockKind = kind;
        this.entityData.set(TRACKED_KIND, kind);
    }
    public boolean isNuke() { return blockKind() == KIND_NUKE; }
    public int radiationRange() { return radiationRange; }
    @org.jetbrains.annotations.Nullable
    public UUID placerUuid() { return placerUuid; }
    public void setPlacerUuid(@org.jetbrains.annotations.Nullable UUID uuid) { this.placerUuid = uuid; }
    public void setPlacer(@org.jetbrains.annotations.Nullable Player player) {
        this.placerRef = (player instanceof net.minecraft.server.level.ServerPlayer) ? null : player;
        this.placerUuid = player == null ? null : player.getUUID();
    }
    @org.jetbrains.annotations.Nullable
    public Player resolvePlacer(Level world) {
        if (placerUuid != null && world instanceof ServerLevel sw && sw.getServer() != null) {
            Player online = sw.getServer().getPlayerList().getPlayer(placerUuid);
            if (online != null) return online;
        }
        if (placerRef != null && !(placerRef instanceof net.minecraft.server.level.ServerPlayer)) {
            return placerRef;
        }
        return null;
    }

    @Override public boolean isNoGravity() {
        return (sticky() && stuck()) || super.isNoGravity();
    }

    @Override public boolean isPickable() {
        return !isRemoved() && isNuke();
    }

    @Override public InteractionResult interact(Player player, InteractionHand hand, net.minecraft.world.phys.Vec3 location) {
        if (!isNuke() || isRemoved()) return super.interact(player, hand, location);
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof WrenchItem1201)) {
            return super.interact(player, hand, location);
        }
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                com.ic2port.fabric.v26.util.World121.entityWorld(this), player, blockPosition())) {
            return InteractionResult.FAIL;
        }
        if (held.getItem() instanceof ElectricWrenchItem1201
                && !ElectricWrenchItem1201.hasCharge(held, false)) {
            return InteractionResult.FAIL;
        }
        if (!com.ic2port.fabric.v26.util.World121.entityWorld(this).isClientSide()) {
            if (held.getItem() instanceof ElectricWrenchItem1201) {
                ElectricWrenchItem1201.consumeUse(held, false);
            } else if (!player.getAbilities().instabuild) {
                held.hurtAndBreak(1, player, com.ic2port.fabric.v26.util.World121.slotForHand(hand));
            }
            com.ic2port.fabric.v26.util.World121.entityWorld(this).playSound(null, getX(), getY(), getZ(),
                    ModSounds1201.WRENCH,
                    SoundSource.PLAYERS, 0.8f, 1.0f);
            if (com.ic2port.fabric.v26.util.World121.entityWorld(this) instanceof ServerLevel swd) spawnAtLocation(swd, com.ic2port.fabric.v26.ModItems1201.byId("nuke"));
            discard();
        }
        return com.ic2port.fabric.v26.util.Use121.success(com.ic2port.fabric.v26.util.World121.entityWorld(this).isClientSide());
    }

    @Override public void tick() {
        // TntEntity's private explosion method has a fixed strength. Handle its final tick here.
        if (getFuse() <= 1) {
            discard();
            if (!com.ic2port.fabric.v26.util.World121.entityWorld(this).isClientSide()) {
                if (isNuke() && !Ic2Config1201.get().enableNuke()) {
                    return;
                }
                Level world = com.ic2port.fabric.v26.util.World121.entityWorld(this);
                if (isNuke() || power >= 16.0f) {
                    world.playSound(null, getX(), getY(), getZ(),
                            ModSounds1201.NUKE_EXPLOSION,
                            SoundSource.BLOCKS, 4.0f, 1.0f);
                }
                if (radiationRange > 0 && Ic2Config1201.get().enableRadiation()) {
                    double radRadius = Math.min(128.0, radiationRange);
                    AABB radBox = getBoundingBox().inflate(radRadius);
                    Player radActor = resolvePlacer(world);
                    boolean radHasPlacer = placerUuid != null;
                    for (LivingEntity living : world.getEntitiesOfClass(LivingEntity.class, radBox, e -> e.isAlive())) {
                        double distSq = living.distanceToSqr(this);
                        if (distSq > radRadius * radRadius) continue;
                        if (living instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
                        if (RadiationStatusEffect1201.hasHazmatProtection(living)) {
                            continue;
                        }
                        BlockPos livingPos = living.blockPosition();
                        if (!canAffectPositionForExplosion(world, radActor, radHasPlacer, livingPos, world.getBlockState(livingPos), world.getBlockEntity(livingPos))) {
                            continue;
                        }
                        int durationTicks = Math.max(200,
                                (int) (600.0 * (1.0 - Math.sqrt(distSq) / (radRadius + 1.0)) + 200.0));
                        int amp = distSq <= (radRadius * 0.5) * (radRadius * 0.5) ? 1 : 0;
                        living.addEffect(new MobEffectInstance(
                                RadiationStatusEffect1201.RADIATION, durationTicks, amp));
                    }
                }
                if (underwater && (isUnderWater() || isInWater())) {
                    int rad = Math.max(2, (int) Math.ceil(power + 1.0f));
                    BlockPos center = blockPosition();
                    Player underwaterActor = resolvePlacer(world);
                    boolean underwaterHasPlacer = placerUuid != null;
                    for (int dx = -rad; dx <= rad; dx++) {
                        for (int dy = -rad; dy <= rad; dy++) {
                            for (int dz = -rad; dz <= rad; dz++) {
                                if (dx * dx + dy * dy + dz * dz > rad * rad) continue;
                                BlockPos p = center.offset(dx, dy, dz);
                                if (!world.hasChunkAt(p) || !world.getWorldBorder().isWithinBounds(p)) continue;
                                var st = world.getBlockState(p);
                                if (st.isAir()) continue;
                                var be = world.getBlockEntity(p);
                                if (!canAffectPositionForExplosion(world, underwaterActor, underwaterHasPlacer, p, st, be)) {
                                    continue;
                                }
                                if (be instanceof SpecialMachineBlockEntity1201 special
                                        && (special.isSafe() || special.isTrade() || special.isWirelessTrade())) {
                                    continue;
                                }
                                if (be instanceof LogisticsBlockEntity1201 log
                                        && "energy_o_mat".equals(log.machineId())) {
                                    continue;
                                }
                                float hardness = st.getDestroySpeed(world, p);
                                float blastRes = st.getBlock().getExplosionResistance();
                                if (!st.getFluidState().isEmpty() && st.getBlock() instanceof LiquidBlock) {
                                    world.setBlock(p, Blocks.AIR.defaultBlockState(),
                                            Block.UPDATE_ALL);
                                } else if (hardness >= 0 && blastRes <= Math.max(15.0f, power * 4.0f)
                                        && hardness <= 4.0f) { /* LOW-FDYN */
                                    world.destroyBlock(p, true, this);
                                }
                            }
                        }
                    }
                }
                if (power <= 0.0f) return;
                if (blockKind() == KIND_ITNT && !isNuke()) {
                    createDropRateExplosion(world, this, getX(), getY() + .0625, getZ(), power, 0.90f, 0.30f);
                } else if (blockKind() == KIND_DYNAMITE || blockKind() == KIND_FLUID_DYNAMITE) {
                    createDropRateExplosion(world, this, getX(), getY() + .0625, getZ(), power, 1.0f, 1.0f);
                } else {
                    createProtectedExplosion(world, this, getX(), getY() + .0625, getZ(), power, Math.min(1.0f, 1.0f / Math.max(1.0f, power)), 1.0f, false);
                }
            }
            return;
        }
        if (sticky() && stuck()) {
            baseTick();
            setDeltaMovement(Vec3.ZERO);
            setFuse(getFuse() - 1);
            if (com.ic2port.fabric.v26.util.World121.entityWorld(this).isClientSide()) com.ic2port.fabric.v26.util.World121.entityWorld(this).addParticle(ParticleTypes.SMOKE, getX(), getY() + .5, getZ(), 0, 0, 0);
            return;
        }
        super.tick();
        if (sticky() && (horizontalCollision || verticalCollision || onGround())) {
            stuck = true;
            this.entityData.set(TRACKED_STUCK, true);
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput view) {
        super.addAdditionalSaveData(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2EntityNbt(_ic2Nbt);
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2EntityNbt(CompoundTag nbt) {nbt.putFloat("power", power);
        nbt.putBoolean("sticky", sticky);
        nbt.putBoolean("stuck", stuck);
        nbt.putBoolean("underwater", underwater);
        nbt.putByte("blockKind", blockKind);
        nbt.putInt("radiationRange", radiationRange);
        if (placerUuid != null) com.ic2port.fabric.v26.util.Nbt121.putUuid(nbt, "placer", placerUuid);
    }

    /** Custom explosion handler with exact block drop chance (iTNT=90%, Explosive Laser=85%) and entity damage scaling. */
    public static void createDropRateExplosion(Level world, Entity source, double x, double y, double z,
            float power, float dropChance, float entityDamageScale) {
        createProtectedExplosion(world, source, x, y, z, power, dropChance, entityDamageScale, false);
    }

    private static boolean canAffectPositionForExplosion(Level world,
            @org.jetbrains.annotations.Nullable Player actor, boolean hasKnownPlacerUuid,
            BlockPos pos, net.minecraft.world.level.block.state.BlockState st,
            @org.jetbrains.annotations.Nullable net.minecraft.world.level.block.entity.BlockEntity be) {
        if (actor != null) {
            return com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, actor, pos, st, be);
        }
        if (hasKnownPlacerUuid) return false;
        return ExplosiveBlock1201.canModifyWithoutActor(world, pos);
    }

    /** Protected explosion handler enforcing WorldBorder, spawn protection, safe/trade/energy_o_mat blocks, and claim veto. */
    public static void createProtectedExplosion(Level world, Entity source, double x, double y, double z,
            float power, float dropChance, float entityDamageScale, boolean createFire) {
        createProtectedExplosion(world, source, null, x, y, z, power, dropChance, entityDamageScale, createFire);
    }

    /** Protected explosion handler with optional explicit owner UUID for claim veto (e.g. reactor meltdown). */
    public static void createProtectedExplosion(Level world, Entity source,
            @org.jetbrains.annotations.Nullable UUID explicitOwnerUuid,
            double x, double y, double z,
            float power, float dropChance, float entityDamageScale, boolean createFire) {
        if (world.isClientSide()) return;
        world.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.BLOCKS, 4.0f,
                (1.0f + (world.getRandom().nextFloat() - world.getRandom().nextFloat()) * 0.2f) * 0.7f);
        if (world instanceof ServerLevel sw) {
            sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 1.0, 0.0, 0.0, 0.0);
        }
        UUID effectivePlacerUuid = explicitOwnerUuid != null ? explicitOwnerUuid
                : (source instanceof ExplosiveEntity1201 se ? se.placerUuid() : null);
        Player actor = source instanceof Player p ? p
                : (source instanceof ExplosiveEntity1201 exp ? exp.resolvePlacer(world) : null);
        if (actor == null && explicitOwnerUuid != null && world instanceof ServerLevel swOwner && swOwner.getServer() != null) {
            actor = swOwner.getServer().getPlayerList().getPlayer(explicitOwnerUuid);
        }
        boolean hasKnownPlacerUuid = effectivePlacerUuid != null;
        double dmgRadius = power * 2.0;
        AABB box = new AABB(
                x - dmgRadius, y - dmgRadius, z - dmgRadius,
                x + dmgRadius, y + dmgRadius, z + dmgRadius);
        LivingEntity expAttacker = source instanceof LivingEntity l ? l : actor; /* BUG-40 */
        var dmgSrc = world.damageSources().explosion(source, expAttacker);
        Vec3 origin = new Vec3(x, y, z);
        var explosionCtx = new net.minecraft.world.level.ServerExplosion(
                (ServerLevel) world, source, null, null, origin, power, false,
                net.minecraft.world.level.Explosion.BlockInteraction.KEEP);
        for (Entity entity : world.getEntities(source, box)) {
            if (entity.ignoreExplosion(explosionCtx)) continue;
            BlockPos entityPos = entity.blockPosition();
            if (!canAffectPositionForExplosion(world, actor, hasKnownPlacerUuid, entityPos, world.getBlockState(entityPos), world.getBlockEntity(entityPos))) {
                continue;
            }
            double dist = Math.sqrt(entity.distanceToSqr(x, y, z)) / dmgRadius;
            if (dist <= 1.0) {
                // Simple wall-occlusion check matching vanilla explosion resistance shielding
                Vec3 targetPt = new Vec3(entity.getX(), entity.getY(0.5), entity.getZ());
                BlockPos hitPos = null;
                var occ = world.clip(new net.minecraft.world.level.ClipContext(
                        origin, targetPt,
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                        entity));
                if (occ.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                    hitPos = occ.getBlockPos();
                    var occState = world.getBlockState(hitPos);
                    if (occState.getDestroySpeed(world, hitPos) < 0.0f
                            || occState.getBlock().getExplosionResistance() >= Math.max(25.0f, power * 4.5f)) {
                        continue;
                    }
                }
                double impact = (1.0 - dist);
                float dmg = (float) ((impact * impact + impact) * 7.0 * power * entityDamageScale + 1.0 * entityDamageScale);
                com.ic2port.fabric.v26.util.Damage121.damage(entity, world, dmgSrc, dmg);
            }
        }
        Set<BlockPos> affected = new HashSet<>();
        for (int gx = 0; gx < 16; gx++) {
            for (int gy = 0; gy < 16; gy++) {
                for (int gz = 0; gz < 16; gz++) {
                    if (gx != 0 && gx != 15 && gy != 0 && gy != 15 && gz != 0 && gz != 15) continue;
                    double dx = (double) gx / 15.0 * 2.0 - 1.0;
                    double dy = (double) gy / 15.0 * 2.0 - 1.0;
                    double dz = (double) gz / 15.0 * 2.0 - 1.0;
                    double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    dx /= len;
                    dy /= len;
                    dz /= len;
                    float rayPower = power * (0.7f + world.getRandom().nextFloat() * 0.6f);
                    double rx = x;
                    double ry = y;
                    double rz = z;
                    while (rayPower > 0.0f) {
                        BlockPos p = BlockPos.containing(rx, ry, rz);
                        if (!world.isInWorldBounds(p) || !world.hasChunkAt(p) || !world.getWorldBorder().isWithinBounds(p)) break;
                        var st = world.getBlockState(p);
                        var fl = st.getFluidState();
                        float resistance = Math.max(fl.isEmpty() ? 0.0f : fl.getExplosionResistance(), st.getBlock().getExplosionResistance());
                        if (!st.isAir() || !fl.isEmpty()) {
                            if (st.getDestroySpeed(world, p) < 0.0f) break;
                            rayPower -= (Math.max(0.0f, resistance) + 0.3f) * 0.3f;
                        }
                        if (rayPower > 0.0f && !st.isAir()) {
                            var be = world.getBlockEntity(p);
                            boolean protectedTile = (be instanceof SpecialMachineBlockEntity1201 special
                                    && (special.isSafe() || special.isTrade() || special.isWirelessTrade()))
                                    || (be instanceof LogisticsBlockEntity1201 log
                                    && "energy_o_mat".equals(log.machineId()));
                            if (protectedTile || resistance >= Math.max(25.0f, power * 4.5f)) {
                                break;
                            }
                            affected.add(p);
                        }
                        rx += dx * 0.3;
                        ry += dy * 0.3;
                        rz += dz * 0.3;
                        rayPower -= 0.225f;
                    }
                }
            }
        }
        for (BlockPos p : affected) {
            var st = world.getBlockState(p);
            if (st.isAir()) continue;
            var be = world.getBlockEntity(p);
            if (!canAffectPositionForExplosion(world, actor, hasKnownPlacerUuid, p, st, be)) {
                continue;
            }
            if (st.getBlock() instanceof ExplosiveBlock1201 exp) {
                if (st.getBlock() instanceof NukeBlock1201) {
                    if (!Ic2Config1201.get().enableNuke()) continue;
                    NukeBlock1201.prepareChainDetonation(world, p);
                }
                world.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                if (world instanceof ServerLevel swExp) {
                    java.util.UUID chainUuid = effectivePlacerUuid != null ? effectivePlacerUuid : (actor != null ? actor.getUUID() : null);
                    java.util.UUID prevChain = ExplosiveBlock1201.CHAIN_PLACER.get();
                    ExplosiveBlock1201.CHAIN_PLACER.set(chainUuid);
                    try {
                        exp.wasExploded(swExp, p, null);
                    } finally {
                        if (prevChain != null) ExplosiveBlock1201.CHAIN_PLACER.set(prevChain);
                        else ExplosiveBlock1201.CHAIN_PLACER.remove();
                    }
                }
                continue;
            }
            if (st.is(Blocks.TNT)) {
                world.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                var primed = new net.minecraft.world.entity.item.PrimedTnt(world, p.getX() + 0.5, p.getY(), p.getZ() + 0.5,
                        expAttacker);
                primed.setFuse((short) (world.getRandom().nextInt(20) + 10));
                world.addFreshEntity(primed);
                continue;
            }
            boolean shouldDrop = world.getRandom().nextFloat() < dropChance;
            if (world instanceof ServerLevel sw && shouldDrop) {
                var drops = Block.getDrops(st, sw, p, be, source, ItemStack.EMPTY);
                world.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                for (ItemStack drop : drops) {
                    Block.popResource(world, p, drop);
                }
            } else {
                world.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            if (createFire && world.getRandom().nextInt(3) == 0 && world.getBlockState(p).isAir() && Blocks.FIRE.defaultBlockState().canSurvive(world, p)) {
                world.setBlock(p, Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput view) {
        super.readAdditionalSaveData(view);
        readIc2EntityNbt(com.ic2port.fabric.v26.util.View121.toNbt(view));
    }
    private void readIc2EntityNbt(CompoundTag nbt) {blockKind = nbt.contains("blockKind") ? com.ic2port.fabric.v26.util.Nbt121.getByte(nbt, "blockKind") : KIND_ITNT;
        float cap = blockKind == KIND_NUKE ? Ic2Config1201.get().nukeExplosionPowerLimit() : 64.0f;
        float rawPower = nbt.contains("power") ? com.ic2port.fabric.v26.util.Nbt121.getFloat(nbt, "power") : 4.0f;
        power = Float.isFinite(rawPower) ? Math.max(0.0f, Math.min(cap, rawPower)) : 0.0f;
        sticky = com.ic2port.fabric.v26.util.Nbt121.getBoolean(nbt, "sticky");
        stuck = nbt.contains("stuck") ? com.ic2port.fabric.v26.util.Nbt121.getBoolean(nbt, "stuck") : sticky;
        underwater = com.ic2port.fabric.v26.util.Nbt121.getBoolean(nbt, "underwater");
        radiationRange = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "radiationRange"));
        placerUuid = com.ic2port.fabric.v26.util.Nbt121.containsUuid(nbt, "placer") ? com.ic2port.fabric.v26.util.Nbt121.getUuid(nbt, "placer") : null;
        this.entityData.set(TRACKED_STICKY, sticky);
        this.entityData.set(TRACKED_STUCK, stuck);
        this.entityData.set(TRACKED_KIND, blockKind);
    }
}
