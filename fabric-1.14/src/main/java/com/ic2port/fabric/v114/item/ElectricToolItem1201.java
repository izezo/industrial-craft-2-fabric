package com.ic2port.fabric.v114.item;

import net.fabricmc.fabric.api.tools.FabricToolTags;
import net.minecraft.tag.Tag;
import net.minecraft.util.Identifier;
import com.ic2port.core.tool.ToolCatalog;
import net.minecraft.block.BlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.ModSounds1201;
import com.ic2port.fabric.v114.network.Ic2Packets1201;
import net.minecraft.block.Blocks;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Direction;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Drill, chainsaw, mining laser and hoe: chargeable tools with tool-specific reach. */
public final class ElectricToolItem1201 extends Item
        implements Ic2Packets1201.ModeSwitchableItem {
    private final ToolCatalog.ToolSpec spec;
    private final long capacity;

    public ElectricToolItem1201(Settings settings, ToolCatalog.ToolSpec spec) {
        super(settings.maxCount(1).maxDamage(-1));
        this.spec = spec;
        this.capacity = spec.capacity();
    }

    public boolean hasToggleableMode() {
        return "iridium_drill".equals(spec.id());
    }

    public static boolean isSilkMode(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean("silkTouch");
    }

    @Override public void toggleItemMode(ServerPlayerEntity player, ItemStack stack) {
        if (!"iridium_drill".equals(spec.id())) return;
        boolean silk = !isSilkMode(stack);
        stack.getOrCreateTag().putBoolean("silkTouch", silk);
        Map<Enchantment, Integer> ench = new LinkedHashMap<>(EnchantmentHelper.getEnchantments(stack));
        ench.remove(Enchantments.SILK_TOUCH);
        ench.remove(Enchantments.FORTUNE);
        if (charge(stack) >= spec.energyPerUse()) {
            if (silk) ench.put(Enchantments.SILK_TOUCH, 1);
            else ench.put(Enchantments.FORTUNE, 3);
        }
        if (player != null) {
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable(
                    silk ? "message.ic2port.drill_silk" : "message.ic2port.drill_fortune"), true);
        }
        EnchantmentHelper.set(ench, stack);
    }

    public boolean allowContinuingBlockBreaking(PlayerEntity player,
            ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    public boolean allowNbtUpdateAnimation(PlayerEntity player,
            Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    public ToolCatalog.ToolSpec spec() { return spec; }

    private boolean isDrill() { return spec.id().contains("drill"); }
    private boolean isChainsaw() { return spec.id().contains("chainsaw"); }
    private boolean isHoe() { return spec.id().contains("hoe"); }
    private boolean isLaser() { return spec.id().contains("laser"); }

    public boolean isElectricDrill() { return isDrill(); }

    public static long charge(ItemStack stack) {
        return ChargeableItem1201.charge(stack);
    }

    public static void setCharge(ItemStack stack, long amount) {
        ChargeableItem1201.setCharge(stack, amount);
    }

    private boolean consume(ItemStack stack, LivingEntity user) {
        long stored = charge(stack);
        if (stored < spec.energyPerUse()) return false;
        setCharge(stack, stored - spec.energyPerUse());
        return true;
    }

    private static final ItemStack IRON_PICK_PROXY = new ItemStack(Items.IRON_PICKAXE);
    private static final ItemStack DIAMOND_PICK_PROXY = new ItemStack(Items.DIAMOND_PICKAXE);
    private static final ItemStack IRON_SHOVEL_PROXY = new ItemStack(Items.IRON_SHOVEL);
    private static final ItemStack DIAMOND_SHOVEL_PROXY = new ItemStack(Items.DIAMOND_SHOVEL);

    public int getMiningLevel(Tag<Item> tag, BlockState state, ItemStack stack, LivingEntity user) {
        if (charge(stack) < spec.energyPerUse()) return -1;
        if (isDrill() && (tag == FabricToolTags.PICKAXES || tag == FabricToolTags.SHOVELS)) {
            return "iridium_drill".equals(spec.id()) || spec.id().startsWith("iridium_") ? 4
                    : spec.id().startsWith("diamond_") ? 3 : 2;
        }
        if (isChainsaw() && tag == FabricToolTags.AXES) return 2;
        return -1;
    }

    public float getMiningSpeedMultiplier(Tag<Item> tag, BlockState state, ItemStack stack, LivingEntity user) {
        if (charge(stack) < spec.energyPerUse()) return 1.0f;
        float drillSpeed = "iridium_drill".equals(spec.id()) ? 24.0f
                : "diamond_drill".equals(spec.id()) ? 16.0f : isLaser() ? 12.0f : 8.0f;
        if (isDrill() && (tag == FabricToolTags.PICKAXES || tag == FabricToolTags.SHOVELS)) return drillSpeed;
        if (isChainsaw() && tag == FabricToolTags.AXES) return 10.0f;
        return 1.0f;
    }

    private static final java.lang.reflect.Method TOOL_MANAGER_EFFECTIVE;
    static {
        java.lang.reflect.Method m = null;
        try {
            Class<?> tm = Class.forName("net.fabricmc.fabric.impl.mining.level.ToolManager");
            m = tm.getMethod("handleIsEffectiveOn", ItemStack.class, BlockState.class);
        } catch (Throwable ignored) { }
        TOOL_MANAGER_EFFECTIVE = m;
    }

    public boolean isEffectiveForStack(ItemStack stack, BlockState state) {
        if (charge(stack) < spec.energyPerUse()) return false;
        if (isDrill()) {
            boolean highTier = "iridium_drill".equals(spec.id()) || spec.id().startsWith("iridium_") || spec.id().startsWith("diamond_");
            ItemStack pick = highTier ? DIAMOND_PICK_PROXY : IRON_PICK_PROXY;
            ItemStack shovel = highTier ? DIAMOND_SHOVEL_PROXY : IRON_SHOVEL_PROXY;
            if (pick.isEffectiveOn(state) || shovel.isEffectiveOn(state)) return true;
            if (TOOL_MANAGER_EFFECTIVE != null) {
                try { /* R3-BUG-08 / R4-BUG-22 */
                    Object tp = TOOL_MANAGER_EFFECTIVE.invoke(null, pick, state);
                    if (tp == net.fabricmc.fabric.api.util.TriState.TRUE) return true;
                    Object ts = TOOL_MANAGER_EFFECTIVE.invoke(null, shovel, state);
                    if (ts == net.fabricmc.fabric.api.util.TriState.TRUE) return true;
                } catch (Throwable ignored) { }
            }
            return false;
        }
        if (isChainsaw()) {
            return com.ic2port.fabric.v114.util.Misc116.isAxeEffective116(state);
        }
        return false;
    }

    @Override public float getMiningSpeed(ItemStack stack, BlockState state) {
        if (charge(stack) < spec.energyPerUse()) return 1.0f;
        if (isDrill()) {
            boolean highTier = "iridium_drill".equals(spec.id()) || spec.id().startsWith("iridium_") || spec.id().startsWith("diamond_");
            ItemStack pick = highTier ? DIAMOND_PICK_PROXY : IRON_PICK_PROXY;
            ItemStack shovel = highTier ? DIAMOND_SHOVEL_PROXY : IRON_SHOVEL_PROXY;
            float drillSpeed = "iridium_drill".equals(spec.id()) ? 24.0f
                    : "diamond_drill".equals(spec.id()) ? 16.0f : 8.0f;
            if (pick.getMiningSpeed(state) > 1.0f || shovel.getMiningSpeed(state) > 1.0f
                    || isEffectiveForStack(stack, state)) {
                return drillSpeed;
            }
            return 1.0f;
        }
        if (isChainsaw()) {
            return com.ic2port.fabric.v114.util.Misc116.isAxeEffective116(state) ? 10.0f : 1.0f;
        }
        if (isLaser()) {
            net.minecraft.block.Material m = state.getMaterial();
            return (m == net.minecraft.block.Material.STONE || m == net.minecraft.block.Material.METAL
                    || m == net.minecraft.block.Material.EARTH || m == net.minecraft.block.Material.SAND) ? 12.0f : 1.0f;
        }
        return 1.0f;
    }

    @Override public boolean isEffectiveOn(BlockState state) {
        return false;
    }

    public boolean isSuitableFor(ItemStack stack, BlockState state) {
        return isEffectiveForStack(stack, state);
    }

    @Override public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!world.isClient && "iridium_drill".equals(spec.id())) {
            java.util.LinkedHashMap<net.minecraft.enchantment.Enchantment, Integer> ench = new LinkedHashMap<>(EnchantmentHelper.getEnchantments(stack));
            if (charge(stack) < spec.energyPerUse()) {
                if (ench.remove(Enchantments.FORTUNE) != null | ench.remove(Enchantments.SILK_TOUCH) != null) {
                    EnchantmentHelper.set(ench, stack);
                }
            } else if (!ench.containsKey(Enchantments.FORTUNE) && !ench.containsKey(Enchantments.SILK_TOUCH)) {
                ench.put(isSilkMode(stack) ? Enchantments.SILK_TOUCH : Enchantments.FORTUNE, isSilkMode(stack) ? 1 : 3);
                EnchantmentHelper.set(ench, stack);
            }
        }
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        if (spec.id().contains("drill")) {
            PlayerEntity player = context.getPlayer();
            World world = context.getWorld();
            if (player != null && !player.isSneaking() && charge(context.getStack()) > 0L) {
                ItemStack torch = ItemStack.EMPTY;
                for (int i = 0; i < player.inventory.getInvSize(); i++) {
                    ItemStack s = player.inventory.getInvStack(i);
                    if (com.ic2port.fabric.v114.util.Misc116.isOf(s, Items.TORCH)) { torch = s; break; }
                }
                if (!torch.isEmpty()) {
                    net.minecraft.util.hit.BlockHitResult hit = new BlockHitResult(
                            context.getHitPos(), context.getSide(), context.getBlockPos(), context.method_17699());
                    //? if >=1.19 {
                    /*var placeCtx = new ItemPlacementContext(world, player, context.getHand(), torch, hit);
                    *///?} else {
                    net.minecraft.item.ItemPlacementContext placeCtx = new ItemPlacementContext(world, player, context.getHand(), torch, hit) {};
                    //?}
                    BlockPos placePos = placeCtx.getBlockPos();
                    if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, placePos)) {
                        return ActionResult.FAIL;
                    }
                    net.minecraft.util.ActionResult res = ((BlockItem) Items.TORCH).place(placeCtx);
                    if (com.ic2port.fabric.v114.util.Misc116.isAccepted(res)) return res;
                }
            }
            return ActionResult.PASS;
        }
        if (!isHoe()) return super.useOnBlock(context);
        return tryUseHoe(context, spec);
    }

    public static ActionResult tryUseHoe(ItemUsageContext context, ToolCatalog.ToolSpec spec) {
        PlayerEntity player = context.getPlayer();
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        ItemStack stack = context.getStack();
        if (player == null || spec == null || context.getSide() == Direction.DOWN
                || charge(stack) < spec.energyPerUse()
                || !world.getBlockState(pos.up()).isAir()) return ActionResult.PASS;
        BlockState state = world.getBlockState(pos);
        BlockState tilled;
        if (com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.GRASS_BLOCK) || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.DIRT)
                || com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.GRASS_PATH)) tilled = Blocks.FARMLAND.getDefaultState();
        else if (com.ic2port.fabric.v114.util.Misc116.isOf(state, Blocks.COARSE_DIRT)) tilled = Blocks.DIRT.getDefaultState();
        else return ActionResult.PASS;
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
            return ActionResult.FAIL;
        }
        if (!world.isClient) {
            world.setBlockState(pos, tilled, 3);
            long stored = charge(stack);
            if (stored >= spec.energyPerUse()) {
                setCharge(stack, stored - spec.energyPerUse());
            }
            world.playSound(null, pos, SoundEvents.ITEM_HOE_TILL,
                    SoundCategory.BLOCKS, 1.0f, 1.0f);
        }
        return ActionResult.SUCCESS;
    }

    @Override public boolean postMine(ItemStack stack, World world, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!world.isClient && state.getHardness(world, pos) != 0.0f) {
            boolean used = consume(stack, miner);
            if ("iridium_drill".equals(spec.id()) && charge(stack) < spec.energyPerUse()) {
                Map<Enchantment, Integer> ench = new LinkedHashMap<>(EnchantmentHelper.getEnchantments(stack));
                boolean removed = ench.remove(Enchantments.SILK_TOUCH) != null;
                removed |= ench.remove(Enchantments.FORTUNE) != null;
                if (removed) EnchantmentHelper.set(ench, stack);
            }
            if (used && spec.id().contains("drill")) {
                world.playSound(null, pos, ModSounds1201.DRILL_USE,
                        SoundCategory.PLAYERS, 0.45f, 0.95f + world.random.nextFloat() * 0.1f);
            }
        }
        return true;
    }

    @Override public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (isChainsaw() || isLaser()) consume(stack, attacker);
        return true;
    }

    public boolean isItemBarVisible(ItemStack stack) { return true; }

    public int getItemBarStep(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / Math.max(1, capacity));
    }

    public int getItemBarColor(ItemStack stack) {
        return 0x4AA3FF;
    }

    @Override public boolean canRepair(ItemStack stack, ItemStack ingredient) {
        return false;
    }

    @Override public void appendTooltip(ItemStack stack, @org.jetbrains.annotations.Nullable World world,
            List<Text> tooltip, TooltipContext context) {
        tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.charge", charge(stack), capacity));
        tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.tier", spec.tier().label()));
    }
}
