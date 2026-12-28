package com.ic2port.fabric.v121.item;

import com.ic2port.fabric.v121.Ic2PortFabric1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.energy.CableBlock1201;
import com.ic2port.fabric.v121.special.CableAppearance1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Hand tools remain in the crafting grid and wear once per crafted batch; cutters also strip cable insulation in-world. */
public final class CraftingToolItem1201 extends Item {
    public CraftingToolItem1201(int uses) {
        this(uses, new Item.Settings().maxDamage(uses));
    }

    public CraftingToolItem1201(int uses, Item.Settings settings) {
        super(settings);
    }

    @Override public ItemStack getRecipeRemainder(ItemStack stack) {
        if (stack.getDamage() >= stack.getMaxDamage() - 1) return ItemStack.EMPTY;
        ItemStack remainder = stack.copyWithCount(1);
        remainder.setDamage(stack.getDamage() + 1);
        return remainder;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        ItemStack stack = context.getStack();
        String selfPath = Registries.ITEM.getId(stack.getItem()).getPath();
        if (!"cutter".equals(selfPath) && !"wire_cutter".equals(selfPath)) {
            return super.useOnBlock(context);
        }
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof CableBlock1201)) return ActionResult.PASS;
        if (world.getBlockEntity(pos) instanceof com.ic2port.fabric.v121.special.CableAppearance1201 app && (app.foamed || app.cover != null)) {
            return ActionResult.PASS;
        }
        String cablePath = Registries.BLOCK.getId(state.getBlock()).getPath();
        String nextPath = stripInsulationPath(cablePath);
        if (nextPath == null) return ActionResult.PASS;
        PlayerEntity player = context.getPlayer();
        if (player != null && !Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
            return ActionResult.FAIL;
        }
        if (world.isClient) return ActionResult.SUCCESS;
        if (!swapCableVariant(world, pos, nextPath)) return ActionResult.PASS;
        Item rubber = ModItems1201.byId("rubber");
        if (rubber != null) {
            Block.dropStack(world, pos, new ItemStack(rubber));
        }
        if (player != null && !player.getAbilities().creativeMode) {
            stack.damage(1, player, com.ic2port.fabric.v121.util.World121.slotForHand(context.getHand()));
        }
        world.playSound(null, pos, SoundEvents.ENTITY_SHEEP_SHEAR, SoundCategory.BLOCKS, 0.7f, 1.1f);
        return ActionResult.CONSUME;
    }

    public static String stripInsulationPath(String path) {
        return switch (path) {
            case "insulated_tin_cable" -> "tin_cable";
            case "insulated_copper_cable" -> "copper_cable";
            case "double_insulated_gold_cable" -> "insulated_gold_cable";
            case "insulated_gold_cable" -> "gold_cable";
            case "triple_insulated_iron_cable" -> "double_insulated_iron_cable";
            case "double_insulated_iron_cable" -> "insulated_hv_cable";
            case "insulated_hv_cable" -> "hv_cable";
            default -> null;
        };
    }

    public static String addInsulationPath(String path) {
        return switch (path) {
            case "tin_cable" -> "insulated_tin_cable";
            case "copper_cable" -> "insulated_copper_cable";
            case "gold_cable" -> "insulated_gold_cable";
            case "insulated_gold_cable" -> "double_insulated_gold_cable";
            case "hv_cable" -> "insulated_hv_cable";
            case "insulated_hv_cable" -> "double_insulated_iron_cable";
            case "double_insulated_iron_cable" -> "triple_insulated_iron_cable";
            default -> null;
        };
    }

    public static boolean swapCableVariant(World world, BlockPos pos, String nextBlockPath) {
        Block nextBlock = Registries.BLOCK.get(Identifier.of(Ic2PortFabric1201.MOD_ID, nextBlockPath));
        if (nextBlock == null || nextBlock == Blocks.AIR) return false;
        BlockState oldState = world.getBlockState(pos);
        boolean wasWaterlogged = oldState.contains(CableBlock1201.WATERLOGGED) && oldState.get(CableBlock1201.WATERLOGGED);
        NbtCompound savedAppearance = null;
        if (world.getBlockEntity(pos) instanceof CableAppearance1201 app) {
            savedAppearance = app.createNbt(world.getRegistryManager());
        }
        BlockState nextState = nextBlock.getDefaultState();
        if (nextState.contains(CableBlock1201.WATERLOGGED)) {
            nextState = nextState.with(CableBlock1201.WATERLOGGED, wasWaterlogged);
        }
        world.setBlockState(pos, nextState, Block.NOTIFY_ALL);
        if (savedAppearance != null && world.getBlockEntity(pos) instanceof CableAppearance1201 newApp) {
            com.ic2port.fabric.v121.util.View121.readBlockEntity(newApp, savedAppearance, world.getRegistryManager());
            if ("tin_cable".equals(nextBlockPath) || "copper_cable".equals(nextBlockPath)
                    || "gold_cable".equals(nextBlockPath) || "hv_cable".equals(nextBlockPath)) {
                newApp.color = 0xffffff;
            }
            newApp.update();
        }
        CableBlock1201.refreshConnections(world, pos);
        return true;
    }
}
