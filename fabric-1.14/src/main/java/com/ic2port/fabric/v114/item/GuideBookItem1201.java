package com.ic2port.fabric.v114.item;

import java.util.List;
import net.minecraft.client.item.TooltipContext;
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
        return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.guide_book").formatted(Formatting.GRAY));
    }
}
