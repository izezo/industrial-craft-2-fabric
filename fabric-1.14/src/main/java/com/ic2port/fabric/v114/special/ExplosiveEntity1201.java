package com.ic2port.fabric.v114.special;

import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.ModSounds1201;
import com.ic2port.fabric.v114.config.Ic2Config1201;
import com.ic2port.fabric.v114.item.ElectricWrenchItem1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Registered primed explosive; fuse, strength, radiation range and defusal match IC2. */
public final class ExplosiveEntity1201 extends TntEntity {
    public static final byte KIND_ITNT = 0;
    public static final byte KIND_NUKE = 1;
    public static final byte KIND_DYNAMITE = 2;
    public static final byte KIND_FLUID_DYNAMITE = 3;

    private static final TrackedData<Boolean> TRACKED_STICKY =
            DataTracker.registerData(ExplosiveEntity1201.class,
                    TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> TRACKED_STUCK =
            DataTracker.registerData(ExplosiveEntity1201.class,
                    TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Byte> TRACKED_KIND =
            DataTracker.registerData(ExplosiveEntity1201.class,
                    TrackedDataHandlerRegistry.BYTE);

    private float power = 4;
    private boolean sticky;
    private boolean stuck;
    private boolean underwater;
    private byte blockKind = KIND_ITNT;
    private int radiationRange = 0;
    @org.jetbrains.annotations.Nullable
    private UUID placerUuid;
    @org.jetbrains.annotations.Nullable
    private PlayerEntity placerRef;

    public ExplosiveEntity1201(EntityType<? extends TntEntity> type, World world) { super(type, world); }

    @Override protected void initDataTracker() {
        super.initDataTracker();
        this.dataTracker.startTracking(TRACKED_STICKY, false);
        this.dataTracker.startTracking(TRACKED_STUCK, false);
        this.dataTracker.startTracking(TRACKED_KIND, KIND_ITNT);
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
        this.dataTracker.set(TRACKED_STICKY, stickyFlag);
        this.dataTracker.set(TRACKED_STUCK, stuckFlag);
    }

    public void configureNuke(float strength, int fuse, int radRange) {
        configure(strength, fuse, false, false, false);
        this.radiationRange = Math.max(0, radRange);
        setBlockKind(KIND_NUKE);
    }

    public float power() { return power; }
    public boolean sticky() { return this.world.isClient ? this.dataTracker.get(TRACKED_STICKY) : sticky; }
    public boolean stuck() { return this.world.isClient ? this.dataTracker.get(TRACKED_STUCK) : stuck; }
    public boolean underwater() { return underwater; }
    public byte blockKind() { return this.world.isClient ? this.dataTracker.get(TRACKED_KIND) : blockKind; }
    public void setBlockKind(byte kind) {
        this.blockKind = kind;
        this.dataTracker.set(TRACKED_KIND, kind);
    }
    public boolean isNuke() { return blockKind() == KIND_NUKE; }
    public int radiationRange() { return radiationRange; }
    @org.jetbrains.annotations.Nullable
    public UUID placerUuid() { return placerUuid; }
    public void setPlacerUuid(@org.jetbrains.annotations.Nullable UUID uuid) { this.placerUuid = uuid; }
    public void setPlacer(@org.jetbrains.annotations.Nullable PlayerEntity player) {
        this.placerRef = (player instanceof net.minecraft.server.network.ServerPlayerEntity) ? null : player;
        this.placerUuid = player == null ? null : player.getUuid();
    }
    @org.jetbrains.annotations.Nullable
    public PlayerEntity resolvePlacer(World world) {
        if (placerUuid != null && world instanceof ServerWorld && ((ServerWorld) (world)).getServer() != null) { ServerWorld sw = (ServerWorld) (world); 
            PlayerEntity online = sw.getServer().getPlayerManager().getPlayer(placerUuid);
            if (online != null) return online;
        }
        if (placerRef != null && !(placerRef instanceof net.minecraft.server.network.ServerPlayerEntity)) {
            return placerRef;
        }
        return null;
    }

    @Override public boolean hasNoGravity() {
        return (sticky() && stuck()) || super.hasNoGravity();
    }

    //? if >=1.19 {
    /*@Override public boolean canHit() {
        return !this.removed && isNuke();
    }
    *///?} else {
    @Override public boolean collides() {
        return !this.removed && isNuke();
    }
    //?}

    @Override public boolean interact(PlayerEntity player, Hand hand) {
        if (!isNuke() || this.removed) return super.interact(player, hand);
        ItemStack held = player.getStackInHand(hand);
        if (!(held.getItem() instanceof WrenchItem1201)) {
            return super.interact(player, hand);
        }
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(this.world, player, getBlockPos())) {
            return false;
        }
        if (held.getItem() instanceof ElectricWrenchItem1201
                && !ElectricWrenchItem1201.hasCharge(held, false)) {
            return false;
        }
        if (!this.world.isClient) {
            if (held.getItem() instanceof ElectricWrenchItem1201) {
                ElectricWrenchItem1201.consumeUse(held, false);
            } else if (!player.abilities.creativeMode) {
                held.damage(1, player, p -> p.sendToolBreakStatus(hand));
            }
            this.world.playSound(null, this.x, this.y, this.z,
                    ModSounds1201.WRENCH,
                    SoundCategory.PLAYERS, 0.8f, 1.0f);
            dropItem(com.ic2port.fabric.v114.ModItems1201.byId("nuke"));
            remove();
        }
        return true;
    }

    @Override public void tick() {
        // TntEntity's private explosion method has a fixed strength. Handle its final tick here.
        if (getFuseTimer() <= 1) {
            remove();
            if (!this.world.isClient) {
                if (isNuke() && !Ic2Config1201.get().enableNuke()) {
                    return;
                }
                World world = this.world;
                if (isNuke() || power >= 16.0f) {
                    world.playSound(null, this.x, this.y, this.z,
                            ModSounds1201.NUKE_EXPLOSION,
                            SoundCategory.BLOCKS, 4.0f, 1.0f);
                }
                if (radiationRange > 0 && Ic2Config1201.get().enableRadiation()) {
                    double radRadius = Math.min(128.0, radiationRange);
                    Box radBox = getBoundingBox().expand(radRadius);
                    PlayerEntity radActor = resolvePlacer(world);
                    boolean radHasPlacer = placerUuid != null;
                    for (LivingEntity living : world.getEntities(LivingEntity.class, radBox, e -> e.isAlive())) {
                        double distSq = living.squaredDistanceTo(this);
                        if (distSq > radRadius * radRadius) continue;
                        if (living instanceof PlayerEntity && (((PlayerEntity) living).isCreative() || ((PlayerEntity) living).isSpectator())) continue;
                        if (RadiationStatusEffect1201.hasHazmatProtection(living)) {
                            continue;
                        }
                        BlockPos livingPos = new BlockPos(living.x, living.y, living.z);
                        if (!canAffectPositionForExplosion(world, radActor, radHasPlacer, livingPos, world.getBlockState(livingPos), world.getBlockEntity(livingPos))) {
                            continue;
                        }
                        int durationTicks = Math.max(200,
                                (int) (600.0 * (1.0 - Math.sqrt(distSq) / (radRadius + 1.0)) + 200.0));
                        int amp = distSq <= (radRadius * 0.5) * (radRadius * 0.5) ? 1 : 0;
                        living.addStatusEffect(new StatusEffectInstance(
                                RadiationStatusEffect1201.RADIATION, durationTicks, amp));
                    }
                }
                if (underwater && (isSubmergedInWater() || isTouchingWater() || !world.getFluidState(getBlockPos()).isEmpty())) {
                    int rad = Math.max(2, (int) Math.ceil(power + 1.0f));
                    BlockPos center = getBlockPos();
                    PlayerEntity underwaterActor = resolvePlacer(world);
                    boolean underwaterHasPlacer = placerUuid != null;
                    for (int dx = -rad; dx <= rad; dx++) {
                        for (int dy = -rad; dy <= rad; dy++) {
                            for (int dz = -rad; dz <= rad; dz++) {
                                if (dx * dx + dy * dy + dz * dz > rad * rad) continue;
                                BlockPos p = center.add(dx, dy, dz);
                                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p) || !world.getWorldBorder().contains(p)) continue;
                                net.minecraft.block.BlockState st = world.getBlockState(p);
                                if (st.isAir()) continue;
                                net.minecraft.block.entity.BlockEntity be = world.getBlockEntity(p);
                                if (!canAffectPositionForExplosion(world, underwaterActor, underwaterHasPlacer, p, st, be)) {
                                    continue;
                                }
                                if (be instanceof SpecialMachineBlockEntity1201) {
                                    SpecialMachineBlockEntity1201 special = (SpecialMachineBlockEntity1201) be;
                                    if (special.isSafe() || special.isTrade() || special.isWirelessTrade()) {
                                        continue;
                                    }
                                }
                                if (be instanceof LogisticsBlockEntity1201
                                        && "energy_o_mat".equals(((LogisticsBlockEntity1201) (be)).machineId())) { LogisticsBlockEntity1201 log = (LogisticsBlockEntity1201) (be); 
                                    continue;
                                }
                                float hardness = st.getHardness(world, p);
                                float blastRes = st.getBlock().getBlastResistance();
                                if (!st.getFluidState().isEmpty() && st.getBlock() instanceof FluidBlock) {
                                    world.setBlockState(p, Blocks.AIR.getDefaultState(),
                                            3);
                                } else if (hardness >= 0 && blastRes <= Math.max(15.0f, power * 4.0f)
                                        && hardness <= 4.0f) { /* LOW-FDYN */
                                    world.breakBlock(p, true);
                                }
                            }
                        }
                    }
                }
                if (power <= 0.0f) return;
                if (blockKind() == KIND_ITNT && !isNuke()) {
                    createDropRateExplosion(world, this, this.x, this.y + .0625, this.z, power, 0.90f, 0.30f);
                } else if (blockKind() == KIND_DYNAMITE || blockKind() == KIND_FLUID_DYNAMITE) {
                    createDropRateExplosion(world, this, this.x, this.y + .0625, this.z, power, 1.0f, 1.0f);
                } else {
                    createProtectedExplosion(world, this, this.x, this.y + .0625, this.z, power, Math.min(1.0f, 1.0f / Math.max(1.0f, power)), 1.0f, false);
                }
            }
            return;
        }
        if (sticky() && stuck()) {
            baseTick();
            setVelocity(Vec3d.ZERO);
            setFuse(getFuseTimer() - 1);
            if (this.world.isClient) this.world.addParticle(ParticleTypes.SMOKE, this.x, this.y + .5, this.z, 0, 0, 0);
            return;
        }
        super.tick();
        if (sticky() && (horizontalCollision || verticalCollision || onGround)) {
            stuck = true;
            this.dataTracker.set(TRACKED_STUCK, true);
            setVelocity(Vec3d.ZERO);
        }
    }

    @Override protected void writeCustomDataToTag(CompoundTag nbt) {
        super.writeCustomDataToTag(nbt);
        nbt.putFloat("power", power);
        nbt.putBoolean("sticky", sticky);
        nbt.putBoolean("stuck", stuck);
        nbt.putBoolean("underwater", underwater);
        nbt.putByte("blockKind", blockKind);
        nbt.putInt("radiationRange", radiationRange);
        if (placerUuid != null) nbt.putUuid("placer", placerUuid);
    }

    /** Custom explosion handler with exact block drop chance (iTNT=90%, Explosive Laser=85%) and entity damage scaling. */
    public static void createDropRateExplosion(World world, Entity source, double x, double y, double z,
            float power, float dropChance, float entityDamageScale) {
        createProtectedExplosion(world, source, x, y, z, power, dropChance, entityDamageScale, false);
    }

    private static boolean canAffectPositionForExplosion(World world,
            @org.jetbrains.annotations.Nullable PlayerEntity actor, boolean hasKnownPlacerUuid,
            BlockPos pos, net.minecraft.block.BlockState st,
            @org.jetbrains.annotations.Nullable net.minecraft.block.entity.BlockEntity be) {
        if (actor != null) {
            return com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, actor, pos, st, be);
        }
        if (hasKnownPlacerUuid) return false;
        return ExplosiveBlock1201.canModifyWithoutActor(world, pos);
    }

    /** Protected explosion handler enforcing WorldBorder, spawn protection, safe/trade/energy_o_mat blocks, and claim veto. */
    public static void createProtectedExplosion(World world, Entity source, double x, double y, double z,
            float power, float dropChance, float entityDamageScale, boolean createFire) {
        createProtectedExplosion(world, source, null, x, y, z, power, dropChance, entityDamageScale, createFire);
    }

    /** Protected explosion handler with optional explicit owner UUID for claim veto (e.g. reactor meltdown). */
    public static void createProtectedExplosion(World world, Entity source,
            @org.jetbrains.annotations.Nullable UUID explicitOwnerUuid,
            double x, double y, double z,
            float power, float dropChance, float entityDamageScale, boolean createFire) {
        if (world.isClient) return;
        world.playSound(null, x, y, z, SoundEvents.ENTITY_GENERIC_EXPLODE,
                SoundCategory.BLOCKS, 4.0f,
                (1.0f + (world.random.nextFloat() - world.random.nextFloat()) * 0.2f) * 0.7f);
        if (world instanceof ServerWorld) { ServerWorld sw = (ServerWorld) (world); 
            sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 1.0, 0.0, 0.0, 0.0);
        }
        UUID effectivePlacerUuid = explicitOwnerUuid != null ? explicitOwnerUuid
                : (source instanceof ExplosiveEntity1201 ? ((ExplosiveEntity1201) source).placerUuid() : null);
        PlayerEntity actor = source instanceof PlayerEntity ? (PlayerEntity) source
                : (source instanceof ExplosiveEntity1201 ? ((ExplosiveEntity1201) source).resolvePlacer(world) : null);
        if (actor == null && explicitOwnerUuid != null && world instanceof ServerWorld && ((ServerWorld) world).getServer() != null) {
            actor = ((ServerWorld) world).getServer().getPlayerManager().getPlayer(explicitOwnerUuid);
        }
        boolean hasKnownPlacerUuid = effectivePlacerUuid != null;
        double dmgRadius = power * 2.0;
        Box box = new Box(
                x - dmgRadius, y - dmgRadius, z - dmgRadius,
                x + dmgRadius, y + dmgRadius, z + dmgRadius);
        LivingEntity expAttacker = source instanceof LivingEntity ? (LivingEntity) source : actor; /* BUG-40 */
        net.minecraft.entity.damage.DamageSource dmgSrc = com.ic2port.fabric.v114.util.Damage119.explosion(world, source, expAttacker);
        Vec3d origin = new Vec3d(x, y, z);
        for (Entity entity : world.getEntities(source, box)) {
            if (entity.isImmuneToExplosion()) continue;
            BlockPos entityPos = new BlockPos(entity.x, entity.y, entity.z);
            if (!canAffectPositionForExplosion(world, actor, hasKnownPlacerUuid, entityPos, world.getBlockState(entityPos), world.getBlockEntity(entityPos))) {
                continue;
            }
            double dist = Math.sqrt(entity.squaredDistanceTo(x, y, z)) / dmgRadius;
            if (dist <= 1.0) {
                // Simple wall-occlusion check matching vanilla explosion resistance shielding
                Vec3d targetPt = new Vec3d(entity.x, (entity.y + entity.getHeight() * 0.5), entity.z);
                BlockPos hitPos = null;
                net.minecraft.util.hit.BlockHitResult occ = world.rayTrace(new net.minecraft.world.RayTraceContext(
                        origin, targetPt,
                        net.minecraft.world.RayTraceContext.ShapeType.COLLIDER,
                        net.minecraft.world.RayTraceContext.FluidHandling.NONE,
                        entity));
                if (occ.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK) {
                    hitPos = occ.getBlockPos();
                    net.minecraft.block.BlockState occState = world.getBlockState(hitPos);
                    if (occState.getHardness(world, hitPos) < 0.0f
                            || occState.getBlock().getBlastResistance() >= Math.max(25.0f, power * 4.5f)) {
                        continue;
                    }
                }
                double impact = (1.0 - dist);
                float dmg = (float) ((impact * impact + impact) * 7.0 * power * entityDamageScale + 1.0 * entityDamageScale);
                entity.damage(dmgSrc, dmg);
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
                    float rayPower = power * (0.7f + world.random.nextFloat() * 0.6f);
                    double rx = x;
                    double ry = y;
                    double rz = z;
                    while (rayPower > 0.0f) {
                        BlockPos p = new BlockPos(rx, ry, rz);
                        if (!!net.minecraft.world.World.isHeightInvalid(p) || !com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p) || !world.getWorldBorder().contains(p)) break;
                        net.minecraft.block.BlockState st = world.getBlockState(p);
                        net.minecraft.fluid.FluidState fl = st.getFluidState();
                        float resistance = Math.max(fl.isEmpty() ? 0.0f : fl.getBlastResistance(), st.getBlock().getBlastResistance());
                        if (!st.isAir() || !fl.isEmpty()) {
                            if (st.getHardness(world, p) < 0.0f) break;
                            rayPower -= (Math.max(0.0f, resistance) + 0.3f) * 0.3f;
                        }
                        if (rayPower > 0.0f && !st.isAir()) {
                            net.minecraft.block.entity.BlockEntity be = world.getBlockEntity(p);
                            boolean protectedTile = (be instanceof SpecialMachineBlockEntity1201
                                    && (((SpecialMachineBlockEntity1201) be).isSafe() || ((SpecialMachineBlockEntity1201) be).isTrade() || ((SpecialMachineBlockEntity1201) be).isWirelessTrade()))
                                    || (be instanceof LogisticsBlockEntity1201
                                    && "energy_o_mat".equals(((LogisticsBlockEntity1201) be).machineId()));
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
            net.minecraft.block.BlockState st = world.getBlockState(p);
            if (st.isAir()) continue;
            net.minecraft.block.entity.BlockEntity be = world.getBlockEntity(p);
            if (!canAffectPositionForExplosion(world, actor, hasKnownPlacerUuid, p, st, be)) {
                continue;
            }
            if (st.getBlock() instanceof ExplosiveBlock1201) { ExplosiveBlock1201 exp = (ExplosiveBlock1201) (st.getBlock()); 
                if (st.getBlock() instanceof NukeBlock1201) {
                    if (!Ic2Config1201.get().enableNuke()) continue;
                    NukeBlock1201.prepareChainDetonation(world, p);
                }
                world.setBlockState(p, Blocks.AIR.getDefaultState(), 3);
                java.util.UUID chainUuid = effectivePlacerUuid != null ? effectivePlacerUuid : (actor != null ? actor.getUuid() : null);
                java.util.UUID prevChain = ExplosiveBlock1201.CHAIN_PLACER.get();
                ExplosiveBlock1201.CHAIN_PLACER.set(chainUuid);
                try {
                    exp.onDestroyedByExplosion(world, p, null);
                } finally {
                    if (prevChain != null) ExplosiveBlock1201.CHAIN_PLACER.set(prevChain);
                    else ExplosiveBlock1201.CHAIN_PLACER.remove();
                }
                continue;
            }
            if (com.ic2port.fabric.v114.util.Misc116.isOf(st, Blocks.TNT)) {
                world.setBlockState(p, Blocks.AIR.getDefaultState(), 3);
                net.minecraft.entity.TntEntity primed = new net.minecraft.entity.TntEntity(world, p.getX() + 0.5, p.getY(), p.getZ() + 0.5,
                        expAttacker);
                primed.setFuse((short) (world.random.nextInt(20) + 10));
                world.spawnEntity(primed);
                continue;
            }
            boolean shouldDrop = world.random.nextFloat() < dropChance;
            if (world instanceof ServerWorld && shouldDrop) { ServerWorld sw = (ServerWorld) (world); 
                java.util.List<net.minecraft.item.ItemStack> drops = com.ic2port.fabric.v114.util.Misc116.getDroppedStacks(st, sw, p, be, source, ItemStack.EMPTY);
                world.setBlockState(p, Blocks.AIR.getDefaultState(), 3);
                for (ItemStack drop : drops) {
                    Block.dropStack(world, p, drop);
                }
            } else {
                world.setBlockState(p, Blocks.AIR.getDefaultState(), 3);
            }
            if (createFire && world.random.nextInt(3) == 0 && world.getBlockState(p).isAir() && Blocks.FIRE.getDefaultState().canPlaceAt(world, p)) {
                world.setBlockState(p, Blocks.FIRE.getDefaultState(), 3);
            }
        }
    }

    @Override protected void readCustomDataFromTag(CompoundTag nbt) {
        super.readCustomDataFromTag(nbt);
        blockKind = nbt.contains("blockKind") ? nbt.getByte("blockKind") : KIND_ITNT;
        float cap = blockKind == KIND_NUKE ? Ic2Config1201.get().nukeExplosionPowerLimit() : 64.0f;
        float rawPower = nbt.contains("power") ? nbt.getFloat("power") : 4.0f;
        power = Float.isFinite(rawPower) ? Math.max(0.0f, Math.min(cap, rawPower)) : 0.0f;
        sticky = nbt.getBoolean("sticky");
        stuck = nbt.contains("stuck") ? nbt.getBoolean("stuck") : sticky;
        underwater = nbt.getBoolean("underwater");
        radiationRange = Math.max(0, nbt.getInt("radiationRange"));
        placerUuid = nbt.containsUuid("placer") ? nbt.getUuid("placer") : null;
        this.dataTracker.set(TRACKED_STICKY, sticky);
        this.dataTracker.set(TRACKED_STUCK, stuck);
        this.dataTracker.set(TRACKED_KIND, blockKind);
    }
}
