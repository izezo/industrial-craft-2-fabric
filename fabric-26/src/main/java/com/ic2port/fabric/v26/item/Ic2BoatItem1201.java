package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.entity.Ic2BoatEntity1201;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Placement item for IC2 Rubber, Carbon, and Electric boats. */
public final class Ic2BoatItem1201 extends Item {
    private final String kind;

    public Ic2BoatItem1201(String kind, Properties settings) {
        super(settings);
        this.kind = kind;
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        HitResult hit = getPlayerPOVHitResult(world, user, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return com.ic2port.fabric.v26.util.Res121.pass(stack);
        }
        if (hit instanceof net.minecraft.world.phys.BlockHitResult bhr
                && (!user.mayBuild() || !world.mayInteract(user, bhr.getBlockPos()))) {
            return com.ic2port.fabric.v26.util.Res121.pass(stack);
        }
        Vec3 pos = hit.getLocation();
        if (!world.isClientSide()) {
            Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
            boat.setBoatKind(kind);
            boat.setPos(pos.x, pos.y, pos.z);
            boat.setYRot(user.getYRot());
            if (!world.noCollision(boat, boat.getBoundingBox())
                    || !world.getEntities(user, boat.getBoundingBox().inflate(0.05),
                            e -> e.isAlive() && e.isPickable()).isEmpty()) {
                return com.ic2port.fabric.v26.util.Res121.fail(stack);
            }
            if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, user, net.minecraft.core.BlockPos.containing(pos))) return net.minecraft.world.InteractionResult.FAIL; /* LOW-BOAT */
            world.addFreshEntity(boat);
            world.gameEvent(user, GameEvent.ENTITY_PLACE, pos);
            if (!user.getAbilities().instabuild) {
                stack.shrink(1);
            }
            user.awardStat(Stats.ITEM_USED.get(this));
        }
        return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        String key = switch (kind) {
            case Ic2BoatEntity1201.KIND_CARBON -> "tooltip.ic2port.boat_carbon";
            case Ic2BoatEntity1201.KIND_ELECTRIC -> "tooltip.ic2port.boat_electric";
            default -> "tooltip.ic2port.boat_rubber";
        };
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }
}
