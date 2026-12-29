package com.ic2port.fabric.v114.special;

import net.minecraft.util.Identifier;
import com.ic2port.core.energy.*;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.energy.*;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.DefaultedList;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import java.util.UUID;
import com.ic2port.fabric.v114.Ic2Advancements1201;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/** Server-owned special machine state. Values are local gameplay baselines. */
public final class SpecialMachineBlockEntity1201 extends BlockEntity implements SidedInventory, EnergyNodeProvider1201, net.minecraft.util.Tickable {
    private static final long RELAY_CACHE_TTL_TICKS = 20L;
    private static final class CachedRelayLink {
        private final BlockPos relayPos;
        private final long cachedAtTick;
        private final long expiresAtTick;

        private CachedRelayLink(BlockPos relayPos, long cachedAtTick, long expiresAtTick) {
            this.relayPos = relayPos;
            this.cachedAtTick = cachedAtTick;
            this.expiresAtTick = expiresAtTick;
        }

        private BlockPos relayPos() { return relayPos; }
        private long cachedAtTick() { return cachedAtTick; }
        private long expiresAtTick() { return expiresAtTick; }
    }
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }
    private final DefaultedList<ItemStack> items = DefaultedList.ofSize(27, ItemStack.EMPTY);
    public BufferedEnergyNode energy;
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
    private final Map<UUID, CachedRelayLink> linkedRelayCache = new HashMap<>();
    private int relayScanCount;
    private BlockPos target;
    private int cursor;
    private int cooldown;
    private int openers;
    private final String initialKind;

    public SpecialMachineBlockEntity1201() { this(ModBlocks1201.blockById("personal_safe").getDefaultState()); }
    public SpecialMachineBlockEntity1201(BlockState state) {
        super(ModBlocks1201.SPECIAL_ENTITY);
        this.initialKind = Reg119.BLOCK.getId(state.getBlock()).getPath();
        boolean isTerraformer = "terraformer".equals(this.initialKind);
        this.energy = isTerraformer
                ? new BufferedEnergyNode(VoltageTier.HV, 100_000)
                : new BufferedEnergyNode(VoltageTier.EV, 10_000_000);
    }
    public String kind() { return hasWorld() ? Reg119.BLOCK.getId(getCachedState().getBlock()).getPath() : initialKind; }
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
    @Override public void onInvOpen(PlayerEntity player) {
        openers++;
        if (world != null && !world.isClient && isSafe()) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 2);
        }
    }
    @Override public void onInvClose(PlayerEntity player) {
        openers = Math.max(0, openers - 1);
        if (world != null && !world.isClient && isSafe()) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 2);
        }
    }
    @Override public EnergyNode energyNode() { return isTrade() || isSafe() || isWirelessTrade() ? INACTIVE : energy; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canAcceptFrom(Direction side) { return !(isSafe() || isTrade() || isWirelessTrade()); }
    @Override public boolean canEmitTo(Direction side) { return false; }

    public static void tick(World world, BlockPos pos, BlockState state, SpecialMachineBlockEntity1201 machine) {
        if (!(world instanceof ServerWorld)) return; ServerWorld server = (ServerWorld) (world); 
        String kind = machine.kind();
        if (!kind.equals("teleporter") && !kind.equals("terraformer")) return;
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        boolean active = kind.equals("teleporter")
                ? ((world.isReceivingRedstonePower(pos) && machine.target != null && machine.energy.buffer().stored() >= 2500) || machine.cooldown > 0)
                : (!world.isReceivingRedstonePower(pos) && machine.isValidInvStack(0, machine.items.get(0)) && machine.energy.buffer().stored() >= 500);
        boolean litChanged = state.contains(SpecialMachineBlock1201.LIT) && state.get(SpecialMachineBlock1201.LIT) != active;
        if (litChanged) {
            world.setBlockState(pos, state.with(SpecialMachineBlock1201.LIT, active), 2);
        }
        if (machine.cooldown > 0) {
            machine.cooldown--;
            if (machine.cooldown == 0) machine.markDirty();
            return;
        }
        if (kind.equals("teleporter")) {
            if (world.isReceivingRedstonePower(pos)) {
                for (Entity entity : world.getEntities(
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
        if (entity instanceof PlayerEntity) { PlayerEntity player = (PlayerEntity) (entity); 
            int carried = 0;
            for (int i = 0; i < player.inventory.getInvSize(); i++) carried += player.inventory.getInvStack(i).getCount();
            return 1000 + carried * 10;
        }
        return entity instanceof LivingEntity ? 500 : 100;
    }

    public static long teleportCost(double distance, int weight) {
        return (long) Math.ceil(Math.max(1, weight) * Math.pow(Math.max(0.0, distance) + 10.0, 0.7) * 5.0);
    }

    public boolean teleport(Entity entity) {
        ServerWorld server = world instanceof ServerWorld ? (ServerWorld) world : null;
        if (server == null || target == null || cooldown > 0 || /*? >=1.19 {*//*entity.hasPortalCooldown()*//*?} else {*/(entity.netherPortalCooldown > 0)/*?}*/
                || !entity.isAlive()
                || entity instanceof net.minecraft.entity.boss.dragon.EnderDragonEntity
                || entity instanceof net.minecraft.entity.boss.WitherEntity
                || entity instanceof net.minecraft.entity.TntEntity
                || entity instanceof ExplosiveEntity1201
                || entity instanceof net.minecraft.entity.decoration.EnderCrystalEntity
                || (entity instanceof net.minecraft.entity.decoration.ArmorStandEntity && ((net.minecraft.entity.decoration.ArmorStandEntity) entity).isMarker())
                || entity.hasVehicle() || entity.hasPassengers()
                || !world.getWorldBorder().contains(target)) return false;
        int weight = teleportWeight(entity);
        long cost = teleportCost(Math.sqrt(pos.getSquaredDistance(target.getX(), target.getY(), target.getZ(), false)), weight);
        if (energy.buffer().stored() < cost) return false;
        if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, target)) { cooldown = 19; return false; }
        if (!(world.getBlockEntity(target) instanceof SpecialMachineBlockEntity1201)
                || !((SpecialMachineBlockEntity1201) (world.getBlockEntity(target))).kind().equals("teleporter")
                || !pos.equals(((SpecialMachineBlockEntity1201) (world.getBlockEntity(target))).target())) {
            target = null;
            cooldown = 19;
            markDirty();
            return false;
        } SpecialMachineBlockEntity1201 destination = (SpecialMachineBlockEntity1201) (world.getBlockEntity(target)); 
        Vec3d landing = com.ic2port.fabric.v114.util.Misc116.ofBottomCenter(target.up());
        Box box = entity.getBoundingBox().offset(landing.subtract(entity.getPos()));
        if (box.y2 > 256 || !world.doesNotCollide(entity, box)
                || !world.getBlockState(target.up()).getFluidState().isEmpty()
                || !world.getBlockState(target.up(2)).getFluidState().isEmpty()) {
            cooldown = 19;
            return false;
        }
        int tpMinX = MathHelper.floor(box.x1);
        int tpMinY = MathHelper.floor(box.y1);
        int tpMinZ = MathHelper.floor(box.z1);
        int tpMaxX = MathHelper.floor(box.x2 - 1.0E-7);
        int tpMaxY = MathHelper.floor(box.y2 - 1.0E-7);
        int tpMaxZ = MathHelper.floor(box.z2 - 1.0E-7);
        for (int bx = tpMinX; bx <= tpMaxX; bx++) {
            for (int by = tpMinY; by <= tpMaxY; by++) {
                for (int bz = tpMinZ; bz <= tpMaxZ; bz++) {
                    BlockState bs = world.getBlockState(new BlockPos(bx, by, bz));
                    if (!bs.getFluidState().isEmpty() || bs.getBlock() == Blocks.FIRE || bs.getBlock() == Blocks.LAVA) {
                        cooldown = 19;
                        return false;
                    }
                }
            }
        }
        //? if >=1.19.4 {
        /*if (!entity.teleport(server, landing.x, landing.y, landing.z, Set.of(), entity.yaw, entity.pitch)) return false;
        *///?} else {
        if (entity instanceof ServerPlayerEntity) { ServerPlayerEntity sp = (ServerPlayerEntity) (entity); 
            sp.teleport(server, landing.x, landing.y, landing.z, entity.yaw, entity.pitch);
        } else if (entity.world == server) {
            entity.refreshPositionAndAngles(landing.x, landing.y, landing.z, entity.yaw, entity.pitch);
        } else {
            entity.changeDimension(server.getDimension().getType());
            entity.refreshPositionAndAngles(landing.x, landing.y, landing.z, entity.yaw, entity.pitch);
        }
        //?}
        server.playSound(null, pos, com.ic2port.fabric.v114.ModSounds1201.TELE_USE,
                net.minecraft.sound.SoundCategory.BLOCKS, 1.0f, 1.0f);
        server.playSound(null, target, com.ic2port.fabric.v114.ModSounds1201.TELE_USE,
                net.minecraft.sound.SoundCategory.BLOCKS, 1.0f, 1.0f);
        server.spawnParticles(net.minecraft.particle.ParticleTypes.PORTAL,
                pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 16, 0.35, 0.5, 0.35, 0.25);
        server.spawnParticles(net.minecraft.particle.ParticleTypes.PORTAL,
                target.getX() + 0.5, target.getY() + 1.2, target.getZ() + 0.5, 16, 0.35, 0.5, 0.35, 0.25);
        energy.buffer().extract(cost);
        /*? >=1.19 {*//*entity.resetPortalCooldown();*//*?} else {*/entity.netherPortalCooldown = entity.getDefaultNetherPortalCooldown();/*?}*/
        entity.fallDistance = 0;
        cooldown = destination.cooldown = 40;
        markDirty(); destination.markDirty();
        if (Math.sqrt(pos.getSquaredDistance(target.getX(), target.getY(), target.getZ(), false)) >= 1000.0 && entity instanceof ServerPlayerEntity) { ServerPlayerEntity sp = (ServerPlayerEntity) (entity); 
            Ic2Advancements1201.grant(sp, "teleport_far_away");
        }
        return true;
    }

    /** Atomic trade: templates are never consumed; stock and payment space are checked first. */
    public boolean trade(PlayerEntity player) {
        return trade(player, false);
    }

    public boolean trade(PlayerEntity player, boolean wireless) {
        if (!isTrade() || isRemoved() || world == null || player == null || player.world != world || !com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, pos)
                || world.getBlockEntity(pos) != this || (!wireless && !canPlayerUseInv(player)) || ownedBy(player)) return false;
        ItemStack price = items.get(0), product = items.get(1);
        if (price.isEmpty() || product.isEmpty()) return false;
        int available = 0, stock = 0, paymentRoom = 0;
        for (int i = 0; i < 36; i++) if (com.ic2port.fabric.v114.util.Misc116.canCombine(player.inventory.getInvStack(i), price)) available += player.inventory.getInvStack(i).getCount();
        for (int i = 2; i < 14; i++) if (com.ic2port.fabric.v114.util.Misc116.canCombine(items.get(i), product)) stock += items.get(i).getCount();
        for (int i = 14; i < 27; i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) paymentRoom += price.getMaxCount();
            else if (com.ic2port.fabric.v114.util.Misc116.canCombine(stack, price)) paymentRoom += Math.max(0, price.getMaxCount() - stack.getCount());
        }
        if (available < price.getCount() || stock < product.getCount() || paymentRoom < price.getCount()) return false;
        // Simulate the player's resulting main inventory, including slots freed by payment.
        DefaultedList<ItemStack> after = DefaultedList.ofSize(36, ItemStack.EMPTY);
        for (int i = 0; i < 36; i++) after.set(i, player.inventory.getInvStack(i).copy());
        removeMatching(after, 0, 36, price, price.getCount());
        if (!insertMatching(after, 0, 36, product.copy())) return false;
        removeMatching(items, 2, 14, product, product.getCount());
        insertMatching(items, 14, 27, price.copy());
        for (int i = 0; i < 36; i++) player.inventory.setInvStack(i, after.get(i));
        player.inventory.markDirty(); markDirty();
        return true;
    }

    private static void removeMatching(DefaultedList<ItemStack> list, int from, int to, ItemStack wanted, int count) {
        for (int i = from; i < to && count > 0; i++) if (com.ic2port.fabric.v114.util.Misc116.canCombine(list.get(i), wanted)) {
            int removed = Math.min(count, list.get(i).getCount()); list.get(i).decrement(removed); count -= removed;
        }
    }
    private static boolean insertMatching(DefaultedList<ItemStack> list, int from, int to, ItemStack moving) {
        for (int pass = 0; pass < 2; pass++) for (int i = from; i < to && !moving.isEmpty(); i++) {
            ItemStack stack = list.get(i);
            if (pass == 0 && com.ic2port.fabric.v114.util.Misc116.canCombine(stack, moving)) {
                int n = Math.min(moving.getCount(), Math.max(0, stack.getMaxCount() - stack.getCount())); stack.increment(n); moving.decrement(n);
            } else if (pass == 1 && stack.isEmpty()) {
                int n = Math.min(moving.getCount(), moving.getMaxCount()); list.set(i, com.ic2port.fabric.v114.util.Misc119.copyWithCount(moving, n)); moving.decrement(n);
            }
        }
        return moving.isEmpty();
    }

    public boolean terraform(ServerWorld server) {
        if (!isValidInvStack(0, items.get(0))) return false;
        String program = Reg119.ITEM.getId(items.get(0).getItem()).getPath();
        if (!program.startsWith("tfbp_") || energy.buffer().stored() < 500) return false;
        // Bounded deterministic scan: 17x17 columns, nine elevations. Never force-load chunks.
        int index = Math.floorMod(cursor++, 17 * 17 * 9);
        BlockPos p = pos.add(index % 17 - 8, index / 289 - 4, (index / 17) % 17 - 8);
        if (p.equals(pos) || !com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(server, p) || !server.getWorldBorder().contains(p)
                || !server.canSetBlock(p) || server.getBlockEntity(p) != null) return false;
        BlockState before = server.getBlockState(p), next = null;
        BlockPos soilPos = null;
        BlockState soilReplacement = null;
        boolean soil = com.ic2port.fabric.v114.util.Misc116.isDirt116(before) || com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.FARMLAND);
        switch (program) {
    case "tfbp_cultivation":
        {
            if ((com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.DIRT) || com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.END_STONE)) && server.isAir(p.up())) {
                    next = Blocks.GRASS_BLOCK.getDefaultState();
                } else if (com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.GRASS_BLOCK) && p.getY() < 256 - 1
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
        break;
    case "tfbp_irrigation":
        {
            if (com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.SAND) || com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.RED_SAND)) next = Blocks.DIRT.getDefaultState();
                else if (com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.FARMLAND) && before.get(FarmlandBlock.MOISTURE) < 7) next = before.with(FarmlandBlock.MOISTURE, 7);
                else if (com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.FIRE)) next = Blocks.AIR.getDefaultState();
        }
        break;
    case "tfbp_chilling":
    case "tfbp_freezing":
        {
            if (com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.WATER) && before.getFluidState().isStill()) next = Blocks.ICE.getDefaultState();
                else if (soil && !com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.FARMLAND) && p.getY() < 256 - 1
                        && server.isAir(p.up()) && Blocks.SNOW.getDefaultState().canPlaceAt(server, p.up())) {
                    p = p.up();
                    next = Blocks.SNOW.getDefaultState();
                }
        }
        break;
    case "tfbp_desertification":
    case "tfbp_heating":
        {
            if (soil) next = Blocks.SAND.getDefaultState();
                else if (com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.SNOW) || com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.WATER)) next = Blocks.AIR.getDefaultState();
                else if (com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.ICE)) next = Blocks.WATER.getDefaultState();
        }
        break;
    case "tfbp_flatification":
        {
            if (p.getY() > pos.getY() && (com.ic2port.fabric.v114.util.Misc116.isDirt116(before) || before.matches(BlockTags.SAND)
                        || before.matches(net.fabricmc.fabric.api.tag.TagRegistry.block(new Identifier("c", "stone"))) || before.matches(BlockTags.LEAVES)
                        || before.matches(BlockTags.LOGS) || com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.GRAVEL) || com.ic2port.fabric.v114.util.Misc116.isOf(before, Blocks.SNOW))) {
                    next = Blocks.AIR.getDefaultState();
                } else if (p.getY() < pos.getY() && before.isAir()
                        && server.getEntities((Entity) null, new Box(p), e -> !e.isSpectator() && e.isAlive()).isEmpty()) {
                    next = Blocks.DIRT.getDefaultState();
                }
        }
        break;
    case "tfbp_mushroom":
        {
            if (soil && p.getY() < 256 - 1 && server.isAir(p.up())) {
                    BlockPos mushPos = p.up();
                    if (!isWithinSpawnProtection(server, p) && !isWithinSpawnProtection(server, mushPos)) {
                        next = Blocks.BROWN_MUSHROOM.getDefaultState();
                        soilPos = p;
                        soilReplacement = Blocks.MYCELIUM.getDefaultState();
                        p = mushPos;
                    }
                }
        }
        break;
}
        if (next == null || next.equals(server.getBlockState(p))) return false;
        if (server.getServer() != null) { /* R2-BUG-22-TF */
            PlayerEntity tfOwner = owner != null ? server.getServer().getPlayerManager().getPlayer(owner) : null;
            if (tfOwner != null) {
                if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(server, tfOwner, p)) return false;
                if (soilPos != null && !com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(server, tfOwner, soilPos)) return false;
            } else if (com.ic2port.fabric.v114.special.ExplosiveBlock1201.hasClaimModLoaded()) {
                return false;
            }
        }
        if (isWithinSpawnProtection(server, p)) return false;
        if (soilPos != null && isWithinSpawnProtection(server, soilPos)) return false;
        if (soilPos != null && soilReplacement != null) {
            if (!server.setBlockState(soilPos, soilReplacement, 3)) return false;
        }
        if (!server.setBlockState(p, next, 3)) return false;
        energy.buffer().extract(500); markDirty();
        if ("tfbp_cultivation".equals(program) && server.getDimension().getType().equals(net.minecraft.world.dimension.DimensionType.THE_END)) {
            Ic2Advancements1201.grantNearby(server, pos, 32.0, "terraform_end_cultivation");
        }
        return true;
    }

    @Override public int getInvSize() { return items.size(); }
    @Override public boolean isInvEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getInvStack(int slot) { return items.get(slot); }
    @Override public ItemStack takeInvStack(int slot, int amount) { ItemStack result = Inventories.splitStack(items, slot, amount); if (!result.isEmpty()) markDirty(); return result; }
    @Override public ItemStack removeInvStack(int slot) { ItemStack result = Inventories.removeStack(items, slot); markDirty(); return result; }
    @Override public void setInvStack(int slot, ItemStack stack) { items.set(slot, stack); stack.setCount(Math.min(stack.getCount(), stack.getMaxCount())); markDirty(); }
    @Override public void clear() { items.clear(); markDirty(); }
    @Override public boolean canPlayerUseInv(PlayerEntity player) {
        return player != null && world != null && player.world == world && world.getBlockEntity(pos) == this
                && (!isSafe() || canAccessSafe(player))
                && (player.squaredDistanceTo(com.ic2port.fabric.v114.util.Misc116.ofCenter(pos)) <= 64 || isLinkedByPlayer(player));
    }
    public static boolean isWithinSpawnProtection(ServerWorld server, BlockPos targetPos) {
        if (server == null || targetPos == null || server.getServer() == null) return false;
        if (server.getDimension().getType() != net.minecraft.world.dimension.DimensionType.OVERWORLD) return false;
        if (server.getServer().getPlayerManager().getOpList().isEmpty()) return false;
        int radius = server.getServer().getSpawnProtectionRadius();
        if (radius <= 0) return false;
        BlockPos spawn = server.getSpawnPos();
        int dx = Math.abs(targetPos.getX() - spawn.getX());
        int dz = Math.abs(targetPos.getZ() - spawn.getZ());
        return Math.max(dx, dz) <= radius;
    }

    private boolean isLinkedByPlayer(PlayerEntity player) {
        if (!isTrade() || world == null || player == null || player.world != world) return false;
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
                        && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, rp)) {
                    BlockEntity rbe = world.getBlockEntity(rp);
                    if (rbe instanceof SpecialMachineBlockEntity1201) {
                        SpecialMachineBlockEntity1201 relay = (SpecialMachineBlockEntity1201) rbe;
                        if (!relay.isRemoved()
                                && relay.isWirelessTrade()
                                && pos.equals(relay.target())) {
                            return true;
                        }
                    }
                }
            }
            linkedRelayCache.remove(playerId);
        }
        relayScanCount++;
        for (BlockPos near : BlockPos.iterate(p.add(-8, -4, -8), p.add(8, 4, 8))) {
            if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, near)) {
                BlockEntity rbe = world.getBlockEntity(near);
                if (rbe instanceof SpecialMachineBlockEntity1201) {
                    SpecialMachineBlockEntity1201 relay = (SpecialMachineBlockEntity1201) rbe;
                    if (!relay.isRemoved() && relay.isWirelessTrade() && pos.equals(relay.target())) {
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
            }
        }
        return false;
    }
    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
        if (isSafe()) {
            String path = Reg119.ITEM.getId(stack.getItem()).getPath();
            if ("personal_safe".equals(path) || "personal_chest".equals(path) || !com.ic2port.fabric.v114.util.Misc116.canBeNested(stack.getItem())) {
                return false;
            }
            return true;
        }
        if (kind().equals("terraformer")) return slot == 0 && Reg119.ITEM.getId(stack.getItem()).getNamespace().equals("ic2port")
                && Reg119.ITEM.getId(stack.getItem()).getPath().matches("tfbp_(cultivation|irrigation|chilling|desertification|flatification|mushroom|freezing|heating)");
        if (isTrade()) return slot >= 0 && slot < 14;
        return !kind().equals("teleporter");
    }
    @Override public int[] getInvAvailableSlots(Direction side) {
        if (isTrade()) {
            return side == null ? new int[0] : IntStream.range(2, 14).toArray();
        }
        return new int[0];
    }
    @Override public boolean canInsertInvStack(int slot, ItemStack stack, Direction side) { return side != null && isTrade() && slot >= 2 && slot < 14 && com.ic2port.fabric.v114.util.Misc116.canCombine(stack, items.get(1)); }
    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction side) {
        return false;
    }
    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt); Inventories.toTag(nbt, items); nbt.putLong("energy", energy.buffer().stored());
        nbt.putString("specialKind", kind());
        if (owner != null) nbt.putUuid("owner", owner);
        if (!allowedPlayers.isEmpty()) {
            ListTag allowed = new ListTag();
            for (UUID id : allowedPlayers) allowed.add(new StringTag(id.toString()));
            nbt.put("allowedPlayers", allowed);
        }
        if (safeNonce != 0L) nbt.putLong("safeNonce", safeNonce);
        if (target != null) nbt.putLong("target", target.asLong());
        nbt.putInt("cursor", cursor); nbt.putInt("cooldown", cooldown);
    
        return nbt;
    }
    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        BlockState state = hasWorld() ? getCachedState() : null;
        String resolvedKind = state != null ? Reg119.BLOCK.getId(state.getBlock()).getPath()
                : (nbt.contains("specialKind") ? nbt.getString("specialKind") : null);
        if (resolvedKind != null) {
            boolean isTerraformer = "terraformer".equals(resolvedKind);
            long expectedCap = isTerraformer ? 100_000L : 10_000_000L;
            if (this.energy == null || this.energy.buffer().capacity() != expectedCap) {
                this.energy = isTerraformer
                        ? new BufferedEnergyNode(VoltageTier.HV, 100_000)
                        : new BufferedEnergyNode(VoltageTier.EV, 10_000_000);
            }
        }
        items.clear(); net.minecraft.inventory.Inventories.fromTag(nbt, items);
        energy.buffer().setStored(Math.max(0, Math.min(energy.buffer().capacity(), nbt.getLong("energy"))));
        owner = nbt.containsUuid("owner") ? nbt.getUuid("owner") : null;
        allowedPlayers.clear();
        ListTag allowed = nbt.getList("allowedPlayers", net.fabricmc.fabric.api.util.NbtType.STRING);
        for (int i = 0; i < allowed.size(); i++) {
            try { allowedPlayers.add(UUID.fromString(allowed.getString(i))); } catch (IllegalArgumentException ignored) { }
        }
        safeNonce = nbt.contains("safeNonce") ? nbt.getLong("safeNonce") : 0L;
        if (isSafe() && safeNonce == 0L && world != null) safeNonce = nextNonZeroNonce();
        target = nbt.contains("target") ? BlockPos.fromLong(nbt.getLong("target")) : null;
        cursor = Math.floorMod(nbt.getInt("cursor"), 2601); cooldown = Math.max(0, Math.min(40, nbt.getInt("cooldown")));
        openers = nbt.contains("openers") ? Math.max(0, nbt.getInt("openers")) : 0;
    }
    @Override public CompoundTag toInitialChunkDataTag() {
        if (isSafe() || isTrade() || isWirelessTrade()) {
            CompoundTag nbt = new CompoundTag();
            nbt.putInt("openers", openers);
            return nbt;
        }
        CompoundTag nbt = toTag(new CompoundTag());
        nbt.putInt("openers", openers);
        return nbt;
    }
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() {
        return new BlockEntityUpdateS2CPacket(this.pos, 0, this.toInitialChunkDataTag());
    }
}
