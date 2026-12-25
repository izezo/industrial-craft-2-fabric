package com.ic2port.fabric.v26.client;

import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Renders 3D Personal Safe animated hinged vault door & handle using authentic personal_chest_front.png. */
public final class PersonalSafeRenderer1201 implements BlockEntityRenderer<SpecialMachineBlockEntity1201, PersonalSafeRenderer1201.State> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "textures/block/ic2/personal/personal_chest_front.png");
    private static final Identifier BACK_TEXTURE =
            Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "textures/block/ic2/personal/personal_chest_leftrightback.png");

    public static final class State extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState {
        public boolean isSafe;
        public boolean open;
        public Direction facing = Direction.NORTH;
        public int renderLight;
    }

    public PersonalSafeRenderer1201(BlockEntityRendererProvider.Context context) { }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SpecialMachineBlockEntity1201 entity, State state, float tickProgress,
            net.minecraft.world.phys.Vec3 cameraPos,
            net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        state.isSafe = entity.isSafe();
        state.open = entity.isOpen();
        BlockState bs = entity.getBlockState();
        state.facing = bs.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? bs.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
        state.renderLight = entity.getLevel() == null
                ? state.lightCoords
                //? if <26.2 {
                : combineLight(state.lightCoords, LevelRenderer.getLightCoords(entity.getLevel(), entity.getBlockPos().relative(state.facing)));
                //? } else {
                /*: combineLight(state.lightCoords, LightCoordsUtil.getLightCoords(entity.getLevel(), entity.getBlockPos().relative(state.facing)));*///? }
    }

    @Override
    public void submit(State state, PoseStack matrices,
            net.minecraft.client.renderer.SubmitNodeCollector queue,
            net.minecraft.client.renderer.state.level.CameraRenderState cameraState) {
        if (!state.isSafe) return;
        int rl = state.renderLight;
        matrices.pushPose();
        matrices.translate(0.5, 0.5, 0.5);
        switch (state.facing) {
            case SOUTH -> com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.YP.rotationDegrees(180.0f));
            case WEST -> com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.YP.rotationDegrees(90.0f));
            case EAST -> com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.YP.rotationDegrees(-90.0f));
            default -> { }
        }
        matrices.translate(-0.375f, 0.0f, -0.4375f);
        if (state.open) {
            com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.YP.rotationDegrees(75.0f));
        }
        queue.submitCustomGeometry(matrices, com.ic2port.fabric.v26.util.Draw121.entityCutoutNoCull(TEXTURE), (norm, frontVc) -> {
            Matrix4f mat = norm.pose();
            quad(frontVc, mat, norm,
                    0.0f, -0.4375f, 0.0f, 0.0f, 0.4375f, 0.0f, 0.75f, 0.4375f, 0.0f, 0.75f, -0.4375f, 0.0f,
                    0, 0, -1, 0.875f, 0.0625f, 0.125f, 0.9375f, rl, OverlayTexture.NO_OVERLAY);
            drawBox(frontVc, mat, norm, 0.58f, -0.09f, -0.03125f, 0.65f, 0.09f, 0.0f,
                    0.75f, 0.375f, 0.875f, 0.625f, rl, OverlayTexture.NO_OVERLAY);
        });
        queue.submitCustomGeometry(matrices, com.ic2port.fabric.v26.util.Draw121.entityCutoutNoCull(BACK_TEXTURE), (norm, backVc) -> {
            Matrix4f mat = norm.pose();
            float x0 = 0.001f, y0 = -0.4365f, z0 = 0.0f, x1 = 0.749f, y1 = 0.4365f, z1 = 0.0625f;
            quad(backVc, mat, norm, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, 0, 0, 1, 0.125f, 0.0625f, 0.875f, 0.9375f, rl, OverlayTexture.NO_OVERLAY);
            quad(backVc, mat, norm, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, -1, 0, 0, 0.0625f, 0.0625f, 0.125f, 0.9375f, rl, OverlayTexture.NO_OVERLAY);
            quad(backVc, mat, norm, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0, 0.875f, 0.0625f, 0.9375f, 0.9375f, rl, OverlayTexture.NO_OVERLAY);
            quad(backVc, mat, norm, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, 0.125f, 0.0f, 0.875f, 0.0625f, rl, OverlayTexture.NO_OVERLAY);
            quad(backVc, mat, norm, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, 0.125f, 0.9375f, 0.875f, 1.0f, rl, OverlayTexture.NO_OVERLAY);
        });
        matrices.popPose();
    }

    private static int combineLight(int a, int b) {
        int block = Math.max(LightCoordsUtil.block(a),
                LightCoordsUtil.block(b));
        int sky = Math.max(LightCoordsUtil.sky(a),
                LightCoordsUtil.sky(b));
        return LightCoordsUtil.pack(block, sky);
    }

    private static void drawBox(VertexConsumer vc, Matrix4f mat, PoseStack.Pose norm,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float u0, float v0, float u1, float v1, int light, int overlay) {
        // Front (-Z): flip U horizontally to avoid mirroring on front face
        quad(vc, mat, norm, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, 0, 0, -1, u1, v0, u0, v1, light, overlay);
        // Back (+Z)
        quad(vc, mat, norm, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, 0, 0, 1, u0, v0, u1, v1, light, overlay);
        // Left (-X)
        quad(vc, mat, norm, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, -1, 0, 0, u0, v0, u1, v1, light, overlay);
        // Right (+X)
        quad(vc, mat, norm, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0, u0, v0, u1, v1, light, overlay);
        // Top (+Y)
        quad(vc, mat, norm, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, u0, v0, u1, v1, light, overlay);
        // Bottom (-Y)
        quad(vc, mat, norm, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, u0, v0, u1, v1, light, overlay);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose norm,
            float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4,
            float nx, float ny, float nz,
            float u0, float v0, float u1, float v1, int light, int overlay) {
        vc.addVertex(mat, x1, y1, z1).setColor(1f, 1f, 1f, 1f).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(norm, nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(1f, 1f, 1f, 1f).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(norm, nx, ny, nz);
        vc.addVertex(mat, x3, y3, z3).setColor(1f, 1f, 1f, 1f).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(norm, nx, ny, nz);
        vc.addVertex(mat, x4, y4, z4).setColor(1f, 1f, 1f, 1f).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(norm, nx, ny, nz);
    }
}
