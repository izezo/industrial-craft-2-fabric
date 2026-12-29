package com.ic2port.fabric.v114.item;

import com.ic2port.fabric.v114.ModItems1201;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Filled fuel can: refuels worn or offhand fuel Jetpack or burns in generators. */
public final class FuelCanItem1201 extends Item {
    public static final int FUEL_PER_CAN = 1_000;

    public FuelCanItem1201(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        ItemStack target = user.getEquippedStack(EquipmentSlot.CHEST);
        String targetPath = target.isEmpty() ? "" : Reg119.ITEM.getId(target.getItem()).getPath();
        boolean acceptsFuel = "jetpack".equals(targetPath)
                || (ElectricArmorItem1201.isJetpackAttached(target)
                        && !ElectricArmorItem1201.isAttachedElectricJetpack(target));
        if (!acceptsFuel || ElectricArmorItem1201.getFuel(target) > 30_000 - (FUEL_PER_CAN / 2)) {
            ItemStack other = user.getStackInHand(hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND);
            String otherPath = other.isEmpty() ? "" : Reg119.ITEM.getId(other.getItem()).getPath();
            boolean otherAccepts = "jetpack".equals(otherPath)
                    || (ElectricArmorItem1201.isJetpackAttached(other)
                            && !ElectricArmorItem1201.isAttachedElectricJetpack(other));
            if (!otherAccepts || ElectricArmorItem1201.getFuel(other) > 30_000 - (FUEL_PER_CAN / 2)) {
                return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
            }
            target = other;
        }
        if (world.isClient) return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
        ElectricArmorItem1201.addFuel(target, FUEL_PER_CAN);
        if (!user.abilities.creativeMode) {
            stack.decrement(1);
            Item emptyCan = ModItems1201.byId("fuel_can_empty");
            if (emptyCan != null) com.ic2port.fabric.v114.util.Misc116.offerOrDrop(user.inventory, new ItemStack(emptyCan));
        }
        return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
    }
}
