package com.ic2port.fabric.v1201.item;

import com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Edible {@code terra_wart} curing negative status effects and reducing radiation on instant right-click. */
public final class TerraWartItem1201 extends Item {
    public TerraWartItem1201(Settings settings) {
        super(settings.food(new FoodComponent.Builder().alwaysEdible().hunger(0).saturationModifier(0.0f).build()));
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("tooltip.ic2port.terra_wart"));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient) {
            applyCure(user);
            if (!user.getAbilities().creativeMode) {
                stack.decrement(1);
            }
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient) {
            applyCure(user);
        }
        return super.finishUsing(stack, world, user);
    }

    private static void applyCure(LivingEntity user) {
        user.removeStatusEffect(StatusEffects.NAUSEA);
        user.removeStatusEffect(StatusEffects.MINING_FATIGUE);
        user.removeStatusEffect(StatusEffects.HUNGER);
        user.removeStatusEffect(StatusEffects.SLOWNESS);
        user.removeStatusEffect(StatusEffects.WEAKNESS);
        user.removeStatusEffect(StatusEffects.BLINDNESS);
        user.removeStatusEffect(StatusEffects.POISON);
        user.removeStatusEffect(StatusEffects.WITHER);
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
