package com.ic2port.fabric.v1201.item;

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
        return switch (spec.type()) {
            case EJECTOR, ADVANCED_EJECTOR, PULLING, ADVANCED_PULLING,
                    FLUID_EJECTOR, ADVANCED_FLUID_EJECTOR, FLUID_PULLING, ADVANCED_FLUID_PULLING -> true;
            default -> false;
        };
    }

    public static Direction configuredDirection(ItemStack stack, Direction fallback) {
        if (!stack.isEmpty() && stack.hasNbt() && stack.getNbt().contains("direction")) {
            int ord = stack.getNbt().getInt("direction");
            if (ord >= 0 && ord < 6) return Direction.byId(ord);
        }
        return fallback;
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.isSneaking() && isDirectional() && stack.hasNbt() && stack.getNbt().contains("direction")) {
            if (!world.isClient) {
                stack.removeSubNbt("direction");
                if (stack.getNbt() != null && stack.getNbt().isEmpty()) {
                    stack.setNbt(null);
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
                context.getStack().getOrCreateNbt().putInt("direction", dir.ordinal());
                context.getPlayer().sendMessage(Text.translatable("message.ic2port.upgrade_direction",
                        Text.translatable("direction.ic2port." + dir.getName())), true);
            }
            return ActionResult.SUCCESS;
        }
        return super.useOnBlock(context);
    }

    @Override public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("tooltip.ic2port.upgrade." + spec.type().name().toLowerCase(java.util.Locale.ROOT)));
        if (isDirectional() && stack.hasNbt() && stack.getNbt().contains("direction")) {
            Direction dir = configuredDirection(stack, Direction.NORTH);
            tooltip.add(Text.translatable("tooltip.ic2port.upgrade_direction",
                    Text.translatable("direction.ic2port." + dir.getName())));
        }
    }
}
