package com.ic2port.fabric.v121.crop;

import com.ic2port.fabric.v121.Ic2DamageTypes1201;
import com.ic2port.fabric.v121.ModItems1201;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;
import java.util.List;

/**
 * Drinkable IC2 coffee and barrel-brewed booze mugs with progressive stacking and empty mug return.
 */
public final class DrinkableMugItem1201 extends Item {
    public DrinkableMugItem1201(FoodComponent foodComponent) {
        super(new Item.Settings().maxCount(1).food(foodComponent));
    }

    public DrinkableMugItem1201(com.ic2port.fabric.v121.util.Food121.DrinkSpec spec) {
        super(spec.applyTo(new Item.Settings().maxCount(1)));
    }

    public DrinkableMugItem1201(com.ic2port.fabric.v121.util.Food121.DrinkSpec spec, Item.Settings settings) {
        super(spec.applyTo(settings));
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.DRINK;
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        String path = Registries.ITEM.getId(stack.getItem()).getPath();
        var prevSpeed = user.getStatusEffect(StatusEffects.SPEED);
        var prevHaste = user.getStatusEffect(StatusEffects.HASTE);
        var prevStrength = user.getStatusEffect(StatusEffects.STRENGTH);
        var prevResist = user.getStatusEffect(StatusEffects.RESISTANCE);

        ItemStack result = super.finishUsing(stack, world, user);
        if (!world.isClient) {
            if ("mug_cold_coffee".equals(path) || "mug_dark_coffee".equals(path) || "mug_coffee".equals(path)) {
                int step = "mug_cold_coffee".equals(path) ? 1 : ("mug_coffee".equals(path) ? 2 : 3);
                int baseDur = "mug_cold_coffee".equals(path) ? 200 : ("mug_coffee".equals(path) ? 600 : 1200);
                int nextSpeedAmp = (prevSpeed != null && !prevSpeed.isAmbient()) ? prevSpeed.getAmplifier() + step : (step - 1);
                int nextHasteAmp = (prevHaste != null && !prevHaste.isAmbient()) ? prevHaste.getAmplifier() + step : (step - 1);
                int nextSpeedDur = (prevSpeed != null && !prevSpeed.isAmbient()) ? Math.max(baseDur, prevSpeed.getDuration()) : baseDur;
                int nextHasteDur = (prevHaste != null && !prevHaste.isAmbient()) ? Math.max(baseDur, prevHaste.getDuration()) : baseDur;
                user.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, nextSpeedDur, Math.min(5, nextSpeedAmp)));
                user.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, nextHasteDur, Math.min(5, nextHasteAmp)));
                if (nextSpeedAmp >= 3) {
                    user.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 200, 0));
                }
                if (nextSpeedAmp >= 4) {
                    com.ic2port.fabric.v121.util.Damage121.damage(user, world, user.getDamageSources().magic(), 6.0f);
                }
            } else if ("booze_mug_black_stuff".equals(path)) {
                switch (world.random.nextInt(5)) {
                    case 0 -> { /* NAUSEA 1200t is already applied by FoodComponent. */ }
                    case 1 -> user.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 2400, 0));
                    case 2 -> user.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 2400, 0));
                    case 3 -> user.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 200, 2));
                    default -> com.ic2port.fabric.v121.util.Damage121.damage(user, world, Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.ALCOHOL,
                            user.getDamageSources().magic()), 6.0f);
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
                    user.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 400, drunkAmp - 1));
                    user.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 400, drunkAmp - 1));
                    user.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 300 + drunkAmp * 100, Math.min(2, drunkAmp - 1)));
                    if ("booze_mug_rum".equals(path)) {
                        user.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 600, Math.min(3, drunkAmp)));
                    } else if ("booze_mug_youngster".equals(path)) {
                        user.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 600, Math.min(3, drunkAmp)));
                    } else if ("booze_mug_brew".equals(path)) {
                        user.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 600, Math.min(3, drunkAmp)));
                        user.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 600, Math.min(3, drunkAmp)));
                    } else if ("booze_mug_dragon_blood".equals(path)) {
                        user.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 600, Math.min(3, drunkAmp)));
                        user.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 600, Math.min(3, drunkAmp)));
                    } else {
                        user.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 600, Math.min(3, drunkAmp)));
                    }
                    if (prevLevel >= 4) {
                        user.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 200, 1));
                    }
                }
            }
        }
        Item emptyMug = ModItems1201.byId("mug_empty");
        if (emptyMug == null) return result;
        if (user instanceof PlayerEntity player && !player.getAbilities().creativeMode) {
            if (result.isEmpty()) return new ItemStack(emptyMug);
            if (!com.ic2port.fabric.v121.util.World121.entityWorld(user).isClient) player.getInventory().offerOrDrop(new ItemStack(emptyMug));
        }
        return result;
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
        if (com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains("brewTicks")) {
            int ticks = Math.max(0, com.ic2port.fabric.v121.util.Nbt121.getInt(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "brewTicks"));
            int seconds = ticks / 20;
            tooltip.add(Text.translatable("tooltip.ic2port.brew_age", seconds, ticks / 600)
                    .formatted(Formatting.GRAY));
        }
    }
}
