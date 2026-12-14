package com.ic2port.fabric.v1201.item;

import com.ic2port.core.tool.ToolCatalog;
import net.minecraft.block.BlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Drill, chainsaw, mining laser and hoe: chargeable tools with tool-specific reach. */
public final class ElectricToolItem1201 extends Item
        implements com.ic2port.fabric.v1201.network.Ic2Packets1201.ModeSwitchableItem {
    private final ToolCatalog.ToolSpec spec;
    private final long capacity;

    public ElectricToolItem1201(Settings settings, ToolCatalog.ToolSpec spec) {
        super(settings);
        this.spec = spec;
        this.capacity = spec.capacity();
    }

    public boolean hasToggleableMode() {
        return "iridium_drill".equals(spec.id());
    }

    public static boolean isSilkMode(ItemStack stack) {
        return stack.getNbt() != null && stack.getNbt().getBoolean("silkTouch");
    }

    @Override public void toggleItemMode(net.minecraft.server.network.ServerPlayerEntity player, ItemStack stack) {
        if (!"iridium_drill".equals(spec.id())) return;
        boolean silk = !isSilkMode(stack);
        stack.getOrCreateNbt().putBoolean("silkTouch", silk);
        java.util.Map<Enchantment, Integer> ench = new java.util.LinkedHashMap<>(EnchantmentHelper.get(stack));
        ench.remove(Enchantments.SILK_TOUCH);
        ench.remove(Enchantments.FORTUNE);
        if (charge(stack) >= spec.energyPerUse()) {
            if (silk) ench.put(Enchantments.SILK_TOUCH, 1);
            else ench.put(Enchantments.FORTUNE, 3);
        }
        if (player != null) {
            player.sendMessage(net.minecraft.text.Text.translatable(
                    silk ? "message.ic2port.drill_silk" : "message.ic2port.drill_fortune"), true);
        }
        EnchantmentHelper.set(ench, stack);
    }

    @Override public boolean allowContinuingBlockBreaking(net.minecraft.entity.player.PlayerEntity player,
            ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override public boolean allowNbtUpdateAnimation(net.minecraft.entity.player.PlayerEntity player,
            net.minecraft.util.Hand hand, ItemStack oldStack, ItemStack newStack) {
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

    @Override public float getMiningSpeedMultiplier(ItemStack stack, BlockState state) {
        if (charge(stack) < spec.energyPerUse()) return 1.0f;
        if (isChainsaw()) return state.isIn(BlockTags.AXE_MINEABLE) ? 10.0f : 1.0f;
        if (isHoe()) return 1.0f;
        float drillSpeed = "iridium_drill".equals(spec.id()) ? 24.0f
                : "diamond_drill".equals(spec.id()) ? 16.0f : isLaser() ? 12.0f : 8.0f;
        return (state.isIn(BlockTags.PICKAXE_MINEABLE) || state.isIn(BlockTags.SHOVEL_MINEABLE))
                ? drillSpeed : 1.0f;
    }

    @Override public boolean isSuitableFor(BlockState state) {
        if (isHoe()) return false;
        int miningLevel = "iridium_drill".equals(spec.id()) || spec.id().startsWith("iridium_") ? 4
                : spec.id().startsWith("diamond_") ? 3 : 2;
        if (net.fabricmc.fabric.api.mininglevel.v1.MiningLevelManager.getRequiredMiningLevel(state) > miningLevel) {
            return false;
        }
        if (isChainsaw()) return state.isIn(BlockTags.AXE_MINEABLE);
        return state.isIn(BlockTags.PICKAXE_MINEABLE) || state.isIn(BlockTags.SHOVEL_MINEABLE);
    }

    @Override public boolean isSuitableFor(ItemStack stack, BlockState state) {
        return charge(stack) >= spec.energyPerUse() && isSuitableFor(state);
    }

    @Override public void inventoryTick(ItemStack stack, World world, net.minecraft.entity.Entity entity, int slot, boolean selected) {
        if (!world.isClient && "iridium_drill".equals(spec.id())) {
            var ench = new java.util.LinkedHashMap<>(EnchantmentHelper.get(stack));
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

    @Override public net.minecraft.util.ActionResult useOnBlock(net.minecraft.item.ItemUsageContext context) {
        if (spec.id().contains("drill")) {
            net.minecraft.entity.player.PlayerEntity player = context.getPlayer();
            World world = context.getWorld();
            if (player != null && !player.isSneaking()) {
                net.minecraft.item.ItemStack torch = net.minecraft.item.ItemStack.EMPTY;
                for (int i = 0; i < player.getInventory().size(); i++) {
                    ItemStack s = player.getInventory().getStack(i);
                    if (s.isOf(Items.TORCH)) { torch = s; break; }
                }
                if (!torch.isEmpty()) {
                    var hit = new net.minecraft.util.hit.BlockHitResult(
                            context.getHitPos(), context.getSide(), context.getBlockPos(), context.hitsInsideBlock());
                    var placeCtx = new net.minecraft.item.ItemPlacementContext(world, player, context.getHand(), torch, hit);
                    var res = ((net.minecraft.item.BlockItem) Items.TORCH).place(placeCtx);
                    if (res.isAccepted()) return res;
                }
            }
            return net.minecraft.util.ActionResult.PASS;
        }
        if (!isHoe()) return super.useOnBlock(context);
        net.minecraft.entity.player.PlayerEntity player = context.getPlayer();
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        if (player == null || context.getSide() == net.minecraft.util.math.Direction.DOWN
                || !player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)
                || charge(context.getStack()) < spec.energyPerUse()
                || !world.getBlockState(pos.up()).isAir()) return net.minecraft.util.ActionResult.PASS;
        BlockState state = world.getBlockState(pos);
        BlockState tilled;
        if (state.isOf(net.minecraft.block.Blocks.GRASS_BLOCK) || state.isOf(net.minecraft.block.Blocks.DIRT)
                || state.isOf(net.minecraft.block.Blocks.DIRT_PATH)) tilled = net.minecraft.block.Blocks.FARMLAND.getDefaultState();
        else if (state.isOf(net.minecraft.block.Blocks.COARSE_DIRT)) tilled = net.minecraft.block.Blocks.DIRT.getDefaultState();
        else return net.minecraft.util.ActionResult.PASS;
        if (!world.isClient) {
            world.setBlockState(pos, tilled, 3);
            consume(context.getStack(), player);
            world.playSound(null, pos, net.minecraft.sound.SoundEvents.ITEM_HOE_TILL,
                    net.minecraft.sound.SoundCategory.BLOCKS, 1.0f, 1.0f);
            world.emitGameEvent(net.minecraft.world.event.GameEvent.BLOCK_CHANGE, pos,
                    net.minecraft.world.event.GameEvent.Emitter.of(player, tilled));
        }
        return net.minecraft.util.ActionResult.success(world.isClient);
    }

    @Override public boolean postMine(ItemStack stack, World world, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!world.isClient && state.getHardness(world, pos) != 0.0f) {
            boolean creative = miner instanceof net.minecraft.entity.player.PlayerEntity p && p.getAbilities().creativeMode;
            boolean used = creative || consume(stack, miner);
            if (used && spec.id().contains("drill")) {
                world.playSound(null, pos, com.ic2port.fabric.v1201.ModSounds1201.DRILL_USE,
                        net.minecraft.sound.SoundCategory.PLAYERS, 0.45f, 0.95f + world.random.nextFloat() * 0.1f);
            }
        }
        return true;
    }

    @Override public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (isChainsaw() || isLaser()) consume(stack, attacker);
        return true;
    }

    @Override public boolean isItemBarVisible(ItemStack stack) { return true; }

    @Override public int getItemBarStep(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / Math.max(1, capacity));
    }

    @Override public int getItemBarColor(ItemStack stack) {
        return 0x4AA3FF;
    }

    @Override public boolean canRepair(ItemStack stack, ItemStack ingredient) {
        return false;
    }

    @Override public void appendTooltip(ItemStack stack, @org.jetbrains.annotations.Nullable World world,
            java.util.List<net.minecraft.text.Text> tooltip, net.minecraft.client.item.TooltipContext context) {
        tooltip.add(net.minecraft.text.Text.translatable("tooltip.ic2port.charge", charge(stack), capacity));
    }
}
