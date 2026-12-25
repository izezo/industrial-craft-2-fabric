package com.ic2port.fabric.v121.client;

import com.ic2port.fabric.v121.Ic2PortFabric1201;
import com.ic2port.fabric.v121.fluid.Ic2FluidType1201;
import com.ic2port.fabric.v121.item.ChargeableItem1201;
import com.ic2port.fabric.v121.item.FluidCellItem1201;
import com.ic2port.fabric.v121.item.NanoSaberItem1201;
import com.ic2port.fabric.v121.mixin.BooleanPropertiesAccessor;
import com.ic2port.fabric.v121.mixin.NumericPropertiesAccessor;
import com.ic2port.fabric.v121.mixin.TintSourceTypesAccessor;
import com.ic2port.fabric.v121.util.ItemNbt1206;
import com.ic2port.fabric.v121.util.Nbt121;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

public final class Ic2ItemProperties121 {
    private static boolean registered;

    private Ic2ItemProperties121() { }

    //? if >=1.21.4 {
    /*public static void register() {
        if (registered) return;
        registered = true;
        var num = NumericPropertiesAccessor.getIdMapper();
        num.put(id("charge"), ChargeProperty.CODEC);

        var bool = BooleanPropertiesAccessor.getIdMapper();
        bool.put(id("active"), ActiveProperty.CODEC);
        bool.put(id("encoded"), EncodedProperty.CODEC);
        bool.put(id("filled"), FilledProperty.CODEC);

        var tint = TintSourceTypesAccessor.getIdMapper();
        tint.put(id("fluid_cell"), FluidCellTintSource.CODEC);
    }

    private static Identifier id(String path) {
        return Identifier.of(Ic2PortFabric1201.MOD_ID, path);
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

    public record FluidCellTintSource() implements net.minecraft.client.render.item.tint.TintSource {
        public static final MapCodec<FluidCellTintSource> CODEC = MapCodec.unit(new FluidCellTintSource());

        @Override
        public int getTint(ItemStack stack, @Nullable ClientWorld world, @Nullable LivingEntity user) {
            return evalFluidCellTint(stack);
        }

        @Override
        public MapCodec<FluidCellTintSource> getCodec() {
            return CODEC;
        }
    }*/
    //? } else {
    public static void register() { }
    //? }

    //? if >=1.21.4 && <1.21.10 {
    /*public record ChargeProperty() implements net.minecraft.client.render.item.property.numeric.NumericProperty {
        public static final MapCodec<ChargeProperty> CODEC = MapCodec.unit(new ChargeProperty());

        @Override
        public float getValue(ItemStack stack, @Nullable ClientWorld world, @Nullable LivingEntity holder, int seed) {
            return evalCharge(stack);
        }

        @Override
        public MapCodec<ChargeProperty> getCodec() {
            return CODEC;
        }
    }*/
    //? }

    //? if >=1.21.10 {
    /*public record ChargeProperty() implements net.minecraft.client.render.item.property.numeric.NumericProperty {
        public static final MapCodec<ChargeProperty> CODEC = MapCodec.unit(new ChargeProperty());

        @Override
        public float getValue(ItemStack stack, @Nullable ClientWorld world, @Nullable net.minecraft.util.HeldItemContext context, int seed) {
            return evalCharge(stack);
        }

        @Override
        public MapCodec<ChargeProperty> getCodec() {
            return CODEC;
        }
    }*/
    //? }

    //? if >=1.21.4 && <1.21.5 {
    /*public record ActiveProperty() implements net.minecraft.client.render.item.property.bool.BooleanProperty {
        public static final MapCodec<ActiveProperty> CODEC = MapCodec.unit(new ActiveProperty());

        @Override
        public boolean getValue(ItemStack stack, @Nullable ClientWorld world, @Nullable LivingEntity user, int seed,
                net.minecraft.item.ModelTransformationMode modelTransformationMode) {
            return evalActive(stack);
        }

        @Override
        public MapCodec<ActiveProperty> getCodec() {
            return CODEC;
        }
    }

    public record EncodedProperty() implements net.minecraft.client.render.item.property.bool.BooleanProperty {
        public static final MapCodec<EncodedProperty> CODEC = MapCodec.unit(new EncodedProperty());

        @Override
        public boolean getValue(ItemStack stack, @Nullable ClientWorld world, @Nullable LivingEntity user, int seed,
                net.minecraft.item.ModelTransformationMode modelTransformationMode) {
            return evalEncoded(stack);
        }

        @Override
        public MapCodec<EncodedProperty> getCodec() {
            return CODEC;
        }
    }

    public record FilledProperty() implements net.minecraft.client.render.item.property.bool.BooleanProperty {
        public static final MapCodec<FilledProperty> CODEC = MapCodec.unit(new FilledProperty());

        @Override
        public boolean getValue(ItemStack stack, @Nullable ClientWorld world, @Nullable LivingEntity user, int seed,
                net.minecraft.item.ModelTransformationMode modelTransformationMode) {
            return evalFilled(stack);
        }

        @Override
        public MapCodec<FilledProperty> getCodec() {
            return CODEC;
        }
    }*/
    //? }

    //? if >=1.21.5 {
    /*public record ActiveProperty() implements net.minecraft.client.render.item.property.bool.BooleanProperty {
        public static final MapCodec<ActiveProperty> CODEC = MapCodec.unit(new ActiveProperty());

        @Override
        public boolean test(ItemStack stack, @Nullable ClientWorld world, @Nullable LivingEntity entity, int seed,
                net.minecraft.item.ItemDisplayContext displayContext) {
            return evalActive(stack);
        }

        @Override
        public MapCodec<ActiveProperty> getCodec() {
            return CODEC;
        }
    }

    public record EncodedProperty() implements net.minecraft.client.render.item.property.bool.BooleanProperty {
        public static final MapCodec<EncodedProperty> CODEC = MapCodec.unit(new EncodedProperty());

        @Override
        public boolean test(ItemStack stack, @Nullable ClientWorld world, @Nullable LivingEntity entity, int seed,
                net.minecraft.item.ItemDisplayContext displayContext) {
            return evalEncoded(stack);
        }

        @Override
        public MapCodec<EncodedProperty> getCodec() {
            return CODEC;
        }
    }

    public record FilledProperty() implements net.minecraft.client.render.item.property.bool.BooleanProperty {
        public static final MapCodec<FilledProperty> CODEC = MapCodec.unit(new FilledProperty());

        @Override
        public boolean test(ItemStack stack, @Nullable ClientWorld world, @Nullable LivingEntity entity, int seed,
                net.minecraft.item.ItemDisplayContext displayContext) {
            return evalFilled(stack);
        }

        @Override
        public MapCodec<FilledProperty> getCodec() {
            return CODEC;
        }
    }*/
    //? }
}
