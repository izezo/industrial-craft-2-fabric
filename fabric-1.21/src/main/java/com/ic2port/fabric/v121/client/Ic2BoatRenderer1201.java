package com.ic2port.fabric.v121.client;

import com.ic2port.fabric.v121.Ic2PortFabric1201;
import com.ic2port.fabric.v121.entity.Ic2BoatEntity1201;
import net.minecraft.client.model.ModelPart;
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
import org.joml.Quaternionf;

/** Renders IC2 Rubber, Carbon, and Electric boats using their original IC2 hull textures. */
//? if <1.21.2 {
public final class Ic2BoatRenderer1201 extends EntityRenderer<Ic2BoatEntity1201> {
    private static final Identifier RUBBER_TEX = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_rubber.png");
    private static final Identifier CARBON_TEX = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_carbon.png");
    private static final Identifier ELECTRIC_TEX = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_electric.png");
    private static final Identifier RUBBER_PADDLE_TEX = Identifier.of("minecraft", "textures/entity/boat/oak.png");
    private static final Identifier CARBON_PADDLE_TEX = Identifier.of("minecraft", "textures/entity/boat/dark_oak.png");

    private final BoatEntityModel model;
    private final ModelPart leftPaddle;
    private final ModelPart rightPaddle;

    public Ic2BoatRenderer1201(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.8f;
        ModelPart root = context.getPart(EntityModelLayers.createBoat(BoatEntity.Type.OAK));
        this.leftPaddle = root.getChild("left_paddle");
        this.rightPaddle = root.getChild("right_paddle");
        this.model = new BoatEntityModel(root);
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
        float bubbleWobble = entity.interpolateBubbleWobble(tickDelta);
        if (!MathHelper.approximatelyEquals(bubbleWobble, 0.0f)) {
            matrices.multiply(new Quaternionf().setAngleAxis(
                    bubbleWobble * ((float) Math.PI / 180.0f), 1.0f, 0.0f, 1.0f));
        }
        matrices.scale(-1.0f, -1.0f, 1.0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0f));
        model.setAngles(entity, tickDelta, 0.0f, -0.1f, 0.0f, 0.0f);
        leftPaddle.visible = false;
        rightPaddle.visible = false;
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(getTexture(entity)));
        model.render(matrices, vc, light, OverlayTexture.DEFAULT_UV, -1);
        if (!Ic2BoatEntity1201.KIND_ELECTRIC.equals(entity.boatKind())) {
            leftPaddle.visible = true;
            rightPaddle.visible = true;
            Identifier paddleTex = Ic2BoatEntity1201.KIND_CARBON.equals(entity.boatKind())
                    ? CARBON_PADDLE_TEX : RUBBER_PADDLE_TEX;
            VertexConsumer paddleVc = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(paddleTex));
            leftPaddle.render(matrices, paddleVc, light, OverlayTexture.DEFAULT_UV);
            rightPaddle.render(matrices, paddleVc, light, OverlayTexture.DEFAULT_UV);
        }
        if (!entity.isSubmergedInWater()) {
            VertexConsumer maskVc = consumers.getBuffer(RenderLayer.getWaterMask());
            model.getWaterPatch().render(matrices, maskVc, light, OverlayTexture.DEFAULT_UV);
        }
        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, consumers, light);
    }
}
//? } else if <1.21.9 {
/*public final class Ic2BoatRenderer1201 extends EntityRenderer<Ic2BoatEntity1201, Ic2BoatRenderer1201.State> {
    private static final Identifier RUBBER_TEX = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_rubber.png");
    private static final Identifier CARBON_TEX = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_carbon.png");
    private static final Identifier ELECTRIC_TEX = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_electric.png");

    private final BoatEntityModel model;
    private final BoatEntityModel electricModel;
    private final net.minecraft.client.model.Model waterMask;

    public static final class State extends net.minecraft.client.render.entity.state.BoatEntityRenderState {
        public String kind = Ic2BoatEntity1201.KIND_RUBBER;
    }

    public Ic2BoatRenderer1201(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.8f;
        this.model = new BoatEntityModel(context.getPart(EntityModelLayers.OAK_BOAT));
        net.minecraft.client.model.ModelPart elecPart = context.getPart(EntityModelLayers.OAK_BOAT);
        if (elecPart.hasChild("left_paddle")) elecPart.getChild("left_paddle").visible = false;
        if (elecPart.hasChild("right_paddle")) elecPart.getChild("right_paddle").visible = false;
        this.electricModel = new BoatEntityModel(elecPart);
        this.waterMask = new net.minecraft.client.model.Model.SinglePartModel(
                context.getPart(EntityModelLayers.BOAT), id -> RenderLayer.getWaterMask());
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(Ic2BoatEntity1201 entity, State state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.yaw = entity.getLerpedYaw(tickDelta);
        state.damageWobbleTicks = entity.getDamageWobbleTicks() - tickDelta;
        state.damageWobbleSide = entity.getDamageWobbleSide();
        state.damageWobbleStrength = Math.max(entity.getDamageWobbleStrength() - tickDelta, 0.0f);
        state.bubbleWobble = entity.lerpBubbleWobble(tickDelta);
        state.submergedInWater = entity.isSubmergedInWater();
        state.leftPaddleAngle = entity.lerpPaddlePhase(0, tickDelta);
        state.rightPaddleAngle = entity.lerpPaddlePhase(1, tickDelta);
        state.kind = entity.boatKind();
    }

    @Override
    public void render(State state, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        matrices.push();
        matrices.translate(0.0f, 0.375f, 0.0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f - state.yaw));
        if (state.damageWobbleTicks > 0.0f) {
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(
                    MathHelper.sin(state.damageWobbleTicks) * state.damageWobbleTicks * state.damageWobbleStrength / 10.0f * state.damageWobbleSide));
        }
        if (!MathHelper.approximatelyEquals(state.bubbleWobble, 0.0f)) {
            matrices.multiply(new Quaternionf().setAngleAxis(
                    state.bubbleWobble * ((float) Math.PI / 180.0f), 1.0f, 0.0f, 1.0f));
        }
        matrices.scale(-1.0f, -1.0f, 1.0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0f));
        BoatEntityModel activeModel = Ic2BoatEntity1201.KIND_ELECTRIC.equals(state.kind) ? electricModel : model;
        activeModel.setAngles(state);
        Identifier tex = Ic2BoatEntity1201.KIND_CARBON.equals(state.kind) ? CARBON_TEX
                : Ic2BoatEntity1201.KIND_ELECTRIC.equals(state.kind) ? ELECTRIC_TEX : RUBBER_TEX;
        VertexConsumer vc = consumers.getBuffer(activeModel.getLayer(tex));
        activeModel.render(matrices, vc, light, OverlayTexture.DEFAULT_UV);
        if (!state.submergedInWater) {
            VertexConsumer maskVc = consumers.getBuffer(RenderLayer.getWaterMask());
            waterMask.render(matrices, maskVc, light, OverlayTexture.DEFAULT_UV);
        }
        matrices.pop();
        super.render(state, matrices, consumers, light);
    }
}*/
//? } else {
/*public final class Ic2BoatRenderer1201 extends EntityRenderer<Ic2BoatEntity1201, Ic2BoatRenderer1201.State> {
    private static final Identifier RUBBER_TEX = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_rubber.png");
    private static final Identifier CARBON_TEX = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_carbon.png");
    private static final Identifier ELECTRIC_TEX = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_electric.png");

    private final BoatEntityModel model;
    private final BoatEntityModel electricModel;
    private final net.minecraft.client.model.Model.SinglePartModel waterMask;

    public static final class State extends net.minecraft.client.render.entity.state.BoatEntityRenderState {
        public String kind = Ic2BoatEntity1201.KIND_RUBBER;
    }

    public Ic2BoatRenderer1201(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.8f;
        this.model = new BoatEntityModel(context.getPart(EntityModelLayers.OAK_BOAT));
        net.minecraft.client.model.ModelPart elecPart = context.getPart(EntityModelLayers.OAK_BOAT);
        if (elecPart.hasChild("left_paddle")) elecPart.getChild("left_paddle").visible = false;
        if (elecPart.hasChild("right_paddle")) elecPart.getChild("right_paddle").visible = false;
        this.electricModel = new BoatEntityModel(elecPart);
        this.waterMask = new net.minecraft.client.model.Model.SinglePartModel(
                context.getPart(EntityModelLayers.BOAT), id -> com.ic2port.fabric.v121.util.Draw121.waterMask());
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(Ic2BoatEntity1201 entity, State state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.yaw = entity.getLerpedYaw(tickDelta);
        state.damageWobbleTicks = entity.getDamageWobbleTicks() - tickDelta;
        state.damageWobbleSide = entity.getDamageWobbleSide();
        state.damageWobbleStrength = Math.max(entity.getDamageWobbleStrength() - tickDelta, 0.0f);
        state.bubbleWobble = entity.lerpBubbleWobble(tickDelta);
        state.submergedInWater = entity.isSubmergedInWater();
        state.leftPaddleAngle = entity.lerpPaddlePhase(0, tickDelta);
        state.rightPaddleAngle = entity.lerpPaddlePhase(1, tickDelta);
        state.kind = entity.boatKind();
    }

    @Override
    public void render(State state, MatrixStack matrices,
            net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            net.minecraft.client.render.state.CameraRenderState cameraState) {
        matrices.push();
        matrices.translate(0.0f, 0.375f, 0.0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f - state.yaw));
        if (state.damageWobbleTicks > 0.0f) {
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(
                    MathHelper.sin(state.damageWobbleTicks) * state.damageWobbleTicks * state.damageWobbleStrength / 10.0f * state.damageWobbleSide));
        }
        if (!MathHelper.approximatelyEquals(state.bubbleWobble, 0.0f)) {
            matrices.multiply(new Quaternionf().setAngleAxis(
                    state.bubbleWobble * ((float) Math.PI / 180.0f), 1.0f, 0.0f, 1.0f));
        }
        matrices.scale(-1.0f, -1.0f, 1.0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0f));
        Identifier tex = Ic2BoatEntity1201.KIND_CARBON.equals(state.kind) ? CARBON_TEX
                : Ic2BoatEntity1201.KIND_ELECTRIC.equals(state.kind) ? ELECTRIC_TEX : RUBBER_TEX;
        BoatEntityModel activeModel = Ic2BoatEntity1201.KIND_ELECTRIC.equals(state.kind) ? electricModel : model;
        queue.submitModel(activeModel, state, matrices, activeModel.getLayer(tex), state.light, OverlayTexture.DEFAULT_UV, state.outlineColor, null);
        if (!state.submergedInWater) {
            queue.submitModel(waterMask, net.minecraft.util.Unit.INSTANCE, matrices,
                    waterMask.getLayer(tex), state.light, OverlayTexture.DEFAULT_UV, state.outlineColor, null);
        }
        matrices.pop();
        super.render(state, matrices, queue, cameraState);
    }
}*/
//? }
