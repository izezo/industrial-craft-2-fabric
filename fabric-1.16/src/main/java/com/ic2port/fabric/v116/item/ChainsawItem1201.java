package com.ic2port.fabric.v116.item;

import net.fabricmc.fabric.api.tool.attribute.v1.DynamicAttributeTool;
import net.fabricmc.fabric.api.tool.attribute.v1.FabricToolTags;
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
import com.ic2port.fabric.v116.ModSounds1201;
import com.ic2port.fabric.v116.network.Ic2Packets1201;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.Shearable;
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
        implements Ic2Packets1201.ModeSwitchableItem, DynamicAttributeTool {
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
            player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.chainsaw_shear",
                    com.ic2port.fabric.v116.util.Text119.translatable(nextNoShear ? "message.ic2port.off" : "message.ic2port.on")), true);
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

    @Override public int getMiningLevel(Tag<Item> tag, BlockState state, ItemStack stack, LivingEntity user) {
        if (charge(stack) < energyPerBlock) return -1;
        if (tag == FabricToolTags.AXES) return 2;
        if (tag == FabricToolTags.SHEARS || tag == FabricToolTags.SWORDS) return 0;
        return -1;
    }

    @Override public float getMiningSpeedMultiplier(Tag<Item> tag, BlockState state, ItemStack stack, LivingEntity user) {
        if (charge(stack) < energyPerBlock) return 1.0f;
        if (tag == FabricToolTags.AXES || tag == FabricToolTags.SHEARS) return miningSpeed;
        return 1.0f;
    }

    @Override public com.google.common.collect.Multimap<EntityAttribute, EntityAttributeModifier> getAttributeModifiers(EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) return com.google.common.collect.ImmutableMultimap.of();
        return super.getAttributeModifiers(slot);
    }

    @Override public com.google.common.collect.Multimap<EntityAttribute, EntityAttributeModifier> getDynamicModifiers(
            EquipmentSlot slot, ItemStack stack, LivingEntity user) {
        return getAttributeModifiers(stack, slot);
    }

    @Override public float getMiningSpeedMultiplier(ItemStack stack, BlockState state) {
        if (charge(stack) < energyPerBlock) return 1.0f;
        if (com.ic2port.fabric.v116.util.Misc116.isAxeEffective116(state) || state.isIn(BlockTags.LEAVES)
                || state.isIn(BlockTags.WOOL) || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.COBWEB)
                || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.VINE) || state.isIn(BlockTags.CLIMBABLE)
                || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.GRASS) || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.TALL_GRASS)
                || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.FERN) || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.LARGE_FERN)
                || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.DEAD_BUSH)
                || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.SEAGRASS) || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.TALL_SEAGRASS)) {
            return miningSpeed;
        }
        return 1.0f;
    }

    public com.google.common.collect.Multimap<EntityAttribute, EntityAttributeModifier> getAttributeModifiers(
            ItemStack stack, EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) {
            com.google.common.collect.ImmutableMultimap.Builder<net.minecraft.entity.attribute.EntityAttribute, net.minecraft.entity.attribute.EntityAttributeModifier> builder = com.google.common.collect.ImmutableMultimap.<EntityAttribute, EntityAttributeModifier>builder();
            double dmg = charge(stack) >= ENERGY_PER_HIT ? chargedAttackDamage : 0.0;
            builder.put(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                    new EntityAttributeModifier(ATTACK_DAMAGE_MODIFIER_ID,
                            "Weapon modifier", dmg, EntityAttributeModifier.Operation.ADDITION));
            builder.put(EntityAttributes.GENERIC_ATTACK_SPEED,
                    new EntityAttributeModifier(ATTACK_SPEED_MODIFIER_ID,
                            "Weapon modifier", -2.4, EntityAttributeModifier.Operation.ADDITION));
            return builder.build();
        }
        return super.getAttributeModifiers(slot);
    }

    public long energyPerBlock() { return energyPerBlock; }

    @Override
    public ActionResult useOnEntity(ItemStack stack, PlayerEntity user,
            LivingEntity entity, Hand hand) {
        if (!isShearMode(stack) || charge(stack) < energyPerBlock) return ActionResult.PASS;
        if (entity instanceof Shearable && ((Shearable) (entity)).isShearable()) { Shearable shearable = (Shearable) (entity); 
            if (!user.world.isClient) {
                if (!com.ic2port.fabric.v116.Ic2PortFabric1201.canModifyWorld(user.world, user, entity.getBlockPos())) {
                    return ActionResult.FAIL;
                }
                shearable.sheared(SoundCategory.PLAYERS);
                setCharge(stack, charge(stack) - energyPerBlock);
            }
            return ActionResult.success(user.world.isClient);
        }
        return super.useOnEntity(stack, user, entity, hand);
    }

    @Override public boolean isSuitableFor(BlockState state) {
        return false;
    }

    public boolean isSuitableFor(ItemStack stack, BlockState state) {
        return charge(stack) >= energyPerBlock && isSuitableFor(state);
    }

    public static boolean isShearableBlock(BlockState state) {
        return state.isIn(BlockTags.LEAVES) || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.COBWEB)
                || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.VINE)
                || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.GRASS) || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.TALL_GRASS)
                || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.FERN) || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.LARGE_FERN)
                || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.DEAD_BUSH)
                || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.SEAGRASS) || com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.TALL_SEAGRASS);
    }

    @Override
    public boolean postMine(ItemStack stack, World world, BlockState state, BlockPos pos, LivingEntity miner) {
        if (world.isClient) return true;
        long stored = charge(stack);
        if (isShearableBlock(state) && stored >= energyPerBlock) {
            setCharge(stack, stored - energyPerBlock);
            world.playSound(null, pos, ModSounds1201.CHAINSAW_USE,
                    SoundCategory.PLAYERS, 0.45f, 0.95f + world.random.nextFloat() * 0.1f);
        } else if (state.isIn(BlockTags.LOGS)) {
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
                        if (!logState.isIn(BlockTags.LOGS)) continue;
                        if (owner != null && !com.ic2port.fabric.v116.Ic2PortFabric1201.canModifyWorld(
                                world, owner, logPos, logState, world.getBlockEntity(logPos))) {
                            continue;
                        }
                        if (world.breakBlock(logPos, true, miner)) {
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
                    if (world.isChunkLoaded(neighbor) && world.getBlockState(neighbor).isIn(BlockTags.LOGS)) {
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
                                if (world.isChunkLoaded(neighbor) && world.getBlockState(neighbor).isIn(BlockTags.LOGS)) {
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
        tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.charge", charge(stack), capacity));
        tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.tier", tier.label()));
        tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.chainsaw_shear",
                com.ic2port.fabric.v116.util.Text119.translatable(isShearMode(stack) ? "message.ic2port.on" : "message.ic2port.off")));
    }

    private static boolean hasAdjacentLeaves(World world, List<BlockPos> tree) {
        for (BlockPos logPos : tree) {
            for (net.minecraft.util.math.Direction d : net.minecraft.util.math.Direction.values()) {
                BlockPos adj = logPos.offset(d);
                if (world.isChunkLoaded(adj) && world.getBlockState(adj).isIn(BlockTags.LEAVES)) return true;
            }
        }
        return false;
    }
}
