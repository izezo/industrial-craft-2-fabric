package com.ic2port.fabric.v114.item;

import com.ic2port.core.machine.UpgradeCatalog;
import net.minecraft.client.item.TooltipContext;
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
        switch (spec.type()) {
    case EJECTOR:
    case ADVANCED_EJECTOR:
    case PULLING:
    case ADVANCED_PULLING:
    case FLUID_EJECTOR:
    case ADVANCED_FLUID_EJECTOR:
    case FLUID_PULLING:
    case ADVANCED_FLUID_PULLING:
return true;
    default:
return false;
}
    }

    public static Direction configuredDirection(ItemStack stack, Direction fallback) {
        if (!stack.isEmpty() && stack.hasTag() && stack.getTag().contains("direction")) {
            int ord = stack.getTag().getInt("direction");
            if (ord >= 0 && ord < 6) return Direction.byId(ord);
        }
        return fallback;
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.isSneaking() && isDirectional() && stack.hasTag() && stack.getTag().contains("direction")) {
            if (!world.isClient) {
                stack.removeSubTag("direction");
                if (stack.getTag() != null && stack.getTag().isEmpty()) {
                    stack.setTag(null);
                }
            }
            return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
        }
        return super.use(world, user, hand);
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        if (context.getPlayer() != null && context.getPlayer().isSneaking() && isDirectional()) {
            if (!context.getWorld().isClient) {
                Direction dir = context.getSide();
                context.getStack().getOrCreateTag().putInt("direction", dir.ordinal());
                context.getPlayer().addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.upgrade_direction",
                        com.ic2port.fabric.v114.util.Text119.translatable("direction.ic2port." + dir.getName())), true);
            }
            return ActionResult.SUCCESS;
        }
        return super.useOnBlock(context);
    }

    @Override public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.upgrade." + spec.type().name().toLowerCase(java.util.Locale.ROOT)));
        if (isDirectional() && stack.hasTag() && stack.getTag().contains("direction")) {
            Direction dir = configuredDirection(stack, Direction.NORTH);
            tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.upgrade_direction",
                    com.ic2port.fabric.v114.util.Text119.translatable("direction.ic2port." + dir.getName())));
        }
    }
}
