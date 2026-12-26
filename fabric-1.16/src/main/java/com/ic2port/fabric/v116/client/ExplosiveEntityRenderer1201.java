package com.ic2port.fabric.v116.client;

import com.ic2port.fabric.v116.Ic2PortFabric1201;
import com.ic2port.fabric.v116.special.ExplosiveEntity1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.TntMinecartEntityRenderer;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import com.ic2port.fabric.v116.util.Reg119;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
/*ra*/import net.minecraft.util.math.Vec3f;

/** Renders primed IC2 explosives (Nuke, Industrial TNT, Dynamite) using their actual block states. */
public final class ExplosiveEntityRenderer1201 extends EntityRenderer<ExplosiveEntity1201> {
    //? if >=1.19 {
    /*private final BlockRenderManager blockRenderManager;
    *///?}

    public ExplosiveEntityRenderer1201(EntityRenderDispatcher context) {
        super(context);
        this.shadowRadius = 0.5f;
        //? if >=1.19 {
        /*this.blockRenderManager = context.getBlockRenderManager();
        *///?}
    }

    @Override
    public void render(ExplosiveEntity1201 entity, float yaw, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider vertexConsumers, int light) {
        matrices.push();
        matrices.translate(0.0f, 0.5f, 0.0f);
        int fuse = entity.getFuseTimer();
        if (fuse - tickDelta + 1.0f < 10.0f) {
            float g = 1.0f - (fuse - tickDelta + 1.0f) / 10.0f;
            g = MathHelper.clamp(g, 0.0f, 1.0f);
            g *= g;
            g *= g;
            float scale = 1.0f + g * 0.3f;
            matrices.scale(scale, scale, scale);
        }
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-90.0f));
        matrices.translate(-0.5f, -0.5f, 0.5f);
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(90.0f));

        String blockPath = ((java.util.function.Supplier<String>) (() -> { switch (entity.blockKind()) {
            case ExplosiveEntity1201.KIND_NUKE:
                return "nuke";
            case ExplosiveEntity1201.KIND_DYNAMITE:
                return "dynamite";
            case ExplosiveEntity1201.KIND_FLUID_DYNAMITE:
                return "fluid_dynamite";
            default:
                return "industrial_tnt";
        } })).get();
        Block block = Reg119.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, blockPath));
        BlockState state = block.getDefaultState();
        //? if >=1.19 {
        /*TntMinecartEntityRenderer.renderFlashingBlock(
                this.blockRenderManager, state, matrices, vertexConsumers, light, fuse / 5 % 2 == 0);
        *///?} else {
        TntMinecartEntityRenderer.renderFlashingBlock(
                state, matrices, vertexConsumers, light, fuse / 5 % 2 == 0);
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
