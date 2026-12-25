package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;

/** Edible {@code milk_wart} clearing status effects like milk while preserving radiation. */
public final class MilkWartItem1201 extends Item {
    public MilkWartItem1201(Properties settings) {
        super(settings.food(new FoodProperties.Builder().alwaysEdible().nutrition(0).saturationModifier(0.0f).build()));
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(world, user, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity user) {
        if (!world.isClientSide()) {
            clearPreservingRadiation(user);
        }
        return super.finishUsingItem(stack, world, user);
    }

    private static void clearPreservingRadiation(LivingEntity user) {
        MobEffectInstance rad = user.getEffect(RadiationStatusEffect1201.RADIATION);
        MobEffectInstance radCopy = rad != null ? new MobEffectInstance(rad) : null;
        user.removeAllEffects();
        if (radCopy != null) {
            user.addEffect(radCopy);
        }
    }
}
