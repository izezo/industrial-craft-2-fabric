package com.ic2port.fabric.v121.item;

import com.ic2port.core.tool.ToolCatalog;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v121.ModSounds1201;
import com.ic2port.fabric.v121.network.Ic2Packets1201;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item.TooltipContext;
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
public final class ChainsawItem1201 extends net.minecraft.item.Item
        implements Ic2Packets1201.ModeSwitchableItem {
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
        super(settings.maxCount(1).attributeModifiers(createChargedAttributes(0.0)));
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
        return com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null || !com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "noShear");
    }

    @Override
    public void toggleItemMode(ServerPlayerEntity player, ItemStack stack) {
        boolean nextNoShear = isShearMode(stack);
        com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "noShear", nextNoShear);
        if (player != null) {
            player.sendMessage(Text.translatable("message.ic2port.chainsaw_shear",
                    Text.translatable(nextNoShear ? "message.ic2port.off" : "message.ic2port.on")), true);
        }
    }

    public VoltageTier tier() { return tier; }

    public long capacity() { return capacity; }

    public static long charge(ItemStack stack) {
        return com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null ? 0 : Math.max(0, Math.min(
                stack.getItem() instanceof ChainsawItem1201 item ? item.capacity : 0,
                com.ic2port.fabric.v121.util.Nbt121.getLong(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        long capacity = stack.getItem() instanceof ChainsawItem1201 item ? item.capacity : 0;
        long clamped = Math.max(0, Math.min(capacity, amount));
        com.ic2port.fabric.v121.util.ItemNbt1206.putLong(stack, "charge", clamped);
        if (stack.getItem() instanceof ChainsawItem1201 item) {
            double dmg = clamped >= ENERGY_PER_HIT ? item.chargedAttackDamage : 0.0;
            var baseComp = createChargedAttributes(dmg); /* BUG-49 */
        var curComp = stack.get(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (curComp != null && !curComp.modifiers().isEmpty()) {
            var mb = net.minecraft.component.type.AttributeModifiersComponent.builder();
            for (var e : curComp.modifiers()) {
                var eid = e.modifier().id();
                if (!eid.equals(BASE_ATTACK_DAMAGE_MODIFIER_ID) && !eid.equals(BASE_ATTACK_SPEED_MODIFIER_ID)) mb.add(e.attribute(), e.modifier(), e.slot());
            }
            for (var e : baseComp.modifiers()) mb.add(e.attribute(), e.modifier(), e.slot());
            var built = mb.build();
            //? if <1.21.5 {
            if (!curComp.showInTooltip()) built = built.withShowInTooltip(false);
            //? }
            stack.set(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS, built);
        } else {
            stack.set(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS, baseComp);
        }
        }
    }

    @Override public float getMiningSpeed(ItemStack stack, BlockState state) {
        if (charge(stack) < energyPerBlock) return 1.0f;
        if (state.isIn(BlockTags.AXE_MINEABLE) || state.isIn(BlockTags.LEAVES)
                || state.isIn(BlockTags.WOOL) || state.isOf(Blocks.COBWEB)
                || state.isOf(Blocks.VINE) || state.isIn(BlockTags.CLIMBABLE)
                || state.isOf(Blocks.SHORT_GRASS) || state.isOf(Blocks.TALL_GRASS)
                || state.isOf(Blocks.FERN) || state.isOf(Blocks.LARGE_FERN)
                || state.isOf(Blocks.DEAD_BUSH)
                || state.isOf(Blocks.SEAGRASS) || state.isOf(Blocks.TALL_SEAGRASS)) {
            return miningSpeed;
        }
        return 1.0f;
    }

    public static net.minecraft.component.type.AttributeModifiersComponent createChargedAttributes(double dmg) {
        return net.minecraft.component.type.AttributeModifiersComponent.builder()
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                        new EntityAttributeModifier(BASE_ATTACK_DAMAGE_MODIFIER_ID,
                                dmg, EntityAttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.component.type.AttributeModifierSlot.MAINHAND)
                .add(EntityAttributes.GENERIC_ATTACK_SPEED,
                        new EntityAttributeModifier(BASE_ATTACK_SPEED_MODIFIER_ID,
                                -2.4, EntityAttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.component.type.AttributeModifierSlot.MAINHAND)
                .build();
    }

    public long energyPerBlock() { return energyPerBlock; }

    @Override
    public ActionResult useOnEntity(ItemStack stack, PlayerEntity user,
            LivingEntity entity, Hand hand) {
        if (!isShearMode(stack) || charge(stack) < energyPerBlock) return ActionResult.PASS;
        if (entity instanceof Shearable shearable && shearable.isShearable()) {
            if (!com.ic2port.fabric.v121.util.World121.entityWorld(user).isClient) {
                if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                        com.ic2port.fabric.v121.util.World121.entityWorld(user), user, entity.getBlockPos())) {
                    return ActionResult.FAIL;
                }
                //? if <1.21.2 {
                shearable.sheared(SoundCategory.PLAYERS);
                //? } else {
                /*if (com.ic2port.fabric.v121.util.World121.entityWorld(user) instanceof net.minecraft.server.world.ServerWorld sw) {
                    shearable.sheared(sw, SoundCategory.PLAYERS, stack);
                }*/
                //? }
                setCharge(stack, charge(stack) - energyPerBlock);
            }
            return com.ic2port.fabric.v121.util.Use121.success(com.ic2port.fabric.v121.util.World121.entityWorld(user).isClient);
        }
        return super.useOnEntity(stack, user, entity, hand);
    }

    public boolean isSuitableFor(BlockState state) {
        //? if <1.21.2 {
        if (state.isIn(matRef.getInverseTag())) {
            return false;
        }
        //? } else {
        /*if (state.isIn(matRef.incorrectBlocksForDrops())) {
            return false;
        }*/
        //? }
        return state.isIn(BlockTags.AXE_MINEABLE) || state.isIn(BlockTags.LEAVES)
                || state.isIn(BlockTags.WOOL) || state.isOf(Blocks.COBWEB)
                || state.isOf(Blocks.VINE)
                || state.isOf(Blocks.SHORT_GRASS) || state.isOf(Blocks.TALL_GRASS)
                || state.isOf(Blocks.FERN) || state.isOf(Blocks.LARGE_FERN)
                || state.isOf(Blocks.DEAD_BUSH)
                || state.isOf(Blocks.SEAGRASS) || state.isOf(Blocks.TALL_SEAGRASS);
    }

    @Override public boolean isCorrectForDrops(ItemStack stack, BlockState state) {
        return charge(stack) >= energyPerBlock && isSuitableFor(state);
    }

    public static boolean isShearableBlock(BlockState state) {
        return state.isIn(BlockTags.LEAVES) || state.isOf(Blocks.COBWEB)
                || state.isOf(Blocks.VINE)
                || state.isOf(Blocks.SHORT_GRASS) || state.isOf(Blocks.TALL_GRASS)
                || state.isOf(Blocks.FERN) || state.isOf(Blocks.LARGE_FERN)
                || state.isOf(Blocks.DEAD_BUSH)
                || state.isOf(Blocks.SEAGRASS) || state.isOf(Blocks.TALL_SEAGRASS);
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
                    PlayerEntity owner = miner instanceof PlayerEntity p ? p : null;
                    for (BlockPos logPos : tree) {
                        if (broken + 1 >= maxByEnergy) break;
                        if (logPos.equals(pos)) continue;
                        BlockState logState = world.getBlockState(logPos);
                        if (!logState.isIn(BlockTags.LOGS)) continue;
                        if (owner != null && !com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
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

        return true;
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

    @Override public boolean allowContinuingBlockBreaking(PlayerEntity player,
            ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override public boolean allowComponentsUpdateAnimation(PlayerEntity player,
            Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    //? if <1.21.5 {
    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (com.ic2port.fabric.v121.util.World121.entityWorld(attacker).isClient) return true;
        long stored = charge(stack);
        if (stored >= ENERGY_PER_HIT) {
            setCharge(stack, stored - ENERGY_PER_HIT);
            com.ic2port.fabric.v121.util.World121.entityWorld(attacker).playSound(null, attacker.getBlockPos(), ModSounds1201.CHAINSAW_USE,
                    SoundCategory.PLAYERS, 0.45f, 0.95f + com.ic2port.fabric.v121.util.World121.entityWorld(attacker).random.nextFloat() * 0.1f);
        }
        return true;
    }

    @Override public boolean canMine(BlockState state, World world, BlockPos pos, PlayerEntity miner) {
        return miner == null || !miner.isCreative(); /* BUG-52 */
    }
    //? } else {
    /*@Override
    public void postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (com.ic2port.fabric.v121.util.World121.entityWorld(attacker).isClient) return;
        long stored = charge(stack);
        if (stored >= ENERGY_PER_HIT) {
            setCharge(stack, stored - ENERGY_PER_HIT);
            com.ic2port.fabric.v121.util.World121.entityWorld(attacker).playSound(null, attacker.getBlockPos(), ModSounds1201.CHAINSAW_USE,
                    SoundCategory.PLAYERS, 0.45f, 0.95f + com.ic2port.fabric.v121.util.World121.entityWorld(attacker).random.nextFloat() * 0.1f);
        }
    }

    @Override public boolean canMine(ItemStack stack, BlockState state, World world, BlockPos pos, LivingEntity miner) {
        return miner == null || !(miner instanceof PlayerEntity p && p.isCreative());
    }*/
    //? }

    @Override
    public void postDamageEntity(ItemStack stack, LivingEntity target, LivingEntity attacker) { }

    //? if <1.21.2 {
    @Override public boolean canRepair(ItemStack stack, ItemStack ingredient) {
        return false;
    }
    //? }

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

    //? if <1.21.5 {
    @Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, java.util.List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        addTooltip121_stack(stack, context, tooltip, type);
    }
    //? } else {
    /*@Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent _td, java.util.function.Consumer<Text> _out, net.minecraft.item.tooltip.TooltipType type) {
        java.util.List<Text> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }*/
    //? }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        tooltip.add(Text.translatable("tooltip.ic2port.charge", charge(stack), capacity));
        tooltip.add(Text.translatable("tooltip.ic2port.tier", tier.label()));
        tooltip.add(Text.translatable("message.ic2port.chainsaw_shear",
                Text.translatable(isShearMode(stack) ? "message.ic2port.on" : "message.ic2port.off")));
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
