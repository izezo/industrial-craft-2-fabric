package com.ic2port.fabric.v1201.client;

import com.ic2port.fabric.v1201.Ic2PortFabric1201;
import com.ic2port.fabric.v1201.entity.Ic2BoatEntity1201;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BoatEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Renders IC2 Rubber, Carbon, and Electric boats using their original IC2 hull textures. */
public final class Ic2BoatRenderer1201 extends EntityRenderer<Ic2BoatEntity1201> {
    private static final Identifier RUBBER_TEX = new Identifier(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_rubber.png");
    private static final Identifier CARBON_TEX = new Identifier(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_carbon.png");
    private static final Identifier ELECTRIC_TEX = new Identifier(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_electric.png");

    private final BoatEntityModel model;

    public Ic2BoatRenderer1201(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.8f;
        this.model = new BoatEntityModel(context.getPart(EntityModelLayers.createBoat(BoatEntity.Type.OAK)));
    }

    @Override
    public Identifier getTexture(Ic2BoatEntity1201 entity) {
        String kind = entity.boatKind();
        if (Ic2BoatEntity1201.KIND_CARBON.equals(kind)) return CARBON_TEX;
        if (Ic2BoatEntity1201.KIND_ELECTRIC.equals(kind)) return ELECTRIC_TEX;
        return RUBBER_TEX;
    }

    @Override
    public void render(Ic2BoatEntity1201 entity, float yaw, float tickDelta,
            MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        matrices.push();
        matrices.translate(0.0f, 0.375f, 0.0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f - yaw));
        float wobbleTicks = entity.getDamageWobbleTicks() - tickDelta;
        float wobbleStrength = Math.max(0.0f, entity.getDamageWobbleStrength() - tickDelta);
        if (wobbleTicks > 0.0f) {
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(
                    MathHelper.sin(wobbleTicks) * wobbleTicks * wobbleStrength / 10.0f * entity.getDamageWobbleSide()));
        }
        matrices.scale(-1.0f, -1.0f, 1.0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0f));
        model.setAngles(entity, tickDelta, 0.0f, -0.1f, 0.0f, 0.0f);
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(getTexture(entity)));
        model.render(matrices, vc, light, OverlayTexture.DEFAULT_UV, 1.0f, 1.0f, 1.0f, 1.0f);
        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, consumers, light);
    }
}
