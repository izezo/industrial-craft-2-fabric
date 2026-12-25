package com.ic2port.fabric.v121.item;

import java.util.List;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** Interactive IC2 Engineer's Manual opened client-side via hook set during client init. */
public final class GuideBookItem1201 extends Item {
    public static Runnable clientOpener;

    public GuideBookItem1201(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient) {
            user.playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.5f, 1.0f);
            if (clientOpener != null) {
                clientOpener.run();
            }
        }
        return TypedActionResult.success(stack, world.isClient);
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
        tooltip.add(Text.translatable("tooltip.ic2port.guide_book").formatted(Formatting.GRAY));
    }
}
