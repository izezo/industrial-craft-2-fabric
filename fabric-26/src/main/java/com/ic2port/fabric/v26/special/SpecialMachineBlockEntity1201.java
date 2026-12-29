package com.ic2port.fabric.v26.special;

import com.ic2port.core.energy.*;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.energy.*;
import net.minecraft.world.level.block.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.*;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;
import com.ic2port.fabric.v26.Ic2Advancements1201;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/** Server-owned special machine state. Values are local gameplay baselines. */
public final class SpecialMachineBlockEntity1201 extends BlockEntity implements WorldlyContainer, EnergyNodeProvider1201 {
    private static final long RELAY_CACHE_TTL_TICKS = 20L;
    private record CachedRelayLink(BlockPos relayPos, long cachedAtTick, long expiresAtTick) { }
    private final NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
    public final BufferedEnergyNode energy;
    private static final EnergyNode INACTIVE = new EnergyNode() {
        public VoltageTier tier() { return VoltageTier.HV; }
        public long packetLimit() { return 0; }
        public long accept(long amount) { return 0; }
        public long offer(long amount) { return 0; }
        public void refund(long amount) { }
    };
    private UUID owner;
    private long safeNonce;
    private static final int MAX_ALLOWED_PLAYERS = 64;
    private final Set<UUID> allowedPlayers = new HashSet<>();

    private static int topYExclusive(Level world) {
        return world.getMaxY() + 1;
    }
    private final Map<UUID, CachedRelayLink> linkedRelayCache = new HashMap<>();
    private int relayScanCount;
    private BlockPos target;
    private int cursor;
    private int cooldown;
    private int openers;

    public SpecialMachineBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.SPECIAL_ENTITY, pos, state);
        boolean isTerraformer = "terraformer".equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
        this.energy = isTerraformer
                ? new BufferedEnergyNode(VoltageTier.HV, 100_000)
                : new BufferedEnergyNode(VoltageTier.EV, 10_000_000);
    }
    public String kind() { return BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).getPath(); }
    public boolean isSafe() { return kind().equals("personal_chest") || kind().equals("personal_safe"); }
    public boolean isTrade() { return kind().equals("trade_o_mat"); }
    public boolean isWirelessTrade() { return kind().equals("wireless_trade_o_mat") || kind().equals("trading_terminal"); }
    public UUID ownerUuid() { return owner; }
    public boolean ownedBy(Player player) { return owner != null && player != null && owner.equals(player.getUUID()); }
    public boolean canAccessSafe(Player player) {
        return ownedBy(player) || (player != null && allowedPlayers.contains(player.getUUID()));
    }
    public void addAllowedPlayer(UUID uuid) {
        if (uuid != null && (allowedPlayers.contains(uuid) || allowedPlayers.size() < MAX_ALLOWED_PLAYERS) && allowedPlayers.add(uuid)) setChanged();
    }
    private long nextNonZeroNonce() {
        long v = (level != null ? level.getRandom().nextLong() : java.util.concurrent.ThreadLocalRandom.current().nextLong());
        return v == 0L ? 1L : v;
    }
    public long safeNonce() {
        if (safeNonce == 0L) {
            safeNonce = nextNonZeroNonce();
            setChanged();
        }
        return safeNonce;
    }
    public void revokeAllAccess() {
        long next = nextNonZeroNonce();
        if (next == safeNonce) next = (next == Long.MAX_VALUE) ? 1L : next + 1L;
        safeNonce = next;
        allowedPlayers.clear();
        setChanged();
    }
    public void claim(Player player) { if (owner == null && player != null) { owner = player.getUUID(); if (isSafe() && safeNonce == 0L) safeNonce = nextNonZeroNonce(); setChanged(); } }
    public void link(BlockPos destination) {
        target = destination == null ? null : destination.immutable();
        linkedRelayCache.clear();
        setChanged();
    }
    public BlockPos target() { return target; }
    public int relayScanCount() { return relayScanCount; }
    @Override public void setRemoved() {
        super.setRemoved();
        linkedRelayCache.clear();
    }
    public boolean isOpen() { return openers > 0; }
    @Override public void startOpen(net.minecraft.world.entity.ContainerUser user) {
        onOpenSafe();
    }
    @Override public void stopOpen(net.minecraft.world.entity.ContainerUser user) {
        onCloseSafe();
    }
    private void onOpenSafe() {
        openers++;
        if (level != null && !level.isClientSide() && isSafe()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }
    private void onCloseSafe() {
        openers = Math.max(0, openers - 1);
        if (level != null && !level.isClientSide() && isSafe()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }
    @Override public EnergyNode energyNode() { return isTrade() || isSafe() || isWirelessTrade() ? INACTIVE : energy; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canAcceptFrom(Direction side) { return !(isSafe() || isTrade() || isWirelessTrade()); }
    @Override public boolean canEmitTo(Direction side) { return false; }

    public static void tick(Level world, BlockPos pos, BlockState state, SpecialMachineBlockEntity1201 machine) {
        if (!(world instanceof ServerLevel server)) return;
        String kind = machine.kind();
        if (!kind.equals("teleporter") && !kind.equals("terraformer")) return;
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        boolean active = kind.equals("teleporter")
                ? ((world.hasNeighborSignal(pos) && machine.target != null && machine.energy.buffer().stored() >= 2500) || machine.cooldown > 0)
                : (!world.hasNeighborSignal(pos) && machine.canPlaceItem(0, machine.items.get(0)) && machine.energy.buffer().stored() >= 500);
        boolean litChanged = state.hasProperty(SpecialMachineBlock1201.LIT) && state.getValue(SpecialMachineBlock1201.LIT) != active;
        if (litChanged) {
            world.setBlock(pos, state.setValue(SpecialMachineBlock1201.LIT, active), Block.UPDATE_CLIENTS);
        }
        if (machine.cooldown > 0) {
            machine.cooldown--;
            if (machine.cooldown == 0) machine.setChanged();
            return;
        }
        if (kind.equals("teleporter")) {
            if (world.hasNeighborSignal(pos)) {
                for (Entity entity : world.getEntitiesOfClass(
                        Entity.class, new AABB(pos).expandTowards(0, 2, 0),
                        e -> !e.isSpectator() && !(e instanceof HangingEntity))) {
                    if (machine.teleport(entity)) break;
                }
            }
        } else if (!world.hasNeighborSignal(pos)) {
            machine.cooldown = 19;
            boolean acted = false;
            for (int attempt = 0; attempt < 32; attempt++) {
                if (machine.terraform(server)) {
                    acted = true;
                    break;
                }
            }
            if (acted || litChanged) machine.setChanged();
        }
    }

    public static int teleportWeight(Entity entity) {
        if (entity instanceof Player player) {
            int carried = 0;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) carried += player.getInventory().getItem(i).getCount();
            return 1000 + carried * 10;
        }
        return entity instanceof LivingEntity ? 500 : 100;
    }

    public static long teleportCost(double distance, int weight) {
        return (long) Math.ceil(Math.max(1, weight) * Math.pow(Math.max(0.0, distance) + 10.0, 0.7) * 5.0);
    }

    public boolean teleport(Entity entity) {
        if (!(level instanceof ServerLevel server) || target == null || cooldown > 0 || entity.isOnPortalCooldown()
                || !entity.isAlive()
                || entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon
                || entity instanceof net.minecraft.world.entity.boss.wither.WitherBoss
                || entity instanceof net.minecraft.world.entity.monster.warden.Warden
                || entity instanceof net.minecraft.world.entity.item.PrimedTnt
                || entity instanceof ExplosiveEntity1201
                || entity instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal
                || (entity instanceof net.minecraft.world.entity.decoration.ArmorStand stand && stand.isMarker())
                || entity.isPassenger() || entity.isVehicle()
                || !level.getWorldBorder().isWithinBounds(target)) return false;
        int weight = teleportWeight(entity);
        long cost = teleportCost(Math.sqrt(worldPosition.distSqr(target)), weight);
        if (energy.buffer().stored() < cost) return false;
        if (!level.hasChunkAt(target)) { cooldown = 19; return false; }
        if (!(level.getBlockEntity(target) instanceof SpecialMachineBlockEntity1201 destination)
                || !destination.kind().equals("teleporter")
                || !worldPosition.equals(destination.target())) {
            target = null;
            cooldown = 19;
            setChanged();
            return false;
        }
        Vec3 landing = Vec3.atBottomCenterOf(target.above());
        AABB box = entity.getBoundingBox().move(landing.subtract(com.ic2port.fabric.v26.util.World121.entityPos(entity)));
        if (box.maxY > topYExclusive(level) || !level.noCollision(entity, box)
                || !level.getBlockState(target.above()).getFluidState().isEmpty()
                || !level.getBlockState(target.above(2)).getFluidState().isEmpty()) {
            cooldown = 19;
            return false;
        }
        int tpMinX = net.minecraft.util.Mth.floor(box.minX);
        int tpMinY = net.minecraft.util.Mth.floor(box.minY);
        int tpMinZ = net.minecraft.util.Mth.floor(box.minZ);
        int tpMaxX = net.minecraft.util.Mth.floor(box.maxX - 1.0E-7);
        int tpMaxY = net.minecraft.util.Mth.floor(box.maxY - 1.0E-7);
        int tpMaxZ = net.minecraft.util.Mth.floor(box.maxZ - 1.0E-7);
        for (int bx = tpMinX; bx <= tpMaxX; bx++) {
            for (int by = tpMinY; by <= tpMaxY; by++) {
                for (int bz = tpMinZ; bz <= tpMaxZ; bz++) {
                    BlockState bs = level.getBlockState(new BlockPos(bx, by, bz));
                    if (!bs.getFluidState().isEmpty() || bs.is(Blocks.FIRE) || bs.is(Blocks.SOUL_FIRE) || bs.is(Blocks.LAVA)) {
                        cooldown = 19;
                        return false;
                    }
                }
            }
        }
        if (!entity.teleportTo(server, landing.x, landing.y, landing.z, Set.of(), entity.getYRot(), entity.getXRot(), true)) { cooldown = 19; return false; }
        server.playSound(null, worldPosition, com.ic2port.fabric.v26.ModSounds1201.TELE_USE,
                net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
        server.playSound(null, target, com.ic2port.fabric.v26.ModSounds1201.TELE_USE,
                net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL,
                worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, 16, 0.35, 0.5, 0.35, 0.25);
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL,
                target.getX() + 0.5, target.getY() + 1.2, target.getZ() + 0.5, 16, 0.35, 0.5, 0.35, 0.25);
        energy.buffer().extract(cost);
        entity.setPortalCooldown(40);
        entity.fallDistance = 0;
        cooldown = destination.cooldown = 40;
        setChanged(); destination.setChanged();
        if (Math.sqrt(worldPosition.distSqr(target)) >= 1000.0 && entity instanceof ServerPlayer sp) {
            Ic2Advancements1201.grant(sp, "teleport_far_away");
        }
        return true;
    }

    /** Atomic trade: templates are never consumed; stock and payment space are checked first. */
    public boolean trade(Player player) {
        return trade(player, false);
    }

    public boolean trade(Player player, boolean wireless) {
        if (!isTrade() || isRemoved() || level == null || player == null || com.ic2port.fabric.v26.util.World121.entityWorld(player) != level || !level.hasChunkAt(worldPosition)
                || level.getBlockEntity(worldPosition) != this || (!wireless && !stillValid(player)) || ownedBy(player)) return false;
        ItemStack price = items.get(0), product = items.get(1);
        if (price.isEmpty() || product.isEmpty()) return false;
        int available = 0, stock = 0, paymentRoom = 0;
        for (int i = 0; i < 36; i++) if (ItemStack.isSameItemSameComponents(player.getInventory().getItem(i), price)) available += player.getInventory().getItem(i).getCount();
        for (int i = 2; i < 14; i++) if (ItemStack.isSameItemSameComponents(items.get(i), product)) stock += items.get(i).getCount();
        for (int i = 14; i < 27; i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) paymentRoom += price.getMaxStackSize();
            else if (ItemStack.isSameItemSameComponents(stack, price)) paymentRoom += Math.max(0, price.getMaxStackSize() - stack.getCount());
        }
        if (available < price.getCount() || stock < product.getCount() || paymentRoom < price.getCount()) return false;
        // Simulate the player's resulting main inventory, including slots freed by payment.
        NonNullList<ItemStack> after = NonNullList.withSize(36, ItemStack.EMPTY);
        for (int i = 0; i < 36; i++) after.set(i, player.getInventory().getItem(i).copy());
        removeMatching(after, 0, 36, price, price.getCount());
        if (!insertMatching(after, 0, 36, product.copy())) return false;
        removeMatching(items, 2, 14, product, product.getCount());
        insertMatching(items, 14, 27, price.copy());
        for (int i = 0; i < 36; i++) player.getInventory().setItem(i, after.get(i));
        player.getInventory().setChanged(); setChanged();
        return true;
    }

    private static void removeMatching(NonNullList<ItemStack> list, int from, int to, ItemStack wanted, int count) {
        for (int i = from; i < to && count > 0; i++) if (ItemStack.isSameItemSameComponents(list.get(i), wanted)) {
            int removed = Math.min(count, list.get(i).getCount()); list.get(i).shrink(removed); count -= removed;
        }
    }
    private static boolean insertMatching(NonNullList<ItemStack> list, int from, int to, ItemStack moving) {
        for (int pass = 0; pass < 2; pass++) for (int i = from; i < to && !moving.isEmpty(); i++) {
            ItemStack stack = list.get(i);
            if (pass == 0 && ItemStack.isSameItemSameComponents(stack, moving)) {
                int n = Math.min(moving.getCount(), Math.max(0, stack.getMaxStackSize() - stack.getCount())); stack.grow(n); moving.shrink(n);
            } else if (pass == 1 && stack.isEmpty()) {
                int n = Math.min(moving.getCount(), moving.getMaxStackSize()); list.set(i, moving.copyWithCount(n)); moving.shrink(n);
            }
        }
        return moving.isEmpty();
    }

    public boolean terraform(ServerLevel server) {
        if (!canPlaceItem(0, items.get(0))) return false;
        String program = BuiltInRegistries.ITEM.getKey(items.get(0).getItem()).getPath();
        if (!program.startsWith("tfbp_") || energy.buffer().stored() < 500) return false;
        // Bounded deterministic scan: 17x17 columns, nine elevations. Never force-load chunks.
        int index = Math.floorMod(cursor++, 17 * 17 * 9);
        BlockPos p = worldPosition.offset(index % 17 - 8, index / 289 - 4, (index / 17) % 17 - 8);
        if (p.equals(worldPosition) || !server.hasChunkAt(p) || !server.getWorldBorder().isWithinBounds(p)
                || !server.isInWorldBounds(p) || server.getBlockEntity(p) != null) return false;
        BlockState before = server.getBlockState(p), next = null;
        BlockPos soilPos = null;
        BlockState soilReplacement = null;
        boolean soil = before.is(BlockTags.DIRT) || before.is(BlockTags.GRASS_BLOCKS) || before.is(Blocks.FARMLAND);
        switch (program) {
            case "tfbp_cultivation" -> {
                if ((before.is(Blocks.DIRT) || before.is(Blocks.END_STONE)) && server.isEmptyBlock(p.above())) {
                    next = Blocks.GRASS_BLOCK.defaultBlockState();
                } else if (before.is(Blocks.GRASS_BLOCK) && p.getY() < topYExclusive(server) - 1
                        && server.isEmptyBlock(p.above()) && server.getMaxLocalRawBrightness(p.above()) >= 9) {
                    BlockPos plantPos = p.above();
                    if (!isWithinSpawnProtection(server, p) && !isWithinSpawnProtection(server, plantPos)) {
                        next = Blocks.WHEAT.defaultBlockState();
                        soilPos = p;
                        soilReplacement = Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7);
                        p = plantPos;
                    }
                }
            }
            case "tfbp_irrigation" -> {
                if (before.is(Blocks.SAND) || before.is(Blocks.RED_SAND)) next = Blocks.DIRT.defaultBlockState();
                else if (before.is(Blocks.FARMLAND) && before.getValue(FarmlandBlock.MOISTURE) < 7) next = before.setValue(FarmlandBlock.MOISTURE, 7);
                else if (before.is(Blocks.FIRE)) next = Blocks.AIR.defaultBlockState();
            }
            case "tfbp_chilling", "tfbp_freezing" -> {
                if (before.is(Blocks.WATER) && before.getFluidState().isSource()) next = Blocks.ICE.defaultBlockState();
                else if (soil && !before.is(Blocks.FARMLAND) && p.getY() < topYExclusive(server) - 1
                        && server.isEmptyBlock(p.above()) && Blocks.SNOW.defaultBlockState().canSurvive(server, p.above())) {
                    p = p.above();
                    next = Blocks.SNOW.defaultBlockState();
                }
            }
            case "tfbp_desertification", "tfbp_heating" -> {
                if (soil) next = Blocks.SAND.defaultBlockState();
                else if (before.is(Blocks.SNOW) || before.is(Blocks.WATER)) next = Blocks.AIR.defaultBlockState();
                else if (before.is(Blocks.ICE)) next = Blocks.WATER.defaultBlockState();
            }
            case "tfbp_flatification" -> {
                if (p.getY() > worldPosition.getY() && (before.is(BlockTags.DIRT) || before.is(BlockTags.GRASS_BLOCKS) || before.is(BlockTags.SAND)
                        || before.is(BlockTags.BASE_STONE_OVERWORLD) || before.is(BlockTags.LEAVES)
                        || before.is(BlockTags.LOGS) || before.is(Blocks.GRAVEL) || before.is(Blocks.SNOW))) {
                    next = Blocks.AIR.defaultBlockState();
                } else if (p.getY() < worldPosition.getY() && before.isAir()
                        && server.getEntities((net.minecraft.world.entity.Entity) null, new AABB(p), e -> !e.isSpectator() && e.isAlive()).isEmpty()) {
                    next = Blocks.DIRT.defaultBlockState();
                }
            }
            case "tfbp_mushroom" -> {
                if (soil && p.getY() < topYExclusive(server) - 1 && server.isEmptyBlock(p.above())) {
                    BlockPos mushPos = p.above();
                    if (!isWithinSpawnProtection(server, p) && !isWithinSpawnProtection(server, mushPos)) {
                        next = Blocks.BROWN_MUSHROOM.defaultBlockState();
                        soilPos = p;
                        soilReplacement = Blocks.MYCELIUM.defaultBlockState();
                        p = mushPos;
                    }
                }
            }
        }
        if (next == null || next.equals(server.getBlockState(p))) return false;
        if (server.getServer() != null) { /* R2-BUG-22-TF */
            var tfOwner = owner != null ? server.getServer().getPlayerList().getPlayer(owner) : null;
            if (tfOwner != null) {
                if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(server, tfOwner, p)) return false;
                if (soilPos != null && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(server, tfOwner, soilPos)) return false;
            } else if (com.ic2port.fabric.v26.special.ExplosiveBlock1201.hasClaimModLoaded()) {
                return false;
            }
        }
        if (isWithinSpawnProtection(server, p)) return false;
        if (soilPos != null && isWithinSpawnProtection(server, soilPos)) return false;
        if (soilPos != null && soilReplacement != null) {
            if (!server.setBlock(soilPos, soilReplacement, Block.UPDATE_ALL)) return false;
        }
        if (!server.setBlock(p, next, Block.UPDATE_ALL)) return false;
        energy.buffer().extract(500); setChanged();
        if ("tfbp_cultivation".equals(program) && server.dimension().equals(Level.END)) {
            Ic2Advancements1201.grantNearby(server, worldPosition, 32.0, "terraform_end_cultivation");
        }
        return true;
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int amount) { ItemStack result = ContainerHelper.removeItem(items, slot, amount); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { ItemStack result = ContainerHelper.takeItem(items, slot); setChanged(); return result; }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); stack.setCount(Math.min(stack.getCount(), stack.getMaxStackSize())); setChanged(); }
    @Override public void clearContent() { items.clear(); setChanged(); }
    @Override public boolean stillValid(Player player) {
        return player != null && level != null && com.ic2port.fabric.v26.util.World121.entityWorld(player) == level && level.getBlockEntity(worldPosition) == this
                && (!isSafe() || canAccessSafe(player))
                && (player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= 64 || isLinkedByPlayer(player));
    }
    public static boolean isWithinSpawnProtection(ServerLevel server, BlockPos targetPos) {
        if (server == null || targetPos == null || server.getServer() == null) return false;
        if (server.dimension() != Level.OVERWORLD) return false;
        if (server.getServer().getPlayerList().getOps().isEmpty()) return false;
        int radius = com.ic2port.fabric.v26.util.World121.spawnProtectionRadius(server.getServer());
        if (radius <= 0) return false;
        BlockPos spawn = com.ic2port.fabric.v26.util.World121.spawnPos(server);
        int dx = Math.abs(targetPos.getX() - spawn.getX());
        int dz = Math.abs(targetPos.getZ() - spawn.getZ());
        return Math.max(dx, dz) <= radius;
    }

    private boolean isLinkedByPlayer(Player player) {
        if (!isTrade() || level == null || player == null || com.ic2port.fabric.v26.util.World121.entityWorld(player) != level) return false;
        BlockPos p = player.blockPosition();
        long now = level.getGameTime();
        UUID playerId = player.getUUID();
        CachedRelayLink cached = linkedRelayCache.get(playerId);
        if (cached != null) {
            if (now >= cached.cachedAtTick() && now < cached.expiresAtTick()) {
                BlockPos rp = cached.relayPos();
                if (rp != null
                        && Math.abs(p.getX() - rp.getX()) <= 8
                        && Math.abs(p.getY() - rp.getY()) <= 4
                        && Math.abs(p.getZ() - rp.getZ()) <= 8
                        && level.hasChunkAt(rp)
                        && level.getBlockEntity(rp) instanceof SpecialMachineBlockEntity1201 relay
                        && !relay.isRemoved()
                        && relay.isWirelessTrade()
                        && worldPosition.equals(relay.target())) {
                    return true;
                }
            }
            linkedRelayCache.remove(playerId);
        }
        relayScanCount++;
        for (BlockPos near : BlockPos.betweenClosed(p.offset(-8, -4, -8), p.offset(8, 4, 8))) {
            if (level.hasChunkAt(near) && level.getBlockEntity(near) instanceof SpecialMachineBlockEntity1201 relay
                    && !relay.isRemoved() && relay.isWirelessTrade() && worldPosition.equals(relay.target())) {
                if (linkedRelayCache.size() >= 32) {
                    linkedRelayCache.entrySet().removeIf(
                            e -> now < e.getValue().cachedAtTick() || now >= e.getValue().expiresAtTick());
                    if (linkedRelayCache.size() >= 64) {
                        linkedRelayCache.clear();
                    }
                }
                linkedRelayCache.put(playerId, new CachedRelayLink(near.immutable(), now, now + RELAY_CACHE_TTL_TICKS));
                return true;
            }
        }
        return false;
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (isSafe()) {
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            if ("personal_safe".equals(path) || "personal_chest".equals(path) || !stack.getItem().canFitInsideContainerItems()) {
                return false;
            }
            return true;
        }
        if (kind().equals("terraformer")) return slot == 0 && BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("ic2port")
                && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().matches("tfbp_(cultivation|irrigation|chilling|desertification|flatification|mushroom|freezing|heating)");
        if (isTrade()) return slot >= 0 && slot < 14;
        return !kind().equals("teleporter");
    }
    @Override public int[] getSlotsForFace(Direction side) {
        if (isTrade()) {
            return side == null ? new int[0] : IntStream.range(2, 14).toArray();
        }
        return new int[0];
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) { return side != null && isTrade() && slot >= 2 && slot < 14 && ItemStack.isSameItemSameComponents(stack, items.get(1)); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }
    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {com.ic2port.fabric.v26.util.View121.writeInventory(nbt, items, registryLookup); nbt.putLong("energy", energy.buffer().stored());
        if (owner != null) com.ic2port.fabric.v26.util.Nbt121.putUuid(nbt, "owner", owner);
        if (!allowedPlayers.isEmpty()) {
            ListTag allowed = new ListTag();
            for (UUID id : allowedPlayers) allowed.add(StringTag.valueOf(id.toString()));
            nbt.put("allowedPlayers", allowed);
        }
        if (safeNonce != 0L) nbt.putLong("safeNonce", safeNonce);
        if (target != null) nbt.putLong("target", target.asLong());
        nbt.putInt("cursor", cursor); nbt.putInt("cooldown", cooldown);
    }
    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {items.clear(); com.ic2port.fabric.v26.util.View121.readInventory(nbt, items, registryLookup);
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {items.clear(); com.ic2port.fabric.v26.util.View121.readInventory(nbt, items, registryLookup);*///? }
        energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "energy"))));
        owner = com.ic2port.fabric.v26.util.Nbt121.containsUuid(nbt, "owner") ? com.ic2port.fabric.v26.util.Nbt121.getUuid(nbt, "owner") : null;
        allowedPlayers.clear();
        ListTag allowed = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "allowedPlayers", Tag.TAG_STRING);
        for (int i = 0; i < allowed.size(); i++) {
            try { allowedPlayers.add(UUID.fromString(com.ic2port.fabric.v26.util.Nbt121.listString(allowed, i))); } catch (IllegalArgumentException ignored) { }
        }
        safeNonce = nbt.contains("safeNonce") ? com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "safeNonce") : 0L;
        if (isSafe() && safeNonce == 0L && level != null) safeNonce = nextNonZeroNonce();
        target = nbt.contains("target") ? BlockPos.of(com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "target")) : null;
        cursor = Math.floorMod(com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "cursor"), 2601); cooldown = Math.max(0, Math.min(40, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "cooldown")));
        openers = nbt.contains("openers") ? Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "openers")) : 0;
    }
    //? if <26.4 {
    @Override public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registryLookup) {
    //? } else {
    /*@Override public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registryLookup) {*///? }
        if (isSafe() || isTrade() || isWirelessTrade()) {
            CompoundTag nbt = new CompoundTag();
            nbt.putInt("openers", openers);
            return nbt;
        }
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("openers", openers);
        return nbt;
    }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            net.minecraft.world.Containers.dropContents(level, pos, this); clearContent();
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
