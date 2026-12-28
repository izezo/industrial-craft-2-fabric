package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.energy.CableBlock1201;
import com.ic2port.fabric.v26.special.CableAppearance1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Hand tools remain in the crafting grid and wear once per crafted batch; cutters also strip cable insulation in-world. */
public final class CraftingToolItem1201 extends Item {
    public CraftingToolItem1201(int uses) {
        this(uses, new Item.Properties().durability(uses));
    }

    public CraftingToolItem1201(int uses, Item.Properties settings) {
        super(settings);
    }

    @Override public net.minecraft.world.item.ItemStackTemplate getCraftingRemainder(ItemStack stack) {
        if (stack.getDamageValue() >= stack.getMaxDamage() - 1) return null;
        ItemStack remainder = stack.copyWithCount(1);
        remainder.setDamageValue(stack.getDamageValue() + 1);
        return net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(remainder);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        String selfPath = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (!"cutter".equals(selfPath) && !"wire_cutter".equals(selfPath)) {
            return super.useOn(context);
        }
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof CableBlock1201)) return InteractionResult.PASS;
        if (world.getBlockEntity(pos) instanceof com.ic2port.fabric.v26.special.CableAppearance1201 app && (app.foamed || app.cover != null)) {
            return InteractionResult.PASS;
        }
        String cablePath = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        String nextPath = stripInsulationPath(cablePath);
        if (nextPath == null) return InteractionResult.PASS;
        Player player = context.getPlayer();
        if (player != null && !Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClientSide() ? null : world.getBlockEntity(pos))) {
            return InteractionResult.FAIL;
        }
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        if (!swapCableVariant(world, pos, nextPath)) return InteractionResult.PASS;
        Item rubber = ModItems1201.byId("rubber");
        if (rubber != null) {
            Block.popResource(world, pos, new ItemStack(rubber));
        }
        if (player != null && !player.getAbilities().instabuild) {
            stack.hurtAndBreak(1, player, com.ic2port.fabric.v26.util.World121.slotForHand(context.getHand()));
        }
        world.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.7f, 1.1f);
        return InteractionResult.CONSUME;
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

    public static boolean swapCableVariant(Level world, BlockPos pos, String nextBlockPath) {
        Block nextBlock = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, nextBlockPath));
        if (nextBlock == null || nextBlock == Blocks.AIR) return false;
        BlockState oldState = world.getBlockState(pos);
        boolean wasWaterlogged = oldState.hasProperty(CableBlock1201.WATERLOGGED) && oldState.getValue(CableBlock1201.WATERLOGGED);
        CompoundTag savedAppearance = null;
        if (world.getBlockEntity(pos) instanceof CableAppearance1201 app) {
            savedAppearance = app.saveWithoutMetadata(world.registryAccess());
        }
        BlockState nextState = nextBlock.defaultBlockState();
        if (nextState.hasProperty(CableBlock1201.WATERLOGGED)) {
            nextState = nextState.setValue(CableBlock1201.WATERLOGGED, wasWaterlogged);
        }
        world.setBlock(pos, nextState, Block.UPDATE_ALL);
        if (savedAppearance != null && world.getBlockEntity(pos) instanceof CableAppearance1201 newApp) {
            com.ic2port.fabric.v26.util.View121.readBlockEntity(newApp, savedAppearance, world.registryAccess());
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
