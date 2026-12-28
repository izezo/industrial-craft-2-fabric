package com.ic2port.fabric.v26.client;

import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.entity.Ic2BoatEntity1201;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/** Renders IC2 Rubber, Carbon, and Electric boats using their original IC2 hull textures. */
/*public final class Ic2BoatRenderer1201 extends EntityRenderer<Ic2BoatEntity1201, Ic2BoatRenderer1201.State> {
    private static final Identifier RUBBER_TEX = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_rubber.png");
    private static final Identifier CARBON_TEX = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_carbon.png");
    private static final Identifier ELECTRIC_TEX = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_electric.png");

    private final BoatEntityModel model;
    private final net.minecraft.client.model.Model waterMask;

    public static final class State extends net.minecraft.client.render.entity.state.BoatEntityRenderState {
        public String kind = Ic2BoatEntity1201.KIND_RUBBER;
    }

    public Ic2BoatRenderer1201(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.8f;
        this.model = new BoatEntityModel(context.getPart(EntityModelLayers.OAK_BOAT));
        this.waterMask = new net.minecraft.client.model.Model.SinglePartModel(
                context.getPart(EntityModelLayers.BOAT), id -> RenderLayer.getWaterMask());
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Ic2BoatEntity1201 entity, State state, float tickDelta) {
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
    public void submit(State state, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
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
        model.setAngles(state);
        Identifier tex = Ic2BoatEntity1201.KIND_CARBON.equals(state.kind) ? CARBON_TEX
                : Ic2BoatEntity1201.KIND_ELECTRIC.equals(state.kind) ? ELECTRIC_TEX : RUBBER_TEX;
        VertexConsumer vc = consumers.getBuffer(model.getLayer(tex));
        model.render(matrices, vc, light, OverlayTexture.DEFAULT_UV);
        matrices.pop();
        super.render(state, matrices, consumers, light);
    }
}*/
public final class Ic2BoatRenderer1201 extends EntityRenderer<Ic2BoatEntity1201, Ic2BoatRenderer1201.State> {
    private static final Identifier RUBBER_TEX = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_rubber.png");
    private static final Identifier CARBON_TEX = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_carbon.png");
    private static final Identifier ELECTRIC_TEX = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "textures/entity/boat_electric.png");

    private final BoatModel model;
    private final BoatModel electricModel;
    private final net.minecraft.client.model.Model.Simple waterPatchModel;

    public static final class State extends net.minecraft.client.renderer.entity.state.BoatRenderState {
        public String kind = Ic2BoatEntity1201.KIND_RUBBER;
    }

    public Ic2BoatRenderer1201(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.8f;
        this.model = new BoatModel(context.bakeLayer(ModelLayers.OAK_BOAT));
        net.minecraft.client.model.geom.ModelPart elecRoot = context.bakeLayer(ModelLayers.OAK_BOAT);
        if (elecRoot.hasChild("left_paddle")) elecRoot.getChild("left_paddle").visible = false;
        if (elecRoot.hasChild("right_paddle")) elecRoot.getChild("right_paddle").visible = false;
        this.electricModel = new BoatModel(elecRoot);
        this.waterPatchModel = new net.minecraft.client.model.Model.Simple(
                context.bakeLayer(ModelLayers.BOAT_WATER_PATCH),
                id -> net.minecraft.client.renderer.rendertype.RenderTypes.waterMask());
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Ic2BoatEntity1201 entity, State state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.yRot = entity.getYRot(tickDelta);
        state.hurtTime = entity.getHurtTime() - tickDelta;
        state.hurtDir = entity.getHurtDir();
        state.damageTime = Math.max(entity.getDamage() - tickDelta, 0.0f);
        state.bubbleAngle = entity.getBubbleAngle(tickDelta);
        state.isUnderWater = entity.isUnderWater();
        state.rowingTimeLeft = entity.getRowingTime(0, tickDelta);
        state.rowingTimeRight = entity.getRowingTime(1, tickDelta);
        state.kind = entity.boatKind();
    }

    @Override
    public void submit(State state, PoseStack matrices,
            net.minecraft.client.renderer.SubmitNodeCollector queue,
            net.minecraft.client.renderer.state.level.CameraRenderState cameraState) {
        matrices.pushPose();
        matrices.translate(0.0f, 0.375f, 0.0f);
        com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.YP.rotationDegrees(180.0f - state.yRot));
        if (state.hurtTime > 0.0f) {
            com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.XP.rotationDegrees(
                    Mth.sin(state.hurtTime) * state.hurtTime * state.damageTime / 10.0f * state.hurtDir));
        }
        if (!Mth.equal(state.bubbleAngle, 0.0f)) {
            com.ic2port.fabric.v26.util.World121.rotatePose(matrices, new Quaternionf().setAngleAxis(
                    state.bubbleAngle * ((float) Math.PI / 180.0f), 1.0f, 0.0f, 1.0f));
        }
        matrices.scale(-1.0f, -1.0f, 1.0f);
        com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.YP.rotationDegrees(90.0f));
        Identifier tex = Ic2BoatEntity1201.KIND_CARBON.equals(state.kind) ? CARBON_TEX
                : Ic2BoatEntity1201.KIND_ELECTRIC.equals(state.kind) ? ELECTRIC_TEX : RUBBER_TEX;
        //? if <26.3 {
        BoatModel activeModel = Ic2BoatEntity1201.KIND_ELECTRIC.equals(state.kind) ? electricModel : model;
        queue.submitModel(activeModel, state, matrices, activeModel.renderType(tex), state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
        if (!state.isUnderWater) {
            queue.submitModel(waterPatchModel, net.minecraft.util.Unit.INSTANCE, matrices,
                    waterPatchModel.renderType(tex), state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
        }
        //? } else {
        /*BoatModel activeModel = Ic2BoatEntity1201.KIND_ELECTRIC.equals(state.kind) ? electricModel : model;
        queue.submitModel(activeModel, state, matrices, activeModel.renderType(tex), state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        if (!state.isUnderWater) {
            queue.submitModel(waterPatchModel, net.minecraft.util.Unit.INSTANCE, matrices,
                    waterPatchModel.renderType(tex), state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        }*///? }
        matrices.popPose();
        super.submit(state, matrices, queue, cameraState);
    }
}
