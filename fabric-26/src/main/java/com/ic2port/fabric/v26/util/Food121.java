package com.ic2port.fabric.v26.util;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Cross-version food/drink builder (1.21.1 FoodComponent effects vs 1.21.2+ ConsumableComponent). */
public final class Food121 {
    private Food121() { }

    public static final class DrinkSpec {
        private final int nutrition;
        private final float saturation;
        private final List<MobEffectInstance> effects = new ArrayList<>();
        private final List<Float> probs = new ArrayList<>();

        public DrinkSpec(int nutrition, float saturation) {
            this.nutrition = nutrition;
            this.saturation = saturation;
        }

        public DrinkSpec statusEffect(MobEffectInstance inst, float prob) {
            effects.add(inst);
            probs.add(prob);
            return this;
        }

        public Item.Properties applyTo(Item.Properties settings) {
            var fb = new FoodProperties.Builder().alwaysEdible()
                    .nutrition(nutrition).saturationModifier(saturation);
            var cb = net.minecraft.world.item.component.Consumable.builder()
                    .animation(net.minecraft.world.item.ItemUseAnimation.DRINK)
                    .sound(net.minecraft.sounds.SoundEvents.GENERIC_DRINK);
            for (int i = 0; i < effects.size(); i++) {
                cb.onConsume(new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(effects.get(i), probs.get(i)));
            }
            return settings.food(fb.build(), cb.build());
        }
    }

    public static MobEffectInstance firstEffect(ItemStack stack) {
        var cc = stack.getComponents().get(DataComponents.CONSUMABLE);
        if (cc != null) {
            for (var eff : cc.onConsumeEffects()) {
                if (eff instanceof net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect ae && !ae.effects().isEmpty()) {
                    return ae.effects().get(0);
                }
            }
        }
        return null;
    }
}
