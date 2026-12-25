package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.network.Ic2Packets1201;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Wrench that runs on EU instead of durability, with toggleable lossless mode. */
public final class ElectricWrenchItem1201 extends WrenchItem1201 implements Ic2Packets1201.ModeSwitchableItem {
    public static final long NORMAL_COST = 100;
    public static final long LOSSLESS_COST = 500;

    private final long capacity;
    private final long energyPerUse;

    public ElectricWrenchItem1201(Properties settings, long capacity, long energyPerUse) {
        super(settings);
        this.capacity = capacity;
        this.energyPerUse = energyPerUse;
    }

    public long capacity() { return capacity; }

    public static long charge(ItemStack stack) {
        return ChargeableItem1201.charge(stack);
    }

    public static void setCharge(ItemStack stack, long amount) {
        ChargeableItem1201.setCharge(stack, amount);
    }

    public static boolean isLossless(ItemStack stack) {
        return com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "lossless");
    }

    public static void setLossless(ItemStack stack, boolean lossless) {
        com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "lossless", lossless);
    }

    public static void consumeUse(ItemStack stack) {
        consumeUse(stack, isLossless(stack));
    }

    public static long costFor(ItemStack stack, boolean lossless) {
        if (lossless) return LOSSLESS_COST;
        return stack.getItem() instanceof ElectricWrenchItem1201 ew && ew.energyPerUse > 0
                ? ew.energyPerUse : NORMAL_COST;
    }

    public static void consumeUse(ItemStack stack, boolean lossless) {
        long cost = costFor(stack, lossless);
        long stored = charge(stack);
        if (stored >= cost) setCharge(stack, stored - cost);
    }

    public static boolean hasCharge(ItemStack stack) {
        return hasCharge(stack, isLossless(stack));
    }

    public static boolean hasCharge(ItemStack stack, boolean lossless) {
        return charge(stack) >= costFor(stack, lossless);
    }

    @Override public void toggleItemMode(ServerPlayer player, ItemStack stack) {
        boolean next = !isLossless(stack);
        setLossless(stack, next);
        if (player != null) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.wrench_mode",
                    Component.translatable(next ? "message.ic2port.wrench_lossless" : "message.ic2port.wrench_normal")));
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

    @Override public boolean isBarVisible(ItemStack stack) { return true; }

    @Override public int getBarWidth(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / Math.max(1, capacity));
    }

    @Override public int getBarColor(ItemStack stack) { return 0x4AA3FF; }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        tooltip.add(Component.translatable("tooltip.ic2port.charge", charge(stack), capacity));
        tooltip.add(Component.translatable("tooltip.ic2port.tier", "LV"));
        tooltip.add(Component.translatable("message.ic2port.wrench_mode",
                Component.translatable(isLossless(stack) ? "message.ic2port.wrench_lossless" : "message.ic2port.wrench_normal")));
    }
}
