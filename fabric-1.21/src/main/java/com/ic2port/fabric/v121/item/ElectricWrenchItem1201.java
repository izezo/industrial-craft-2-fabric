package com.ic2port.fabric.v121.item;

import com.ic2port.fabric.v121.network.Ic2Packets1201;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import java.util.List;

/** Wrench that runs on EU instead of durability, with toggleable lossless mode. */
public final class ElectricWrenchItem1201 extends WrenchItem1201 implements Ic2Packets1201.ModeSwitchableItem {
    public static final long NORMAL_COST = 100;
    public static final long LOSSLESS_COST = 500;

    private final long capacity;
    private final long energyPerUse;

    public ElectricWrenchItem1201(Settings settings, long capacity, long energyPerUse) {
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
        return com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "lossless");
    }

    public static void setLossless(ItemStack stack, boolean lossless) {
        com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "lossless", lossless);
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

    @Override public void toggleItemMode(ServerPlayerEntity player, ItemStack stack) {
        boolean next = !isLossless(stack);
        setLossless(stack, next);
        if (player != null) {
            player.sendMessage(Text.translatable("message.ic2port.wrench_mode",
                    Text.translatable(next ? "message.ic2port.wrench_lossless" : "message.ic2port.wrench_normal")), true);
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

    @Override public boolean isItemBarVisible(ItemStack stack) { return true; }

    @Override public int getItemBarStep(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / Math.max(1, capacity));
    }

    @Override public int getItemBarColor(ItemStack stack) { return 0x4AA3FF; }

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
        tooltip.add(Text.translatable("tooltip.ic2port.tier", "LV"));
        tooltip.add(Text.translatable("message.ic2port.wrench_mode",
                Text.translatable(isLossless(stack) ? "message.ic2port.wrench_lossless" : "message.ic2port.wrench_normal")));
    }
}
