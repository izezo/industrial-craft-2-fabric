package com.ic2port.fabric.v26.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Interactive IC2 Engineer's Manual opened client-side via hook set during client init. */
public final class GuideBookItem1201 extends Item {
    public static Runnable clientOpener;

    public GuideBookItem1201(Properties settings) {
        super(settings);
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) {
            user.playSound(SoundEvents.BOOK_PAGE_TURN, 0.5f, 1.0f);
            if (clientOpener != null) {
                clientOpener.run();
            }
        }
        return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        tooltip.add(Component.translatable("tooltip.ic2port.guide_book").withStyle(ChatFormatting.GRAY));
    }
}
