package com.ic2port.fabric.v115.item;

import com.ic2port.fabric.v115.network.Ic2Packets1201;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.client.item.TooltipContext;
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
        return stack.getTag() != null && stack.getTag().getBoolean("lossless");
    }

    public static void setLossless(ItemStack stack, boolean lossless) {
        stack.getOrCreateTag().putBoolean("lossless", lossless);
    }

    public static void consumeUse(ItemStack stack) {
        consumeUse(stack, isLossless(stack));
    }

    public static long costFor(ItemStack stack, boolean lossless) {
        if (lossless) return LOSSLESS_COST;
        return (stack.getItem() instanceof ElectricWrenchItem1201 && ((ElectricWrenchItem1201) stack.getItem()).energyPerUse > 0)
                ? ((ElectricWrenchItem1201) stack.getItem()).energyPerUse : NORMAL_COST;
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
            player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.wrench_mode",
                    com.ic2port.fabric.v115.util.Text119.translatable(next ? "message.ic2port.wrench_lossless" : "message.ic2port.wrench_normal")), true);
        }
    }

    public boolean allowContinuingBlockBreaking(PlayerEntity player,
            ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    public boolean allowNbtUpdateAnimation(PlayerEntity player,
            Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    public boolean isItemBarVisible(ItemStack stack) { return true; }

    public int getItemBarStep(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / Math.max(1, capacity));
    }

    public int getItemBarColor(ItemStack stack) { return 0x4AA3FF; }

    @Override public void appendTooltip(ItemStack stack, @org.jetbrains.annotations.Nullable World world,
            List<Text> tooltip, TooltipContext context) {
        tooltip.add(com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.charge", charge(stack), capacity));
        tooltip.add(com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.tier", "LV"));
        tooltip.add(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.wrench_mode",
                com.ic2port.fabric.v115.util.Text119.translatable(isLossless(stack) ? "message.ic2port.wrench_lossless" : "message.ic2port.wrench_normal")));
    }
}
