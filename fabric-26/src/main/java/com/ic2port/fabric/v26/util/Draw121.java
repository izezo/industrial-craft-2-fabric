package com.ic2port.fabric.v26.util;

import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//? } else {
/*import net.minecraft.client.gui.GuiPipeline;*///? }
import net.minecraft.resources.Identifier;

/** Cross-version DrawContext helpers across MC 1.21.x. */
@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public final class Draw121 {
    private Draw121() { }

    //? if <26.3 {
    public static com.mojang.blaze3d.pipeline.RenderPipeline guiTextured() {
        return RenderPipelines.GUI_TEXTURED;
    }
    //? } else if <26.4 {
    /*public static com.mojang.renderpearl.api.pipeline.RenderPipeline guiTextured() {
        return RenderPipelines.GUI_TEXTURED;
    }*///? } else {
    /*public static GuiPipeline guiTextured() {
        return GuiPipeline.TEXTURED;
    }*///? }

    public static void tex(GuiGraphicsExtractor ctx, Identifier tex, int x, int y, int z,
            float u, float v, int width, int height, int texWidth, int texHeight) {
        /*ctx.drawTexture(RenderLayer::getGuiTextured, tex, x, y, u, v, width, height, texWidth, texHeight);*/
        ctx.blit(guiTextured(), tex, x, y, u, v, width, height, texWidth, texHeight);
    }

    public static void tex(GuiGraphicsExtractor ctx, Identifier tex, int x, int y,
            int u, int v, int width, int height) {
        /*ctx.drawTexture(RenderLayer::getGuiTextured, tex, x, y, (float) u, (float) v, width, height, 256, 256);*/
        ctx.blit(guiTextured(), tex, x, y, (float) u, (float) v, width, height, 256, 256);
    }

    public static void tex(GuiGraphicsExtractor ctx, Identifier tex, int x, int y,
            float u, float v, int width, int height, int texWidth, int texHeight) {
        /*ctx.drawTexture(RenderLayer::getGuiTextured, tex, x, y, u, v, width, height, texWidth, texHeight);*/
        ctx.blit(guiTextured(), tex, x, y, u, v, width, height, texWidth, texHeight);
    }

    public static void push(GuiGraphicsExtractor ctx) {
        ctx.pose().pushMatrix();
    }

    public static void pop(GuiGraphicsExtractor ctx) {
        ctx.pose().popMatrix();
    }

    public static void translate(GuiGraphicsExtractor ctx, float x, float y) {
        ctx.pose().translate(x, y);
    }

    public static void scale(GuiGraphicsExtractor ctx, float sx, float sy) {
        ctx.pose().scale(sx, sy);
    }

    public static boolean hasShiftDown() {
        return net.minecraft.client.Minecraft.getInstance().hasShiftDown();
    }

    public static net.minecraft.client.renderer.texture.TextureAtlasSprite waterStill() {
        return net.minecraft.client.Minecraft.getInstance()
                .getAtlasManager()
                .getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS)
                .getSprite(Identifier.fromNamespaceAndPath("minecraft", "block/water_still"));
    }

    public static final java.util.Set<String> FLOWING_FLUID_TEXTURES = java.util.Set.of(
            "biomass", "construction_foam", "coolant", "creosote",
            "distilled_water", "heavy_water", "hot_coolant", "hot_water", "milk", "uu_matter");
    public static final java.util.Set<String> STILL_ONLY_FLUID_TEXTURES = java.util.Set.of(
            "air", "biogas", "hydrogen", "oxygen", "pahoehoe_lava", "steam", "superheated_steam", "weed_ex");

    public static net.minecraft.client.renderer.texture.TextureAtlasSprite fluidSprite(net.minecraft.world.level.material.Fluid fluid) {
        var atlas = net.minecraft.client.Minecraft.getInstance()
                .getAtlasManager()
                .getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS);
        if (fluid == net.minecraft.world.level.material.Fluids.LAVA) {
            return atlas.getSprite(Identifier.fromNamespaceAndPath("minecraft", "block/lava_still"));
        }
        if (fluid == null || fluid == net.minecraft.world.level.material.Fluids.EMPTY
                || fluid == net.minecraft.world.level.material.Fluids.WATER) {
            return atlas.getSprite(Identifier.fromNamespaceAndPath("minecraft", "block/water_still"));
        }
        Identifier key = net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid);
        String path = key.getPath();
        if (path.endsWith("_flowing")) path = path.substring(0, path.length() - 8);
        if ("ic2port".equals(key.getNamespace())
                && (FLOWING_FLUID_TEXTURES.contains(path) || STILL_ONLY_FLUID_TEXTURES.contains(path))) {
            return atlas.getSprite(Identifier.fromNamespaceAndPath("ic2port", "block/fluid/" + path + "_still"));
        }
        return atlas.getSprite(Identifier.fromNamespaceAndPath("minecraft", "block/water_still"));
    }

    public static int fluidColor(net.minecraft.world.level.material.Fluid fluid) {
        if (fluid == net.minecraft.world.level.material.Fluids.LAVA) return 0xFFFFFF;
        if (fluid == null || fluid == net.minecraft.world.level.material.Fluids.EMPTY
                || fluid == net.minecraft.world.level.material.Fluids.WATER) return 0x3F76E4;
        Identifier key = net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid);
        String path = key.getPath();
        if (path.endsWith("_flowing")) path = path.substring(0, path.length() - 8);
        if ("ic2port".equals(key.getNamespace())
                && (FLOWING_FLUID_TEXTURES.contains(path) || STILL_ONLY_FLUID_TEXTURES.contains(path))) {
            return 0xFFFFFF;
        }
        if (fluid instanceof com.ic2port.fabric.v26.fluid.Ic2FluidType1201 t) return t.getColor() & 0xFFFFFF;
        return 0xFFFFFF;
    }

    public static net.minecraft.client.renderer.rendertype.RenderType entityCutoutNoCull(Identifier texture) {
        return net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(texture);
    }

    public static net.minecraft.client.renderer.rendertype.RenderType entityTranslucent(Identifier texture) {
        return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture);
    }

    public static net.minecraft.client.renderer.rendertype.RenderType entityTranslucentEmissive(Identifier texture) {
        return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentEmissive(texture);
    }
}
