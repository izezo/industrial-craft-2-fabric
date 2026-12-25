package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;

/** Edible {@code terra_wart} curing negative status effects and reducing radiation on instant right-click. */
public final class TerraWartItem1201 extends Item {
    public TerraWartItem1201(Properties settings) {
        super(settings.food(new FoodProperties.Builder().alwaysEdible().nutrition(0).saturationModifier(0.0f).build()));
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        tooltip.add(Component.translatable("tooltip.ic2port.terra_wart"));
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(world, user, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity user) {
        if (!world.isClientSide()) {
            applyCure(user);
        }
        return super.finishUsingItem(stack, world, user);
    }

    private static void applyCure(LivingEntity user) {
        java.util.List<net.minecraft.core.Holder<MobEffect>> toRemove = new java.util.ArrayList<>();
        for (MobEffectInstance inst : user.getActiveEffects()) {
            var eff = inst.getEffect();
            if (!eff.equals(RadiationStatusEffect1201.RADIATION) && eff.value().getCategory() == MobEffectCategory.HARMFUL) {
                toRemove.add(eff);
            }
        }
        for (var eff : toRemove) {
            user.removeEffect(eff);
        }
        var rad = user.getEffect(RadiationStatusEffect1201.RADIATION);
        if (rad != null) {
            int remaining = rad.getDuration() - 600;
            int amp = rad.getAmplifier();
            user.removeEffect(RadiationStatusEffect1201.RADIATION);
            if (remaining > 0) {
                user.addEffect(new MobEffectInstance(
                        RadiationStatusEffect1201.RADIATION, remaining, amp, false, true, true));
            }
        }
    }
}
