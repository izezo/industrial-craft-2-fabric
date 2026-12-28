package com.ic2port.fabric.v114.client;

import com.ic2port.fabric.v114.Ic2PortFabric1201;
import com.ic2port.fabric.v114.special.ExplosiveEntity1201;
import com.ic2port.fabric.v114.util.Reg119;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** Renders primed IC2 explosives (Nuke, Industrial TNT, Dynamite) using their actual block states (MC 1.14.4). */
public final class ExplosiveEntityRenderer1201 extends EntityRenderer<ExplosiveEntity1201> {
    public ExplosiveEntityRenderer1201(EntityRenderDispatcher context) {
        super(context);
        this.field_4673 = 0.5f;
    }

    @Override
    public void render(ExplosiveEntity1201 entity, double x, double y, double z, float yaw, float tickDelta) {
        BlockRenderManager brm = MinecraftClient.getInstance().getBlockRenderManager();
        GlStateManager.pushMatrix();
        GlStateManager.translated(x, y + 0.5, z);
        int fuse = entity.getFuseTimer();
        if (fuse - tickDelta + 1.0f < 10.0f) {
            float g = 1.0f - (fuse - tickDelta + 1.0f) / 10.0f;
            g = MathHelper.clamp(g, 0.0f, 1.0f);
            g *= g;
            g *= g;
            float scale = 1.0f + g * 0.3f;
            GlStateManager.scalef(scale, scale, scale);
        }
        GlStateManager.translatef(-0.5f, -0.5f, -0.5f);

        String blockPath;
        switch (entity.blockKind()) {
            case ExplosiveEntity1201.KIND_NUKE:
                blockPath = "nuke";
                break;
            case ExplosiveEntity1201.KIND_DYNAMITE:
                blockPath = "dynamite";
                break;
            case ExplosiveEntity1201.KIND_FLUID_DYNAMITE:
                blockPath = "fluid_dynamite";
                break;
            default:
                blockPath = "industrial_tnt";
                break;
        }
        Block block = Reg119.BLOCK.get(new Identifier(Ic2PortFabric1201.MOD_ID, blockPath));
        BlockState state = block.getDefaultState();

        bindEntityTexture(entity);
        GlStateManager.pushMatrix();
        GlStateManager.rotatef(-90.0f, 0.0f, 1.0f, 0.0f);
        brm.renderDynamic(state, entity.getBrightnessAtEyes());
        GlStateManager.popMatrix();
        if (fuse / 5 % 2 == 0) {
            GlStateManager.disableTexture();
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.color4f(1.0f, 1.0f, 1.0f, 0.5f);
            GlStateManager.polygonOffset(-3.0f, -3.0f);
            GlStateManager.enablePolygonOffset();
            GlStateManager.pushMatrix();
            GlStateManager.rotatef(-90.0f, 0.0f, 1.0f, 0.0f);
            brm.renderDynamic(state, 1.0f);
            GlStateManager.popMatrix();
            GlStateManager.polygonOffset(0.0f, 0.0f);
            GlStateManager.disablePolygonOffset();
            GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);
            GlStateManager.disableBlend();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture();
        }
        GlStateManager.popMatrix();
        super.render(entity, x, y, z, yaw, tickDelta);
    }

    @Override
    protected Identifier getTexture(ExplosiveEntity1201 entity) {
        return SpriteAtlasTexture.BLOCK_ATLAS_TEX;
    }
}
