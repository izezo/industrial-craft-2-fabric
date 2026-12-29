package com.ic2port.fabric.v26.crop;

import com.ic2port.fabric.v26.Ic2DamageTypes1201;
import com.ic2port.fabric.v26.ModItems1201;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/**
 * Drinkable IC2 coffee and barrel-brewed booze mugs with progressive stacking and empty mug return.
 */
public final class DrinkableMugItem1201 extends Item {
    public DrinkableMugItem1201(FoodProperties foodComponent) {
        super(new Item.Properties().stacksTo(1).food(foodComponent));
    }

    public DrinkableMugItem1201(com.ic2port.fabric.v26.util.Food121.DrinkSpec spec) {
        super(spec.applyTo(new Item.Properties().stacksTo(1)));
    }

    public DrinkableMugItem1201(com.ic2port.fabric.v26.util.Food121.DrinkSpec spec, Item.Properties settings) {
        super(spec.applyTo(settings));
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity user) {
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        var prevSpeed = user.getEffect(MobEffects.SPEED);
        var prevHaste = user.getEffect(MobEffects.HASTE);
        var prevStrength = user.getEffect(MobEffects.STRENGTH);
        var prevResist = user.getEffect(MobEffects.RESISTANCE);

        ItemStack result = super.finishUsingItem(stack, world, user);
        if (!world.isClientSide()) {
            if ("mug_cold_coffee".equals(path) || "mug_dark_coffee".equals(path) || "mug_coffee".equals(path)) {
                int step = "mug_cold_coffee".equals(path) ? 1 : ("mug_coffee".equals(path) ? 2 : 3);
                int baseDur = "mug_cold_coffee".equals(path) ? 200 : ("mug_coffee".equals(path) ? 600 : 1200);
                int nextSpeedAmp = (prevSpeed != null && !prevSpeed.isAmbient()) ? prevSpeed.getAmplifier() + step : (step - 1);
                int nextHasteAmp = (prevHaste != null && !prevHaste.isAmbient()) ? prevHaste.getAmplifier() + step : (step - 1);
                int nextSpeedDur = (prevSpeed != null && !prevSpeed.isAmbient()) ? Math.max(baseDur, prevSpeed.getDuration()) : baseDur;
                int nextHasteDur = (prevHaste != null && !prevHaste.isAmbient()) ? Math.max(baseDur, prevHaste.getDuration()) : baseDur;
                user.addEffect(new MobEffectInstance(MobEffects.SPEED, nextSpeedDur, Math.min(5, nextSpeedAmp)));
                user.addEffect(new MobEffectInstance(MobEffects.HASTE, nextHasteDur, Math.min(5, nextHasteAmp)));
                if (nextSpeedAmp >= 3) {
                    user.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0));
                }
                if (nextSpeedAmp >= 4) {
                    com.ic2port.fabric.v26.util.Damage121.damage(user, world, user.damageSources().magic(), 6.0f);
                }
            } else if ("booze_mug_black_stuff".equals(path)) {
                switch (world.getRandom().nextInt(5)) {
                    case 0 -> { /* NAUSEA 1200t is already applied by FoodComponent. */ }
                    case 1 -> user.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 2400, 0));
                    case 2 -> user.addEffect(new MobEffectInstance(MobEffects.POISON, 2400, 0));
                    case 3 -> user.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 2));
                    default -> com.ic2port.fabric.v26.util.Damage121.damage(user, world, Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.ALCOHOL,
                            user.damageSources().magic()), 6.0f);
                }
            } else if (path.startsWith("booze_mug_")) {
                int prevLevel = Math.max(
                        (prevStrength != null && !prevStrength.isAmbient()) ? prevStrength.getAmplifier() + 1 : 0,
                        (prevResist != null && !prevResist.isAmbient()) ? prevResist.getAmplifier() + 1 : 0);
                if ("booze_mug_youngster".equals(path) && prevSpeed != null
                        && !prevSpeed.isAmbient() && prevHaste == null) {
                    prevLevel = Math.max(prevLevel, prevSpeed.getAmplifier() + 1);
                }
                if (prevLevel >= 1) {
                    int drunkAmp = Math.min(3, prevLevel);
                    user.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 400, drunkAmp - 1));
                    user.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 400, drunkAmp - 1));
                    user.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 300 + drunkAmp * 100, Math.min(2, drunkAmp - 1)));
                    if ("booze_mug_rum".equals(path)) {
                        user.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, Math.min(3, drunkAmp)));
                    } else if ("booze_mug_youngster".equals(path)) {
                        user.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, Math.min(3, drunkAmp)));
                    } else if ("booze_mug_brew".equals(path)) {
                        user.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600, Math.min(3, drunkAmp)));
                        user.addEffect(new MobEffectInstance(MobEffects.HASTE, 600, Math.min(3, drunkAmp)));
                    } else if ("booze_mug_dragon_blood".equals(path)) {
                        user.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600, Math.min(3, drunkAmp)));
                        user.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, Math.min(3, drunkAmp)));
                    } else {
                        user.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600, Math.min(3, drunkAmp)));
                    }
                    if (prevLevel >= 4) {
                        user.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
                    }
                }
            }
        }
        Item emptyMug = ModItems1201.byId("mug_empty");
        if (emptyMug == null) return result;
        if (user instanceof Player player && !player.getAbilities().instabuild) {
            if (result.isEmpty()) return new ItemStack(emptyMug);
            if (!com.ic2port.fabric.v26.util.World121.entityWorld(user).isClientSide()) com.ic2port.fabric.v26.util.World121.giveBack(player, new ItemStack(emptyMug));
        }
        return result;
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        if (com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("brewTicks")) {
            int ticks = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "brewTicks"));
            int seconds = ticks / 20;
            tooltip.add(Component.translatable("tooltip.ic2port.brew_age", seconds, ticks / 600)
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
