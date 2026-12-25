package com.ic2port.fabric.v26.client;

import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.fluid.Ic2FluidType1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.item.NanoSaberItem1201;
import com.ic2port.fabric.v26.util.ItemNbt1206;
import com.ic2port.fabric.v26.util.Nbt121;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

public final class Ic2ItemProperties26 {
    private static boolean registered;

    private Ic2ItemProperties26() { }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void register() {
        if (registered) return;
        registered = true;
        //? if <26.4 {
        var num = com.ic2port.fabric.v26.mixin.RangeSelectItemModelPropertiesAccessor.getIdMapper();
        num.put(id("charge"), ChargeProperty.CODEC);

        var bool = com.ic2port.fabric.v26.mixin.ConditionalItemModelPropertiesAccessor.getIdMapper();
        bool.put(id("active"), ActiveProperty.CODEC);
        bool.put(id("encoded"), EncodedProperty.CODEC);
        bool.put(id("filled"), FilledProperty.CODEC);

        var tint = com.ic2port.fabric.v26.mixin.ItemTintSourcesAccessor.getIdMapper();
        tint.put(id("fluid_cell"), FluidCellTintSource.CODEC);
        //? } else {
        /*net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry) net.minecraft.client.core.registries.BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE,
                id("charge"), ChargeProperty.CODEC);
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry) net.minecraft.client.core.registries.BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE,
                id("active"), ActiveProperty.CODEC);
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry) net.minecraft.client.core.registries.BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE,
                id("encoded"), EncodedProperty.CODEC);
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry) net.minecraft.client.core.registries.BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE,
                id("filled"), FilledProperty.CODEC);
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry) net.minecraft.client.core.registries.BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE,
                id("fluid_cell"), FluidCellTintSource.CODEC);*///? }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, path);
    }

    public static float evalCharge(ItemStack stack) {
        long cap = ChargeableItem1201.capacityOf(stack);
        if (cap <= 0L) return 0.0f;
        return (float) Math.min(1.0, Math.max(0.0, (double) ChargeableItem1201.charge(stack) / (double) cap));
    }

    public static boolean evalActive(ItemStack stack) {
        return NanoSaberItem1201.isActive(stack);
    }

    public static boolean evalEncoded(ItemStack stack) {
        return ItemNbt1206.hasNbt(stack) && !Nbt121.getString(ItemNbt1206.get(stack), "scanned").isEmpty();
    }

    public static boolean evalFilled(ItemStack stack) {
        return !FluidCellItem1201.fluid(stack).isBlank() && FluidCellItem1201.amountMb(stack) > 0;
    }

    public static int evalFluidCellTint(ItemStack stack) {
        var fv = FluidCellItem1201.fluid(stack);
        if (fv.isBlank()) return 0xFFFFFFFF;
        if (fv.isOf(Fluids.WATER)) return 0xFF3F76E4;
        if (fv.isOf(Fluids.LAVA)) return 0xFFE86A17;
        if (fv.getFluid() instanceof Ic2FluidType1201 type) {
            return 0xFF000000 | (type.getColor() & 0xFFFFFF);
        }
        return 0xFFFFFFFF;
    }

    public record ChargeProperty() implements RangeSelectItemModelProperty {
        public static final MapCodec<ChargeProperty> CODEC = MapCodec.unit(new ChargeProperty());

        @Override
        public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            return evalCharge(stack);
        }

        @Override
        public MapCodec<ChargeProperty> type() {
            return CODEC;
        }
    }

    public record ActiveProperty() implements ConditionalItemModelProperty {
        public static final MapCodec<ActiveProperty> CODEC = MapCodec.unit(new ActiveProperty());

        @Override
        public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed,
                ItemDisplayContext displayContext) {
            return evalActive(stack);
        }

        @Override
        public MapCodec<ActiveProperty> type() {
            return CODEC;
        }
    }

    public record EncodedProperty() implements ConditionalItemModelProperty {
        public static final MapCodec<EncodedProperty> CODEC = MapCodec.unit(new EncodedProperty());

        @Override
        public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed,
                ItemDisplayContext displayContext) {
            return evalEncoded(stack);
        }

        @Override
        public MapCodec<EncodedProperty> type() {
            return CODEC;
        }
    }

    public record FilledProperty() implements ConditionalItemModelProperty {
        public static final MapCodec<FilledProperty> CODEC = MapCodec.unit(new FilledProperty());

        @Override
        public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed,
                ItemDisplayContext displayContext) {
            return evalFilled(stack);
        }

        @Override
        public MapCodec<FilledProperty> type() {
            return CODEC;
        }
    }

    public record FluidCellTintSource() implements ItemTintSource {
        public static final MapCodec<FluidCellTintSource> CODEC = MapCodec.unit(new FluidCellTintSource());

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity) {
            return evalFluidCellTint(stack);
        }

        @Override
        public MapCodec<FluidCellTintSource> type() {
            return CODEC;
        }
    }
}
