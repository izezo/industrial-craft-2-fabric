package com.ic2port.fabric.v119.client;

import com.ic2port.fabric.v119.Ic2PortFabric1201;
import com.ic2port.fabric.v119.special.ExplosiveEntity1201;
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
public final class ExplosiveEntityRenderer1201 extends EntityRenderer<ExplosiveEntity1201> {
    //? if >=1.19 {
    private final BlockRenderManager blockRenderManager;
    //?}

    public ExplosiveEntityRenderer1201(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.5f;
        //? if >=1.19 {
        this.blockRenderManager = context.getBlockRenderManager();
        //?}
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
        Block block = Registries.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, blockPath));
        BlockState state = block.getDefaultState();
        //? if >=1.19 {
        TntMinecartEntityRenderer.renderFlashingBlock(
                this.blockRenderManager, state, matrices, vertexConsumers, light, fuse / 5 % 2 == 0);
        //?} else {
        /*TntMinecartEntityRenderer.renderFlashingBlock(
                state, matrices, vertexConsumers, light, fuse / 5 % 2 == 0);*/
        //?}
        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    @Override
    @SuppressWarnings("deprecation")
    public Identifier getTexture(ExplosiveEntity1201 entity) {
        return SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE;
    }
}
