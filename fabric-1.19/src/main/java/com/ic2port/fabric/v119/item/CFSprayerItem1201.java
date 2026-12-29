package com.ic2port.fabric.v119.item;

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
import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v119.ModItems1201;
import com.ic2port.fabric.v119.block.ScaffoldBlock1201;
import com.ic2port.fabric.v119.energy.CableBlock1201;
import com.ic2port.fabric.v119.special.CableAppearance1201;
import net.minecraft.block.Blocks;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import java.util.List;

/**
 * CF Sprayer: sprays construction foam (drawing from worn CF Pack first, then internal reserve).
 * Starts empty (0/256) when crafted and is refilled via Shift+Right-Click with CF cells or in a Canner.
 */
public final class CFSprayerItem1201 extends Item {
    public static final int MAX_FOAM = 256;
    private static final String NBT_FOAM = "cfFoam";

    public CFSprayerItem1201(Settings settings) {
        super(settings.maxCount(1));
    }

    public static int getFoam(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        if (nbt == null) return 0;
        return Math.max(0, Math.min(MAX_FOAM, nbt.getInt(NBT_FOAM)));
    }

    public static void setFoam(ItemStack stack, int foam) {
        int clamped = Math.max(0, Math.min(MAX_FOAM, foam));
        if (clamped == 0) {
            if (stack.getNbt() != null) {
                stack.getNbt().remove(NBT_FOAM);
                if (stack.getNbt().isEmpty()) stack.setNbt(null);
            }
        } else {
            stack.getOrCreateNbt().putInt(NBT_FOAM, clamped);
        }
    }

    public static void addFoam(ItemStack stack, int delta) {
        setFoam(stack, getFoam(stack) + delta);
    }

    @Override
    public boolean isItemBarVisible(ItemStack stack) {
        return getFoam(stack) > 0;
    }

    @Override
    public int getItemBarStep(ItemStack stack) {
        return Math.round(13.0f * getFoam(stack) / (float) MAX_FOAM);
    }

    @Override
    public int getItemBarColor(ItemStack stack) {
        return 0x8FA8B8;
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("tooltip.ic2port.cf_foam", getFoam(stack), MAX_FOAM)
                .formatted(Formatting.GRAY));
    }

    private static boolean canModifyWithEvents(World world, PlayerEntity player, BlockPos pos) {
        return player == null || com.ic2port.fabric.v119.Ic2PortFabric1201.canModifyWorld(world, player, pos);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos clicked = context.getBlockPos();
        BlockPos pos = clicked.offset(context.getSide());
        PlayerEntity player = context.getPlayer();
        if (player != null && player.isSneaking()) return ActionResult.PASS;

        var clickedState = world.getBlockState(clicked);
        if (clickedState.getBlock() instanceof CableBlock1201
                && world.getBlockEntity(clicked) instanceof CableAppearance1201 cable) {
            if (cable.foamed) return ActionResult.PASS;
            ItemStack chest = player != null ? player.getEquippedStack(EquipmentSlot.CHEST) : ItemStack.EMPTY;
            boolean usePack = chest.getItem() instanceof ElectricArmorItem1201 armor
                    && armor.spec().hasEffect(ArmorCatalog.Effect.CF_SUPPLY)
                    && ElectricArmorItem1201.getCfFoam(chest) >= 10;
            int foam = getFoam(context.getStack());
            boolean creative = player != null && player.getAbilities().creativeMode;
            if (!creative && !usePack && foam <= 0) return ActionResult.FAIL;
            if (world.isClient) return ActionResult.SUCCESS;
            if (!canModifyWithEvents(world, player, clicked)) {
                return ActionResult.FAIL;
            }
            if (clickedState.contains(CableBlock1201.WATERLOGGED) && clickedState.get(CableBlock1201.WATERLOGGED)) {
                world.setBlockState(clicked, clickedState.with(CableBlock1201.WATERLOGGED, false), Block.NOTIFY_ALL);
            }
            cable.foamed = true;
            cable.update();
            if (!creative) {
                if (usePack) {
                    ElectricArmorItem1201.addCfFoam(chest, -Math.min(10, ElectricArmorItem1201.getCfFoam(chest)));
                } else {
                    addFoam(context.getStack(), -1);
                }
            }
            return ActionResult.SUCCESS;
        }
        boolean clickedScaffold = clickedState.getBlock()
                instanceof ScaffoldBlock1201;
        BlockPos targetPos = clickedScaffold ? clicked : pos;
        if (!clickedScaffold && !world.getBlockState(targetPos).isReplaceable()) {
            return ActionResult.PASS;
        }
        ItemStack chest = player != null ? player.getEquippedStack(EquipmentSlot.CHEST) : ItemStack.EMPTY;
        boolean usePack = chest.getItem() instanceof ElectricArmorItem1201 armor
                && armor.spec().hasEffect(ArmorCatalog.Effect.CF_SUPPLY)
                && ElectricArmorItem1201.getCfFoam(chest) >= 10;
        int foam = getFoam(context.getStack());
        boolean creative = player != null && player.getAbilities().creativeMode;
        if (!creative && !usePack && foam <= 0) return ActionResult.FAIL;

        if (world.isClient) return ActionResult.SUCCESS;

        String clickedId = Registries.BLOCK.getId(clickedState.getBlock()).getPath();
        boolean ironScaffold = clickedScaffold && clickedId.contains("iron");
        Block foamBlock = Registries.BLOCK.get(new Identifier(
                ironScaffold ? "ic2port:reinforced_construction_foam" : "ic2port:construction_foam"));
        if (foamBlock == Blocks.AIR) return ActionResult.FAIL;

        if (clickedScaffold) {
            java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
            java.util.HashSet<Long> visited = new java.util.HashSet<>();
            queue.add(targetPos);
            visited.add(targetPos.asLong());
            int sprayed = 0;
            while (!queue.isEmpty() && sprayed < 8) {
                BlockPos cur = queue.poll();
                if (!world.isChunkLoaded(cur)) continue;
                var curState = world.getBlockState(cur);
                if (curState.getBlock() != clickedState.getBlock()) continue;
                if (!canModifyWithEvents(world, player, cur)) continue;
                if (!creative && !(usePack && ElectricArmorItem1201.getCfFoam(chest) >= 10) && getFoam(context.getStack()) <= 0) {
                    break;
                }
                if (!world.setBlockState(cur, foamBlock.getDefaultState())) continue;
                if (!creative) {
                    if (usePack && ElectricArmorItem1201.getCfFoam(chest) >= 10) {
                        ElectricArmorItem1201.addCfFoam(chest, -10);
                    } else if (getFoam(context.getStack()) > 0) {
                        addFoam(context.getStack(), -1);
                    }
                }
                sprayed++;
                for (net.minecraft.util.math.Direction dir : net.minecraft.util.math.Direction.values()) {
                    BlockPos next = cur.offset(dir);
                    if (visited.add(next.asLong()) && world.isChunkLoaded(next)
                            && world.getBlockState(next).getBlock() == clickedState.getBlock()) {
                        queue.add(next);
                    }
                }
            }
            return sprayed > 0 ? ActionResult.SUCCESS : ActionResult.FAIL;
        }
        if (!canModifyWithEvents(world, player, targetPos)) {
            return ActionResult.FAIL;
        }
        if (!world.setBlockState(targetPos, foamBlock.getDefaultState())) return ActionResult.FAIL; /* LOW-CF */
        if (!creative) {
            if (usePack) {
                ElectricArmorItem1201.addCfFoam(chest, -Math.min(10, ElectricArmorItem1201.getCfFoam(chest)));
            } else {
                addFoam(context.getStack(), -1);
            }
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!user.isSneaking()) return TypedActionResult.pass(stack);
        if (world.isClient) return TypedActionResult.success(stack);
        ItemStack chest = user.getEquippedStack(EquipmentSlot.CHEST);
        boolean packNeeds = chest.getItem() instanceof ElectricArmorItem1201 armor
                && armor.spec().hasEffect(ArmorCatalog.Effect.CF_SUPPLY)
                && ElectricArmorItem1201.getCfFoam(chest) < 2560;
        boolean sprayerNeeds = getFoam(stack) < MAX_FOAM;
        if (!packNeeds && !sprayerNeeds) return TypedActionResult.pass(stack);
        for (int i = 0; i < user.getInventory().size(); i++) {
            ItemStack inv = user.getInventory().getStack(i);
            boolean fixedCf = (inv.isOf(ModItems1201.byId("construction_foam_cell"))
                    || inv.isOf(ModItems1201.byId("cf_cell")))
                    && "ic2port:construction_foam".equals(
                            Registries.FLUID.getId(FluidCellItem1201.fluid(inv).getFluid()).toString());
            boolean univCf = false;
            if (FluidCellItem1201.isUniversalCell(inv)) {
                var fv = FluidCellItem1201.fluid(inv);
                univCf = !fv.isBlank() && FluidCellItem1201.amountMb(inv) >= 1000 && "ic2port:construction_foam".equals(
                        Registries.FLUID.getId(fv.getFluid()).toString());
            }
            if (fixedCf || univCf) {
                if (!user.getAbilities().creativeMode) {
                    if (univCf) {
                        ItemStack empty = com.ic2port.fabric.v119.util.Misc119.copyWithCount(inv, 1);
                        inv.decrement(1);
                        FluidCellItem1201.clearFluid(empty);
                        if (!user.getInventory().insertStack(empty)) user.dropItem(empty, false);
                    } else {
                        inv.decrement(1);
                        ItemStack empty = new ItemStack(ModItems1201.byId("empty_cell"));
                        if (!user.getInventory().insertStack(empty)) user.dropItem(empty, false);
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
                return TypedActionResult.consume(stack);
            }
        }
        return TypedActionResult.pass(stack);
    }

    @Override
    public boolean canRepair(ItemStack stack, ItemStack ingredient) {
        return ingredient.isOf(ModItems1201.byId("construction_foam_cell"))
                || ingredient.isOf(ModItems1201.byId("cf_cell"));
    }
}
