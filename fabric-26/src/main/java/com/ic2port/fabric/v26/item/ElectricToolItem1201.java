package com.ic2port.fabric.v26.item;

import com.ic2port.core.tool.ToolCatalog;
import com.ic2port.fabric.v26.ModSounds1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/** Drill, chainsaw, mining laser and hoe: chargeable tools with tool-specific reach. */
public final class ElectricToolItem1201 extends Item
        implements Ic2Packets1201.ModeSwitchableItem {
    private final ToolCatalog.ToolSpec spec;
    private final long capacity;

    public ElectricToolItem1201(Properties settings, ToolCatalog.ToolSpec spec) {
        super(settings.stacksTo(1));
        this.spec = spec;
        this.capacity = spec.capacity();
    }

    public boolean hasToggleableMode() {
        return "iridium_drill".equals(spec.id());
    }

    public static boolean isSilkMode(ItemStack stack) {
        return com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "silkTouch");
    }

    @Override public void toggleItemMode(ServerPlayer player, ItemStack stack) {
        if (!"iridium_drill".equals(spec.id())) return;
        boolean silk = !isSilkMode(stack);
        com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "silkTouch", silk);
        long stored = charge(stack);
        EnchantmentHelper.updateEnchantments(stack, builder -> {
            builder.removeIf(e -> e.is(Enchantments.SILK_TOUCH) || e.is(Enchantments.FORTUNE));
            if (stored >= spec.energyPerUse()) {
                com.ic2port.fabric.v26.util.ItemNbt1206.enchantEntry(
                        silk ? Enchantments.SILK_TOUCH : Enchantments.FORTUNE)
                        .ifPresent(entry -> builder.set(entry, silk ? 1 : 3));
            }
        });
        if (player != null) {
            player.sendOverlayMessage(Component.translatable(
                    silk ? "message.ic2port.drill_silk" : "message.ic2port.drill_fortune"));
        }
    }

    @Override public boolean allowContinuingBlockBreaking(Player player,
            ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override public boolean allowComponentsUpdateAnimation(Player player,
            InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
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

    @Override public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (charge(stack) < spec.energyPerUse()) return 1.0f;
        if (isChainsaw()) return state.is(BlockTags.MINEABLE_WITH_AXE) ? 10.0f : 1.0f;
        if (isHoe()) return 1.0f;
        float drillSpeed = "iridium_drill".equals(spec.id()) ? 24.0f
                : "diamond_drill".equals(spec.id()) ? 16.0f : isLaser() ? 12.0f : 8.0f;
        return (state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL))
                ? drillSpeed : 1.0f;
    }

    public boolean isSuitableFor(BlockState state) {
        if (isHoe()) return false;
        int miningLevel = "iridium_drill".equals(spec.id()) || spec.id().startsWith("iridium_") ? 4
                : spec.id().startsWith("diamond_") ? 3 : 2;
        if (miningLevel < 3 && state.is(BlockTags.NEEDS_DIAMOND_TOOL)) return false;
        if (miningLevel < 2 && state.is(BlockTags.NEEDS_IRON_TOOL)) return false;
        if (isChainsaw()) return state.is(BlockTags.MINEABLE_WITH_AXE);
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL);
    }

    @Override public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return charge(stack) >= spec.energyPerUse() && isSuitableFor(state);
    }

    @Override public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel world, Entity entity, EquipmentSlot slot) {
        tickTool121(stack, world, entity);
    }

    private void tickTool121(ItemStack stack, Level world, Entity entity) {
        if (!world.isClientSide() && "iridium_drill".equals(spec.id())) {
            boolean hasFortune = com.ic2port.fabric.v26.util.ItemNbt1206.enchantLevel(stack, Enchantments.FORTUNE) > 0;
            boolean hasSilk = com.ic2port.fabric.v26.util.ItemNbt1206.enchantLevel(stack, Enchantments.SILK_TOUCH) > 0;
            if (charge(stack) < spec.energyPerUse()) {
                if (hasFortune || hasSilk) {
                    EnchantmentHelper.updateEnchantments(stack, b ->
                            b.removeIf(e -> e.is(Enchantments.FORTUNE) || e.is(Enchantments.SILK_TOUCH)));
                }
            } else if (!hasFortune && !hasSilk) {
                boolean silk = isSilkMode(stack);
                com.ic2port.fabric.v26.util.ItemNbt1206.enchantEntry(
                        silk ? Enchantments.SILK_TOUCH : Enchantments.FORTUNE)
                        .ifPresent(entry -> EnchantmentHelper.updateEnchantments(stack, b -> b.set(entry, silk ? 1 : 3)));
            }
        }
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        if (spec.id().contains("drill")) {
            Player player = context.getPlayer();
            Level world = context.getLevel();
            if (player != null && !player.isShiftKeyDown() && charge(context.getItemInHand()) > 0L) {
                ItemStack torch = ItemStack.EMPTY;
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack s = player.getInventory().getItem(i);
                    if (s.is(Items.TORCH)) { torch = s; break; }
                }
                if (!torch.isEmpty()) {
                    var hit = new BlockHitResult(
                            context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
                    var placeCtx = new BlockPlaceContext(world, player, context.getHand(), torch, hit);
                    BlockPos placePos = placeCtx.getClickedPos();
                    if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, placePos)) {
                        return InteractionResult.FAIL;
                    }
                    var res = ((BlockItem) Items.TORCH).place(placeCtx);
                    if (res.consumesAction()) return res;
                }
            }
            return InteractionResult.PASS;
        }
        if (!isHoe()) return super.useOn(context);
        return tryUseHoe(context, spec);
    }

    public static InteractionResult tryUseHoe(UseOnContext context, ToolCatalog.ToolSpec spec) {
        if (context == null || spec == null || !spec.id().contains("hoe")) return InteractionResult.PASS;
        Player player = context.getPlayer();
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();
        if (player == null || context.getClickedFace() == Direction.DOWN
                || charge(stack) < spec.energyPerUse()
                || !world.getBlockState(pos.above()).isAir()) return InteractionResult.PASS;
        BlockState state = world.getBlockState(pos);
        BlockState tilled;
        if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
                || state.is(Blocks.DIRT_PATH)) tilled = Blocks.FARMLAND.defaultBlockState();
        else if (state.is(Blocks.COARSE_DIRT)) tilled = Blocks.DIRT.defaultBlockState();
        else return InteractionResult.PASS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClientSide() ? null : world.getBlockEntity(pos))) {
            return InteractionResult.FAIL;
        }
        if (!world.isClientSide()) {
            world.setBlock(pos, tilled, 3);
            long stored = charge(stack);
            if (stored >= spec.energyPerUse()) setCharge(stack, stored - spec.energyPerUse());
            //? if <26.3 {
            world.playSound(null, pos, SoundEvents.HOE_TILL,
            //? } else {
            /*world.playSound(null, pos, SoundEvents.HOE_TILL.value(),*///? }
                    SoundSource.BLOCKS, 1.0f, 1.0f);
            world.gameEvent(GameEvent.BLOCK_CHANGE, pos,
                    GameEvent.Context.of(player, tilled));
        }
        return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
    }

    @Override public boolean mineBlock(ItemStack stack, Level world, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!world.isClientSide() && state.getDestroySpeed(world, pos) != 0.0f) {
            boolean used = consume(stack, miner);
            if ("iridium_drill".equals(spec.id()) && charge(stack) < spec.energyPerUse()) {
                if (com.ic2port.fabric.v26.util.ItemNbt1206.enchantLevel(stack, Enchantments.SILK_TOUCH) > 0
                        || com.ic2port.fabric.v26.util.ItemNbt1206.enchantLevel(stack, Enchantments.FORTUNE) > 0) {
                    EnchantmentHelper.updateEnchantments(stack, b ->
                            b.removeIf(e -> e.is(Enchantments.SILK_TOUCH) || e.is(Enchantments.FORTUNE)));
                }
            }
            if (used && spec.id().contains("drill")) {
                world.playSound(null, pos, ModSounds1201.DRILL_USE,
                        SoundSource.PLAYERS, 0.45f, 0.95f + world.getRandom().nextFloat() * 0.1f);
            }
        }
        return true;
    }

    @Override public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (isChainsaw() || isLaser()) consume(stack, attacker);
    }

    @Override public boolean isBarVisible(ItemStack stack) { return true; }

    @Override public int getBarWidth(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / Math.max(1, capacity));
    }

    @Override public int getBarColor(ItemStack stack) {
        return 0x4AA3FF;
    }


    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        tooltip.add(Component.translatable("tooltip.ic2port.charge", charge(stack), capacity));
        tooltip.add(Component.translatable("tooltip.ic2port.tier", spec.tier().label()));
    }
}
