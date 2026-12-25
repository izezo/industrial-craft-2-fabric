package com.ic2port.fabric.v121.item;

import com.ic2port.core.machine.UpgradeCatalog;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Machine upgrade item; directional transfer upgrades bind to clicked faces via sneak-use. */
public final class UpgradeItem1201 extends Item {
    private final UpgradeCatalog.UpgradeSpec spec;

    public UpgradeItem1201(Settings settings, UpgradeCatalog.UpgradeSpec spec) {
        super(settings);
        this.spec = spec;
    }

    public UpgradeCatalog.UpgradeSpec spec() { return spec; }

    public boolean isDirectional() {
        return switch (spec.type()) {
            case EJECTOR, ADVANCED_EJECTOR, PULLING, ADVANCED_PULLING,
                    FLUID_EJECTOR, ADVANCED_FLUID_EJECTOR, FLUID_PULLING, ADVANCED_FLUID_PULLING -> true;
            default -> false;
        };
    }

    public static Direction configuredDirection(ItemStack stack, Direction fallback) {
        if (!stack.isEmpty() && com.ic2port.fabric.v121.util.ItemNbt1206.hasNbt(stack) && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains("direction")) {
            int ord = com.ic2port.fabric.v121.util.Nbt121.getInt(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "direction");
            if (ord >= 0 && ord < 6) return Direction.byId(ord);
        }
        return fallback;
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.isSneaking() && isDirectional() && com.ic2port.fabric.v121.util.ItemNbt1206.hasNbt(stack) && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains("direction")) {
            if (!world.isClient) {
                com.ic2port.fabric.v121.util.ItemNbt1206.remove(stack, "direction");
                if (com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).isEmpty()) {
                    com.ic2port.fabric.v121.util.ItemNbt1206.set(stack, null);
                }
            }
            return TypedActionResult.success(stack, world.isClient);
        }
        return super.use(world, user, hand);
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        if (context.getPlayer() != null && context.getPlayer().isSneaking() && isDirectional()) {
            if (!context.getWorld().isClient) {
                Direction dir = context.getSide();
                com.ic2port.fabric.v121.util.ItemNbt1206.putInt(context.getStack(), "direction", dir.ordinal());
                context.getPlayer().sendMessage(Text.translatable("message.ic2port.upgrade_direction",
                        Text.translatable("direction.ic2port." + dir.asString())), true);
            }
            return ActionResult.SUCCESS;
        }
        return super.useOnBlock(context);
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
        tooltip.add(Text.translatable("tooltip.ic2port.upgrade." + spec.type().name().toLowerCase(java.util.Locale.ROOT)));
        if (isDirectional() && com.ic2port.fabric.v121.util.ItemNbt1206.hasNbt(stack) && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains("direction")) {
            Direction dir = configuredDirection(stack, Direction.NORTH);
            tooltip.add(Text.translatable("tooltip.ic2port.upgrade_direction",
                    Text.translatable("direction.ic2port." + dir.asString())));
        }
    }
}
