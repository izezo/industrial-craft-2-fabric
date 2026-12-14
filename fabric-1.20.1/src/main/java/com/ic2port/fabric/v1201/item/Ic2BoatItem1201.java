package com.ic2port.fabric.v1201.item;

import com.ic2port.fabric.v1201.ModBlocks1201;
import com.ic2port.fabric.v1201.entity.Ic2BoatEntity1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stat.Stats;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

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
        Vec3d pos = hit.getPos();
        if (!world.isClient) {
            Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
            boat.setBoatKind(kind);
            boat.setPosition(pos.x, pos.y, pos.z);
            boat.setYaw(user.getYaw());
            if (!world.isSpaceEmpty(boat, boat.getBoundingBox())) {
                return TypedActionResult.fail(stack);
            }
            world.spawnEntity(boat);
            world.emitGameEvent(user, GameEvent.ENTITY_PLACE, pos);
            if (!user.getAbilities().creativeMode) {
                stack.decrement(1);
            }
            user.incrementStat(Stats.USED.getOrCreateStat(this));
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}
