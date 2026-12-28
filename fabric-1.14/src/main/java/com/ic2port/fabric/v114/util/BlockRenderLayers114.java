package com.ic2port.fabric.v114.util;

import net.minecraft.block.Block;
import net.minecraft.client.render.RenderLayer;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Lightweight holder for 1.14.4 custom block render layers.
 * Kept separate from ModBlocks1201 because Block.getRenderLayer() is called during
 * Minecraft Bootstrap.initialize(), which must not prematurely class-load ModBlocks1201.
 */
public final class BlockRenderLayers114 {
    public static final Map<Block, RenderLayer> CUSTOM_RENDER_LAYERS = new IdentityHashMap<Block, RenderLayer>();

    private BlockRenderLayers114() { }
}
