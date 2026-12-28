package com.ic2port.fabric.v114.item;

import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectType;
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
        tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.terra_wart"));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        user.setCurrentHand(hand);
        return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, user.getStackInHand(hand));
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient) {
            applyCure(user);
        }
        return super.finishUsing(stack, world, user);
    }

    private static boolean isHarmfulEffect(StatusEffect eff) {
        return eff == net.minecraft.entity.effect.StatusEffects.SLOWNESS
                || eff == net.minecraft.entity.effect.StatusEffects.MINING_FATIGUE
                || eff == net.minecraft.entity.effect.StatusEffects.INSTANT_DAMAGE
                || eff == net.minecraft.entity.effect.StatusEffects.NAUSEA
                || eff == net.minecraft.entity.effect.StatusEffects.BLINDNESS
                || eff == net.minecraft.entity.effect.StatusEffects.HUNGER
                || eff == net.minecraft.entity.effect.StatusEffects.WEAKNESS
                || eff == net.minecraft.entity.effect.StatusEffects.POISON
                || eff == net.minecraft.entity.effect.StatusEffects.WITHER
                || eff == net.minecraft.entity.effect.StatusEffects.LEVITATION
                || eff == net.minecraft.entity.effect.StatusEffects.UNLUCK
                || eff == net.minecraft.entity.effect.StatusEffects.BAD_OMEN;
    }

    private static void applyCure(LivingEntity user) {
        java.util.List<StatusEffect> toRemove = new java.util.ArrayList<>();
        for (StatusEffectInstance inst : user.getStatusEffects()) {
            StatusEffect eff = inst.getEffectType();
            if (eff != RadiationStatusEffect1201.RADIATION && isHarmfulEffect(eff)) {
                toRemove.add(eff);
            }
        }
        for (StatusEffect eff : toRemove) {
            user.removeStatusEffect(eff);
        }
        net.minecraft.entity.effect.StatusEffectInstance rad = user.getStatusEffect(RadiationStatusEffect1201.RADIATION);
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
