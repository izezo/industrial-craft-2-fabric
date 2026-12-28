package com.ic2port.fabric.v114.item;

import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Edible {@code milk_wart} clearing status effects like milk while preserving radiation. */
public final class MilkWartItem1201 extends Item {
    public MilkWartItem1201(Settings settings) {
        super(settings.food(new FoodComponent.Builder().alwaysEdible().hunger(0).saturationModifier(0.0f).build()));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        user.setCurrentHand(hand);
        return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, user.getStackInHand(hand));
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient) {
            clearPreservingRadiation(user);
        }
        return super.finishUsing(stack, world, user);
    }

    private static void clearPreservingRadiation(LivingEntity user) {
        StatusEffectInstance rad = user.getStatusEffect(RadiationStatusEffect1201.RADIATION);
        StatusEffectInstance radCopy = rad != null ? new StatusEffectInstance(rad) : null;
        user.clearStatusEffects();
        if (radCopy != null) {
            user.addStatusEffect(radCopy);
        }
    }
}
