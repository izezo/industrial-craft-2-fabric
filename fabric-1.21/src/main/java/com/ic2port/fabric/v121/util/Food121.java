package com.ic2port.fabric.v121.util;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import java.util.ArrayList;
import java.util.List;

/** Cross-version food/drink builder (1.21.1 FoodComponent effects vs 1.21.2+ ConsumableComponent). */
public final class Food121 {
    private Food121() { }

    public static final class DrinkSpec {
        private final int nutrition;
        private final float saturation;
        private final List<StatusEffectInstance> effects = new ArrayList<>();
        private final List<Float> probs = new ArrayList<>();

        public DrinkSpec(int nutrition, float saturation) {
            this.nutrition = nutrition;
            this.saturation = saturation;
        }

        public DrinkSpec statusEffect(StatusEffectInstance inst, float prob) {
            effects.add(inst);
            probs.add(prob);
            return this;
        }

        public Item.Settings applyTo(Item.Settings settings) {
            var fb = new FoodComponent.Builder().alwaysEdible()
                    .nutrition(nutrition).saturationModifier(saturation);
            //? if <1.21.2 {
            for (int i = 0; i < effects.size(); i++) {
                fb.statusEffect(effects.get(i), probs.get(i));
            }
            return settings.food(fb.build());
            //? } else {
            /*var cb = net.minecraft.component.type.ConsumableComponent.builder()
                    .useAction(net.minecraft.item.consume.UseAction.DRINK)
                    .sound(net.minecraft.sound.SoundEvents.ENTITY_GENERIC_DRINK);
            for (int i = 0; i < effects.size(); i++) {
                cb.consumeEffect(new net.minecraft.item.consume.ApplyEffectsConsumeEffect(effects.get(i), probs.get(i)));
            }
            return settings.food(fb.build(), cb.build());*/
            //? }
        }
    }

    public static StatusEffectInstance firstEffect(ItemStack stack) {
        //? if <1.21.2 {
        var fc = stack.getComponents().get(DataComponentTypes.FOOD);
        return fc != null && !fc.effects().isEmpty() ? fc.effects().get(0).effect() : null;
        //? } else {
        /*var cc = stack.getComponents().get(DataComponentTypes.CONSUMABLE);
        if (cc != null) {
            for (var eff : cc.onConsumeEffects()) {
                if (eff instanceof net.minecraft.item.consume.ApplyEffectsConsumeEffect ae && !ae.effects().isEmpty()) {
                    return ae.effects().get(0);
                }
            }
        }
        return null;*/
        //? }
    }
}
