package com.ic2port.fabric.v26.item;

import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.block.ScaffoldBlock1201;
import com.ic2port.fabric.v26.energy.CableBlock1201;
import com.ic2port.fabric.v26.special.CableAppearance1201;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * CF Sprayer: sprays construction foam (drawing from worn CF Pack first, then internal reserve).
 * Starts empty (0/256) when crafted and is refilled via Shift+Right-Click with CF cells or in a Canner.
 */
public final class CFSprayerItem1201 extends Item {
    public static final int MAX_FOAM = 256;
    private static final String NBT_FOAM = "cfFoam";

    public CFSprayerItem1201(Properties settings) {
        super(settings.stacksTo(1));
    }

    public static int getFoam(ItemStack stack) {
        CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
        if (nbt == null) return 0;
        return Math.max(0, Math.min(MAX_FOAM, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, NBT_FOAM)));
    }

    public static void setFoam(ItemStack stack, int foam) {
        int clamped = Math.max(0, Math.min(MAX_FOAM, foam));
        if (clamped == 0) {
            com.ic2port.fabric.v26.util.ItemNbt1206.remove(stack, NBT_FOAM);
        } else {
            com.ic2port.fabric.v26.util.ItemNbt1206.putInt(stack, NBT_FOAM, clamped);
        }
    }

    public static void addFoam(ItemStack stack, int delta) {
        setFoam(stack, getFoam(stack) + delta);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getFoam(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * getFoam(stack) / (float) MAX_FOAM);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x8FA8B8;
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        tooltip.add(Component.translatable("tooltip.ic2port.cf_foam", getFoam(stack), MAX_FOAM)
                .withStyle(ChatFormatting.GRAY));
    }

    private static boolean canModifyWithEvents(Level world, Player player, BlockPos pos) {
        return player == null || com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        BlockPos pos = clicked.relative(context.getClickedFace());
        Player player = context.getPlayer();
        if (player != null && player.isShiftKeyDown()) return InteractionResult.PASS;

        var clickedState = world.getBlockState(clicked);
        if (clickedState.getBlock() instanceof CableBlock1201
                && world.getBlockEntity(clicked) instanceof CableAppearance1201 cable) {
            if (cable.foamed) return InteractionResult.PASS;
            ItemStack chest = player != null ? player.getItemBySlot(EquipmentSlot.CHEST) : ItemStack.EMPTY;
            boolean usePack = chest.getItem() instanceof ElectricArmorItem1201 armor
                    && armor.spec().hasEffect(ArmorCatalog.Effect.CF_SUPPLY)
                    && ElectricArmorItem1201.getCfFoam(chest) >= 10;
            int foam = getFoam(context.getItemInHand());
            boolean creative = player != null && player.getAbilities().instabuild;
            if (!creative && !usePack && foam <= 0) return InteractionResult.FAIL;
            if (world.isClientSide()) return InteractionResult.SUCCESS;
            if (!canModifyWithEvents(world, player, clicked)) {
                return InteractionResult.FAIL;
            }
            if (clickedState.hasProperty(CableBlock1201.WATERLOGGED) && clickedState.getValue(CableBlock1201.WATERLOGGED)) {
                world.setBlock(clicked, clickedState.setValue(CableBlock1201.WATERLOGGED, false), Block.UPDATE_ALL);
            }
            cable.foamed = true;
            cable.update();
            if (!creative) {
                if (usePack) {
                    ElectricArmorItem1201.addCfFoam(chest, -Math.min(10, ElectricArmorItem1201.getCfFoam(chest)));
                } else {
                    addFoam(context.getItemInHand(), -1);
                }
            }
            return InteractionResult.SUCCESS;
        }
        boolean clickedScaffold = clickedState.getBlock()
                instanceof ScaffoldBlock1201;
        BlockPos targetPos = clickedScaffold ? clicked : pos;
        if (!clickedScaffold && !world.getBlockState(targetPos).canBeReplaced()) {
            return InteractionResult.PASS;
        }
        ItemStack chest = player != null ? player.getItemBySlot(EquipmentSlot.CHEST) : ItemStack.EMPTY;
        boolean usePack = chest.getItem() instanceof ElectricArmorItem1201 armor
                && armor.spec().hasEffect(ArmorCatalog.Effect.CF_SUPPLY)
                && ElectricArmorItem1201.getCfFoam(chest) >= 10;
        int foam = getFoam(context.getItemInHand());
        boolean creative = player != null && player.getAbilities().instabuild;
        if (!creative && !usePack && foam <= 0) return InteractionResult.FAIL;

        if (world.isClientSide()) return InteractionResult.SUCCESS;

        String clickedId = BuiltInRegistries.BLOCK.getKey(clickedState.getBlock()).getPath();
        boolean ironScaffold = clickedScaffold && clickedId.contains("iron");
        Block foamBlock = BuiltInRegistries.BLOCK.getValue(Identifier.parse(
                ironScaffold ? "ic2port:reinforced_construction_foam" : "ic2port:construction_foam"));
        if (foamBlock == Blocks.AIR) return InteractionResult.FAIL;

        if (clickedScaffold) {
            java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
            java.util.HashSet<Long> visited = new java.util.HashSet<>();
            queue.add(targetPos);
            visited.add(targetPos.asLong());
            int sprayed = 0;
            while (!queue.isEmpty() && sprayed < 8) {
                BlockPos cur = queue.poll();
                if (!world.hasChunkAt(cur)) continue;
                var curState = world.getBlockState(cur);
                if (curState.getBlock() != clickedState.getBlock()) continue;
                if (!canModifyWithEvents(world, player, cur)) continue;
                if (!creative && !(usePack && ElectricArmorItem1201.getCfFoam(chest) >= 10) && getFoam(context.getItemInHand()) <= 0) {
                    break;
                }
                if (!world.setBlockAndUpdate(cur, foamBlock.defaultBlockState())) continue;
                if (!creative) {
                    if (usePack && ElectricArmorItem1201.getCfFoam(chest) >= 10) {
                        ElectricArmorItem1201.addCfFoam(chest, -10);
                    } else if (getFoam(context.getItemInHand()) > 0) {
                        addFoam(context.getItemInHand(), -1);
                    }
                }
                sprayed++;
                for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                    BlockPos next = cur.relative(dir);
                    if (visited.add(next.asLong()) && world.hasChunkAt(next)
                            && world.getBlockState(next).getBlock() == clickedState.getBlock()) {
                        queue.add(next);
                    }
                }
            }
            return sprayed > 0 ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        }
        if (!canModifyWithEvents(world, player, targetPos)) {
            return InteractionResult.FAIL;
        }
        if (!world.setBlockAndUpdate(targetPos, foamBlock.defaultBlockState())) return InteractionResult.FAIL; /* LOW-CF */
        if (!creative) {
            if (usePack) {
                ElectricArmorItem1201.addCfFoam(chest, -Math.min(10, ElectricArmorItem1201.getCfFoam(chest)));
            } else {
                addFoam(context.getItemInHand(), -1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!user.isShiftKeyDown()) return com.ic2port.fabric.v26.util.Res121.pass(stack);
        if (world.isClientSide()) return com.ic2port.fabric.v26.util.Res121.success(stack);
        ItemStack chest = user.getItemBySlot(EquipmentSlot.CHEST);
        boolean packNeeds = chest.getItem() instanceof ElectricArmorItem1201 armor
                && armor.spec().hasEffect(ArmorCatalog.Effect.CF_SUPPLY)
                && ElectricArmorItem1201.getCfFoam(chest) < 2560;
        boolean sprayerNeeds = getFoam(stack) < MAX_FOAM;
        if (!packNeeds && !sprayerNeeds) return com.ic2port.fabric.v26.util.Res121.pass(stack);
        for (int i = 0; i < user.getInventory().getContainerSize(); i++) {
            ItemStack inv = user.getInventory().getItem(i);
            boolean fixedCf = (inv.is(ModItems1201.byId("construction_foam_cell"))
                    || inv.is(ModItems1201.byId("cf_cell")))
                    && "ic2port:construction_foam".equals(
                            BuiltInRegistries.FLUID.getKey(FluidCellItem1201.fluid(inv).getFluid()).toString());
            boolean univCf = false;
            if (FluidCellItem1201.isUniversalCell(inv)) {
                var fv = FluidCellItem1201.fluid(inv);
                univCf = !fv.isBlank() && FluidCellItem1201.amountMb(inv) >= 1000 && "ic2port:construction_foam".equals(
                        BuiltInRegistries.FLUID.getKey(fv.getFluid()).toString());
            }
            if (fixedCf || univCf) {
                if (!user.getAbilities().instabuild) {
                    if (univCf) {
                        ItemStack empty = inv.copyWithCount(1);
                        inv.shrink(1);
                        FluidCellItem1201.clearFluid(empty);
                        if (!user.getInventory().add(empty)) com.ic2port.fabric.v26.util.World121.dropItem(user, empty, false, false);
                    } else {
                        inv.shrink(1);
                        ItemStack empty = new ItemStack(ModItems1201.byId("empty_cell"));
                        if (!user.getInventory().add(empty)) com.ic2port.fabric.v26.util.World121.dropItem(user, empty, false, false);
                    }
                }
                if (packNeeds) {
                    int before = ElectricArmorItem1201.getCfFoam(chest);
                    ElectricArmorItem1201.addCfFoam(chest, 640);
                    int added = ElectricArmorItem1201.getCfFoam(chest) - before;
                    int overflow = (640 - added) / 10;
                    if (overflow > 0 && sprayerNeeds) addFoam(stack, overflow);
                } else {
                    addFoam(stack, 64);
                }
                return com.ic2port.fabric.v26.util.Res121.consume(stack);
            }
        }
        return com.ic2port.fabric.v26.util.Res121.pass(stack);
    }

}
