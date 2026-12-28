package com.ic2port.fabric.v114.item;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.entity.Ic2BoatEntity1201;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RayTraceContext;
import net.minecraft.world.World;
import java.util.List;

/** Placement item for IC2 Rubber, Carbon, and Electric boats. */
public final class Ic2BoatItem1201 extends Item {
    private final String kind;

    public Ic2BoatItem1201(String kind, Settings settings) {
        super(settings);
        this.kind = kind;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        HitResult hit = rayTrace(world, user, RayTraceContext.FluidHandling.ANY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
        }
        if (hit instanceof net.minecraft.util.hit.BlockHitResult
                && (!user.canModifyWorld() || !world.canPlayerModifyAt(user, ((net.minecraft.util.hit.BlockHitResult) hit).getBlockPos()))) {
            return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
        }
        Vec3d pos = hit.getPos();
        if (!world.isClient) {
            Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
            boat.setBoatKind(kind);
            boat.updatePosition(pos.x, pos.y, pos.z);
            boat.yaw = user.yaw;
            if (!world.doesNotCollide(boat, boat.getBoundingBox())
                    || !world.getEntities(user, boat.getBoundingBox().expand(0.05),
                            e -> e.isAlive() && e.collides()).isEmpty()) {
                return new TypedActionResult<>(net.minecraft.util.ActionResult.FAIL, stack);
            }
            if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, user, new net.minecraft.util.math.BlockPos(pos))) return new TypedActionResult<>(net.minecraft.util.ActionResult.FAIL, stack); /* LOW-BOAT */
            world.spawnEntity(boat);
            if (!user.abilities.creativeMode) {
                stack.decrement(1);
            }
            user.incrementStat(Stats.USED.getOrCreateStat(this));
        }
        return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        String key = ((java.util.function.Supplier<String>) (() -> { switch (kind) {
            case Ic2BoatEntity1201.KIND_CARBON:
                return "tooltip.ic2port.boat_carbon";
            case Ic2BoatEntity1201.KIND_ELECTRIC:
                return "tooltip.ic2port.boat_electric";
            default:
                return "tooltip.ic2port.boat_rubber";
        } })).get();
        tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable(key).formatted(Formatting.GRAY));
    }
}
