package com.ic2port.fabric.v121.mixin;

//? if >=1.21.4 {
/*import com.mojang.serialization.MapCodec;
import net.minecraft.client.render.item.property.bool.BooleanProperties;
import net.minecraft.client.render.item.property.bool.BooleanProperty;
import net.minecraft.util.Identifier;
import net.minecraft.util.dynamic.Codecs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BooleanProperties.class)
public interface BooleanPropertiesAccessor {
    @Accessor("ID_MAPPER")
    static Codecs.IdMapper<Identifier, MapCodec<? extends BooleanProperty>> getIdMapper() {
        throw new AssertionError();
    }
}
*///? } else {
public interface BooleanPropertiesAccessor { }
//? }
