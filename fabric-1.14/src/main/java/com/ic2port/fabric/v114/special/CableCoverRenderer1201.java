package com.ic2port.fabric.v114.special;

import com.ic2port.fabric.v114.util.Reg119;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Identifier;

public final class CableCoverRenderer1201 extends BlockEntityRenderer<CableAppearance1201> {
    public CableCoverRenderer1201() { }

    @Override
    public void render(CableAppearance1201 entity, double x, double y, double z, float delta, int destroyStage) {
        BlockState stateToRender = null;
        if (entity.cover != null) {
            stateToRender = entity.cover;
        } else if (entity.foamed) {
            Identifier wallId = new Identifier("ic2port:construction_foam_wall");
            if (entity.foamColor != 0xffffff) {
                DyeColor best = nearestDye(entity.foamColor);
                if (best != null) {
                    wallId = new Identifier("ic2port:construction_foam_wall_" + best.getName());
                }
            }
            Block wall = Reg119.BLOCK.get(wallId);
            if (wall == Blocks.AIR) {
                wall = Reg119.BLOCK.get(new Identifier("ic2port:construction_foam_wall"));
            }
            if (wall != Blocks.AIR) {
                stateToRender = wall.getDefaultState();
            }
        }
        if (stateToRender != null) {
            GlStateManager.pushMatrix();
            GlStateManager.translated(x, y, z);
            GlStateManager.rotatef(-90.0f, 0.0f, 1.0f, 0.0f);
            MinecraftClient.getInstance().getTextureManager().bindTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEX);
            float br = 1.0f;
            if (entity.getWorld() != null && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(entity.getWorld(), entity.getPos())) {
                br = Math.max(0.08f, entity.getWorld().getBrightness(entity.getPos()));
            }
            GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);
            MinecraftClient.getInstance().getBlockRenderManager().renderDynamic(stateToRender, br);
            GlStateManager.popMatrix();
        }
    }

    private static DyeColor nearestDye(int rgb) {
        int r = (rgb >>> 16) & 0xFF;
        int g = (rgb >>> 8) & 0xFF;
        int b = rgb & 0xFF;
        DyeColor best = null;
        int bestDist = Integer.MAX_VALUE;
        for (DyeColor dc : DyeColor.values()) {
            int c = dc.getFireworkColor();
            int dr = r - ((c >>> 16) & 0xFF);
            int dg = g - ((c >>> 8) & 0xFF);
            int db = b - (c & 0xFF);
            int dist = dr * dr + dg * dg + db * db;
            if (dist < bestDist) {
                bestDist = dist;
                best = dc;
            }
        }
        return best;
    }
}
