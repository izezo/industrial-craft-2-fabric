package com.ic2port.fabric.v26.special;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class CableCoverRenderer1201 implements BlockEntityRenderer<CableAppearance1201, CableCoverRenderer1201.State> {
    private final BlockModelResolver blockModelResolver;

    public static final class State extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState {
        public final BlockModelRenderState modelState = new BlockModelRenderState();
        public boolean hasModel;
    }

    public CableCoverRenderer1201(BlockEntityRendererProvider.Context context) {
        this.blockModelResolver = context.blockModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CableAppearance1201 entity, State state, float tickProgress,
            net.minecraft.world.phys.Vec3 cameraPos,
            net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        BlockState stateToRender = null;
        if (entity.cover != null) {
            stateToRender = entity.cover;
        } else if (entity.foamed) {
            Identifier wallId = Identifier.parse("ic2port:construction_foam_wall");
            if (entity.foamColor != 0xffffff) {
                DyeColor best = nearestDye(entity.foamColor);
                if (best != null) {
                    wallId = Identifier.parse("ic2port:construction_foam_wall_" + best.getSerializedName());
                }
            }
            Block wall = BuiltInRegistries.BLOCK.getValue(wallId);
            if (wall == Blocks.AIR) {
                wall = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:construction_foam_wall"));
            }
            if (wall != Blocks.AIR) {
                stateToRender = wall.defaultBlockState();
            }
        }
        state.hasModel = stateToRender != null;
        if (stateToRender != null) {
            blockModelResolver.update(state.modelState, stateToRender, BlockDisplayContext.create());
        } else {
            state.modelState.clear();
        }
    }

    @Override
    public void submit(State state, PoseStack matrices,
            net.minecraft.client.renderer.SubmitNodeCollector queue,
            net.minecraft.client.renderer.state.level.CameraRenderState cameraState) {
        if (state.hasModel) {
            state.modelState.submit(matrices, queue, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        }
    }

    private static DyeColor nearestDye(int rgb) {
        int r = (rgb >>> 16) & 0xFF;
        int g = (rgb >>> 8) & 0xFF;
        int b = rgb & 0xFF;
        DyeColor best = null;
        int bestDist = Integer.MAX_VALUE;
        for (DyeColor dc : DyeColor.values()) {
            int c = com.ic2port.fabric.v26.util.World121.dyeColorRgb(dc);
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
