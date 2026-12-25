package com.ic2port.fabric.v121.client;

import com.ic2port.fabric.v121.Ic2PortFabric1201;
import com.ic2port.fabric.v121.special.ExplosiveEntity1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.TntMinecartEntityRenderer;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Renders primed IC2 explosives (Nuke, Industrial TNT, Dynamite) using their actual block states. */
//? if <1.21.2 {
public final class ExplosiveEntityRenderer1201 extends EntityRenderer<ExplosiveEntity1201> {
    private final BlockRenderManager blockRenderManager;

    public ExplosiveEntityRenderer1201(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.5f;
        this.blockRenderManager = context.getBlockRenderManager();
    }

    @Override
    public void render(ExplosiveEntity1201 entity, float yaw, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider vertexConsumers, int light) {
        matrices.push();
        matrices.translate(0.0f, 0.5f, 0.0f);
        int fuse = entity.getFuse();
        if (fuse - tickDelta + 1.0f < 10.0f) {
            float g = 1.0f - (fuse - tickDelta + 1.0f) / 10.0f;
            g = MathHelper.clamp(g, 0.0f, 1.0f);
            g *= g;
            g *= g;
            float scale = 1.0f + g * 0.3f;
            matrices.scale(scale, scale, scale);
        }
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90.0f));
        matrices.translate(-0.5f, -0.5f, 0.5f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0f));

        String blockPath = switch (entity.blockKind()) {
            case ExplosiveEntity1201.KIND_NUKE -> "nuke";
            case ExplosiveEntity1201.KIND_DYNAMITE -> "dynamite";
            case ExplosiveEntity1201.KIND_FLUID_DYNAMITE -> "fluid_dynamite";
            default -> "industrial_tnt";
        };
        Block block = Registries.BLOCK.get(Identifier.of(Ic2PortFabric1201.MOD_ID, blockPath));
        BlockState state = block.getDefaultState();
        TntMinecartEntityRenderer.renderFlashingBlock(
                this.blockRenderManager, state, matrices, vertexConsumers, light, fuse / 5 % 2 == 0);
        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    @Override
    @SuppressWarnings("deprecation")
    public Identifier getTexture(ExplosiveEntity1201 entity) {
        return SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE;
    }
}
//? } else if <1.21.9 {
/*public final class ExplosiveEntityRenderer1201 extends EntityRenderer<ExplosiveEntity1201, net.minecraft.client.render.entity.state.TntEntityRenderState> {
    private final BlockRenderManager blockRenderManager;

    public ExplosiveEntityRenderer1201(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.5f;
        this.blockRenderManager = context.getBlockRenderManager();
    }

    @Override
    public net.minecraft.client.render.entity.state.TntEntityRenderState createRenderState() {
        return new net.minecraft.client.render.entity.state.TntEntityRenderState();
    }

    @Override
    public void updateRenderState(ExplosiveEntity1201 entity, net.minecraft.client.render.entity.state.TntEntityRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.fuse = entity.getFuse() - tickDelta + 1.0f;
        String blockPath = switch (entity.blockKind()) {
            case ExplosiveEntity1201.KIND_NUKE -> "nuke";
            case ExplosiveEntity1201.KIND_DYNAMITE -> "dynamite";
            case ExplosiveEntity1201.KIND_FLUID_DYNAMITE -> "fluid_dynamite";
            default -> "industrial_tnt";
        };
        Block block = Registries.BLOCK.get(Identifier.of(Ic2PortFabric1201.MOD_ID, blockPath));
        state.blockState = block.getDefaultState();
    }

    @Override
    public void render(net.minecraft.client.render.entity.state.TntEntityRenderState state, MatrixStack matrices,
            VertexConsumerProvider vertexConsumers, int light) {
        matrices.push();
        matrices.translate(0.0f, 0.5f, 0.0f);
        float fuse = state.fuse;
        if (fuse < 10.0f) {
            float g = MathHelper.clamp(1.0f - fuse / 10.0f, 0.0f, 1.0f);
            g *= g;
            g *= g;
            float scale = 1.0f + g * 0.3f;
            matrices.scale(scale, scale, scale);
        }
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90.0f));
        matrices.translate(-0.5f, -0.5f, 0.5f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0f));
        if (state.blockState != null) {
            TntMinecartEntityRenderer.renderFlashingBlock(
                    this.blockRenderManager, state.blockState, matrices, vertexConsumers, light, (int) fuse / 5 % 2 == 0);
        }
        matrices.pop();
        super.render(state, matrices, vertexConsumers, light);
    }
}*/
//? } else {
/*public final class ExplosiveEntityRenderer1201 extends EntityRenderer<ExplosiveEntity1201, net.minecraft.client.render.entity.state.TntEntityRenderState> {
    public ExplosiveEntityRenderer1201(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.5f;
    }

    @Override
    public net.minecraft.client.render.entity.state.TntEntityRenderState createRenderState() {
        return new net.minecraft.client.render.entity.state.TntEntityRenderState();
    }

    @Override
    public void updateRenderState(ExplosiveEntity1201 entity, net.minecraft.client.render.entity.state.TntEntityRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.fuse = entity.getFuse() - tickDelta + 1.0f;
        String blockPath = switch (entity.blockKind()) {
            case ExplosiveEntity1201.KIND_NUKE -> "nuke";
            case ExplosiveEntity1201.KIND_DYNAMITE -> "dynamite";
            case ExplosiveEntity1201.KIND_FLUID_DYNAMITE -> "fluid_dynamite";
            default -> "industrial_tnt";
        };
        Block block = Registries.BLOCK.get(Identifier.of(Ic2PortFabric1201.MOD_ID, blockPath));
        state.blockState = block.getDefaultState();
    }

    @Override
    public void render(net.minecraft.client.render.entity.state.TntEntityRenderState state, MatrixStack matrices,
            net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            net.minecraft.client.render.state.CameraRenderState cameraState) {
        matrices.push();
        matrices.translate(0.0f, 0.5f, 0.0f);
        float fuse = state.fuse;
        if (fuse < 10.0f) {
            float g = MathHelper.clamp(1.0f - fuse / 10.0f, 0.0f, 1.0f);
            g *= g;
            g *= g;
            float scale = 1.0f + g * 0.3f;
            matrices.scale(scale, scale, scale);
        }
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90.0f));
        matrices.translate(-0.5f, -0.5f, 0.5f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0f));
        if (state.blockState != null) {
            TntMinecartEntityRenderer.renderFlashingBlock(
                    state.blockState, matrices, queue, state.light, (int) fuse / 5 % 2 == 0, state.outlineColor);
        }
        matrices.pop();
        super.render(state, matrices, queue, cameraState);
    }
}*/
//? }
