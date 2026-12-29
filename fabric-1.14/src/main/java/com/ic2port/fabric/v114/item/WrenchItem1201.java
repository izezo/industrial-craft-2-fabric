package com.ic2port.fabric.v114.item;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.config.Ic2Config1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v114.energy.StorageBlock1201;
import com.ic2port.fabric.v114.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v114.energy.TransformerBlock1201;
import com.ic2port.fabric.v114.machine.GeneratorBlock1201;
import com.ic2port.fabric.v114.machine.ProcessingMachineBlock1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.ModSounds1201;
import com.ic2port.fabric.v114.crop.CropBlockEntity1201;
import com.ic2port.fabric.v114.fluid.TankBlockEntity1201;
import com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v114.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v114.special.CableAppearance1201;
import com.ic2port.fabric.v114.special.CfWallBlockEntity1201;
import com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;

/**
 * Rotates a machine/storage/transformer when used, and dismantles it when
 * sneaking. Retains configured fraction of stored EU inside dismantled
 * storage block items.
 */
public class WrenchItem1201 extends Item {
    public WrenchItem1201(Settings settings) {
        super(settings);
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (player == null) return ActionResult.PASS;
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        if (world.isClient) {
            BlockState state = world.getBlockState(pos);
            boolean wrenchable = world.getBlockEntity(pos) != null
                    && !(world.getBlockEntity(pos) instanceof CropBlockEntity1201)
                    && !(world.getBlockEntity(pos) instanceof CfWallBlockEntity1201)
                    && !(world.getBlockEntity(pos) instanceof CableAppearance1201)
                    && "ic2port".equals(Reg119.BLOCK.getId(state.getBlock()).getNamespace());
            if (!wrenchable) {
                wrenchable = ModBlocks1201.machineId(state) != null
                        || ModBlocks1201.generatorId(state) != null
                        || ModBlocks1201.storageId(state) != null
                        || ModBlocks1201.transformerId(state) != null;
            }
            return wrenchable ? ActionResult.SUCCESS : ActionResult.PASS;
        }
        if (world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201) { SpecialMachineBlockEntity1201 special = (SpecialMachineBlockEntity1201) world.getBlockEntity(pos);
            if (special.isSafe() || special.isTrade() || special.isWirelessTrade()) {
                Block sb = special.getCachedState().getBlock();
                BlockHitResult bhr = new BlockHitResult(context.getHitPos(), context.getSide(), pos, false);
                if (sb instanceof com.ic2port.fabric.v114.special.SpecialMachineBlock1201) {
                    return ((com.ic2port.fabric.v114.special.SpecialMachineBlock1201) sb).onUse(
                            special.getCachedState(), world, pos, player, context.getHand(), bhr);
                }
                return com.ic2port.fabric.v114.util.Misc116.useBlock(sb, special.getCachedState(), world, pos, player, context.getHand(), bhr);
            }
        }
        boolean adminBypass = player != null && player.isCreative() && player.allowsPermissionLevel(2);
        if (world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201
                && "energy_o_mat".equals(((LogisticsBlockEntity1201) (world.getBlockEntity(pos))).machineId()) && !adminBypass && !((LogisticsBlockEntity1201) (world.getBlockEntity(pos))).ownedBy(player)) { LogisticsBlockEntity1201 log = (LogisticsBlockEntity1201) (world.getBlockEntity(pos)); 
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.locked"), true);
            return ActionResult.SUCCESS;
        }
        return wrench(world, pos, player, context.getStack(), context.getSide());
    }

    public static ActionResult wrench(World world, BlockPos pos, PlayerEntity player, ItemStack wrench) {
        return wrench(world, pos, player, wrench, null);
    }

    public static ActionResult wrench(World world, BlockPos pos, PlayerEntity player, ItemStack wrench, Direction hitSide) {
        if (player == null || !player.canModifyWorld() || !world.canPlayerModifyAt(player, pos)) {
            return ActionResult.FAIL;
        }
        BlockState state = world.getBlockState(pos);
        if (world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201) {
            SpecialMachineBlockEntity1201 special = (SpecialMachineBlockEntity1201) world.getBlockEntity(pos);
            if (special.isSafe() || special.isTrade() || special.isWirelessTrade()) {
                return ActionResult.PASS;
            }
        }
        boolean adminBypass = player.isCreative() && player.allowsPermissionLevel(2);
        if (world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201
                && "energy_o_mat".equals(((LogisticsBlockEntity1201) (world.getBlockEntity(pos))).machineId()) && !adminBypass && !((LogisticsBlockEntity1201) (world.getBlockEntity(pos))).ownedBy(player)) { LogisticsBlockEntity1201 log = (LogisticsBlockEntity1201) (world.getBlockEntity(pos)); 
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.locked"), true);
            return ActionResult.SUCCESS;
        }
        boolean isIc2Block = "ic2port".equals(Reg119.BLOCK.getId(state.getBlock()).getNamespace());
        String blockPath = Reg119.BLOCK.getId(state.getBlock()).getPath();
        if ("reinforced_door".equals(blockPath) || "rubber_log".equals(blockPath)
                || "rubber_log_wet".equals(blockPath) || "rubber_log_dry".equals(blockPath)) {
            return ActionResult.PASS;
        }
        boolean hasKnownType = isIc2Block
                || ModBlocks1201.machineId(state) != null
                || ModBlocks1201.generatorId(state) != null
                || ModBlocks1201.storageId(state) != null
                || ModBlocks1201.transformerId(state) != null;
        if (!hasKnownType) {
            return ActionResult.PASS;
        }
        BlockEntity entity = world.getBlockEntity(pos);
        boolean canAct = player.isSneaking()
                ? ((entity != null && isIc2Block
                        && !(entity instanceof CropBlockEntity1201)
                        && !(entity instanceof CfWallBlockEntity1201)
                        && !(entity instanceof CableAppearance1201))
                        || ModBlocks1201.machineId(state) != null
                        || ModBlocks1201.generatorId(state) != null
                        || ModBlocks1201.storageId(state) != null
                        || ModBlocks1201.transformerId(state) != null)
                : (state.contains(ProcessingMachineBlock1201.FACING)
                        || state.contains(GeneratorBlock1201.FACING)
                        || state.contains(StorageBlock1201.FACING)
                        || state.contains(TransformerBlock1201.FACING)
                        || state.contains(Properties.HORIZONTAL_FACING)
                        || state.contains(Properties.FACING));
        if (!canAct) {
            return ActionResult.PASS;
        }
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, entity)) {
            return ActionResult.FAIL;
        }
        boolean isElectric = wrench.getItem() instanceof ElectricWrenchItem1201;
        boolean useLossless = isElectric && player.isSneaking() && ElectricWrenchItem1201.isLossless(wrench);
        if (isElectric && !ElectricWrenchItem1201.hasCharge(wrench, useLossless)) {
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable(
                    "message.ic2port.wrench_needs_eu", ElectricWrenchItem1201.costFor(wrench, useLossless)), true);
            return ActionResult.SUCCESS;
        }
        ActionResult result;
        if (player.isSneaking()) {
            result = dismantle(world, pos, player, state, useLossless);
        } else if (state.contains(ProcessingMachineBlock1201.FACING)) {
            ProcessingMachineBlock1201.rotateFacing(world, pos, player);
            EnergyNetworkHooks1201.invalidate(world, pos);
            result = ActionResult.SUCCESS;
        } else if (state.contains(GeneratorBlock1201.FACING)) {
            GeneratorBlock1201.rotateFacing(world, pos, player);
            EnergyNetworkHooks1201.invalidate(world, pos);
            result = ActionResult.SUCCESS;
        } else if (state.contains(StorageBlock1201.FACING)) {
            if (state.getBlock() instanceof StorageBlock1201 && ((StorageBlock1201) (state.getBlock())).storageId().startsWith("chargepad_")) { StorageBlock1201 sb = (StorageBlock1201) (state.getBlock()); 
                Direction current = state.get(StorageBlock1201.FACING);
                Direction next = (hitSide != null && hitSide.getAxis().isHorizontal() && hitSide != current)
                        ? hitSide : (current.getAxis().isHorizontal() ? current.rotateYClockwise() : Direction.NORTH);
                world.setBlockState(pos, state.with(StorageBlock1201.FACING, next), 3);
            } else {
                rotate6WayFacing(world, pos, StorageBlock1201.FACING, hitSide);
            }
            EnergyNetworkHooks1201.invalidate(world, pos);
            result = ActionResult.SUCCESS;
        } else if (state.contains(TransformerBlock1201.FACING)) {
            rotate6WayFacing(world, pos, TransformerBlock1201.FACING, hitSide);
            EnergyNetworkHooks1201.invalidate(world, pos);
            result = ActionResult.SUCCESS;
        } else if (state.contains(Properties.HORIZONTAL_FACING)) {
            Direction current = state.get(Properties.HORIZONTAL_FACING);
            Direction next = (hitSide != null && hitSide.getAxis().isHorizontal() && hitSide != current)
                    ? hitSide : current.rotateYClockwise();
            world.setBlockState(pos, state.with(Properties.HORIZONTAL_FACING, next), 3);
            EnergyNetworkHooks1201.invalidate(world, pos);
            result = ActionResult.SUCCESS;
        } else if (state.contains(Properties.FACING)) {
            rotate6WayFacing(world, pos, Properties.FACING, hitSide);
            EnergyNetworkHooks1201.invalidate(world, pos);
            result = ActionResult.SUCCESS;
        } else {
            return ActionResult.PASS;
        }
        if (result == ActionResult.SUCCESS) {
            world.playSound(null, pos, ModSounds1201.WRENCH,
                    SoundCategory.BLOCKS, 0.7f, 1.0f);
            if (isElectric) {
                ElectricWrenchItem1201.consumeUse(wrench, useLossless);
            } else if (!player.abilities.creativeMode) {
                EquipmentSlot slot = player.getOffHandStack() == wrench ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
                wrench.damage(1, player, broken -> broken.sendEquipmentBreakStatus(slot));
            }
        }
        return result;
    }

    private static void rotate6WayFacing(World world, BlockPos pos,
            DirectionProperty property, Direction hitSide) {
        BlockState state = world.getBlockState(pos);
        if (!state.contains(property)) return;
        Direction current = state.get(property);
        Direction next = (hitSide != null && hitSide != current)
                ? hitSide
                : Direction.values()[(current.ordinal() + 1) % Direction.values().length];
        world.setBlockState(pos, state.with(property, next), 3);
    }

    private static ActionResult dismantle(World world, BlockPos pos, PlayerEntity player,
            BlockState state, boolean lossless) {
        Block block = state.getBlock();
        BlockEntity entity = world.getBlockEntity(pos);
        boolean isIc2BlockEntity = entity != null
                && "ic2port".equals(Reg119.BLOCK.getId(block).getNamespace())
                && !(entity instanceof CropBlockEntity1201)
                && !(entity instanceof CfWallBlockEntity1201)
                && !(entity instanceof CableAppearance1201);
        if (!isIc2BlockEntity
                && ModBlocks1201.machineId(state) == null
                && ModBlocks1201.generatorId(state) == null
                && ModBlocks1201.storageId(state) == null
                && ModBlocks1201.transformerId(state) == null) {
            return ActionResult.PASS;
        }
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, entity)) {
            return ActionResult.FAIL;
        }
        ItemStack drop = new ItemStack(block);
        if (entity instanceof ProcessingMachineBlockEntity1201) { ProcessingMachineBlockEntity1201 proc = (ProcessingMachineBlockEntity1201) (entity); 
            proc.dropInventory();
        } else if (entity instanceof MultiOutputMachineBlockEntity1201) { MultiOutputMachineBlockEntity1201 multi = (MultiOutputMachineBlockEntity1201) (entity); 
            multi.dropInventory();
        } else if (entity instanceof GeneratorBlockEntity1201) { GeneratorBlockEntity1201 generator = (GeneratorBlockEntity1201) (entity); 
            ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), generator.takeFuel());
            ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), generator.takeContainer());
            generator.dropExtraSlots(world, pos);
        } else if (entity instanceof StorageBlockEntity1201) { StorageBlockEntity1201 storage = (StorageBlockEntity1201) (entity); 
            long stored = storage.node().buffer().stored();
            long retained = lossless ? stored : Math.round(stored * Ic2Config1201.get().energyRetainedInStorageBlockDrops());
            if (retained > 0) drop.getOrCreateTag().putLong("stored", retained);
            ItemScatterer.spawn(world, pos, storage);
            storage.clear();
        } else if (entity instanceof PatternStorageBlockEntity1201) { PatternStorageBlockEntity1201 ps = (PatternStorageBlockEntity1201) (entity); 
            ItemScatterer.spawn(world, pos, ps);
            ps.clear();
            if (ps.patternCount() > 0) {
                net.minecraft.nbt.CompoundTag _beNbt = ps.toTag(new CompoundTag());
                _beNbt.remove("x"); _beNbt.remove("y"); _beNbt.remove("z"); _beNbt.remove("id");
                com.ic2port.fabric.v114.util.Misc116.setBlockEntityNbt(drop, ModBlocks1201.PATTERN_STORAGE_ENTITY, _beNbt);
            }
        } else if (entity instanceof LogisticsBlockEntity1201) { LogisticsBlockEntity1201 log = (LogisticsBlockEntity1201) (entity); 
            log.dropInventory();
        } else if (entity instanceof TankBlockEntity1201) { TankBlockEntity1201 tank = (TankBlockEntity1201) (entity); 
            if (!tank.tank.isResourceBlank() && tank.tank.getAmount() > 0) {
                CompoundTag contents = new CompoundTag();
                tank.tank.toTag(contents);
                drop.getOrCreateTag().put("tank", contents);
            }
        } else if (entity instanceof Inventory
                && !(entity instanceof com.ic2port.fabric.v114.reactor.ReactorChamberBlockEntity1201)
                && !(entity instanceof com.ic2port.fabric.v114.reactor.ReactorPortBlockEntity1201)) { Inventory inv = (Inventory) (entity); 
            ItemScatterer.spawn(world, pos, inv);
            inv.clear();
        }
        world.breakBlock(pos, false);
        Block.dropStack(world, pos, drop);
        return ActionResult.SUCCESS;
    }
}
