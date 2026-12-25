package com.ic2port.fabric.v26.item;

import com.ic2port.core.machine.UpgradeCatalog;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Machine upgrade item; directional transfer upgrades bind to clicked faces via sneak-use. */
public final class UpgradeItem1201 extends Item {
    private final UpgradeCatalog.UpgradeSpec spec;

    public UpgradeItem1201(Properties settings, UpgradeCatalog.UpgradeSpec spec) {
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
        if (!stack.isEmpty() && com.ic2port.fabric.v26.util.ItemNbt1206.hasNbt(stack) && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("direction")) {
            int ord = com.ic2port.fabric.v26.util.Nbt121.getInt(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "direction");
            if (ord >= 0 && ord < 6) return Direction.from3DDataValue(ord);
        }
        return fallback;
    }

    @Override public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user.isShiftKeyDown() && isDirectional() && com.ic2port.fabric.v26.util.ItemNbt1206.hasNbt(stack) && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("direction")) {
            if (!world.isClientSide()) {
                com.ic2port.fabric.v26.util.ItemNbt1206.remove(stack, "direction");
                if (com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).isEmpty()) {
                    com.ic2port.fabric.v26.util.ItemNbt1206.set(stack, null);
                }
            }
            return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
        }
        return super.use(world, user, hand);
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown() && isDirectional()) {
            if (!context.getLevel().isClientSide()) {
                Direction dir = context.getClickedFace();
                com.ic2port.fabric.v26.util.ItemNbt1206.putInt(context.getItemInHand(), "direction", dir.ordinal());
                context.getPlayer().sendOverlayMessage(Component.translatable("message.ic2port.upgrade_direction",
                        Component.translatable("direction.ic2port." + dir.getSerializedName())));
            }
            return InteractionResult.SUCCESS;
        }
        return super.useOn(context);
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        tooltip.add(Component.translatable("tooltip.ic2port.upgrade." + spec.type().name().toLowerCase(java.util.Locale.ROOT)));
        if (isDirectional() && com.ic2port.fabric.v26.util.ItemNbt1206.hasNbt(stack) && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("direction")) {
            Direction dir = configuredDirection(stack, Direction.NORTH);
            tooltip.add(Component.translatable("tooltip.ic2port.upgrade_direction",
                    Component.translatable("direction.ic2port." + dir.getSerializedName())));
        }
    }
}
