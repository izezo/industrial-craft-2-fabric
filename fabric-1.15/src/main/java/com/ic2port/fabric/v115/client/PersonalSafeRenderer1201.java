package com.ic2port.fabric.v115.client;

import com.ic2port.fabric.v115.Ic2PortFabric1201;
import com.ic2port.fabric.v115.special.SpecialMachineBlockEntity1201;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
/*ra*/import net.minecraft.client.util.math.Vector3f;
import net.minecraft.client.util.math.Matrix3f;
import net.minecraft.client.util.math.Matrix4f;

/** Renders 3D Personal Safe animated hinged vault door & handle using authentic personal_chest_front.png. */
public final class PersonalSafeRenderer1201 extends BlockEntityRenderer<SpecialMachineBlockEntity1201> {
    private static final Identifier TEXTURE =
            new Identifier(Ic2PortFabric1201.MOD_ID, "textures/block/ic2/personal/personal_chest_front.png");
    private static final Identifier BACK_TEXTURE =
            new Identifier(Ic2PortFabric1201.MOD_ID, "textures/block/ic2/personal/personal_chest_leftrightback.png");

    public PersonalSafeRenderer1201(BlockEntityRenderDispatcher dispatcher) { super(dispatcher); }

    @Override
    public void render(SpecialMachineBlockEntity1201 entity, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider consumers, int light, int overlay) {
        if (!entity.isSafe()) return;
        BlockState state = entity.hasWorld() ? entity.getCachedState() : null;
        Direction facing = state != null && state.contains(Properties.HORIZONTAL_FACING)
                ? state.get(Properties.HORIZONTAL_FACING) : Direction.NORTH;
        int renderLight = entity.getWorld() == null
                ? light
                : combineLight(light, WorldRenderer.getLightmapCoordinates(entity.getWorld(), entity.getPos().offset(facing)));

        matrices.push();
        matrices.translate(0.5, 0.5, 0.5);
        switch (facing) {
    case SOUTH:
        matrices.multiply(Vector3f.POSITIVE_Y.getDegreesQuaternion(180.0f));
        break;
    case WEST:
        matrices.multiply(Vector3f.POSITIVE_Y.getDegreesQuaternion(90.0f));
        break;
    case EAST:
        matrices.multiply(Vector3f.POSITIVE_Y.getDegreesQuaternion(-90.0f));
        break;
    default:
        {
            
        }
        break;
}

        // Hinge flush inside [2..14] x [1..15] cavity (-0.375, 0, -0.4375) and swing outward when opened
        matrices.translate(-0.375f, 0.0f, -0.4375f);
        if (entity.isOpen()) {
            matrices.multiply(Vector3f.POSITIVE_Y.getDegreesQuaternion(75.0f));
        }

        VertexConsumer frontVc = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        Matrix4f mat = matrices.peek().getModel();
        Matrix3f norm = matrices.peek().getNormal();

        // Exterior door front (-Z) using personal_chest_front.png [2..14, 1..15]
        quad(frontVc, mat, norm,
                0.0f, -0.4375f, 0.0f, 0.0f, 0.4375f, 0.0f, 0.75f, 0.4375f, 0.0f, 0.75f, -0.4375f, 0.0f,
                0, 0, -1, 0.875f, 0.0625f, 0.125f, 0.9375f, renderLight, OverlayTexture.DEFAULT_UV);
        // Vault locking handle on right side of door exterior
        drawBox(frontVc, mat, norm, 0.58f, -0.09f, -0.03125f, 0.65f, 0.09f, 0.0f,
                0.75f, 0.375f, 0.875f, 0.625f, renderLight, OverlayTexture.DEFAULT_UV);

        // Interior face (+Z) and 4 thin edges use plain riveted steel (no duplicate lockplate/wrong-side handle)
        VertexConsumer backVc = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(BACK_TEXTURE));
        float x0 = 0.001f, y0 = -0.4365f, z0 = 0.0f, x1 = 0.749f, y1 = 0.4365f, z1 = 0.0625f;
        quad(backVc, mat, norm, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, 0, 0, 1, 0.125f, 0.0625f, 0.875f, 0.9375f, renderLight, OverlayTexture.DEFAULT_UV);
        quad(backVc, mat, norm, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, -1, 0, 0, 0.0625f, 0.0625f, 0.125f, 0.9375f, renderLight, OverlayTexture.DEFAULT_UV);
        quad(backVc, mat, norm, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0, 0.875f, 0.0625f, 0.9375f, 0.9375f, renderLight, OverlayTexture.DEFAULT_UV);
        quad(backVc, mat, norm, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, 0.125f, 0.0f, 0.875f, 0.0625f, renderLight, OverlayTexture.DEFAULT_UV);
        quad(backVc, mat, norm, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, 0.125f, 0.9375f, 0.875f, 1.0f, renderLight, OverlayTexture.DEFAULT_UV);

        matrices.pop();
    }

    private static int combineLight(int a, int b) {
        int block = Math.max(LightmapTextureManager.getBlockLightCoordinates(a),
                LightmapTextureManager.getBlockLightCoordinates(b));
        int sky = Math.max(LightmapTextureManager.getSkyLightCoordinates(a),
                LightmapTextureManager.getSkyLightCoordinates(b));
        return LightmapTextureManager.pack(block, sky);
    }

    private static void drawBox(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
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

    private static void quad(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
            float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4,
            float nx, float ny, float nz,
            float u0, float v0, float u1, float v1, int light, int overlay) {
        vc.vertex(mat, x1, y1, z1).color(1f, 1f, 1f, 1f).texture(u0, v1).overlay(overlay).light(light).normal(norm, nx, ny, nz).next();
        vc.vertex(mat, x2, y2, z2).color(1f, 1f, 1f, 1f).texture(u0, v0).overlay(overlay).light(light).normal(norm, nx, ny, nz).next();
        vc.vertex(mat, x3, y3, z3).color(1f, 1f, 1f, 1f).texture(u1, v0).overlay(overlay).light(light).normal(norm, nx, ny, nz).next();
        vc.vertex(mat, x4, y4, z4).color(1f, 1f, 1f, 1f).texture(u1, v1).overlay(overlay).light(light).normal(norm, nx, ny, nz).next();
    }
}
