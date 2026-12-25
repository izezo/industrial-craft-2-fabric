package com.ic2port.fabric.v121.special;

import net.minecraft.client.render.*;
import net.minecraft.client.render.block.entity.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Identifier;

//? if <1.21.9 {
public final class CableCoverRenderer1201 implements BlockEntityRenderer<CableAppearance1201> {
    private final BlockEntityRendererFactory.Context context;
    public CableCoverRenderer1201(BlockEntityRendererFactory.Context context) { this.context = context; }
    //? if <1.21.5 {
    @Override public void render(CableAppearance1201 entity, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
        renderCover121(entity, delta, matrices, consumers, light, overlay);
    }
    //? } else {
    /*@Override public void render(CableAppearance1201 entity, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay, net.minecraft.util.math.Vec3d cameraPos) {
        renderCover121(entity, delta, matrices, consumers, light, overlay);
    }*/
    //? }
    private void renderCover121(CableAppearance1201 entity, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
        if (entity.cover != null) {
            context.getRenderManager().renderBlockAsEntity(entity.cover, matrices, consumers, light, overlay);
        } else if (entity.foamed) {
            Identifier wallId = Identifier.of("ic2port:construction_foam_wall");
            if (entity.foamColor != 0xffffff) {
                DyeColor best = nearestDye(entity.foamColor);
                if (best != null) {
                    wallId = Identifier.of("ic2port:construction_foam_wall_" + best.asString());
                }
            }
            Block wall = Registries.BLOCK.get(wallId);
            if (wall == Blocks.AIR) {
                wall = Registries.BLOCK.get(Identifier.of("ic2port:construction_foam_wall"));
            }
            if (wall != Blocks.AIR) {
                context.getRenderManager().renderBlockAsEntity(wall.getDefaultState(), matrices, consumers, light, overlay);
            }
        }
    }
//? } else {
/*public final class CableCoverRenderer1201 implements BlockEntityRenderer<CableAppearance1201, CableCoverRenderer1201.State> {
    public static final class State extends net.minecraft.client.render.block.entity.state.BlockEntityRenderState {
        public net.minecraft.block.BlockState stateToRender;
    }

    public CableCoverRenderer1201(BlockEntityRendererFactory.Context context) { }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(CableAppearance1201 entity, State state, float tickProgress,
            net.minecraft.util.math.Vec3d cameraPos,
            net.minecraft.client.render.command.ModelCommandRenderer.CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        state.stateToRender = null;
        if (entity.cover != null) {
            state.stateToRender = entity.cover;
        } else if (entity.foamed) {
            Identifier wallId = Identifier.of("ic2port:construction_foam_wall");
            if (entity.foamColor != 0xffffff) {
                DyeColor best = nearestDye(entity.foamColor);
                if (best != null) {
                    wallId = Identifier.of("ic2port:construction_foam_wall_" + best.asString());
                }
            }
            Block wall = Registries.BLOCK.get(wallId);
            if (wall == Blocks.AIR) {
                wall = Registries.BLOCK.get(Identifier.of("ic2port:construction_foam_wall"));
            }
            if (wall != Blocks.AIR) {
                state.stateToRender = wall.getDefaultState();
            }
        }
    }

    @Override
    public void render(State state, MatrixStack matrices,
            net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            net.minecraft.client.render.state.CameraRenderState cameraState) {
        if (state.stateToRender != null) {
            queue.submitBlock(matrices, state.stateToRender, state.lightmapCoordinates, OverlayTexture.DEFAULT_UV, 0);
        }
    }*/
//? }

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
