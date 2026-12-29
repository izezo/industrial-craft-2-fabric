package com.ic2port.fabric.v121.special;

import com.ic2port.core.energy.*;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.energy.*;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import java.util.UUID;
import com.ic2port.fabric.v121.Ic2Advancements1201;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/** Server-owned special machine state. Values are local gameplay baselines. */
public final class SpecialMachineBlockEntity1201 extends BlockEntity implements SidedInventory, EnergyNodeProvider1201 {
    private static final long RELAY_CACHE_TTL_TICKS = 20L;
    private record CachedRelayLink(BlockPos relayPos, long cachedAtTick, long expiresAtTick) { }
    private final DefaultedList<ItemStack> items = DefaultedList.ofSize(27, ItemStack.EMPTY);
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

    private static int topYExclusive(World world) {
        //? if <1.21.2 {
        return world.getTopY();
        //? } else {
        /*return world.getTopYInclusive() + 1;*/
        //? }
    }
    private final Map<UUID, CachedRelayLink> linkedRelayCache = new HashMap<>();
    private int relayScanCount;
    private BlockPos target;
    private int cursor;
    private int cooldown;
    private int openers;

    public SpecialMachineBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.SPECIAL_ENTITY, pos, state);
        boolean isTerraformer = "terraformer".equals(Registries.BLOCK.getId(state.getBlock()).getPath());
        this.energy = isTerraformer
                ? new BufferedEnergyNode(VoltageTier.HV, 100_000)
                : new BufferedEnergyNode(VoltageTier.EV, 10_000_000);
    }
    public String kind() { return Registries.BLOCK.getId(getCachedState().getBlock()).getPath(); }
    public boolean isSafe() { return kind().equals("personal_chest") || kind().equals("personal_safe"); }
    public boolean isTrade() { return kind().equals("trade_o_mat"); }
    public boolean isWirelessTrade() { return kind().equals("wireless_trade_o_mat") || kind().equals("trading_terminal"); }
    public UUID ownerUuid() { return owner; }
    public boolean ownedBy(PlayerEntity player) { return owner != null && player != null && owner.equals(player.getUuid()); }
    public boolean canAccessSafe(PlayerEntity player) {
        return ownedBy(player) || (player != null && allowedPlayers.contains(player.getUuid()));
    }
    public void addAllowedPlayer(UUID uuid) {
        if (uuid != null && (allowedPlayers.contains(uuid) || allowedPlayers.size() < MAX_ALLOWED_PLAYERS) && allowedPlayers.add(uuid)) markDirty();
    }
    private long nextNonZeroNonce() {
        long v = (world != null ? world.random.nextLong() : java.util.concurrent.ThreadLocalRandom.current().nextLong());
        return v == 0L ? 1L : v;
    }
    public long safeNonce() {
        if (safeNonce == 0L) {
            safeNonce = nextNonZeroNonce();
            markDirty();
        }
        return safeNonce;
    }
    public void revokeAllAccess() {
        long next = nextNonZeroNonce();
        if (next == safeNonce) next = (next == Long.MAX_VALUE) ? 1L : next + 1L;
        safeNonce = next;
        allowedPlayers.clear();
        markDirty();
    }
    public void claim(PlayerEntity player) { if (owner == null && player != null) { owner = player.getUuid(); if (isSafe() && safeNonce == 0L) safeNonce = nextNonZeroNonce(); markDirty(); } }
    public void link(BlockPos destination) {
        target = destination == null ? null : destination.toImmutable();
        linkedRelayCache.clear();
        markDirty();
    }
    public BlockPos target() { return target; }
    public int relayScanCount() { return relayScanCount; }
    @Override public void markRemoved() {
        super.markRemoved();
        linkedRelayCache.clear();
    }
    public boolean isOpen() { return openers > 0; }
    //? if <1.21.9 {
    @Override public void onOpen(PlayerEntity player) {
        onOpenSafe();
    }
    @Override public void onClose(PlayerEntity player) {
        onCloseSafe();
    }
    //? } else {
    /*@Override public void onOpen(net.minecraft.entity.ContainerUser user) {
        onOpenSafe();
    }
    @Override public void onClose(net.minecraft.entity.ContainerUser user) {
        onCloseSafe();
    }*/
    //? }
    private void onOpenSafe() {
        openers++;
        if (world != null && !world.isClient && isSafe()) {
            world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
        }
    }
    private void onCloseSafe() {
        openers = Math.max(0, openers - 1);
        if (world != null && !world.isClient && isSafe()) {
            world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
        }
    }
    @Override public EnergyNode energyNode() { return isTrade() || isSafe() || isWirelessTrade() ? INACTIVE : energy; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canAcceptFrom(Direction side) { return !(isSafe() || isTrade() || isWirelessTrade()); }
    @Override public boolean canEmitTo(Direction side) { return false; }

    public static void tick(World world, BlockPos pos, BlockState state, SpecialMachineBlockEntity1201 machine) {
        if (!(world instanceof ServerWorld server)) return;
        String kind = machine.kind();
        if (!kind.equals("teleporter") && !kind.equals("terraformer")) return;
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        boolean active = kind.equals("teleporter")
                ? ((world.isReceivingRedstonePower(pos) && machine.target != null && machine.energy.buffer().stored() >= 2500) || machine.cooldown > 0)
                : (!world.isReceivingRedstonePower(pos) && machine.isValid(0, machine.items.get(0)) && machine.energy.buffer().stored() >= 500);
        boolean litChanged = state.contains(SpecialMachineBlock1201.LIT) && state.get(SpecialMachineBlock1201.LIT) != active;
        if (litChanged) {
            world.setBlockState(pos, state.with(SpecialMachineBlock1201.LIT, active), Block.NOTIFY_LISTENERS);
        }
        if (machine.cooldown > 0) {
            machine.cooldown--;
            if (machine.cooldown == 0) machine.markDirty();
            return;
        }
        if (kind.equals("teleporter")) {
            if (world.isReceivingRedstonePower(pos)) {
                for (Entity entity : world.getEntitiesByClass(
                        Entity.class, new Box(pos).stretch(0, 2, 0),
                        e -> !e.isSpectator() && !(e instanceof AbstractDecorationEntity))) {
                    if (machine.teleport(entity)) break;
                }
            }
        } else if (!world.isReceivingRedstonePower(pos)) {
            machine.cooldown = 19;
            boolean acted = false;
            for (int attempt = 0; attempt < 32; attempt++) {
                if (machine.terraform(server)) {
                    acted = true;
                    break;
                }
            }
            if (acted || litChanged) machine.markDirty();
        }
    }

    public static int teleportWeight(Entity entity) {
        if (entity instanceof PlayerEntity player) {
            int carried = 0;
            for (int i = 0; i < player.getInventory().size(); i++) carried += player.getInventory().getStack(i).getCount();
            return 1000 + carried * 10;
        }
        return entity instanceof LivingEntity ? 500 : 100;
    }

    public static long teleportCost(double distance, int weight) {
        return (long) Math.ceil(Math.max(1, weight) * Math.pow(Math.max(0.0, distance) + 10.0, 0.7) * 5.0);
    }

    public boolean teleport(Entity entity) {
        if (!(world instanceof ServerWorld server) || target == null || cooldown > 0 || entity.hasPortalCooldown()
                || !entity.isAlive()
                || entity instanceof net.minecraft.entity.boss.dragon.EnderDragonEntity
                || entity instanceof net.minecraft.entity.boss.WitherEntity
                || entity instanceof net.minecraft.entity.mob.WardenEntity
                || entity instanceof net.minecraft.entity.TntEntity
                || entity instanceof ExplosiveEntity1201
                || entity instanceof net.minecraft.entity.decoration.EndCrystalEntity
                || (entity instanceof net.minecraft.entity.decoration.ArmorStandEntity stand && stand.isMarker())
                || entity.hasVehicle() || entity.hasPassengers()
                || !world.getWorldBorder().contains(target)) return false;
        int weight = teleportWeight(entity);
        long cost = teleportCost(Math.sqrt(pos.getSquaredDistance(target)), weight);
        if (energy.buffer().stored() < cost) return false;
        if (!world.isChunkLoaded(target)) { cooldown = 19; return false; }
        if (!(world.getBlockEntity(target) instanceof SpecialMachineBlockEntity1201 destination)
                || !destination.kind().equals("teleporter")
                || !pos.equals(destination.target())) {
            target = null;
            cooldown = 19;
            markDirty();
            return false;
        }
        Vec3d landing = Vec3d.ofBottomCenter(target.up());
        Box box = entity.getBoundingBox().offset(landing.subtract(com.ic2port.fabric.v121.util.World121.entityPos(entity)));
        if (box.maxY > topYExclusive(world) || !world.isSpaceEmpty(entity, box)
                || !world.getBlockState(target.up()).getFluidState().isEmpty()
                || !world.getBlockState(target.up(2)).getFluidState().isEmpty()) {
            cooldown = 19;
            return false;
        }
        //? if <1.21.2 {
        int tpMinX = MathHelper.floor(box.minX);
        int tpMinY = MathHelper.floor(box.minY);
        int tpMinZ = MathHelper.floor(box.minZ);
        int tpMaxX = MathHelper.floor(box.maxX - 1.0E-7);
        int tpMaxY = MathHelper.floor(box.maxY - 1.0E-7);
        int tpMaxZ = MathHelper.floor(box.maxZ - 1.0E-7);
        for (int bx = tpMinX; bx <= tpMaxX; bx++) {
            for (int by = tpMinY; by <= tpMaxY; by++) {
                for (int bz = tpMinZ; bz <= tpMaxZ; bz++) {
                    BlockState bs = world.getBlockState(new BlockPos(bx, by, bz));
                    if (!bs.getFluidState().isEmpty() || bs.isOf(Blocks.FIRE) || bs.isOf(Blocks.SOUL_FIRE) || bs.isOf(Blocks.LAVA)) {
                        cooldown = 19;
                        return false;
                    }
                }
            }
        }
        if (!entity.teleport(server, landing.x, landing.y, landing.z, Set.of(), entity.getYaw(), entity.getPitch())) { cooldown = 19; return false; }
        //? } else {
        /*if (!entity.teleport(server, landing.x, landing.y, landing.z, Set.of(), entity.getYaw(), entity.getPitch(), true)) { cooldown = 19; return false; }*/
        //? }
        server.playSound(null, pos, com.ic2port.fabric.v121.ModSounds1201.TELE_USE,
                net.minecraft.sound.SoundCategory.BLOCKS, 1.0f, 1.0f);
        server.playSound(null, target, com.ic2port.fabric.v121.ModSounds1201.TELE_USE,
                net.minecraft.sound.SoundCategory.BLOCKS, 1.0f, 1.0f);
        server.spawnParticles(net.minecraft.particle.ParticleTypes.PORTAL,
                pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 16, 0.35, 0.5, 0.35, 0.25);
        server.spawnParticles(net.minecraft.particle.ParticleTypes.PORTAL,
                target.getX() + 0.5, target.getY() + 1.2, target.getZ() + 0.5, 16, 0.35, 0.5, 0.35, 0.25);
        energy.buffer().extract(cost);
        entity.setPortalCooldown(40);
        entity.fallDistance = 0;
        cooldown = destination.cooldown = 40;
        markDirty(); destination.markDirty();
        if (Math.sqrt(pos.getSquaredDistance(target)) >= 1000.0 && entity instanceof ServerPlayerEntity sp) {
            Ic2Advancements1201.grant(sp, "teleport_far_away");
        }
        return true;
    }

    /** Atomic trade: templates are never consumed; stock and payment space are checked first. */
    public boolean trade(PlayerEntity player) {
        return trade(player, false);
    }

    public boolean trade(PlayerEntity player, boolean wireless) {
        if (!isTrade() || isRemoved() || world == null || player == null || com.ic2port.fabric.v121.util.World121.entityWorld(player) != world || !world.isChunkLoaded(pos)
                || world.getBlockEntity(pos) != this || (!wireless && !canPlayerUse(player)) || ownedBy(player)) return false;
        ItemStack price = items.get(0), product = items.get(1);
        if (price.isEmpty() || product.isEmpty()) return false;
        int available = 0, stock = 0, paymentRoom = 0;
        for (int i = 0; i < 36; i++) if (ItemStack.areItemsAndComponentsEqual(player.getInventory().getStack(i), price)) available += player.getInventory().getStack(i).getCount();
        for (int i = 2; i < 14; i++) if (ItemStack.areItemsAndComponentsEqual(items.get(i), product)) stock += items.get(i).getCount();
        for (int i = 14; i < 27; i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) paymentRoom += price.getMaxCount();
            else if (ItemStack.areItemsAndComponentsEqual(stack, price)) paymentRoom += Math.max(0, price.getMaxCount() - stack.getCount());
        }
        if (available < price.getCount() || stock < product.getCount() || paymentRoom < price.getCount()) return false;
        // Simulate the player's resulting main inventory, including slots freed by payment.
        DefaultedList<ItemStack> after = DefaultedList.ofSize(36, ItemStack.EMPTY);
        for (int i = 0; i < 36; i++) after.set(i, player.getInventory().getStack(i).copy());
        removeMatching(after, 0, 36, price, price.getCount());
        if (!insertMatching(after, 0, 36, product.copy())) return false;
        removeMatching(items, 2, 14, product, product.getCount());
        insertMatching(items, 14, 27, price.copy());
        for (int i = 0; i < 36; i++) player.getInventory().setStack(i, after.get(i));
        player.getInventory().markDirty(); markDirty();
        return true;
    }

    private static void removeMatching(DefaultedList<ItemStack> list, int from, int to, ItemStack wanted, int count) {
        for (int i = from; i < to && count > 0; i++) if (ItemStack.areItemsAndComponentsEqual(list.get(i), wanted)) {
            int removed = Math.min(count, list.get(i).getCount()); list.get(i).decrement(removed); count -= removed;
        }
    }
    private static boolean insertMatching(DefaultedList<ItemStack> list, int from, int to, ItemStack moving) {
        for (int pass = 0; pass < 2; pass++) for (int i = from; i < to && !moving.isEmpty(); i++) {
            ItemStack stack = list.get(i);
            if (pass == 0 && ItemStack.areItemsAndComponentsEqual(stack, moving)) {
                int n = Math.min(moving.getCount(), Math.max(0, stack.getMaxCount() - stack.getCount())); stack.increment(n); moving.decrement(n);
            } else if (pass == 1 && stack.isEmpty()) {
                int n = Math.min(moving.getCount(), moving.getMaxCount()); list.set(i, moving.copyWithCount(n)); moving.decrement(n);
            }
        }
        return moving.isEmpty();
    }

    public boolean terraform(ServerWorld server) {
        if (!isValid(0, items.get(0))) return false;
        String program = Registries.ITEM.getId(items.get(0).getItem()).getPath();
        if (!program.startsWith("tfbp_") || energy.buffer().stored() < 500) return false;
        // Bounded deterministic scan: 17x17 columns, nine elevations. Never force-load chunks.
        int index = Math.floorMod(cursor++, 17 * 17 * 9);
        BlockPos p = pos.add(index % 17 - 8, index / 289 - 4, (index / 17) % 17 - 8);
        if (p.equals(pos) || !server.isChunkLoaded(p) || !server.getWorldBorder().contains(p)
                || !server.canSetBlock(p) || server.getBlockEntity(p) != null) return false;
        BlockState before = server.getBlockState(p), next = null;
        BlockPos soilPos = null;
        BlockState soilReplacement = null;
        boolean soil = before.isIn(BlockTags.DIRT) || before.isOf(Blocks.FARMLAND);
        switch (program) {
            case "tfbp_cultivation" -> {
                if ((before.isOf(Blocks.DIRT) || before.isOf(Blocks.END_STONE)) && server.isAir(p.up())) {
                    next = Blocks.GRASS_BLOCK.getDefaultState();
                } else if (before.isOf(Blocks.GRASS_BLOCK) && p.getY() < topYExclusive(server) - 1
                        && server.isAir(p.up()) && server.getLightLevel(p.up()) >= 9) {
                    BlockPos plantPos = p.up();
                    if (!isWithinSpawnProtection(server, p) && !isWithinSpawnProtection(server, plantPos)) {
                        next = Blocks.WHEAT.getDefaultState();
                        soilPos = p;
                        soilReplacement = Blocks.FARMLAND.getDefaultState().with(FarmlandBlock.MOISTURE, 7);
                        p = plantPos;
                    }
                }
            }
            case "tfbp_irrigation" -> {
                if (before.isOf(Blocks.SAND) || before.isOf(Blocks.RED_SAND)) next = Blocks.DIRT.getDefaultState();
                else if (before.isOf(Blocks.FARMLAND) && before.get(FarmlandBlock.MOISTURE) < 7) next = before.with(FarmlandBlock.MOISTURE, 7);
                else if (before.isOf(Blocks.FIRE)) next = Blocks.AIR.getDefaultState();
            }
            case "tfbp_chilling", "tfbp_freezing" -> {
                if (before.isOf(Blocks.WATER) && before.getFluidState().isStill()) next = Blocks.ICE.getDefaultState();
                else if (soil && !before.isOf(Blocks.FARMLAND) && p.getY() < topYExclusive(server) - 1
                        && server.isAir(p.up()) && Blocks.SNOW.getDefaultState().canPlaceAt(server, p.up())) {
                    p = p.up();
                    next = Blocks.SNOW.getDefaultState();
                }
            }
            case "tfbp_desertification", "tfbp_heating" -> {
                if (soil) next = Blocks.SAND.getDefaultState();
                else if (before.isOf(Blocks.SNOW) || before.isOf(Blocks.WATER)) next = Blocks.AIR.getDefaultState();
                else if (before.isOf(Blocks.ICE)) next = Blocks.WATER.getDefaultState();
            }
            case "tfbp_flatification" -> {
                if (p.getY() > pos.getY() && (before.isIn(BlockTags.DIRT) || before.isIn(BlockTags.SAND)
                        || before.isIn(BlockTags.BASE_STONE_OVERWORLD) || before.isIn(BlockTags.LEAVES)
                        || before.isIn(BlockTags.LOGS) || before.isOf(Blocks.GRAVEL) || before.isOf(Blocks.SNOW))) {
                    next = Blocks.AIR.getDefaultState();
                } else if (p.getY() < pos.getY() && before.isAir()
                        && server.getOtherEntities(null, new Box(p), e -> !e.isSpectator() && e.isAlive()).isEmpty()) {
                    next = Blocks.DIRT.getDefaultState();
                }
            }
            case "tfbp_mushroom" -> {
                if (soil && p.getY() < topYExclusive(server) - 1 && server.isAir(p.up())) {
                    BlockPos mushPos = p.up();
                    if (!isWithinSpawnProtection(server, p) && !isWithinSpawnProtection(server, mushPos)) {
                        next = Blocks.BROWN_MUSHROOM.getDefaultState();
                        soilPos = p;
                        soilReplacement = Blocks.MYCELIUM.getDefaultState();
                        p = mushPos;
                    }
                }
            }
        }
        if (next == null || next.equals(server.getBlockState(p))) return false;
        if (server.getServer() != null) { /* R2-BUG-22-TF */
            var tfOwner = owner != null ? server.getServer().getPlayerManager().getPlayer(owner) : null;
            if (tfOwner != null) {
                if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(server, tfOwner, p)) return false;
                if (soilPos != null && !com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(server, tfOwner, soilPos)) return false;
            } else if (com.ic2port.fabric.v121.special.ExplosiveBlock1201.hasClaimModLoaded()) {
                return false;
            }
        }
        if (isWithinSpawnProtection(server, p)) return false;
        if (soilPos != null && isWithinSpawnProtection(server, soilPos)) return false;
        if (soilPos != null && soilReplacement != null) {
            if (!server.setBlockState(soilPos, soilReplacement, Block.NOTIFY_ALL)) return false;
        }
        if (!server.setBlockState(p, next, Block.NOTIFY_ALL)) return false;
        energy.buffer().extract(500); markDirty();
        if ("tfbp_cultivation".equals(program) && server.getRegistryKey().equals(World.END)) {
            Ic2Advancements1201.grantNearby(server, pos, 32.0, "terraform_end_cultivation");
        }
        return true;
    }

    @Override public int size() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getStack(int slot) { return items.get(slot); }
    @Override public ItemStack removeStack(int slot, int amount) { ItemStack result = Inventories.splitStack(items, slot, amount); if (!result.isEmpty()) markDirty(); return result; }
    @Override public ItemStack removeStack(int slot) { ItemStack result = Inventories.removeStack(items, slot); markDirty(); return result; }
    @Override public void setStack(int slot, ItemStack stack) { items.set(slot, stack); stack.setCount(Math.min(stack.getCount(), stack.getMaxCount())); markDirty(); }
    @Override public void clear() { items.clear(); markDirty(); }
    @Override public boolean canPlayerUse(PlayerEntity player) {
        return player != null && world != null && com.ic2port.fabric.v121.util.World121.entityWorld(player) == world && world.getBlockEntity(pos) == this
                && (!isSafe() || canAccessSafe(player))
                && (player.squaredDistanceTo(Vec3d.ofCenter(pos)) <= 64 || isLinkedByPlayer(player));
    }
    public static boolean isWithinSpawnProtection(ServerWorld server, BlockPos targetPos) {
        if (server == null || targetPos == null || server.getServer() == null) return false;
        if (server.getRegistryKey() != World.OVERWORLD) return false;
        if (server.getServer().getPlayerManager().getOpList().isEmpty()) return false;
        int radius = com.ic2port.fabric.v121.util.World121.spawnProtectionRadius(server.getServer());
        if (radius <= 0) return false;
        BlockPos spawn = com.ic2port.fabric.v121.util.World121.spawnPos(server);
        int dx = Math.abs(targetPos.getX() - spawn.getX());
        int dz = Math.abs(targetPos.getZ() - spawn.getZ());
        return Math.max(dx, dz) <= radius;
    }

    private boolean isLinkedByPlayer(PlayerEntity player) {
        if (!isTrade() || world == null || player == null || com.ic2port.fabric.v121.util.World121.entityWorld(player) != world) return false;
        BlockPos p = player.getBlockPos();
        long now = world.getTime();
        UUID playerId = player.getUuid();
        CachedRelayLink cached = linkedRelayCache.get(playerId);
        if (cached != null) {
            if (now >= cached.cachedAtTick() && now < cached.expiresAtTick()) {
                BlockPos rp = cached.relayPos();
                if (rp != null
                        && Math.abs(p.getX() - rp.getX()) <= 8
                        && Math.abs(p.getY() - rp.getY()) <= 4
                        && Math.abs(p.getZ() - rp.getZ()) <= 8
                        && world.isChunkLoaded(rp)
                        && world.getBlockEntity(rp) instanceof SpecialMachineBlockEntity1201 relay
                        && !relay.isRemoved()
                        && relay.isWirelessTrade()
                        && pos.equals(relay.target())) {
                    return true;
                }
            }
            linkedRelayCache.remove(playerId);
        }
        relayScanCount++;
        for (BlockPos near : BlockPos.iterate(p.add(-8, -4, -8), p.add(8, 4, 8))) {
            if (world.isChunkLoaded(near) && world.getBlockEntity(near) instanceof SpecialMachineBlockEntity1201 relay
                    && !relay.isRemoved() && relay.isWirelessTrade() && pos.equals(relay.target())) {
                if (linkedRelayCache.size() >= 32) {
                    linkedRelayCache.entrySet().removeIf(
                            e -> now < e.getValue().cachedAtTick() || now >= e.getValue().expiresAtTick());
                    if (linkedRelayCache.size() >= 64) {
                        linkedRelayCache.clear();
                    }
                }
                linkedRelayCache.put(playerId, new CachedRelayLink(near.toImmutable(), now, now + RELAY_CACHE_TTL_TICKS));
                return true;
            }
        }
        return false;
    }
    @Override public boolean isValid(int slot, ItemStack stack) {
        if (isSafe()) {
            String path = Registries.ITEM.getId(stack.getItem()).getPath();
            if ("personal_safe".equals(path) || "personal_chest".equals(path) || !stack.getItem().canBeNested()) {
                return false;
            }
            return true;
        }
        if (kind().equals("terraformer")) return slot == 0 && Registries.ITEM.getId(stack.getItem()).getNamespace().equals("ic2port")
                && Registries.ITEM.getId(stack.getItem()).getPath().matches("tfbp_(cultivation|irrigation|chilling|desertification|flatification|mushroom|freezing|heating)");
        if (isTrade()) return slot >= 0 && slot < 14;
        return !kind().equals("teleporter");
    }
    @Override public int[] getAvailableSlots(Direction side) {
        if (isTrade()) {
            return side == null ? new int[0] : IntStream.range(2, 14).toArray();
        }
        return new int[0];
    }
    @Override public boolean canInsert(int slot, ItemStack stack, Direction side) { return side != null && isTrade() && slot >= 2 && slot < 14 && ItemStack.areItemsAndComponentsEqual(stack, items.get(1)); }
    @Override public boolean canExtract(int slot, ItemStack stack, Direction side) {
        return false;
    }
    //? if <1.21.6 {
    @Override protected void writeNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        writeIc2Nbt(nbt, registryLookup);
    }
    //? } else {
    /*@Override protected void writeData(net.minecraft.storage.WriteView view) {
        super.writeData(view);
        NbtCompound _ic2Nbt = new NbtCompound();
        writeIc2Nbt(_ic2Nbt, getWorld() != null ? getWorld().getRegistryManager() : com.ic2port.fabric.v121.util.ItemNbt1206.registries());
        com.ic2port.fabric.v121.util.View121.putAll(view, _ic2Nbt);
    }*/
    //? }
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {com.ic2port.fabric.v121.util.View121.writeInventory(nbt, items, registryLookup); nbt.putLong("energy", energy.buffer().stored());
        if (owner != null) com.ic2port.fabric.v121.util.Nbt121.putUuid(nbt, "owner", owner);
        if (!allowedPlayers.isEmpty()) {
            NbtList allowed = new NbtList();
            for (UUID id : allowedPlayers) allowed.add(NbtString.of(id.toString()));
            nbt.put("allowedPlayers", allowed);
        }
        if (safeNonce != 0L) nbt.putLong("safeNonce", safeNonce);
        if (target != null) nbt.putLong("target", target.asLong());
        nbt.putInt("cursor", cursor); nbt.putInt("cooldown", cooldown);
    }
    //? if <1.21.6 {
    @Override public void readNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        readIc2Nbt(nbt, registryLookup);
    }
    //? } else {
    /*@Override protected void readData(net.minecraft.storage.ReadView view) {
        super.readData(view);
        readIc2Nbt(com.ic2port.fabric.v121.util.View121.toNbt(view), view.getRegistries());
    }*/
    //? }
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {items.clear(); com.ic2port.fabric.v121.util.View121.readInventory(nbt, items, registryLookup);
        energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "energy"))));
        owner = com.ic2port.fabric.v121.util.Nbt121.containsUuid(nbt, "owner") ? com.ic2port.fabric.v121.util.Nbt121.getUuid(nbt, "owner") : null;
        allowedPlayers.clear();
        NbtList allowed = com.ic2port.fabric.v121.util.Nbt121.getList(nbt, "allowedPlayers", NbtElement.STRING_TYPE);
        for (int i = 0; i < allowed.size(); i++) {
            try { allowedPlayers.add(UUID.fromString(com.ic2port.fabric.v121.util.Nbt121.listString(allowed, i))); } catch (IllegalArgumentException ignored) { }
        }
        safeNonce = nbt.contains("safeNonce") ? com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "safeNonce") : 0L;
        if (isSafe() && safeNonce == 0L && world != null) safeNonce = nextNonZeroNonce();
        target = nbt.contains("target") ? BlockPos.fromLong(com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "target")) : null;
        cursor = Math.floorMod(com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "cursor"), 2601); cooldown = Math.max(0, Math.min(40, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "cooldown")));
        openers = nbt.contains("openers") ? Math.max(0, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "openers")) : 0;
    }
    @Override public NbtCompound toInitialChunkDataNbt(net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        if (isSafe() || isTrade() || isWirelessTrade()) {
            NbtCompound nbt = new NbtCompound();
            nbt.putInt("openers", openers);
            return nbt;
        }
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("openers", openers);
        return nbt;
    }
    @Override public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
        if (world != null && !world.isClient && !oldState.isOf(world.getBlockState(pos).getBlock())) {
            net.minecraft.util.ItemScatterer.spawn(world, pos, this); clear();
        }
        super.onBlockReplaced(pos, oldState);
    }*/
    //? }
}
