package com.ic2port.fabric.v26.item;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.ic2port.fabric.v26.Ic2Advancements1201;
import com.ic2port.fabric.v26.Ic2DamageTypes1201;
import com.ic2port.fabric.v26.ModSounds1201;
import com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import com.ic2port.fabric.v26.special.ExplosiveEntity1201;
import com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201;
import java.util.Locale;

/**
 * Mining Laser: multi-mode energy weapon/tool.
 */
public final class MiningLaserItem1201 extends Item
        implements Ic2Packets1201.ModeSwitchableItem {
    private static final long CAPACITY = 300_000;

    public static long capacity() { return CAPACITY; }

    public enum LaserMode {
        MINING("Mining", 1250, 16, 8.0f),
        LOW_FOCUS("Low-Focus", 100, 4, 5.0f),
        LONG_RANGE("Long-Range", 5000, 40, 12.0f),
        HORIZONTAL("Horizontal", 3000, 16, 8.0f),
        SUPER_HEAT("Super-Heat", 2500, 16, 8.0f),
        SCATTER("Scatter", 10000, 16, 12.0f),
        EXPLOSIVE("Explosive", 5000, 16, 20.0f),
        THREE_BY_THREE("3x3", 7500, 16, 12.0f);

        public final String name;
        public final long energyCost;
        public final int range;
        public final float mobDamage;

        LaserMode(String name, long energyCost, int range, float mobDamage) {
            this.name = name;
            this.energyCost = energyCost;
            this.range = range;
            this.mobDamage = mobDamage;
        }

        public String translationKey() {
            return "laser_mode.ic2port." + name().toLowerCase(Locale.ROOT);
        }
    }

    public MiningLaserItem1201(Properties settings) {
        super(settings.stacksTo(1));
    }

    public static long charge(ItemStack stack) {
        return Math.max(0L, Math.min(CAPACITY, com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null ? 0 : com.ic2port.fabric.v26.util.Nbt121.getLong(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        com.ic2port.fabric.v26.util.ItemNbt1206.putLong(stack, "charge", Math.max(0, Math.min(CAPACITY, amount)));
    }

    public static LaserMode getMode(ItemStack stack) {
        if (com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null) return LaserMode.MINING;
        int ordinal = com.ic2port.fabric.v26.util.Nbt121.getInt(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "mode");
        if (ordinal < 0 || ordinal >= LaserMode.values().length) return LaserMode.MINING;
        return LaserMode.values()[ordinal];
    }

    public static void setMode(ItemStack stack, LaserMode mode) {
        com.ic2port.fabric.v26.util.ItemNbt1206.putInt(stack, "mode", mode.ordinal());
    }

    public static void cycleMode(ItemStack stack) {
        LaserMode current = getMode(stack);
        LaserMode[] modes = LaserMode.values();
        int nextOrdinal = (current.ordinal() + 1) % modes.length;
        setMode(stack, modes[nextOrdinal]);
    }

    @Override
    public void toggleItemMode(ServerPlayer player, ItemStack stack) {
        cycleMode(stack);
        LaserMode mode = getMode(stack);
        if (player != null) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.laser_mode",
                    Component.translatable(mode.translationKey()), mode.energyCost));
        }
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);

        // Shift+right-click to cycle mode
        if (user.isShiftKeyDown()) {
            if (!world.isClientSide()) {
                cycleMode(stack);
                LaserMode mode = getMode(stack);
                user.sendOverlayMessage(Component.translatable("message.ic2port.laser_mode",
                        Component.translatable(mode.translationKey()), mode.energyCost));
            }
            return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
        }

        if (charge(stack) < getMode(stack).energyCost) {
            if (!world.isClientSide()) {
                user.sendOverlayMessage(Component.translatable("message.ic2port.insufficient_energy"));
            }
            return com.ic2port.fabric.v26.util.Res121.fail(stack);
        }

        if (!world.isClientSide()) {
            fireBeam(stack, world, user);
            user.getCooldowns().addCooldown(stack, 6);
        }
        return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        return false;
    }

    public static void fireBeam(ItemStack stack, Level world, LivingEntity user) {
        if (world.isClientSide()) return;

        LaserMode mode = getMode(stack);
        long stored = charge(stack);

        if (stored < mode.energyCost) {
            if (user instanceof Player player) {
                player.sendOverlayMessage(Component.translatable("message.ic2port.insufficient_energy"));
            }
            return;
        }

        if (!(user instanceof Player player) || !player.mayBuild()) return;
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0f);
        HitResult raycast;
        if (mode == LaserMode.HORIZONTAL) {
            Vec3 hDir = new Vec3(look.x, 0.0, look.z);
            if (hDir.lengthSqr() < 1e-4) {
                var horiz = player.getDirection();
                hDir = new Vec3(horiz.getStepX(), 0.0, horiz.getStepZ());
            } else {
                hDir = hDir.normalize();
            }
            raycast = world.clip(new ClipContext(start, start.add(hDir.scale(mode.range)),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        } else {
            raycast = player.pick(mode.range, 1.0f, false);
        }

        // Deduct firing cost upfront for every shot (strict IC2 parity including creative)
        setCharge(stack, stored - mode.energyCost);

        SoundEvent laserSound = ModSounds1201.MINING_LASER;
        if (mode == LaserMode.EXPLOSIVE) laserSound = ModSounds1201.MINING_LASER_EXPLOSIVE;
        else if (mode == LaserMode.LONG_RANGE) laserSound = ModSounds1201.MINING_LASER_LONG_RANGE;
        else if (mode == LaserMode.LOW_FOCUS) laserSound = ModSounds1201.MINING_LASER_LOW_FOCUS;
        else if (mode == LaserMode.SCATTER) laserSound = ModSounds1201.MINING_LASER_SCATTER;
        world.playSound(null, player.blockPosition(), laserSound,
                SoundSource.PLAYERS, 0.55f, 1.0f);
        int beamColor = mode == LaserMode.EXPLOSIVE ? 0xFFFF4422 : (mode == LaserMode.SUPER_HEAT ? 0xFFFFAA00 : 0xFFFF1111);
        Ic2Packets1201.sendLaserBeam((ServerLevel) world, start, raycast.getLocation(), beamColor);

        // Exact ray-AABB entity damage along beam (no giant diagonal cube AoE!)
        Vec3 end = raycast.getLocation();
        AABB searchBox = new AABB(start, end).inflate(1.0);
        float dmg = mode.mobDamage;
        int fireSeconds = Math.max(1, (int) dmg * (mode == LaserMode.SUPER_HEAT ? 2 : 1));
        boolean hitEntity = false;
        Vec3 firstEntityHit = null;
        LivingEntity firstEntity = null;
        double firstEntityDistSq = Double.MAX_VALUE;
        Set<java.util.UUID> hitEntities = new java.util.HashSet<>();
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, searchBox,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            var hitOpt = victim.getBoundingBox().inflate(0.35).clip(start, end);
            if (hitOpt.isPresent()) {
                if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, victim.blockPosition())) continue;
                hitEntity = true;
                hitEntities.add(victim.getUUID());
                double dSq = start.distanceToSqr(hitOpt.get());
                if (dSq < firstEntityDistSq) {
                    firstEntityDistSq = dSq;
                    firstEntityHit = hitOpt.get();
                    firstEntity = victim;
                }
                if (mode != LaserMode.EXPLOSIVE) {
    boolean hurt = com.ic2port.fabric.v26.util.Damage121.damage(victim, world, Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.MINING_LASER,
                            player, player.damageSources().playerAttack(player)), dmg);
                    if (hurt) victim.igniteForSeconds(fireSeconds);
                    if (victim instanceof EnderDragon
                            && victim.isDeadOrDying() && player instanceof ServerPlayer sp) {
                        Ic2Advancements1201.grant(sp, "kill_dragon_mining_laser");
                    }
            
                }
}
        }

        if (mode == LaserMode.EXPLOSIVE && hitEntity && firstEntityHit != null) {
            if (firstEntity != null) {
    boolean hurt = com.ic2port.fabric.v26.util.Damage121.damage(firstEntity, world, Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.MINING_LASER,
                            player, player.damageSources().playerAttack(player)), dmg);
                    if (hurt) firstEntity.igniteForSeconds(fireSeconds);
                    if (firstEntity instanceof EnderDragon
                            && firstEntity.isDeadOrDying() && player instanceof ServerPlayer sp) {
                        Ic2Advancements1201.grant(sp, "kill_dragon_mining_laser");
                    }
            
            }
            BlockPos expPos = BlockPos.containing(firstEntityHit);
            if (com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, expPos)
                    && (firstEntity == null
                            || expPos.equals(firstEntity.blockPosition())
                            || com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, firstEntity.blockPosition()))) {
                ExplosiveEntity1201.createDropRateExplosion(
                        world, player, firstEntityHit.x, firstEntityHit.y, firstEntityHit.z, 4.0f, 0.85f, 1.0f);
            }
            return;
        }
        if (raycast.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockHitResult hit = (BlockHitResult) raycast;
        BlockPos target = hit.getBlockPos();
        Set<BlockPos> targets = new LinkedHashSet<>();
        targets.add(target);
        Direction side = hit.getDirection();
        Direction tangentA = side.getAxis().isVertical() ? Direction.NORTH : Direction.UP;
        Direction tangentB = side.getAxis().isVertical() ? Direction.EAST : side.getClockWise();
        if (mode == LaserMode.SCATTER || mode == LaserMode.THREE_BY_THREE) {
            int radius = mode == LaserMode.SCATTER ? 2 : 1; // Scatter: 5x5 (25 beams); 3x3: 9 beams
            for (int a = -radius; a <= radius; a++) for (int b = -radius; b <= radius; b++) {
                BlockPos sPos = target.relative(tangentA, a).relative(tangentB, b);
                if (a != 0 || b != 0) {
                    Vec3 outerEnd = Vec3.atCenterOf(sPos);
                    BlockHitResult outerHit = world.clip(new ClipContext(
                            start, outerEnd, ClipContext.Block.COLLIDER,
                            ClipContext.Fluid.NONE, player));
                    BlockPos resolved = outerHit.getType() == HitResult.Type.BLOCK ? outerHit.getBlockPos() : sPos;
                    targets.add(resolved);
                    Vec3 beamEnd = outerHit.getType() == HitResult.Type.BLOCK ? outerHit.getLocation() : outerEnd;
                    Ic2Packets1201.sendLaserBeam((ServerLevel) world, start, beamEnd, beamColor);
                    AABB outerBox = new AABB(start, beamEnd).inflate(0.5);
                    for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, outerBox,
                            e -> e != player && e.isAlive() && !e.isSpectator())) {
                        if (!hitEntities.contains(victim.getUUID())
                                && victim.getBoundingBox().inflate(0.25).clip(start, beamEnd).isPresent()) {
                            if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, victim.blockPosition())) continue;
                            hitEntities.add(victim.getUUID());
                            boolean hurt = com.ic2port.fabric.v26.util.Damage121.damage(victim, world, Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.MINING_LASER,
                                    player, player.damageSources().playerAttack(player)), dmg);
                            if (hurt) victim.igniteForSeconds(fireSeconds);
                        }
                    }
                } else {
                    targets.add(sPos);
                }
            }
        } else if (mode == LaserMode.HORIZONTAL) {
            Direction forward = player.getDirection();
            for (int a = 0; a < 5; a++) targets.add(target.relative(forward, a));
        } else if (mode == LaserMode.MINING || mode == LaserMode.LONG_RANGE || mode == LaserMode.SUPER_HEAT) {
            int maxPierce = mode == LaserMode.SUPER_HEAT ? 3 : 5;
            Vec3 stepDir = look;
            for (int a = 1; a < maxPierce; a++) {
                targets.add(BlockPos.containing(end.add(stepDir.scale(a * 0.9))));
            }
        }
        if (mode == LaserMode.EXPLOSIVE) {
            BlockState targetState = world.getBlockState(target);
            if (com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                    world, player, target, targetState, world.getBlockEntity(target))) {
                ExplosiveEntity1201.createDropRateExplosion(
                        world, player, target.getX() + .5, target.getY() + .5, target.getZ() + .5,
                        4.0f, 0.85f, 1.0f);
            }
            return;
        }
        for (BlockPos pos : targets) {
            if (!world.hasChunkAt(pos)) continue;
            BlockState state = world.getBlockState(pos);
            if (state.isAir()) continue;
            if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                    world, player, pos, state, world.getBlockEntity(pos))) {
                if (mode == LaserMode.SCATTER || mode == LaserMode.THREE_BY_THREE) continue;
                break;
            }
            if (world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201 special
                    && (special.isSafe() || special.isTrade() || special.isWirelessTrade()) && !special.ownedBy(player)) {
                if (mode == LaserMode.SCATTER || mode == LaserMode.THREE_BY_THREE) continue;
                break;
            }
            if (world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201 log
                    && "energy_o_mat".equals(log.machineId()) && !log.ownedBy(player)) {
                if (mode == LaserMode.SCATTER || mode == LaserMode.THREE_BY_THREE) continue;
                break;
            }
            float hardness = state.getDestroySpeed(world, pos);
            if (hardness < 0 || hardness >= 50.0f || state.getBlock().getExplosionResistance() >= 1000.0f) {
                if (mode == LaserMode.SCATTER || mode == LaserMode.THREE_BY_THREE) continue;
                break; // Stop at bedrock, obsidian, reinforced stone, or unbreakable blocks
            }
            ItemStack virtualPick = new ItemStack(Items.DIAMOND_PICKAXE);
            if (mode == LaserMode.SUPER_HEAT) {
                boolean smeltableTool = state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL)
                        || state.is(BlockTags.MINEABLE_WITH_AXE);
                List<ItemStack> drops = Block.getDrops(state, (ServerLevel) world, pos,
                        world.getBlockEntity(pos), player, virtualPick);
                if (!world.destroyBlock(pos, false, player)) continue;
                for (ItemStack drop : drops) {
                    if (!smeltableTool) {
                        Block.popResource(world, pos, drop);
                        continue;
                    }
                    var single = com.ic2port.fabric.v26.util.Recipe121.singleInput(drop.copy());
                    var recipeEntry = com.ic2port.fabric.v26.util.Recipe121.matchSmelting(world, single).orElse(null);
                    SmeltingRecipe recipe = recipeEntry == null ? null : recipeEntry.value();
                    ItemStack result = recipe == null ? drop : recipe.assemble(single);
                    if (recipe != null && !result.isEmpty() && drop.getCount() > 1) { /* LOW-SH-SPLIT */
                        int total = result.getCount() * drop.getCount();
                        while (total > 0) {
                            int chunk = Math.min(result.getMaxStackSize(), total);
                            Block.popResource(world, pos, result.copyWithCount(chunk));
                            total -= chunk;
                        }
                        continue;
                    }
                    Block.popResource(world, pos, result);
                }
            } else {
                List<ItemStack> drops = Block.getDrops(state, (ServerLevel) world, pos,
                        world.getBlockEntity(pos), player, virtualPick);
                if (world.destroyBlock(pos, false, player)) {
                    for (ItemStack drop : drops) {
                        Block.popResource(world, pos, drop);
                    }
                }
            }
        }
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;  // Can hold to charge
    }

    @Override
    public boolean allowContinuingBlockBreaking(Player player, ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override
    public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xFF0000;  // Red bar
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        tooltip.add(Component.translatable("tooltip.ic2port.charge", charge(stack), CAPACITY));
        tooltip.add(Component.translatable("tooltip.ic2port.tier", "HV"));
    }
}
