package com.ic2port.fabric.v114.special;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.texture.SpriteAtlasTexture;

/** Renders Obscurator-applied texture cover over Construction Foam Walls (MC 1.14.4). */
public final class CfWallRenderer1201 extends BlockEntityRenderer<CfWallBlockEntity1201> {
    public CfWallRenderer1201() { }

    @Override
    public void render(CfWallBlockEntity1201 entity, double x, double y, double z, float delta, int destroyStage) {
        if (entity.cover != null) {
            GlStateManager.pushMatrix();
            GlStateManager.translated(x + 0.5, y + 0.5, z + 0.5);
            GlStateManager.scalef(1.002f, 1.002f, 1.002f);
            GlStateManager.translatef(-0.5f, -0.5f, -0.5f);
            GlStateManager.rotatef(-90.0f, 0.0f, 1.0f, 0.0f);
            MinecraftClient.getInstance().getTextureManager().bindTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEX);
            GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);
            float brightness = 1.0f;
            if (entity.getWorld() != null && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(entity.getWorld(), entity.getPos())) {
                brightness = 0.0f;
                for (net.minecraft.util.math.Direction dir : net.minecraft.util.math.Direction.values()) {
                    net.minecraft.util.math.BlockPos adj = entity.getPos().offset(dir);
                    if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(entity.getWorld(), adj)) {
                        brightness = Math.max(brightness, entity.getWorld().getBrightness(adj));
                    }
                }
            }
            MinecraftClient.getInstance().getBlockRenderManager().renderDynamic(entity.cover, brightness);
            GlStateManager.popMatrix();
        }
    }
}
