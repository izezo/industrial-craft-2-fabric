package com.ic2port.fabric.v114.item;

import net.minecraft.util.Identifier;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.recipe.SmeltingRecipe;
import net.minecraft.recipe.RecipeType;
import net.minecraft.tag.BlockTags;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;
import net.minecraft.server.world.ServerWorld;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import com.ic2port.fabric.v114.Ic2Advancements1201;
import com.ic2port.fabric.v114.Ic2DamageTypes1201;
import com.ic2port.fabric.v114.ModSounds1201;
import com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v114.network.Ic2Packets1201;
import com.ic2port.fabric.v114.special.ExplosiveEntity1201;
import com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RayTraceContext;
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

    public MiningLaserItem1201(Settings settings) {
        super(settings.maxCount(1).maxDamage(-1));
    }

    public static long charge(ItemStack stack) {
        return Math.max(0L, Math.min(CAPACITY, stack.getTag() == null ? 0 : stack.getTag().getLong("charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        stack.getOrCreateTag().putLong("charge", Math.max(0, Math.min(CAPACITY, amount)));
    }

    public static LaserMode getMode(ItemStack stack) {
        if (stack.getTag() == null) return LaserMode.MINING;
        int ordinal = stack.getTag().getInt("mode");
        if (ordinal < 0 || ordinal >= LaserMode.values().length) return LaserMode.MINING;
        return LaserMode.values()[ordinal];
    }

    public static void setMode(ItemStack stack, LaserMode mode) {
        stack.getOrCreateTag().putInt("mode", mode.ordinal());
    }

    public static void cycleMode(ItemStack stack) {
        LaserMode current = getMode(stack);
        LaserMode[] modes = LaserMode.values();
        int nextOrdinal = (current.ordinal() + 1) % modes.length;
        setMode(stack, modes[nextOrdinal]);
    }

    @Override
    public void toggleItemMode(ServerPlayerEntity player, ItemStack stack) {
        cycleMode(stack);
        LaserMode mode = getMode(stack);
        if (player != null) {
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.laser_mode",
                    com.ic2port.fabric.v114.util.Text119.translatable(mode.translationKey()), mode.energyCost), true);
        }
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);

        // Shift+right-click to cycle mode
        if (user.isSneaking()) {
            if (!world.isClient) {
                cycleMode(stack);
                LaserMode mode = getMode(stack);
                user.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.laser_mode",
                        com.ic2port.fabric.v114.util.Text119.translatable(mode.translationKey()), mode.energyCost), true);
            }
            return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
        }

        if (charge(stack) < getMode(stack).energyCost) {
            if (!world.isClient) {
                user.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.insufficient_energy"), true);
            }
            return new TypedActionResult<>(net.minecraft.util.ActionResult.FAIL, stack);
        }

        if (!world.isClient) {
            fireBeam(stack, world, user);
            user.getItemCooldownManager().set(this, 6);
        }
        return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        // Immediate firing handled in use()
    }

    public static void fireBeam(ItemStack stack, World world, LivingEntity user) {
        if (world.isClient) return;

        LaserMode mode = getMode(stack);
        long stored = charge(stack);

        if (stored < mode.energyCost) {
            if (user instanceof PlayerEntity) { PlayerEntity player = (PlayerEntity) (user); 
                player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.insufficient_energy"), true);
            }
            return;
        }

        if (!(user instanceof PlayerEntity) || !((PlayerEntity) (user)).canModifyWorld()) return; PlayerEntity player = (PlayerEntity) (user); 
        Vec3d start = new net.minecraft.util.math.Vec3d(player.x, (player.y + player.getStandingEyeHeight()), player.z);
        Vec3d look = player.getRotationVec(1.0f);
        HitResult raycast;
        if (mode == LaserMode.HORIZONTAL) {
            Vec3d hDir = new Vec3d(look.x, 0.0, look.z);
            if (hDir.lengthSquared() < 1e-4) {
                net.minecraft.util.math.Direction horiz = player.getHorizontalFacing();
                hDir = new Vec3d(horiz.getOffsetX(), 0.0, horiz.getOffsetZ());
            } else {
                hDir = hDir.normalize();
            }
            raycast = world.rayTrace(new RayTraceContext(start, start.add(hDir.multiply(mode.range)),
                    RayTraceContext.ShapeType.OUTLINE, RayTraceContext.FluidHandling.NONE, player));
        } else {
            raycast = com.ic2port.fabric.v114.util.Misc116.rayTraceLook(world, player, mode.range);
        }

        // Deduct firing cost upfront for every shot (strict IC2 parity including creative)
        setCharge(stack, stored - mode.energyCost);

        SoundEvent laserSound = ModSounds1201.MINING_LASER;
        if (mode == LaserMode.EXPLOSIVE) laserSound = ModSounds1201.MINING_LASER_EXPLOSIVE;
        else if (mode == LaserMode.LONG_RANGE) laserSound = ModSounds1201.MINING_LASER_LONG_RANGE;
        else if (mode == LaserMode.LOW_FOCUS) laserSound = ModSounds1201.MINING_LASER_LOW_FOCUS;
        else if (mode == LaserMode.SCATTER) laserSound = ModSounds1201.MINING_LASER_SCATTER;
        world.playSound(null, player.getBlockPos(), laserSound,
                SoundCategory.PLAYERS, 0.55f, 1.0f);
        int beamColor = mode == LaserMode.EXPLOSIVE ? 0xFFFF4422 : (mode == LaserMode.SUPER_HEAT ? 0xFFFFAA00 : 0xFFFF1111);
        Ic2Packets1201.sendLaserBeam((ServerWorld) world, start, raycast.getPos(), beamColor);

        // Exact ray-AABB entity damage along beam (no giant diagonal cube AoE!)
        Vec3d end = raycast.getPos();
        Box searchBox = new Box(start, end).expand(1.0);
        float dmg = mode.mobDamage;
        int fireSeconds = Math.max(1, (int) dmg * (mode == LaserMode.SUPER_HEAT ? 2 : 1));
        boolean hitEntity = false;
        Vec3d firstEntityHit = null;
        LivingEntity firstEntity = null;
        double firstEntityDistSq = Double.MAX_VALUE;
        Set<java.util.UUID> hitEntities = new java.util.HashSet<>();
        for (LivingEntity victim : world.getEntities(LivingEntity.class, searchBox,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            java.util.Optional<net.minecraft.util.math.Vec3d> hitOpt = victim.getBoundingBox().expand(0.35).rayTrace(start, end);
            if (hitOpt.isPresent()) {
                if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, victim.getBlockPos())) continue;
                hitEntity = true;
                hitEntities.add(victim.getUuid());
                double dSq = start.squaredDistanceTo(hitOpt.get());
                if (dSq < firstEntityDistSq) {
                    firstEntityDistSq = dSq;
                    firstEntityHit = hitOpt.get();
                    firstEntity = victim;
                }
                if (mode != LaserMode.EXPLOSIVE) {
    boolean hurt = victim.damage(Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.MINING_LASER,
                            player, com.ic2port.fabric.v114.util.Damage119.playerAttack(player.world, player)), dmg);
                    if (hurt) victim.setOnFireFor(fireSeconds);
                    if (victim instanceof EnderDragonEntity
                            && !victim.isAlive() && player instanceof ServerPlayerEntity) { ServerPlayerEntity sp = (ServerPlayerEntity) (player); 
                        Ic2Advancements1201.grant(sp, "kill_dragon_mining_laser");
                    }
            
                }
}
        }

        if (mode == LaserMode.EXPLOSIVE && hitEntity && firstEntityHit != null) {
            if (firstEntity != null) {
    boolean hurt = firstEntity.damage(Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.MINING_LASER,
                            player, com.ic2port.fabric.v114.util.Damage119.playerAttack(player.world, player)), dmg);
                    if (hurt) firstEntity.setOnFireFor(fireSeconds);
                    if (firstEntity instanceof EnderDragonEntity
                            && !firstEntity.isAlive() && player instanceof ServerPlayerEntity) { ServerPlayerEntity sp = (ServerPlayerEntity) (player); 
                        Ic2Advancements1201.grant(sp, "kill_dragon_mining_laser");
                    }
            
            }
            BlockPos expPos = new BlockPos(firstEntityHit);
            if (com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, expPos)
                    && (firstEntity == null || expPos.equals(firstEntity.getBlockPos())
                    || com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, firstEntity.getBlockPos()))) {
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
        Direction side = hit.getSide();
        Direction tangentA = side.getAxis().isVertical() ? Direction.NORTH : Direction.UP;
        Direction tangentB = side.getAxis().isVertical() ? Direction.EAST : side.rotateYClockwise();
        if (mode == LaserMode.SCATTER || mode == LaserMode.THREE_BY_THREE) {
            int radius = mode == LaserMode.SCATTER ? 2 : 1; // Scatter: 5x5 (25 beams); 3x3: 9 beams
            for (int a = -radius; a <= radius; a++) for (int b = -radius; b <= radius; b++) {
                BlockPos sPos = target.offset(tangentA, a).offset(tangentB, b);
                if (a != 0 || b != 0) {
                    Vec3d outerEnd = com.ic2port.fabric.v114.util.Misc116.ofCenter(sPos);
                    BlockHitResult outerHit = world.rayTrace(new RayTraceContext(
                            start, outerEnd, RayTraceContext.ShapeType.COLLIDER,
                            RayTraceContext.FluidHandling.NONE, player));
                    BlockPos resolved = outerHit.getType() == HitResult.Type.BLOCK ? outerHit.getBlockPos() : sPos;
                    targets.add(resolved);
                    Vec3d beamEnd = outerHit.getType() == HitResult.Type.BLOCK ? outerHit.getPos() : outerEnd;
                    Ic2Packets1201.sendLaserBeam((ServerWorld) world, start, beamEnd, beamColor);
                    Box outerBox = new Box(start, beamEnd).expand(0.5);
                    for (LivingEntity victim : world.getEntities(LivingEntity.class, outerBox,
                            e -> e != player && e.isAlive() && !e.isSpectator())) {
                        if (!hitEntities.contains(victim.getUuid())
                                && victim.getBoundingBox().expand(0.25).rayTrace(start, beamEnd).isPresent()) {
                            if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, victim.getBlockPos())) continue;
                            hitEntities.add(victim.getUuid());
                            boolean hurt = victim.damage(Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.MINING_LASER,
                                    player, com.ic2port.fabric.v114.util.Damage119.playerAttack(player.world, player)), dmg);
                            if (hurt) victim.setOnFireFor(fireSeconds);
                        }
                    }
                } else {
                    targets.add(sPos);
                }
            }
        } else if (mode == LaserMode.HORIZONTAL) {
            Direction forward = player.getHorizontalFacing();
            for (int a = 0; a < 5; a++) targets.add(target.offset(forward, a));
        } else if (mode == LaserMode.MINING || mode == LaserMode.LONG_RANGE || mode == LaserMode.SUPER_HEAT) {
            int maxPierce = mode == LaserMode.SUPER_HEAT ? 3 : 5;
            Vec3d stepDir = look;
            for (int a = 1; a < maxPierce; a++) {
                targets.add(new BlockPos(end.add(stepDir.multiply(a * 0.9))));
            }
        }
        if (mode == LaserMode.EXPLOSIVE) {
            BlockState targetState = world.getBlockState(target);
            if (com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                    world, player, target, targetState, world.getBlockEntity(target))) {
                ExplosiveEntity1201.createDropRateExplosion(
                        world, player, target.getX() + .5, target.getY() + .5, target.getZ() + .5,
                        4.0f, 0.85f, 1.0f);
            }
            return;
        }
        for (BlockPos pos : targets) {
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, pos)) continue;
            BlockState state = world.getBlockState(pos);
            if (state.isAir()) continue;
            if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                    world, player, pos, state, world.getBlockEntity(pos))) {
                if (mode == LaserMode.SCATTER || mode == LaserMode.THREE_BY_THREE) continue;
                break;
            }
            if (world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201) {
                SpecialMachineBlockEntity1201 special = (SpecialMachineBlockEntity1201) world.getBlockEntity(pos);
                if ((special.isSafe() || special.isTrade() || special.isWirelessTrade()) && !special.ownedBy(player)) {
                    if (mode == LaserMode.SCATTER || mode == LaserMode.THREE_BY_THREE) continue;
                    break;
                }
            }
            if (world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201
                    && "energy_o_mat".equals(((LogisticsBlockEntity1201) (world.getBlockEntity(pos))).machineId()) && !((LogisticsBlockEntity1201) (world.getBlockEntity(pos))).ownedBy(player)) { LogisticsBlockEntity1201 log = (LogisticsBlockEntity1201) (world.getBlockEntity(pos)); 
                if (mode == LaserMode.SCATTER || mode == LaserMode.THREE_BY_THREE) continue;
                break;
            }
            float hardness = state.getHardness(world, pos);
            if (hardness < 0 || hardness >= 50.0f || state.getBlock().getBlastResistance() >= 1000.0f) {
                if (mode == LaserMode.SCATTER || mode == LaserMode.THREE_BY_THREE) continue;
                break; // Stop at bedrock, obsidian, reinforced stone, or unbreakable blocks
            }
            ItemStack virtualPick = new ItemStack(Items.DIAMOND_PICKAXE);
            if (mode == LaserMode.SUPER_HEAT) {
                boolean smeltableTool = Items.DIAMOND_PICKAXE.isEffectiveOn(state)
                        || Items.DIAMOND_SHOVEL.isEffectiveOn(state)
                        || com.ic2port.fabric.v114.util.Misc116.isAxeEffective116(state)
                        || state.getMaterial() == net.minecraft.block.Material.STONE
                        || state.getMaterial() == net.minecraft.block.Material.METAL
                        || state.getMaterial() == net.minecraft.block.Material.SAND
                        || state.getMaterial() == net.minecraft.block.Material.EARTH;
                List<ItemStack> drops = com.ic2port.fabric.v114.util.Misc116.getDroppedStacks(state, (ServerWorld) world, pos,
                        world.getBlockEntity(pos), player, virtualPick);
                if (!world.breakBlock(pos, false)) continue;
                for (ItemStack drop : drops) {
                    if (!smeltableTool) {
                        Block.dropStack(world, pos, drop);
                        continue;
                    }
                    BasicInventory input = new BasicInventory(drop.copy());
                    SmeltingRecipe recipe = world.getRecipeManager()
                            .getFirstMatch(RecipeType.SMELTING, input, world).orElse(null);
                    ItemStack result = recipe == null ? drop : recipe.craft(input/* rm-wrm */);
                    if (recipe != null && !result.isEmpty() && drop.getCount() > 1) { /* LOW-SH-SPLIT */
                        int total = result.getCount() * drop.getCount();
                        while (total > 0) {
                            int chunk = Math.min(result.getMaxCount(), total);
                            Block.dropStack(world, pos, com.ic2port.fabric.v114.util.Misc119.copyWithCount(result, chunk));
                            total -= chunk;
                        }
                        continue;
                    }
                    Block.dropStack(world, pos, result);
                }
            } else {
                List<ItemStack> drops = com.ic2port.fabric.v114.util.Misc116.getDroppedStacks(state, (ServerWorld) world, pos,
                        world.getBlockEntity(pos), player, virtualPick);
                if (world.breakBlock(pos, false)) {
                    for (ItemStack drop : drops) {
                        Block.dropStack(world, pos, drop);
                    }
                }
            }
        }
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public int getMaxUseTime(ItemStack stack) {
        return 72000;  // Can hold to charge
    }

    public boolean allowContinuingBlockBreaking(PlayerEntity player, ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    public boolean allowNbtUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    public boolean isItemBarVisible(ItemStack stack) {
        return true;
    }

    public int getItemBarStep(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / CAPACITY);
    }

    public int getItemBarColor(ItemStack stack) {
        return 0xFF0000;  // Red bar
    }

    @Override
    public void appendTooltip(ItemStack stack, @org.jetbrains.annotations.Nullable World world,
            List<Text> tooltip, TooltipContext context) {
        tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.charge", charge(stack), CAPACITY));
        tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.tier", "HV"));
    }
}
