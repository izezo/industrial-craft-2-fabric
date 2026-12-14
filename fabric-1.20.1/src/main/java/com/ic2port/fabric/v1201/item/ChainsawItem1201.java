package com.ic2port.fabric.v1201.item;

import com.ic2port.core.tool.ToolCatalog;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Chainsaw: cuts trees instantly when charged, efficient weapon.
 */
public final class ChainsawItem1201 extends SwordItem
        implements com.ic2port.fabric.v1201.network.Ic2Packets1201.ModeSwitchableItem {
    private final String toolId;
    private final com.ic2port.core.energy.VoltageTier tier;
    private final long capacity;
    private final long energyPerBlock;
    private final float miningSpeed;
    private final double chargedAttackDamage;
    private static final long ENERGY_PER_HIT = 100;
    private static final int MAX_TREE_SIZE = 128;

    public ChainsawItem1201(ToolMaterial material, int attackDamage, float attackSpeed, Settings settings,
            ToolCatalog.ToolSpec spec) {
        super(material, attackDamage, attackSpeed, settings.maxCount(1).maxDamage(-1));
        this.toolId = spec.id();
        this.tier = spec.tier();
        this.capacity = spec.capacity();
        this.energyPerBlock = spec.energyPerUse();
        this.miningSpeed = toolId.startsWith("iridium_") ? 18.0f : 12.0f;
        this.chargedAttackDamage = Math.max(9.0, 7.0 + attackDamage);
    }

    public static boolean isShearMode(ItemStack stack) {
        return stack.getNbt() == null || !stack.getNbt().getBoolean("noShear");
    }

    @Override
    public void toggleItemMode(net.minecraft.server.network.ServerPlayerEntity player, ItemStack stack) {
        boolean nextNoShear = isShearMode(stack);
        stack.getOrCreateNbt().putBoolean("noShear", nextNoShear);
        if (player != null) {
            player.sendMessage(net.minecraft.text.Text.translatable("message.ic2port.chainsaw_shear",
                    net.minecraft.text.Text.translatable(nextNoShear ? "message.ic2port.off" : "message.ic2port.on")), true);
        }
    }

    public com.ic2port.core.energy.VoltageTier tier() { return tier; }

    public long capacity() { return capacity; }

    public static long charge(ItemStack stack) {
        return stack.getNbt() == null ? 0 : Math.max(0, Math.min(
                stack.getItem() instanceof ChainsawItem1201 item ? item.capacity : 0,
                stack.getNbt().getLong("charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        long capacity = stack.getItem() instanceof ChainsawItem1201 item ? item.capacity : 0;
        stack.getOrCreateNbt().putLong("charge", Math.max(0, Math.min(capacity, amount)));
    }

    @Override public float getMiningSpeedMultiplier(ItemStack stack, BlockState state) {
        if (charge(stack) < energyPerBlock) return 1.0f;
        if (state.isIn(BlockTags.AXE_MINEABLE) || state.isIn(BlockTags.LEAVES)
                || state.isIn(BlockTags.WOOL) || state.isOf(net.minecraft.block.Blocks.COBWEB)
                || state.isOf(net.minecraft.block.Blocks.VINE) || state.isIn(BlockTags.CLIMBABLE)
                || state.isOf(net.minecraft.block.Blocks.GRASS) || state.isOf(net.minecraft.block.Blocks.TALL_GRASS)
                || state.isOf(net.minecraft.block.Blocks.FERN) || state.isOf(net.minecraft.block.Blocks.DEAD_BUSH)) {
            return miningSpeed;
        }
        return 1.0f;
    }

    @Override
    public com.google.common.collect.Multimap<net.minecraft.entity.attribute.EntityAttribute, net.minecraft.entity.attribute.EntityAttributeModifier> getAttributeModifiers(
            ItemStack stack, net.minecraft.entity.EquipmentSlot slot) {
        if (slot == net.minecraft.entity.EquipmentSlot.MAINHAND) {
            var builder = com.google.common.collect.ImmutableMultimap.<net.minecraft.entity.attribute.EntityAttribute, net.minecraft.entity.attribute.EntityAttributeModifier>builder();
            double dmg = charge(stack) >= ENERGY_PER_HIT ? chargedAttackDamage : 0.0;
            builder.put(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE,
                    new net.minecraft.entity.attribute.EntityAttributeModifier(ATTACK_DAMAGE_MODIFIER_ID,
                            "Weapon modifier", dmg, net.minecraft.entity.attribute.EntityAttributeModifier.Operation.ADDITION));
            builder.put(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_SPEED,
                    new net.minecraft.entity.attribute.EntityAttributeModifier(ATTACK_SPEED_MODIFIER_ID,
                            "Weapon modifier", -2.4, net.minecraft.entity.attribute.EntityAttributeModifier.Operation.ADDITION));
            return builder.build();
        }
        return super.getAttributeModifiers(stack, slot);
    }

    @Override
    public net.minecraft.util.ActionResult useOnEntity(ItemStack stack, net.minecraft.entity.player.PlayerEntity user,
            LivingEntity entity, net.minecraft.util.Hand hand) {
        if (charge(stack) < energyPerBlock) return net.minecraft.util.ActionResult.PASS;
        if (entity instanceof net.minecraft.entity.Shearable shearable && shearable.isShearable()) {
            if (!user.getWorld().isClient) {
                shearable.sheared(net.minecraft.sound.SoundCategory.PLAYERS);
                if (!user.getAbilities().creativeMode) setCharge(stack, charge(stack) - energyPerBlock);
            }
            return net.minecraft.util.ActionResult.success(user.getWorld().isClient);
        }
        return super.useOnEntity(stack, user, entity, hand);
    }

    @Override public boolean isSuitableFor(BlockState state) {
        if (net.fabricmc.fabric.api.mininglevel.v1.MiningLevelManager.getRequiredMiningLevel(state) > getMaterial().getMiningLevel()) {
            return false;
        }
        return state.isIn(BlockTags.AXE_MINEABLE) || state.isIn(BlockTags.LEAVES)
                || state.isIn(BlockTags.WOOL) || state.isOf(net.minecraft.block.Blocks.COBWEB)
                || state.isOf(net.minecraft.block.Blocks.VINE)
                || state.isOf(net.minecraft.block.Blocks.GRASS) || state.isOf(net.minecraft.block.Blocks.TALL_GRASS)
                || state.isOf(net.minecraft.block.Blocks.FERN) || state.isOf(net.minecraft.block.Blocks.DEAD_BUSH);
    }

    @Override public boolean isSuitableFor(ItemStack stack, BlockState state) {
        return charge(stack) >= energyPerBlock && isSuitableFor(state);
    }

    private static boolean isShearableBlock(BlockState state) {
        return state.isIn(BlockTags.LEAVES) || state.isOf(net.minecraft.block.Blocks.COBWEB)
                || state.isOf(net.minecraft.block.Blocks.VINE)
                || state.isOf(net.minecraft.block.Blocks.GRASS) || state.isOf(net.minecraft.block.Blocks.TALL_GRASS)
                || state.isOf(net.minecraft.block.Blocks.FERN) || state.isOf(net.minecraft.block.Blocks.LARGE_FERN)
                || state.isOf(net.minecraft.block.Blocks.DEAD_BUSH)
                || state.isOf(net.minecraft.block.Blocks.SEAGRASS) || state.isOf(net.minecraft.block.Blocks.TALL_SEAGRASS);
    }

    @Override
    public boolean postMine(ItemStack stack, World world, BlockState state, BlockPos pos, LivingEntity miner) {
        if (world.isClient) return true;
        boolean creative = miner instanceof net.minecraft.entity.player.PlayerEntity p && p.getAbilities().creativeMode;
        long stored = charge(stack);
        if (isShearableBlock(state) && stored >= energyPerBlock) {
            if (!creative) {
                if (isShearMode(stack)) {
                    net.minecraft.block.Block.dropStack(world, pos, new ItemStack(state.getBlock()));
                }
                setCharge(stack, stored - energyPerBlock);
            } else if (isShearMode(stack)) {
                net.minecraft.block.Block.dropStack(world, pos, new ItemStack(state.getBlock()));
            }
            world.playSound(null, pos, com.ic2port.fabric.v1201.ModSounds1201.CHAINSAW_USE,
                    net.minecraft.sound.SoundCategory.PLAYERS, 0.45f, 0.95f + world.random.nextFloat() * 0.1f);
        } else if (state.isIn(BlockTags.LOGS)) {
            if (stored >= energyPerBlock) {
                List<BlockPos> tree = findTree(world, pos);
                long maxCost = tree.size() * energyPerBlock;

                if (stored >= maxCost && tree.size() < MAX_TREE_SIZE) {
                    int broken = 0;
                    net.minecraft.entity.player.PlayerEntity owner = miner instanceof net.minecraft.entity.player.PlayerEntity p ? p : null;
                    for (BlockPos logPos : tree) {
                        if (logPos.equals(pos)) continue;
                        if (owner != null && (!owner.canModifyBlocks() || !world.canPlayerModifyAt(owner, logPos))) continue;
                        BlockState logState = world.getBlockState(logPos);
                        if (logState.isIn(BlockTags.LOGS) && world.breakBlock(logPos, true, miner)) {
                            broken++;
                        }
                    }
                    if (!creative) setCharge(stack, stored - (broken + 1L) * energyPerBlock);
                } else {
                    if (!creative) setCharge(stack, stored - energyPerBlock);
                }
                world.playSound(null, pos, com.ic2port.fabric.v1201.ModSounds1201.CHAINSAW_USE,
                        net.minecraft.sound.SoundCategory.PLAYERS, 0.45f, 0.95f + world.random.nextFloat() * 0.1f);
            }
        } else if (state.getHardness(world, pos) != 0.0f && stored >= energyPerBlock) {
            if (!creative) setCharge(stack, stored - energyPerBlock);
            world.playSound(null, pos, com.ic2port.fabric.v1201.ModSounds1201.CHAINSAW_USE,
                    net.minecraft.sound.SoundCategory.PLAYERS, 0.45f, 0.95f + world.random.nextFloat() * 0.1f);
        }

        return super.postMine(stack, world, state, pos, miner);
    }

    /**
     * Flood-fill algorithm to find connected logs up to {@link #MAX_TREE_SIZE}.
     */
    private List<BlockPos> findTree(World world, BlockPos start) {
        Set<BlockPos> visited = new HashSet<>();
        List<BlockPos> tree = new ArrayList<>();
        List<BlockPos> queue = new ArrayList<>();

        visited.add(start);
        tree.add(start);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockPos neighbor = start.add(dx, dy, dz);
                    if (world.getBlockState(neighbor).isIn(BlockTags.LOGS)) {
                        visited.add(neighbor);
                        queue.add(neighbor);
                    }
                }
            }
        }

        while (!queue.isEmpty() && tree.size() <= MAX_TREE_SIZE) {
            BlockPos current = queue.remove(0);
            if (world.getBlockState(current).isIn(BlockTags.LOGS)) {
                tree.add(current);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            if (dx == 0 && dy == 0 && dz == 0) continue;
                            BlockPos neighbor = current.add(dx, dy, dz);
                            if (!visited.contains(neighbor)) {
                                visited.add(neighbor);
                                if (world.getBlockState(neighbor).isIn(BlockTags.LOGS)) {
                                    queue.add(neighbor);
                                }
                            }
                        }
                    }
                }
            }
        }

        return tree;
    }

    @Override public boolean allowContinuingBlockBreaking(net.minecraft.entity.player.PlayerEntity player,
            ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override public boolean allowNbtUpdateAnimation(net.minecraft.entity.player.PlayerEntity player,
            net.minecraft.util.Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.getWorld().isClient) return true;
        long stored = charge(stack);
        if (stored >= ENERGY_PER_HIT && !(attacker instanceof net.minecraft.entity.player.PlayerEntity p && p.getAbilities().creativeMode)) {
            setCharge(stack, stored - ENERGY_PER_HIT);
        }
        return super.postHit(stack, target, attacker);
    }

    @Override
    public boolean isItemBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getItemBarStep(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / Math.max(1, capacity));
    }

    @Override
    public int getItemBarColor(ItemStack stack) {
        return 0x8B4513;  // Brown bar
    }

    @Override
    public void appendTooltip(ItemStack stack, @org.jetbrains.annotations.Nullable World world,
            List<net.minecraft.text.Text> tooltip, net.minecraft.client.item.TooltipContext context) {
        tooltip.add(net.minecraft.text.Text.translatable("tooltip.ic2port.charge", charge(stack), capacity));
        tooltip.add(net.minecraft.text.Text.translatable("message.ic2port.chainsaw_shear",
                net.minecraft.text.Text.translatable(isShearMode(stack) ? "message.ic2port.on" : "message.ic2port.off")));
    }
}
