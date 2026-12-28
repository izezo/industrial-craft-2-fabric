package com.ic2port.fabric.v26.item;

import com.ic2port.core.tool.ToolCatalog;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v26.ModSounds1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;

/**
 * Chainsaw: cuts trees instantly when charged, efficient weapon.
 */
public final class ChainsawItem1201 extends net.minecraft.world.item.Item
        implements Ic2Packets1201.ModeSwitchableItem {
    private final String toolId;
    private final VoltageTier tier;
    private final long capacity;
    private final long energyPerBlock;
    private final float miningSpeed;
    private final double chargedAttackDamage;
    private static final long ENERGY_PER_HIT = 100;
    private static final int MAX_TREE_SIZE = 128;

    public ChainsawItem1201(ToolMaterial material, int attackDamage, float attackSpeed, Properties settings,
            ToolCatalog.ToolSpec spec) {
        /*super(material, (float) attackDamage, attackSpeed, settings.maxCount(1));*/
        super(settings.stacksTo(1).attributes(createChargedAttributes(0.0)));
        this.toolId = spec.id();
        this.tier = spec.tier();
        this.capacity = spec.capacity();
        this.energyPerBlock = spec.energyPerUse();
        this.miningSpeed = toolId.startsWith("iridium_") ? 18.0f : 12.0f;
        this.chargedAttackDamage = Math.max(9.0, 7.0 + attackDamage);
        this.matRef = material;
    }

    private final ToolMaterial matRef;

    public static boolean isShearMode(ItemStack stack) {
        return com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null || !com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "noShear");
    }

    @Override
    public void toggleItemMode(ServerPlayer player, ItemStack stack) {
        boolean nextNoShear = isShearMode(stack);
        com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "noShear", nextNoShear);
        if (player != null) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.chainsaw_shear",
                    Component.translatable(nextNoShear ? "message.ic2port.off" : "message.ic2port.on")));
        }
    }

    public VoltageTier tier() { return tier; }

    public long capacity() { return capacity; }

    public static long charge(ItemStack stack) {
        return com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null ? 0 : Math.max(0, Math.min(
                stack.getItem() instanceof ChainsawItem1201 item ? item.capacity : 0,
                com.ic2port.fabric.v26.util.Nbt121.getLong(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        long capacity = stack.getItem() instanceof ChainsawItem1201 item ? item.capacity : 0;
        long clamped = Math.max(0, Math.min(capacity, amount));
        com.ic2port.fabric.v26.util.ItemNbt1206.putLong(stack, "charge", clamped);
        if (stack.getItem() instanceof ChainsawItem1201 item) {
            double dmg = clamped >= ENERGY_PER_HIT ? item.chargedAttackDamage : 0.0;
            var baseComp = createChargedAttributes(dmg); /* BUG-49 */
        var curComp = stack.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
        if (curComp != null && !curComp.modifiers().isEmpty()) {
            var mb = net.minecraft.world.item.component.ItemAttributeModifiers.builder();
            for (var e : curComp.modifiers()) {
                var eid = e.modifier().id();
                if (!eid.equals(BASE_ATTACK_DAMAGE_ID) && !eid.equals(BASE_ATTACK_SPEED_ID)) mb.add(e.attribute(), e.modifier(), e.slot());
            }
            for (var e : baseComp.modifiers()) mb.add(e.attribute(), e.modifier(), e.slot());
            stack.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, mb.build());
        } else {
            stack.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, baseComp);
        }
        }
    }

    @Override public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (charge(stack) < energyPerBlock) return 1.0f;
        if (state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.LEAVES)
                || state.is(BlockTags.WOOL) || state.is(Blocks.COBWEB)
                || state.is(Blocks.VINE) || state.is(BlockTags.CLIMBABLE)
                || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)
                || state.is(Blocks.DEAD_BUSH)
                || state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS)) {
            return miningSpeed;
        }
        return 1.0f;
    }

    public static net.minecraft.world.item.component.ItemAttributeModifiers createChargedAttributes(double dmg) {
        return net.minecraft.world.item.component.ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID,
                                dmg, AttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID,
                                -2.4, AttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                .build();
    }

    public long energyPerBlock() { return energyPerBlock; }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player user,
            LivingEntity entity, InteractionHand hand) {
        if (!isShearMode(stack) || charge(stack) < energyPerBlock) return InteractionResult.PASS;
        if (entity instanceof Shearable shearable && shearable.readyForShearing()) {
            if (!com.ic2port.fabric.v26.util.World121.entityWorld(user).isClientSide()) {
                if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                        com.ic2port.fabric.v26.util.World121.entityWorld(user), user, entity.blockPosition())) {
                    return InteractionResult.FAIL;
                }
                if (com.ic2port.fabric.v26.util.World121.entityWorld(user) instanceof net.minecraft.server.level.ServerLevel sw) {
                    shearable.shear(sw, SoundSource.PLAYERS, stack);
                }
                setCharge(stack, charge(stack) - energyPerBlock);
            }
            return com.ic2port.fabric.v26.util.Use121.success(com.ic2port.fabric.v26.util.World121.entityWorld(user).isClientSide());
        }
        return super.interactLivingEntity(stack, user, entity, hand);
    }

    public boolean isSuitableFor(BlockState state) {
        if (state.is(matRef.incorrectBlocksForDrops())) {
            return false;
        }
        return state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.LEAVES)
                || state.is(BlockTags.WOOL) || state.is(Blocks.COBWEB)
                || state.is(Blocks.VINE)
                || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)
                || state.is(Blocks.DEAD_BUSH)
                || state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS);
    }

    @Override public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return charge(stack) >= energyPerBlock && isSuitableFor(state);
    }

    public static boolean isShearableBlock(BlockState state) {
        return state.is(BlockTags.LEAVES) || state.is(Blocks.COBWEB)
                || state.is(Blocks.VINE)
                || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)
                || state.is(Blocks.DEAD_BUSH)
                || state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level world, BlockState state, BlockPos pos, LivingEntity miner) {
        if (world.isClientSide()) return true;
        long stored = charge(stack);
        if (isShearableBlock(state) && stored >= energyPerBlock) {
            setCharge(stack, stored - energyPerBlock);
            world.playSound(null, pos, ModSounds1201.CHAINSAW_USE,
                    SoundSource.PLAYERS, 0.45f, 0.95f + world.getRandom().nextFloat() * 0.1f);
        } else if (state.is(BlockTags.LOGS)) {
            if (stored >= energyPerBlock) {
                List<BlockPos> tree = findTree(world, pos);
                int maxByEnergy = (int) Math.min((long) MAX_TREE_SIZE, stored / Math.max(1L, energyPerBlock));
                if (maxByEnergy > 1 && tree.size() <= MAX_TREE_SIZE && hasAdjacentLeaves(world, tree)) {
                    int broken = 0;
                    Player owner = miner instanceof Player p ? p : null;
                    for (BlockPos logPos : tree) {
                        if (broken + 1 >= maxByEnergy) break;
                        if (logPos.equals(pos)) continue;
                        BlockState logState = world.getBlockState(logPos);
                        if (!logState.is(BlockTags.LOGS)) continue;
                        if (owner != null && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                                world, owner, logPos, logState, world.getBlockEntity(logPos))) {
                            continue;
                        }
                        if (world.destroyBlock(logPos, true, miner)) {
                            broken++;
                        }
                    }
                    setCharge(stack, stored - (broken + 1L) * energyPerBlock);
                } else {
                    setCharge(stack, stored - energyPerBlock);
                }
                world.playSound(null, pos, ModSounds1201.CHAINSAW_USE,
                        SoundSource.PLAYERS, 0.45f, 0.95f + world.getRandom().nextFloat() * 0.1f);
            }
        } else if (state.getDestroySpeed(world, pos) != 0.0f && stored >= energyPerBlock) {
            setCharge(stack, stored - energyPerBlock);
            world.playSound(null, pos, ModSounds1201.CHAINSAW_USE,
                    SoundSource.PLAYERS, 0.45f, 0.95f + world.getRandom().nextFloat() * 0.1f);
        }

        return true;
    }

    /**
     * Flood-fill algorithm to find connected logs up to {@link #MAX_TREE_SIZE}.
     */
    private List<BlockPos> findTree(Level world, BlockPos start) {
        Set<BlockPos> visited = new HashSet<>();
        List<BlockPos> tree = new ArrayList<>();
        List<BlockPos> queue = new ArrayList<>();

        visited.add(start);
        tree.add(start);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockPos neighbor = start.offset(dx, dy, dz);
                    if (world.hasChunkAt(neighbor) && world.getBlockState(neighbor).is(BlockTags.LOGS)) {
                        visited.add(neighbor);
                        queue.add(neighbor);
                    }
                }
            }
        }

        while (!queue.isEmpty() && tree.size() <= MAX_TREE_SIZE) {
            BlockPos current = queue.remove(0);
            if (world.getBlockState(current).is(BlockTags.LOGS)) {
                tree.add(current);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            if (dx == 0 && dy == 0 && dz == 0) continue;
                            BlockPos neighbor = current.offset(dx, dy, dz);
                            if (!visited.contains(neighbor)) {
                                visited.add(neighbor);
                                if (world.hasChunkAt(neighbor) && world.getBlockState(neighbor).is(BlockTags.LOGS)) {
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

    @Override public boolean allowContinuingBlockBreaking(Player player,
            ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override public boolean allowComponentsUpdateAnimation(Player player,
            InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (com.ic2port.fabric.v26.util.World121.entityWorld(attacker).isClientSide()) return;
        long stored = charge(stack);
        if (stored >= ENERGY_PER_HIT) {
            setCharge(stack, stored - ENERGY_PER_HIT);
            com.ic2port.fabric.v26.util.World121.entityWorld(attacker).playSound(null, attacker.blockPosition(), ModSounds1201.CHAINSAW_USE,
                    SoundSource.PLAYERS, 0.45f, 0.95f + com.ic2port.fabric.v26.util.World121.entityWorld(attacker).getRandom().nextFloat() * 0.1f);
        }
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) { }

    @Override public boolean canDestroyBlock(ItemStack stack, BlockState state, Level world, BlockPos pos, LivingEntity miner) {
        return miner == null || !(miner instanceof net.minecraft.world.entity.player.Player p && p.isCreative()); /* BUG-52 */
    }


    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / Math.max(1, capacity));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x8B4513;  // Brown bar
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        tooltip.add(Component.translatable("tooltip.ic2port.charge", charge(stack), capacity));
        tooltip.add(Component.translatable("tooltip.ic2port.tier", tier.label()));
        tooltip.add(Component.translatable("message.ic2port.chainsaw_shear",
                Component.translatable(isShearMode(stack) ? "message.ic2port.on" : "message.ic2port.off")));
    }

    private static boolean hasAdjacentLeaves(Level world, List<BlockPos> tree) {
        for (BlockPos logPos : tree) {
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                BlockPos adj = logPos.relative(d);
                if (world.isLoaded(adj) && world.getBlockState(adj).is(BlockTags.LEAVES)) return true;
            }
        }
        return false;
    }
}
