package com.ic2port.fabric.v121.item;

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
import com.ic2port.fabric.v121.ModSounds1201;
import com.ic2port.fabric.v121.network.Ic2Packets1201;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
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
import net.minecraft.world.event.GameEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Drill, chainsaw, mining laser and hoe: chargeable tools with tool-specific reach. */
public final class ElectricToolItem1201 extends Item
        implements Ic2Packets1201.ModeSwitchableItem {
    private final ToolCatalog.ToolSpec spec;
    private final long capacity;

    public ElectricToolItem1201(Settings settings, ToolCatalog.ToolSpec spec) {
        super(settings.maxCount(1));
        this.spec = spec;
        this.capacity = spec.capacity();
    }

    public boolean hasToggleableMode() {
        return "iridium_drill".equals(spec.id());
    }

    public static boolean isSilkMode(ItemStack stack) {
        return com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "silkTouch");
    }

    @Override public void toggleItemMode(ServerPlayerEntity player, ItemStack stack) {
        if (!"iridium_drill".equals(spec.id())) return;
        boolean silk = !isSilkMode(stack);
        com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "silkTouch", silk);
        long stored = charge(stack);
        EnchantmentHelper.apply(stack, builder -> {
            builder.remove(e -> e.matchesKey(Enchantments.SILK_TOUCH) || e.matchesKey(Enchantments.FORTUNE));
            if (stored >= spec.energyPerUse()) {
                com.ic2port.fabric.v121.util.ItemNbt1206.enchantEntry(
                        silk ? Enchantments.SILK_TOUCH : Enchantments.FORTUNE)
                        .ifPresent(entry -> builder.set(entry, silk ? 1 : 3));
            }
        });
        if (player != null) {
            player.sendMessage(Text.translatable(
                    silk ? "message.ic2port.drill_silk" : "message.ic2port.drill_fortune"), true);
        }
    }

    @Override public boolean allowContinuingBlockBreaking(PlayerEntity player,
            ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override public boolean allowComponentsUpdateAnimation(PlayerEntity player,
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

    @Override public float getMiningSpeed(ItemStack stack, BlockState state) {
        if (charge(stack) < spec.energyPerUse()) return 1.0f;
        if (isChainsaw()) return state.isIn(BlockTags.AXE_MINEABLE) ? 10.0f : 1.0f;
        if (isHoe()) return 1.0f;
        float drillSpeed = "iridium_drill".equals(spec.id()) ? 24.0f
                : "diamond_drill".equals(spec.id()) ? 16.0f : isLaser() ? 12.0f : 8.0f;
        return (state.isIn(BlockTags.PICKAXE_MINEABLE) || state.isIn(BlockTags.SHOVEL_MINEABLE))
                ? drillSpeed : 1.0f;
    }

    public boolean isSuitableFor(BlockState state) {
        if (isHoe()) return false;
        int miningLevel = "iridium_drill".equals(spec.id()) || spec.id().startsWith("iridium_") ? 4
                : spec.id().startsWith("diamond_") ? 3 : 2;
        if (miningLevel < 3 && state.isIn(BlockTags.NEEDS_DIAMOND_TOOL)) return false;
        if (miningLevel < 2 && state.isIn(BlockTags.NEEDS_IRON_TOOL)) return false;
        if (isChainsaw()) return state.isIn(BlockTags.AXE_MINEABLE);
        return state.isIn(BlockTags.PICKAXE_MINEABLE) || state.isIn(BlockTags.SHOVEL_MINEABLE);
    }

    @Override public boolean isCorrectForDrops(ItemStack stack, BlockState state) {
        return charge(stack) >= spec.energyPerUse() && isSuitableFor(state);
    }

    //? if <1.21.5 {
    @Override public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        tickTool121(stack, world, entity);
    }
    //? } else {
    /*@Override public void inventoryTick(ItemStack stack, net.minecraft.server.world.ServerWorld world, Entity entity, EquipmentSlot slot) {
        tickTool121(stack, world, entity);
    }*/
    //? }

    private void tickTool121(ItemStack stack, World world, Entity entity) {
        if (!world.isClient && "iridium_drill".equals(spec.id())) {
            boolean hasFortune = com.ic2port.fabric.v121.util.ItemNbt1206.enchantLevel(stack, Enchantments.FORTUNE) > 0;
            boolean hasSilk = com.ic2port.fabric.v121.util.ItemNbt1206.enchantLevel(stack, Enchantments.SILK_TOUCH) > 0;
            if (charge(stack) < spec.energyPerUse()) {
                if (hasFortune || hasSilk) {
                    EnchantmentHelper.apply(stack, b ->
                            b.remove(e -> e.matchesKey(Enchantments.FORTUNE) || e.matchesKey(Enchantments.SILK_TOUCH)));
                }
            } else if (!hasFortune && !hasSilk) {
                boolean silk = isSilkMode(stack);
                com.ic2port.fabric.v121.util.ItemNbt1206.enchantEntry(
                        silk ? Enchantments.SILK_TOUCH : Enchantments.FORTUNE)
                        .ifPresent(entry -> EnchantmentHelper.apply(stack, b -> b.set(entry, silk ? 1 : 3)));
            }
        }
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        if (spec.id().contains("drill")) {
            PlayerEntity player = context.getPlayer();
            World world = context.getWorld();
            if (player != null && !player.isSneaking() && charge(context.getStack()) > 0L) {
                ItemStack torch = ItemStack.EMPTY;
                for (int i = 0; i < player.getInventory().size(); i++) {
                    ItemStack s = player.getInventory().getStack(i);
                    if (s.isOf(Items.TORCH)) { torch = s; break; }
                }
                if (!torch.isEmpty()) {
                    var hit = new BlockHitResult(
                            context.getHitPos(), context.getSide(), context.getBlockPos(), context.hitsInsideBlock());
                    var placeCtx = new ItemPlacementContext(world, player, context.getHand(), torch, hit);
                    BlockPos placePos = placeCtx.getBlockPos();
                    if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, placePos)) {
                        return ActionResult.FAIL;
                    }
                    var res = ((BlockItem) Items.TORCH).place(placeCtx);
                    if (res.isAccepted()) return res;
                }
            }
            return ActionResult.PASS;
        }
        if (!isHoe()) return super.useOnBlock(context);
        return tryUseHoe(context, spec);
    }

    public static ActionResult tryUseHoe(ItemUsageContext context, ToolCatalog.ToolSpec spec) {
        if (context == null || spec == null || !spec.id().contains("hoe")) return ActionResult.PASS;
        PlayerEntity player = context.getPlayer();
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        ItemStack stack = context.getStack();
        if (player == null || context.getSide() == Direction.DOWN
                || charge(stack) < spec.energyPerUse()
                || !world.getBlockState(pos.up()).isAir()) return ActionResult.PASS;
        BlockState state = world.getBlockState(pos);
        BlockState tilled;
        if (state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.DIRT)
                || state.isOf(Blocks.DIRT_PATH)) tilled = Blocks.FARMLAND.getDefaultState();
        else if (state.isOf(Blocks.COARSE_DIRT)) tilled = Blocks.DIRT.getDefaultState();
        else return ActionResult.PASS;
        if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
            return ActionResult.FAIL;
        }
        if (!world.isClient) {
            world.setBlockState(pos, tilled, 3);
            long stored = charge(stack);
            if (stored >= spec.energyPerUse()) setCharge(stack, stored - spec.energyPerUse());
            world.playSound(null, pos, SoundEvents.ITEM_HOE_TILL,
                    SoundCategory.BLOCKS, 1.0f, 1.0f);
            world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos,
                    GameEvent.Emitter.of(player, tilled));
        }
        return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
    }

    @Override public boolean postMine(ItemStack stack, World world, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!world.isClient && state.getHardness(world, pos) != 0.0f) {
            boolean used = consume(stack, miner);
            if ("iridium_drill".equals(spec.id()) && charge(stack) < spec.energyPerUse()) {
                if (com.ic2port.fabric.v121.util.ItemNbt1206.enchantLevel(stack, Enchantments.SILK_TOUCH) > 0
                        || com.ic2port.fabric.v121.util.ItemNbt1206.enchantLevel(stack, Enchantments.FORTUNE) > 0) {
                    EnchantmentHelper.apply(stack, b ->
                            b.remove(e -> e.matchesKey(Enchantments.SILK_TOUCH) || e.matchesKey(Enchantments.FORTUNE)));
                }
            }
            if (used && spec.id().contains("drill")) {
                world.playSound(null, pos, ModSounds1201.DRILL_USE,
                        SoundCategory.PLAYERS, 0.45f, 0.95f + world.random.nextFloat() * 0.1f);
            }
        }
        return true;
    }

    //? if <1.21.5 {
    @Override public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (isChainsaw() || isLaser()) consume(stack, attacker);
        return true;
    }
    //? } else {
    /*@Override public void postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (isChainsaw() || isLaser()) consume(stack, attacker);
    }*/
    //? }

    @Override public boolean isItemBarVisible(ItemStack stack) { return true; }

    @Override public int getItemBarStep(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / Math.max(1, capacity));
    }

    @Override public int getItemBarColor(ItemStack stack) {
        return 0x4AA3FF;
    }

    //? if <1.21.2 {
    @Override public boolean canRepair(ItemStack stack, ItemStack ingredient) {
        return false;
    }
    //? }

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
        tooltip.add(Text.translatable("tooltip.ic2port.tier", spec.tier().label()));
    }
}
