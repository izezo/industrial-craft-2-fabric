package com.ic2port.fabric.v121.item;

import com.ic2port.fabric.v121.radiation.RadiationStatusEffect1201;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Edible {@code terra_wart} curing negative status effects and reducing radiation on instant right-click. */
public final class TerraWartItem1201 extends Item {
    public TerraWartItem1201(Settings settings) {
        super(settings.food(new FoodComponent.Builder().alwaysEdible().nutrition(0).saturationModifier(0.0f).build()));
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
        tooltip.add(Text.translatable("tooltip.ic2port.terra_wart"));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        return ItemUsage.consumeHeldItem(world, user, hand);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient) {
            applyCure(user);
        }
        return super.finishUsing(stack, world, user);
    }

    private static void applyCure(LivingEntity user) {
        java.util.List<net.minecraft.registry.entry.RegistryEntry<StatusEffect>> toRemove = new java.util.ArrayList<>();
        for (StatusEffectInstance inst : user.getStatusEffects()) {
            var eff = inst.getEffectType();
            if (!eff.equals(RadiationStatusEffect1201.RADIATION) && eff.value().getCategory() == StatusEffectCategory.HARMFUL) {
                toRemove.add(eff);
            }
        }
        for (var eff : toRemove) {
            user.removeStatusEffect(eff);
        }
        var rad = user.getStatusEffect(RadiationStatusEffect1201.RADIATION);
        if (rad != null) {
            int remaining = rad.getDuration() - 600;
            int amp = rad.getAmplifier();
            user.removeStatusEffect(RadiationStatusEffect1201.RADIATION);
            if (remaining > 0) {
                user.addStatusEffect(new StatusEffectInstance(
                        RadiationStatusEffect1201.RADIATION, remaining, amp, false, true, true));
            }
        }
    }
}
