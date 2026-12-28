package com.ic2port.fabric.v114.client;

import com.ic2port.fabric.v114.Ic2PortFabric1201;
import com.ic2port.fabric.v114.entity.Ic2BoatEntity1201;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.model.BoatEntityModel;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** Renders IC2 Rubber, Carbon, and Electric boats using their original IC2 hull textures (MC 1.14.4). */
public final class Ic2BoatRenderer1201 extends EntityRenderer<Ic2BoatEntity1201> {
    private static final Identifier RUBBER_TEX = new Identifier(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_rubber.png");
    private static final Identifier CARBON_TEX = new Identifier(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_carbon.png");
    private static final Identifier ELECTRIC_TEX = new Identifier(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_electric.png");

    private final BoatEntityModel model;
    private final BoatEntityModel electricModel;

    public Ic2BoatRenderer1201(EntityRenderDispatcher context) {
        super(context);
        this.field_4673 = 0.8f;
        this.model = new BoatEntityModel();
        this.electricModel = new BoatEntityModel() {
            @Override
            protected void renderPaddle(net.minecraft.entity.vehicle.BoatEntity boat, int i, float f, float g) { }
        };
    }

    @Override
    protected Identifier getTexture(Ic2BoatEntity1201 entity) {
        String kind = entity.boatKind();
        if (Ic2BoatEntity1201.KIND_CARBON.equals(kind)) return CARBON_TEX;
        if (Ic2BoatEntity1201.KIND_ELECTRIC.equals(kind)) return ELECTRIC_TEX;
        return RUBBER_TEX;
    }

    @Override
    public void render(Ic2BoatEntity1201 entity, double x, double y, double z, float yaw, float tickDelta) {
        GlStateManager.pushMatrix();
        GlStateManager.translated(x, y + 0.375, z);
        GlStateManager.rotatef(180.0f - yaw, 0.0f, 1.0f, 0.0f);
        float wobbleTicks = entity.getDamageWobbleTicks() - tickDelta;
        float wobbleStrength = Math.max(0.0f, entity.getDamageWobbleStrength() - tickDelta);
        if (wobbleTicks > 0.0f) {
            GlStateManager.rotatef(
                    MathHelper.sin(wobbleTicks) * wobbleTicks * wobbleStrength / 10.0f * entity.getDamageWobbleSide(),
                    1.0f, 0.0f, 0.0f);
        }
        float bubbleWobble = entity.interpolateBubbleWobble(tickDelta);
        if (!MathHelper.approximatelyEquals(bubbleWobble, 0.0f)) {
            GlStateManager.rotatef(bubbleWobble, 1.0f, 0.0f, 1.0f);
        }
        GlStateManager.scalef(-1.0f, -1.0f, 1.0f);
        GlStateManager.rotatef(90.0f, 0.0f, 1.0f, 0.0f);
        bindEntityTexture(entity);
        GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);
        BoatEntityModel activeModel = Ic2BoatEntity1201.KIND_ELECTRIC.equals(entity.boatKind()) ? electricModel : model;
        activeModel.render(entity, tickDelta, 0.0f, -0.1f, 0.0f, 0.0f, 0.0625f);
        GlStateManager.popMatrix();
        super.render(entity, x, y, z, yaw, tickDelta);
    }
}
