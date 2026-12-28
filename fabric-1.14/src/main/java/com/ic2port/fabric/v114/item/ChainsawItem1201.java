package com.ic2port.fabric.v114.item;

import net.fabricmc.fabric.api.tools.FabricToolTags;
import net.minecraft.item.Item;
import net.minecraft.tag.Tag;
import net.minecraft.util.Identifier;
import com.ic2port.core.tool.ToolCatalog;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v114.ModSounds1201;
import com.ic2port.fabric.v114.network.Ic2Packets1201;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

/**
 * Chainsaw: cuts trees instantly when charged, efficient weapon.
 */
public final class ChainsawItem1201 extends SwordItem
        implements Ic2Packets1201.ModeSwitchableItem, DynamicAttributeItem114 {
    private final String toolId;
    private final VoltageTier tier;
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
        return stack.getTag() == null || !stack.getTag().getBoolean("noShear");
    }

    @Override
    public void toggleItemMode(ServerPlayerEntity player, ItemStack stack) {
        boolean nextNoShear = isShearMode(stack);
        stack.getOrCreateTag().putBoolean("noShear", nextNoShear);
        if (player != null) {
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.chainsaw_shear",
                    com.ic2port.fabric.v114.util.Text119.translatable(nextNoShear ? "message.ic2port.off" : "message.ic2port.on")), true);
        }
    }

    public VoltageTier tier() { return tier; }

    public long capacity() { return capacity; }

    public static long charge(ItemStack stack) {
        return stack.getTag() == null ? 0 : Math.max(0, Math.min(
                stack.getItem() instanceof ChainsawItem1201 ? ((ChainsawItem1201) stack.getItem()).capacity : 0,
                stack.getTag().getLong("charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        long capacity = stack.getItem() instanceof ChainsawItem1201 ? ((ChainsawItem1201) stack.getItem()).capacity : 0;
        stack.getOrCreateTag().putLong("charge", Math.max(0, Math.min(capacity, amount)));
    }

    private static final Identifier SHEARS_TAG_ID = new Identifier("fabric", "shears");

    public int getMiningLevel(Tag<Item> tag, BlockState state, ItemStack stack, LivingEntity user) {
        if (charge(stack) < energyPerBlock) return -1;
        if (tag == FabricToolTags.AXES) return 2;
        if ((tag != null && SHEARS_TAG_ID.equals(tag.getId())) || tag == FabricToolTags.SWORDS) return 0;
        return -1;
    }

    public float getMiningSpeedMultiplier(Tag<Item> tag, BlockState state, ItemStack stack, LivingEntity user) {
        if (charge(stack) < energyPerBlock) return 1.0f;
        if (tag == FabricToolTags.AXES || (tag != null && SHEARS_TAG_ID.equals(tag.getId()))) return miningSpeed;
        return 1.0f;
    }

    public boolean isEffectiveForStack(ItemStack stack, BlockState state) {
        if (charge(stack) < energyPerBlock) return false;
        return net.minecraft.item.Items.SHEARS.isEffectiveOn(state) || state.matches(BlockTags.LEAVES)
                || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.COBWEB)
                || com.ic2port.fabric.v114.util.Misc116.isAxeEffective116(state);
    }

    @Override public com.google.common.collect.Multimap<String, EntityAttributeModifier> getModifiers(EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) return com.google.common.collect.ImmutableMultimap.of();
        return super.getModifiers(slot);
    }

    @Override public com.google.common.collect.Multimap<String, EntityAttributeModifier> getDynamicModifiers(
            EquipmentSlot slot, ItemStack stack, LivingEntity user) {
        return getAttributeModifiers(stack, slot);
    }

    @Override public float getMiningSpeed(ItemStack stack, BlockState state) {
        if (charge(stack) < energyPerBlock) return 1.0f;
        if (com.ic2port.fabric.v114.util.Misc116.isAxeEffective116(state) || state.matches(BlockTags.LEAVES)
                || state.matches(BlockTags.WOOL) || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.COBWEB)
                || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.VINE) || state.matches(net.fabricmc.fabric.api.tag.TagRegistry.block(new Identifier("minecraft", "climbable")))
                || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.GRASS) || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.TALL_GRASS)
                || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.FERN) || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.LARGE_FERN)
                || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.DEAD_BUSH)
                || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.SEAGRASS) || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.TALL_SEAGRASS)) {
            return miningSpeed;
        }
        return 1.0f;
    }

    public com.google.common.collect.Multimap<String, EntityAttributeModifier> getAttributeModifiers(
            ItemStack stack, EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) {
            com.google.common.collect.ImmutableMultimap.Builder<String, EntityAttributeModifier> builder = com.google.common.collect.ImmutableMultimap.<String, EntityAttributeModifier>builder();
            double dmg = charge(stack) >= ENERGY_PER_HIT ? chargedAttackDamage : 0.0;
            builder.put(EntityAttributes.ATTACK_DAMAGE.getId(),
                    new EntityAttributeModifier(ATTACK_DAMAGE_MODIFIER_UUID,
                            "Weapon modifier", dmg, EntityAttributeModifier.Operation.ADDITION));
            builder.put(EntityAttributes.ATTACK_SPEED.getId(),
                    new EntityAttributeModifier(ATTACK_SPEED_MODIFIER_UUID,
                            "Weapon modifier", -2.4, EntityAttributeModifier.Operation.ADDITION));
            return builder.build();
        }
        return super.getModifiers(slot);
    }

    public long energyPerBlock() { return energyPerBlock; }

    @Override
    public boolean useOnEntity(ItemStack stack, PlayerEntity user,
            LivingEntity entity, Hand hand) {
        if (!isShearMode(stack) || charge(stack) < energyPerBlock) return false;
        if (entity instanceof SheepEntity) {
            SheepEntity sheep = (SheepEntity) entity;
            if (!sheep.isSheared() && !sheep.isBaby()) {
                if (!user.world.isClient) {
                    if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(user.world, user, entity.getBlockPos())) {
                        return false;
                    }
                    sheep.dropItems();
                    setCharge(stack, charge(stack) - energyPerBlock);
                }
                return true;
            }
        }
        return super.useOnEntity(stack, user, entity, hand);
    }

    @Override public boolean isEffectiveOn(BlockState state) {
        return false;
    }

    public boolean isSuitableFor(ItemStack stack, BlockState state) {
        return charge(stack) >= energyPerBlock && (isShearableBlock(state) || com.ic2port.fabric.v114.util.Misc116.isAxeEffective116(state));
    }

    public static boolean isShearableBlock(BlockState state) {
        return state.matches(BlockTags.LEAVES) || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.COBWEB)
                || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.VINE)
                || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.GRASS) || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.TALL_GRASS)
                || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.FERN) || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.LARGE_FERN)
                || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.DEAD_BUSH)
                || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.SEAGRASS) || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.TALL_SEAGRASS);
    }

    @Override
    public boolean postMine(ItemStack stack, World world, BlockState state, BlockPos pos, LivingEntity miner) {
        if (world.isClient) return true;
        long stored = charge(stack);
        if (isShearableBlock(state) && stored >= energyPerBlock) {
            setCharge(stack, stored - energyPerBlock);
            world.playSound(null, pos, ModSounds1201.CHAINSAW_USE,
                    SoundCategory.PLAYERS, 0.45f, 0.95f + world.random.nextFloat() * 0.1f);
        } else if (state.matches(BlockTags.LOGS)) {
            if (stored >= energyPerBlock) {
                List<BlockPos> tree = findTree(world, pos);
                int maxByEnergy = (int) Math.min((long) MAX_TREE_SIZE, stored / Math.max(1L, energyPerBlock));
                if (maxByEnergy > 1 && tree.size() <= MAX_TREE_SIZE && hasAdjacentLeaves(world, tree)) {
                    int broken = 0;
                    PlayerEntity owner = miner instanceof PlayerEntity ? (PlayerEntity) miner : null;
                    for (BlockPos logPos : tree) {
                        if (broken + 1 >= maxByEnergy) break;
                        if (logPos.equals(pos)) continue;
                        BlockState logState = world.getBlockState(logPos);
                        if (!logState.matches(BlockTags.LOGS)) continue;
                        if (owner != null && !com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                                world, owner, logPos, logState, world.getBlockEntity(logPos))) {
                            continue;
                        }
                        if (world.breakBlock(logPos, true)) {
                            broken++;
                        }
                    }
                    setCharge(stack, stored - (broken + 1L) * energyPerBlock);
                } else {
                    setCharge(stack, stored - energyPerBlock);
                }
                world.playSound(null, pos, ModSounds1201.CHAINSAW_USE,
                        SoundCategory.PLAYERS, 0.45f, 0.95f + world.random.nextFloat() * 0.1f);
            }
        } else if (state.getHardness(world, pos) != 0.0f && stored >= energyPerBlock) {
            setCharge(stack, stored - energyPerBlock);
            world.playSound(null, pos, ModSounds1201.CHAINSAW_USE,
                    SoundCategory.PLAYERS, 0.45f, 0.95f + world.random.nextFloat() * 0.1f);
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
                    if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, neighbor) && world.getBlockState(neighbor).matches(BlockTags.LOGS)) {
                        visited.add(neighbor);
                        queue.add(neighbor);
                    }
                }
            }
        }

        while (!queue.isEmpty() && tree.size() <= MAX_TREE_SIZE) {
            BlockPos current = queue.remove(0);
            if (world.getBlockState(current).matches(BlockTags.LOGS)) {
                tree.add(current);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            if (dx == 0 && dy == 0 && dz == 0) continue;
                            BlockPos neighbor = current.add(dx, dy, dz);
                            if (!visited.contains(neighbor)) {
                                visited.add(neighbor);
                                if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, neighbor) && world.getBlockState(neighbor).matches(BlockTags.LOGS)) {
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

    public boolean allowContinuingBlockBreaking(PlayerEntity player,
            ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    public boolean allowNbtUpdateAnimation(PlayerEntity player,
            Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.world.isClient) return true;
        long stored = charge(stack);
        if (stored >= ENERGY_PER_HIT) {
            setCharge(stack, stored - ENERGY_PER_HIT);
            attacker.world.playSound(null, attacker.getBlockPos(), ModSounds1201.CHAINSAW_USE,
                    SoundCategory.PLAYERS, 0.45f, 0.95f + attacker.world.random.nextFloat() * 0.1f);
        }
        return super.postHit(stack, target, attacker);
    }

    @Override public boolean canMine(BlockState state, World world, BlockPos pos, PlayerEntity miner) {
        return miner == null || !miner.isCreative(); /* BUG-52 */
    }

    @Override public boolean canRepair(ItemStack stack, ItemStack ingredient) {
        return false;
    }

    public boolean isItemBarVisible(ItemStack stack) {
        return true;
    }

    public int getItemBarStep(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / Math.max(1, capacity));
    }

    public int getItemBarColor(ItemStack stack) {
        return 0x8B4513;  // Brown bar
    }

    @Override
    public void appendTooltip(ItemStack stack, @org.jetbrains.annotations.Nullable World world,
            List<Text> tooltip, TooltipContext context) {
        tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.charge", charge(stack), capacity));
        tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.tier", tier.label()));
        tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.chainsaw_shear",
                com.ic2port.fabric.v114.util.Text119.translatable(isShearMode(stack) ? "message.ic2port.on" : "message.ic2port.off")));
    }

    private static boolean hasAdjacentLeaves(World world, List<BlockPos> tree) {
        for (BlockPos logPos : tree) {
            for (net.minecraft.util.math.Direction d : net.minecraft.util.math.Direction.values()) {
                BlockPos adj = logPos.offset(d);
                if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj) && world.getBlockState(adj).matches(BlockTags.LEAVES)) return true;
            }
        }
        return false;
    }
}
