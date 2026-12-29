package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.ModItems1201;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Filled fuel can: refuels worn or offhand fuel Jetpack or burns in generators. */
public final class FuelCanItem1201 extends Item {
    public static final int FUEL_PER_CAN = 1_000;

    public FuelCanItem1201(Properties settings) {
        super(settings);
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        ItemStack target = user.getItemBySlot(EquipmentSlot.CHEST);
        String targetPath = target.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(target.getItem()).getPath();
        boolean acceptsFuel = "jetpack".equals(targetPath)
                || (ElectricArmorItem1201.isJetpackAttached(target)
                        && !ElectricArmorItem1201.isAttachedElectricJetpack(target));
        if (!acceptsFuel || ElectricArmorItem1201.getFuel(target) > 30_000 - (FUEL_PER_CAN / 2)) {
            ItemStack other = user.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            String otherPath = other.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(other.getItem()).getPath();
            boolean otherAccepts = "jetpack".equals(otherPath)
                    || (ElectricArmorItem1201.isJetpackAttached(other)
                            && !ElectricArmorItem1201.isAttachedElectricJetpack(other));
            if (!otherAccepts || ElectricArmorItem1201.getFuel(other) > 30_000 - (FUEL_PER_CAN / 2)) {
                return com.ic2port.fabric.v26.util.Res121.pass(stack);
            }
            target = other;
        }
        if (world.isClientSide()) return com.ic2port.fabric.v26.util.Res121.success(stack);
        ElectricArmorItem1201.addFuel(target, FUEL_PER_CAN);
        if (!user.getAbilities().instabuild) {
            stack.shrink(1);
            Item emptyCan = ModItems1201.byId("fuel_can_empty");
            if (emptyCan != null) com.ic2port.fabric.v26.util.World121.giveBack(user, new ItemStack(emptyCan));
        }
        return com.ic2port.fabric.v26.util.Res121.success(stack);
    }
}
