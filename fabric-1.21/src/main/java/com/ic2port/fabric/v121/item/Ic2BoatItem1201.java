package com.ic2port.fabric.v121.item;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.entity.Ic2BoatEntity1201;
import net.minecraft.item.Item.TooltipContext;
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
            if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, user, net.minecraft.util.math.BlockPos.ofFloored(pos))) return com.ic2port.fabric.v121.util.Res121.fail(stack); /* LOW-BOAT */
            world.spawnEntity(boat);
            world.emitGameEvent(user, GameEvent.ENTITY_PLACE, pos);
            if (!user.getAbilities().creativeMode) {
                stack.decrement(1);
            }
            user.incrementStat(Stats.USED.getOrCreateStat(this));
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    //? if <1.21.5 {
    @Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, java.util.List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        addTooltip121_stack(stack, context, tooltip, type);
    }
    //? } else {
    /*@Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent _td, java.util.function.Consumer<Text> _out, net.minecraft.item.tooltip.TooltipType type) {
        java.util.List<Text> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }*/
    //? }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        String key = switch (kind) {
            case Ic2BoatEntity1201.KIND_CARBON -> "tooltip.ic2port.boat_carbon";
            case Ic2BoatEntity1201.KIND_ELECTRIC -> "tooltip.ic2port.boat_electric";
            default -> "tooltip.ic2port.boat_rubber";
        };
        tooltip.add(Text.translatable(key).formatted(Formatting.GRAY));
    }
}
