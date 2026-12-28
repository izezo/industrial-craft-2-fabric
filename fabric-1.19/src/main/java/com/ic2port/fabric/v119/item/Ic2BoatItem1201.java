package com.ic2port.fabric.v119.item;

import com.ic2port.fabric.v119.ModBlocks1201;
import com.ic2port.fabric.v119.entity.Ic2BoatEntity1201;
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
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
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
        HitResult hit = raycast(world, user, RaycastContext.FluidHandling.ANY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return TypedActionResult.pass(stack);
        }
        if (hit instanceof net.minecraft.util.hit.BlockHitResult bhr
                && (!user.canModifyBlocks() || !world.canPlayerModifyAt(user, bhr.getBlockPos()))) {
            return TypedActionResult.pass(stack);
        }
        Vec3d pos = hit.getPos();
        if (!world.isClient) {
            Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
            boat.setBoatKind(kind);
            boat.setPosition(pos.x, pos.y, pos.z);
            boat.setYaw(user.getYaw());
            if (!world.isSpaceEmpty(boat, boat.getBoundingBox())
                    || !world.getOtherEntities(user, boat.getBoundingBox().expand(0.05),
                            e -> e.isAlive() && e.canHit()).isEmpty()) {
                return TypedActionResult.fail(stack);
            }
            if (!com.ic2port.fabric.v119.Ic2PortFabric1201.canModifyWorld(world, user, new net.minecraft.util.math.BlockPos((int) Math.floor(pos.x), (int) Math.floor(pos.y), (int) Math.floor(pos.z)))) return TypedActionResult.fail(stack); /* LOW-BOAT */
            world.spawnEntity(boat);
            world.emitGameEvent(user, GameEvent.ENTITY_PLACE, /*? >=1.19 {*/pos/*?} else {*//*new net.minecraft.util.math.BlockPos(pos)*//*?}*/);
            if (!user.getAbilities().creativeMode) {
                stack.decrement(1);
            }
            user.incrementStat(Stats.USED.getOrCreateStat(this));
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        String key = switch (kind) {
            case Ic2BoatEntity1201.KIND_CARBON -> "tooltip.ic2port.boat_carbon";
            case Ic2BoatEntity1201.KIND_ELECTRIC -> "tooltip.ic2port.boat_electric";
            default -> "tooltip.ic2port.boat_rubber";
        };
        tooltip.add(Text.translatable(key).formatted(Formatting.GRAY));
    }
}
