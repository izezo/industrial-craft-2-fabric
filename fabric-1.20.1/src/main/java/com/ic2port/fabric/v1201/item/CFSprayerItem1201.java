package com.ic2port.fabric.v1201.item;

import net.minecraft.block.Block;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.registry.Registries;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * CF Sprayer: sprays construction foam (drawing from worn CF Pack first, then internal reserve).
 */
public final class CFSprayerItem1201 extends Item {
    private static final int MAX_FOAM = 256;

    public CFSprayerItem1201(Settings settings) {
        super(settings.maxDamage(MAX_FOAM));
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos clicked = context.getBlockPos();
        BlockPos pos = clicked.offset(context.getSide());
        PlayerEntity player = context.getPlayer();
        if (player != null && player.isSneaking()) return ActionResult.PASS;

        var clickedState = world.getBlockState(clicked);
        if (clickedState.getBlock() instanceof com.ic2port.fabric.v1201.energy.CableBlock1201
                && world.getBlockEntity(clicked) instanceof com.ic2port.fabric.v1201.special.CableAppearance1201 cable) {
            if (cable.foamed) return ActionResult.PASS;
            ItemStack chest = player != null ? player.getEquippedStack(EquipmentSlot.CHEST) : ItemStack.EMPTY;
            boolean usePack = chest.getItem() instanceof ElectricArmorItem1201 armor
                    && armor.spec().hasEffect(com.ic2port.core.armor.ArmorCatalog.Effect.CF_SUPPLY)
                    && ElectricArmorItem1201.getCfFoam(chest) > 0;
            int damage = context.getStack().getDamage();
            boolean creative = player != null && player.getAbilities().creativeMode;
            if (!creative && !usePack && damage >= MAX_FOAM) return ActionResult.FAIL;
            if (world.isClient) return ActionResult.SUCCESS;
            if (player != null && (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, clicked))) {
                return ActionResult.FAIL;
            }
            cable.foamed = true;
            cable.update();
            if (!creative) {
                if (usePack) {
                    ElectricArmorItem1201.addCfFoam(chest, -Math.min(10, ElectricArmorItem1201.getCfFoam(chest)));
                } else {
                    context.getStack().setDamage(damage + 1);
                }
            }
            return ActionResult.SUCCESS;
        }
        boolean clickedScaffold = clickedState.getBlock()
                instanceof com.ic2port.fabric.v1201.block.ScaffoldBlock1201;
        BlockPos targetPos = clickedScaffold ? clicked : pos;
        if (!clickedScaffold && !world.getBlockState(targetPos).isAir()) {
            return ActionResult.PASS;
        }
        ItemStack chest = player != null ? player.getEquippedStack(EquipmentSlot.CHEST) : ItemStack.EMPTY;
        boolean usePack = chest.getItem() instanceof ElectricArmorItem1201 armor
                && armor.spec().hasEffect(com.ic2port.core.armor.ArmorCatalog.Effect.CF_SUPPLY)
                && ElectricArmorItem1201.getCfFoam(chest) > 0;
        int damage = context.getStack().getDamage();
        boolean creative = player != null && player.getAbilities().creativeMode;
        if (!creative && !usePack && damage >= MAX_FOAM) return ActionResult.FAIL;

        if (world.isClient) return ActionResult.SUCCESS;

        String clickedId = Registries.BLOCK.getId(clickedState.getBlock()).getPath();
        boolean ironScaffold = clickedScaffold && clickedId.contains("iron");
        Block foam = Registries.BLOCK.get(new Identifier(
                ironScaffold ? "ic2port:reinforced_construction_foam" : "ic2port:construction_foam"));
        if (foam == net.minecraft.block.Blocks.AIR) return ActionResult.FAIL;

        if (player != null && (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, targetPos))) {
            return ActionResult.FAIL;
        }
        world.setBlockState(targetPos, foam.getDefaultState());
        if (!creative) {
            if (usePack) {
                ElectricArmorItem1201.addCfFoam(chest, -Math.min(10, ElectricArmorItem1201.getCfFoam(chest)));
            } else {
                context.getStack().setDamage(damage + 1);
            }
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public net.minecraft.util.TypedActionResult<ItemStack> use(World world, PlayerEntity user, net.minecraft.util.Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!user.isSneaking()) return net.minecraft.util.TypedActionResult.pass(stack);
        if (world.isClient) return net.minecraft.util.TypedActionResult.success(stack);
        ItemStack chest = user.getEquippedStack(EquipmentSlot.CHEST);
        boolean packNeeds = chest.getItem() instanceof ElectricArmorItem1201 armor
                && armor.spec().hasEffect(com.ic2port.core.armor.ArmorCatalog.Effect.CF_SUPPLY)
                && ElectricArmorItem1201.getCfFoam(chest) < 2560;
        boolean sprayerNeeds = stack.getDamage() > 0;
        if (!packNeeds && !sprayerNeeds) return net.minecraft.util.TypedActionResult.pass(stack);
        for (int i = 0; i < user.getInventory().size(); i++) {
            ItemStack inv = user.getInventory().getStack(i);
            boolean fixedCf = inv.isOf(com.ic2port.fabric.v1201.ModItems1201.byId("construction_foam_cell"));
            boolean univCf = false;
            if (inv.isOf(com.ic2port.fabric.v1201.ModItems1201.byId("universal_fluid_cell"))) {
                var fv = FluidCellItem1201.fluid(inv);
                univCf = !fv.isBlank() && "ic2port:construction_foam".equals(
                        Registries.FLUID.getId(fv.getFluid()).toString());
            }
            if (fixedCf || univCf) {
                if (!user.getAbilities().creativeMode) {
                    if (univCf) {
                        ItemStack empty = inv.copyWithCount(1);
                        inv.decrement(1);
                        FluidCellItem1201.clearFluid(empty);
                        if (!user.getInventory().insertStack(empty)) user.dropItem(empty, false);
                    } else {
                        inv.decrement(1);
                        ItemStack empty = new ItemStack(com.ic2port.fabric.v1201.ModItems1201.byId("empty_cell"));
                        if (!user.getInventory().insertStack(empty)) user.dropItem(empty, false);
                    }
                }
                if (packNeeds) {
                    ElectricArmorItem1201.addCfFoam(chest, 640);
                } else {
                    stack.setDamage(Math.max(0, stack.getDamage() - 64));
                }
                return net.minecraft.util.TypedActionResult.consume(stack);
            }
        }
        return net.minecraft.util.TypedActionResult.pass(stack);
    }

    @Override
    public boolean canRepair(net.minecraft.item.ItemStack stack, net.minecraft.item.ItemStack ingredient) {
        return ingredient.isOf(com.ic2port.fabric.v1201.ModItems1201.byId("construction_foam_cell"));
    }
}
