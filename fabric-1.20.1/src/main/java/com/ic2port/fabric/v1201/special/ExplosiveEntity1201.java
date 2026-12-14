package com.ic2port.fabric.v1201.special;

import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Registered primed explosive; fuse, strength, radiation range and defusal match IC2. */
public final class ExplosiveEntity1201 extends TntEntity {
    public static final byte KIND_ITNT = 0;
    public static final byte KIND_NUKE = 1;
    public static final byte KIND_DYNAMITE = 2;
    public static final byte KIND_FLUID_DYNAMITE = 3;

    private static final net.minecraft.entity.data.TrackedData<Boolean> TRACKED_STICKY =
            net.minecraft.entity.data.DataTracker.registerData(ExplosiveEntity1201.class,
                    net.minecraft.entity.data.TrackedDataHandlerRegistry.BOOLEAN);
    private static final net.minecraft.entity.data.TrackedData<Boolean> TRACKED_STUCK =
            net.minecraft.entity.data.DataTracker.registerData(ExplosiveEntity1201.class,
                    net.minecraft.entity.data.TrackedDataHandlerRegistry.BOOLEAN);
    private static final net.minecraft.entity.data.TrackedData<Byte> TRACKED_KIND =
            net.minecraft.entity.data.DataTracker.registerData(ExplosiveEntity1201.class,
                    net.minecraft.entity.data.TrackedDataHandlerRegistry.BYTE);

    private float power = 4;
    private boolean sticky;
    private boolean stuck;
    private boolean underwater;
    private byte blockKind = KIND_ITNT;
    private int radiationRange = 0;
    @org.jetbrains.annotations.Nullable
    private java.util.UUID placerUuid;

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
        power = strength;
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
    public boolean sticky() { return getWorld().isClient ? this.dataTracker.get(TRACKED_STICKY) : sticky; }
    public boolean stuck() { return getWorld().isClient ? this.dataTracker.get(TRACKED_STUCK) : stuck; }
    public boolean underwater() { return underwater; }
    public byte blockKind() { return getWorld().isClient ? this.dataTracker.get(TRACKED_KIND) : blockKind; }
    public void setBlockKind(byte kind) {
        this.blockKind = kind;
        this.dataTracker.set(TRACKED_KIND, kind);
    }
    public boolean isNuke() { return blockKind() == KIND_NUKE; }
    public int radiationRange() { return radiationRange; }
    @org.jetbrains.annotations.Nullable
    public java.util.UUID placerUuid() { return placerUuid; }
    public void setPlacerUuid(@org.jetbrains.annotations.Nullable java.util.UUID uuid) { this.placerUuid = uuid; }

    @Override public boolean hasNoGravity() {
        return (sticky() && stuck()) || super.hasNoGravity();
    }

    @Override public boolean canHit() {
        return !isRemoved() && isNuke();
    }

    @Override public ActionResult interact(PlayerEntity player, Hand hand) {
        if (!isNuke() || isRemoved()) return super.interact(player, hand);
        ItemStack held = player.getStackInHand(hand);
        if (!(held.getItem() instanceof com.ic2port.fabric.v1201.item.WrenchItem1201)) {
            return super.interact(player, hand);
        }
        if (held.getItem() instanceof com.ic2port.fabric.v1201.item.ElectricWrenchItem1201
                && !com.ic2port.fabric.v1201.item.ElectricWrenchItem1201.hasCharge(held, false)) {
            return ActionResult.FAIL;
        }
        if (!getWorld().isClient) {
            if (!player.getAbilities().creativeMode) {
                if (held.getItem() instanceof com.ic2port.fabric.v1201.item.ElectricWrenchItem1201) {
                    com.ic2port.fabric.v1201.item.ElectricWrenchItem1201.consumeUse(held, false);
                } else {
                    held.damage(1, player, p -> p.sendToolBreakStatus(hand));
                }
            }
            getWorld().playSound(null, getX(), getY(), getZ(),
                    com.ic2port.fabric.v1201.ModSounds1201.WRENCH,
                    net.minecraft.sound.SoundCategory.PLAYERS, 0.8f, 1.0f);
            discard();
        }
        return ActionResult.success(getWorld().isClient);
    }

    @Override public void tick() {
        // TntEntity's private explosion method has a fixed strength. Handle its final tick here.
        if (getFuse() <= 1) {
            discard();
            if (!getWorld().isClient) {
                World world = getWorld();
                if (isNuke() || power >= 16.0f) {
                    world.playSound(null, getX(), getY(), getZ(),
                            com.ic2port.fabric.v1201.ModSounds1201.NUKE_EXPLOSION,
                            net.minecraft.sound.SoundCategory.BLOCKS, 4.0f, 1.0f);
                }
                if (radiationRange > 0 && com.ic2port.fabric.v1201.config.Ic2Config1201.get().enableRadiation()) {
                    double radRadius = Math.min(128.0, radiationRange);
                    net.minecraft.util.math.Box radBox = getBoundingBox().expand(radRadius);
                    for (LivingEntity living : world.getEntitiesByClass(LivingEntity.class, radBox, e -> e.isAlive())) {
                        double distSq = living.squaredDistanceTo(this);
                        if (distSq > radRadius * radRadius) continue;
                        if (living instanceof PlayerEntity p && (p.isCreative() || p.isSpectator())) continue;
                        if (com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.hasHazmatProtection(living)) {
                            continue;
                        }
                        int durationTicks = Math.max(200,
                                (int) (600.0 * (1.0 - Math.sqrt(distSq) / (radRadius + 1.0)) + 200.0));
                        int amp = distSq <= (radRadius * 0.5) * (radRadius * 0.5) ? 1 : 0;
                        living.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                                com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.RADIATION, durationTicks, amp));
                    }
                }
                if (underwater && (isSubmergedInWater() || isTouchingWater())) {
                    int rad = Math.max(2, (int) Math.ceil(power + 1.0f));
                    net.minecraft.util.math.BlockPos center = getBlockPos();
                    for (int dx = -rad; dx <= rad; dx++) {
                        for (int dy = -rad; dy <= rad; dy++) {
                            for (int dz = -rad; dz <= rad; dz++) {
                                if (dx * dx + dy * dy + dz * dz > rad * rad) continue;
                                net.minecraft.util.math.BlockPos p = center.add(dx, dy, dz);
                                if (!world.isChunkLoaded(p) || !world.getWorldBorder().contains(p)) continue;
                                var be = world.getBlockEntity(p);
                                if (be instanceof SpecialMachineBlockEntity1201 special
                                        && (special.isSafe() || special.isTrade() || special.isWirelessTrade())) {
                                    continue;
                                }
                                if (be instanceof com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201 log
                                        && "energy_o_mat".equals(log.machineId())) {
                                    continue;
                                }
                                var st = world.getBlockState(p);
                                if (st.isAir()) continue;
                                float hardness = st.getHardness(world, p);
                                float blastRes = st.getBlock().getBlastResistance();
                                if (!st.getFluidState().isEmpty() && st.getBlock() instanceof net.minecraft.block.FluidBlock) {
                                    world.setBlockState(p, net.minecraft.block.Blocks.AIR.getDefaultState(),
                                            net.minecraft.block.Block.NOTIFY_ALL);
                                } else if (hardness >= 0 && blastRes <= Math.max(15.0f, power * 4.0f)
                                        && (!st.getFluidState().isEmpty() || hardness <= 4.0f)) {
                                    world.breakBlock(p, true, this);
                                }
                            }
                        }
                    }
                }
                if (blockKind() == KIND_ITNT && !isNuke()) {
                    createDropRateExplosion(world, this, getX(), getY() + .0625, getZ(), power, 0.90f, 0.30f);
                } else {
                    world.createExplosion(this, getX(), getY() + .0625, getZ(), power, World.ExplosionSourceType.TNT);
                }
            }
            return;
        }
        if (sticky() && stuck()) {
            setVelocity(net.minecraft.util.math.Vec3d.ZERO);
            setFuse(getFuse() - 1);
            if (getWorld().isClient) getWorld().addParticle(ParticleTypes.SMOKE, getX(), getY() + .5, getZ(), 0, 0, 0);
            return;
        }
        super.tick();
        if (sticky && (horizontalCollision || verticalCollision || isOnGround())) {
            stuck = true;
            this.dataTracker.set(TRACKED_STUCK, true);
            setVelocity(net.minecraft.util.math.Vec3d.ZERO);
        }
    }

    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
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
        if (world.isClient) return;
        world.playSound(null, x, y, z, net.minecraft.sound.SoundEvents.ENTITY_GENERIC_EXPLODE,
                net.minecraft.sound.SoundCategory.BLOCKS, 4.0f,
                (1.0f + (world.random.nextFloat() - world.random.nextFloat()) * 0.2f) * 0.7f);
        if (world instanceof net.minecraft.server.world.ServerWorld sw) {
            sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 1.0, 0.0, 0.0, 0.0);
        }
        double dmgRadius = power * 2.0;
        net.minecraft.util.math.Box box = new net.minecraft.util.math.Box(
                x - dmgRadius, y - dmgRadius, z - dmgRadius,
                x + dmgRadius, y + dmgRadius, z + dmgRadius);
        var dmgSrc = world.getDamageSources().explosion(source, source instanceof LivingEntity l ? l : null);
        for (Entity entity : world.getOtherEntities(source, box)) {
            if (entity.isImmuneToExplosion()) continue;
            double dist = Math.sqrt(entity.squaredDistanceTo(x, y, z)) / dmgRadius;
            if (dist <= 1.0) {
                double impact = (1.0 - dist);
                float dmg = (float) ((impact * impact + impact) * 7.0 * power * entityDamageScale + 1.0 * entityDamageScale);
                entity.damage(dmgSrc, dmg);
            }
        }
        int rad = (int) Math.ceil(power);
        net.minecraft.util.math.BlockPos center = net.minecraft.util.math.BlockPos.ofFloored(x, y, z);
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dy = -rad; dy <= rad; dy++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    double dSq = dx * dx + dy * dy + dz * dz;
                    if (dSq > (power + 0.5) * (power + 0.5)) continue;
                    net.minecraft.util.math.BlockPos p = center.add(dx, dy, dz);
                    if (!world.isChunkLoaded(p) || !world.getWorldBorder().contains(p)) continue;
                    var be = world.getBlockEntity(p);
                    if (be instanceof SpecialMachineBlockEntity1201 special
                            && (special.isSafe() || special.isTrade() || special.isWirelessTrade())) {
                        continue;
                    }
                    if (be instanceof com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201 log
                            && "energy_o_mat".equals(log.machineId())) {
                        continue;
                    }
                    var st = world.getBlockState(p);
                    if (st.isAir()) continue;
                    float hardness = st.getHardness(world, p);
                    float blastRes = st.getBlock().getBlastResistance();
                    if (hardness < 0.0f || blastRes >= Math.max(25.0f, power * 4.5f)) continue;
                    if (st.getBlock() instanceof ExplosiveBlock1201 exp) {
                        if (st.getBlock() instanceof NukeBlock1201) {
                            NukeBlock1201.prepareChainDetonation(world, p);
                        }
                        world.setBlockState(p, net.minecraft.block.Blocks.AIR.getDefaultState(),
                                net.minecraft.block.Block.NOTIFY_ALL);
                        exp.onDestroyedByExplosion(world, p, null);
                        continue;
                    }
                    boolean shouldDrop = world.random.nextFloat() < dropChance;
                    if (world instanceof net.minecraft.server.world.ServerWorld sw && shouldDrop) {
                        var drops = net.minecraft.block.Block.getDroppedStacks(
                                st, sw, p, be, source, ItemStack.EMPTY);
                        world.setBlockState(p, net.minecraft.block.Blocks.AIR.getDefaultState(),
                                net.minecraft.block.Block.NOTIFY_ALL);
                        for (ItemStack drop : drops) {
                            net.minecraft.block.Block.dropStack(world, p, drop);
                        }
                    } else {
                        world.setBlockState(p, net.minecraft.block.Blocks.AIR.getDefaultState(),
                                net.minecraft.block.Block.NOTIFY_ALL);
                    }
                }
            }
        }
    }

    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        power = nbt.contains("power") ? Math.max(1, Math.min(64, nbt.getFloat("power"))) : 4;
        sticky = nbt.getBoolean("sticky");
        stuck = nbt.contains("stuck") ? nbt.getBoolean("stuck") : sticky;
        underwater = nbt.getBoolean("underwater");
        blockKind = nbt.contains("blockKind") ? nbt.getByte("blockKind") : KIND_ITNT;
        radiationRange = Math.max(0, nbt.getInt("radiationRange"));
        placerUuid = nbt.containsUuid("placer") ? nbt.getUuid("placer") : null;
        this.dataTracker.set(TRACKED_STICKY, sticky);
        this.dataTracker.set(TRACKED_STUCK, stuck);
        this.dataTracker.set(TRACKED_KIND, blockKind);
    }
}
