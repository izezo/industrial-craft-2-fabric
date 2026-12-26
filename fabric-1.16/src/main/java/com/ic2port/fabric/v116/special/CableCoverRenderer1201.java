package com.ic2port.fabric.v116.special;

import net.minecraft.client.render.*;
import net.minecraft.client.render.block.entity.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import com.ic2port.fabric.v116.util.Reg119;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Identifier;

public final class CableCoverRenderer1201 extends BlockEntityRenderer<CableAppearance1201> {
    public CableCoverRenderer1201(BlockEntityRenderDispatcher dispatcher) { super(dispatcher); }
    @Override public void render(CableAppearance1201 entity, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
        if (entity.cover != null) {
            net.minecraft.client.MinecraftClient.getInstance().getBlockRenderManager().renderBlockAsEntity(entity.cover, matrices, consumers, light, overlay);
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
                net.minecraft.client.MinecraftClient.getInstance().getBlockRenderManager().renderBlockAsEntity(wall.getDefaultState(), matrices, consumers, light, overlay);
            }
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
