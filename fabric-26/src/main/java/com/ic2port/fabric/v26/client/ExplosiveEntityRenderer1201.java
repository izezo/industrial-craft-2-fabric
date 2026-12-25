package com.ic2port.fabric.v26.client;

import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.special.ExplosiveEntity1201;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;

/** Renders primed IC2 explosives (Nuke, Industrial TNT, Dynamite) using their actual block states. */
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
public final class ExplosiveEntityRenderer1201 extends EntityRenderer<ExplosiveEntity1201, net.minecraft.client.renderer.entity.state.TntRenderState> {
    private final net.minecraft.client.renderer.block.BlockModelResolver blockModelResolver;

    public ExplosiveEntityRenderer1201(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5f;
        this.blockModelResolver = context.getBlockModelResolver();
    }

    @Override
    public net.minecraft.client.renderer.entity.state.TntRenderState createRenderState() {
        return new net.minecraft.client.renderer.entity.state.TntRenderState();
    }

    @Override
    public void extractRenderState(ExplosiveEntity1201 entity, net.minecraft.client.renderer.entity.state.TntRenderState state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.fuseRemainingInTicks = entity.getFuse() - tickDelta + 1.0f;
        String blockPath = switch (entity.blockKind()) {
            case ExplosiveEntity1201.KIND_NUKE -> "nuke";
            case ExplosiveEntity1201.KIND_DYNAMITE -> "dynamite";
            case ExplosiveEntity1201.KIND_FLUID_DYNAMITE -> "fluid_dynamite";
            default -> "industrial_tnt";
        };
        Block block = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, blockPath));
        blockModelResolver.update(state.blockState, block.defaultBlockState(),
                net.minecraft.client.renderer.block.model.BlockDisplayContext.create());
    }

    @Override
    public void submit(net.minecraft.client.renderer.entity.state.TntRenderState state, PoseStack matrices,
            net.minecraft.client.renderer.SubmitNodeCollector queue,
            net.minecraft.client.renderer.state.level.CameraRenderState cameraState) {
        matrices.pushPose();
        matrices.translate(0.0f, 0.5f, 0.0f);
        float fuse = state.fuseRemainingInTicks;
        if (fuse < 10.0f) {
            float g = Math.clamp(1.0f - fuse / 10.0f, 0.0f, 1.0f);
            g *= g;
            g *= g;
            float scale = 1.0f + g * 0.3f;
            matrices.scale(scale, scale, scale);
        }
        com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.YP.rotationDegrees(-90.0f));
        matrices.translate(-0.5f, -0.5f, 0.5f);
        com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.YP.rotationDegrees(90.0f));
        if (state.blockState != null) {
            TntMinecartRenderer.submitWhiteSolidBlock(
                    state.blockState, matrices, queue, state.lightCoords, (int) fuse / 5 % 2 == 0, state.outlineColor);
        }
        matrices.popPose();
        super.submit(state, matrices, queue, cameraState);
    }
}
