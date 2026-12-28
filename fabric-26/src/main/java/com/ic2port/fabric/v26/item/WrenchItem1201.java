package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.energy.StorageBlock1201;
import com.ic2port.fabric.v26.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v26.energy.TransformerBlock1201;
import com.ic2port.fabric.v26.machine.GeneratorBlock1201;
import com.ic2port.fabric.v26.machine.ProcessingMachineBlock1201;
import com.ic2port.fabric.v26.ModSounds1201;
import com.ic2port.fabric.v26.crop.CropBlockEntity1201;
import com.ic2port.fabric.v26.fluid.TankBlockEntity1201;
import com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v26.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v26.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v26.special.CableAppearance1201;
import com.ic2port.fabric.v26.special.CfWallBlockEntity1201;
import com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Rotates a machine/storage/transformer when used, and dismantles it when
 * sneaking. Retains configured fraction of stored EU inside dismantled
 * storage block items.
 */
public class WrenchItem1201 extends Item {
    public WrenchItem1201(Properties settings) {
        super(settings);
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (world.isClientSide()) {
            BlockState state = world.getBlockState(pos);
            boolean wrenchable = world.getBlockEntity(pos) != null
                    && !(world.getBlockEntity(pos) instanceof CropBlockEntity1201)
                    && !(world.getBlockEntity(pos) instanceof CfWallBlockEntity1201)
                    && !(world.getBlockEntity(pos) instanceof CableAppearance1201)
                    && "ic2port".equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace());
            if (!wrenchable) {
                wrenchable = ModBlocks1201.machineId(state) != null
                        || ModBlocks1201.generatorId(state) != null
                        || ModBlocks1201.storageId(state) != null
                        || ModBlocks1201.transformerId(state) != null;
            }
            return wrenchable ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201 special
                && (special.isSafe() || special.isTrade() || special.isWirelessTrade())) {
            var spState = special.getBlockState(); /* R3-BUG-09 */
            var spHit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), pos, false);
            if (spState.getBlock() instanceof com.ic2port.fabric.v26.special.SpecialMachineBlock1201 smb) {
                return smb.onUse(spState, world, pos, player, context.getHand(), spHit);
            }
            return spState.useWithoutItem(world, player, spHit);
        }
        boolean adminBypass = player != null && player.isCreative() && com.ic2port.fabric.v26.util.World121.hasOpPermission(player);
        if (world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201 log
                && "energy_o_mat".equals(log.machineId()) && !adminBypass && !log.ownedBy(player)) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.locked"));
            return InteractionResult.CONSUME;
        }
        return wrench(world, pos, player, context.getItemInHand(), context.getClickedFace());
    }

    public static InteractionResult wrench(Level world, BlockPos pos, Player player, ItemStack wrench) {
        return wrench(world, pos, player, wrench, null);
    }

    public static InteractionResult wrench(Level world, BlockPos pos, Player player, ItemStack wrench, Direction hitSide) {
        if (player == null || !player.mayBuild() || !world.mayInteract(player, pos)) {
            return InteractionResult.FAIL;
        }
        BlockState state = world.getBlockState(pos);
        if (world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201 special
                && (special.isSafe() || special.isTrade() || special.isWirelessTrade())) {
            return InteractionResult.PASS;
        }
        boolean adminBypass = player.isCreative() && com.ic2port.fabric.v26.util.World121.hasOpPermission(player);
        if (world.getBlockEntity(pos) instanceof LogisticsBlockEntity1201 log
                && "energy_o_mat".equals(log.machineId()) && !adminBypass && !log.ownedBy(player)) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.locked"));
            return InteractionResult.CONSUME;
        }
        boolean isIc2Block = "ic2port".equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace());
        String blockPath = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if ("reinforced_door".equals(blockPath) || "rubber_log".equals(blockPath)
                || "rubber_log_wet".equals(blockPath) || "rubber_log_dry".equals(blockPath)) {
            return InteractionResult.PASS;
        }
        boolean hasKnownType = isIc2Block
                || ModBlocks1201.machineId(state) != null
                || ModBlocks1201.generatorId(state) != null
                || ModBlocks1201.storageId(state) != null
                || ModBlocks1201.transformerId(state) != null;
        if (!hasKnownType) {
            return InteractionResult.PASS;
        }
        BlockEntity entity = world.getBlockEntity(pos);
        boolean canAct = player.isShiftKeyDown()
                ? ((entity != null && isIc2Block
                        && !(entity instanceof CropBlockEntity1201)
                        && !(entity instanceof CfWallBlockEntity1201)
                        && !(entity instanceof CableAppearance1201))
                        || ModBlocks1201.machineId(state) != null
                        || ModBlocks1201.generatorId(state) != null
                        || ModBlocks1201.storageId(state) != null
                        || ModBlocks1201.transformerId(state) != null)
                : (state.hasProperty(ProcessingMachineBlock1201.FACING)
                        || state.hasProperty(GeneratorBlock1201.FACING)
                        || state.hasProperty(StorageBlock1201.FACING)
                        || state.hasProperty(TransformerBlock1201.FACING)
                        || state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                        || state.hasProperty(BlockStateProperties.FACING));
        if (!canAct) {
            return InteractionResult.PASS;
        }
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, entity)) {
            return InteractionResult.FAIL;
        }
        boolean isElectric = wrench.getItem() instanceof ElectricWrenchItem1201;
        boolean useLossless = isElectric && player.isShiftKeyDown() && ElectricWrenchItem1201.isLossless(wrench);
        if (isElectric && !ElectricWrenchItem1201.hasCharge(wrench, useLossless)) {
            player.sendOverlayMessage(Component.translatable(
                    "message.ic2port.wrench_needs_eu", ElectricWrenchItem1201.costFor(wrench, useLossless)));
            return InteractionResult.CONSUME;
        }
        InteractionResult result;
        if (player.isShiftKeyDown()) {
            result = dismantle(world, pos, player, state, useLossless);
        } else if (state.hasProperty(ProcessingMachineBlock1201.FACING)) {
            ProcessingMachineBlock1201.rotateFacing(world, pos, player);
            EnergyNetworkHooks1201.invalidate(world, pos);
            result = InteractionResult.CONSUME;
        } else if (state.hasProperty(GeneratorBlock1201.FACING)) {
            GeneratorBlock1201.rotateFacing(world, pos, player);
            EnergyNetworkHooks1201.invalidate(world, pos);
            result = InteractionResult.CONSUME;
        } else if (state.hasProperty(StorageBlock1201.FACING)) {
            if (state.getBlock() instanceof StorageBlock1201 sb && sb.storageId().startsWith("chargepad_")) {
                Direction current = state.getValue(StorageBlock1201.FACING);
                Direction next = (hitSide != null && hitSide.getAxis().isHorizontal() && hitSide != current)
                        ? hitSide : (current.getAxis().isHorizontal() ? current.getClockWise() : Direction.NORTH);
                world.setBlock(pos, state.setValue(StorageBlock1201.FACING, next), Block.UPDATE_ALL);
            } else {
                rotate6WayFacing(world, pos, StorageBlock1201.FACING, hitSide);
            }
            EnergyNetworkHooks1201.invalidate(world, pos);
            result = InteractionResult.CONSUME;
        } else if (state.hasProperty(TransformerBlock1201.FACING)) {
            rotate6WayFacing(world, pos, TransformerBlock1201.FACING, hitSide);
            EnergyNetworkHooks1201.invalidate(world, pos);
            result = InteractionResult.CONSUME;
        } else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            Direction current = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            Direction next = (hitSide != null && hitSide.getAxis().isHorizontal() && hitSide != current)
                    ? hitSide : current.getClockWise();
            world.setBlock(pos, state.setValue(BlockStateProperties.HORIZONTAL_FACING, next), Block.UPDATE_ALL);
            EnergyNetworkHooks1201.invalidate(world, pos);
            result = InteractionResult.CONSUME;
        } else if (state.hasProperty(BlockStateProperties.FACING)) {
            rotate6WayFacing(world, pos, BlockStateProperties.FACING, hitSide);
            EnergyNetworkHooks1201.invalidate(world, pos);
            result = InteractionResult.CONSUME;
        } else {
            return InteractionResult.PASS;
        }
        if (result == InteractionResult.CONSUME) {
            world.playSound(null, pos, ModSounds1201.WRENCH,
                    SoundSource.BLOCKS, 0.7f, 1.0f);
            if (isElectric) {
                ElectricWrenchItem1201.consumeUse(wrench, useLossless);
            } else if (!player.getAbilities().instabuild) {
                EquipmentSlot slot = player.getOffhandItem() == wrench ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
                wrench.hurtAndBreak(1, player, slot);
            }
        }
        return result;
    }

    private static void rotate6WayFacing(Level world, BlockPos pos,
            EnumProperty<Direction> property, Direction hitSide) {
        BlockState state = world.getBlockState(pos);
        if (!state.hasProperty(property)) return;
        Direction current = state.getValue(property);
        Direction next = (hitSide != null && hitSide != current)
                ? hitSide
                : Direction.values()[(current.ordinal() + 1) % Direction.values().length];
        world.setBlock(pos, state.setValue(property, next), Block.UPDATE_ALL);
    }

    private static InteractionResult dismantle(Level world, BlockPos pos, Player player,
            BlockState state, boolean lossless) {
        Block block = state.getBlock();
        BlockEntity entity = world.getBlockEntity(pos);
        boolean isIc2BlockEntity = entity != null
                && "ic2port".equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace())
                && !(entity instanceof CropBlockEntity1201)
                && !(entity instanceof CfWallBlockEntity1201)
                && !(entity instanceof CableAppearance1201);
        if (!isIc2BlockEntity
                && ModBlocks1201.machineId(state) == null
                && ModBlocks1201.generatorId(state) == null
                && ModBlocks1201.storageId(state) == null
                && ModBlocks1201.transformerId(state) == null) {
            return InteractionResult.PASS;
        }
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, entity)) {
            return InteractionResult.FAIL;
        }
        ItemStack drop = new ItemStack(block);
        if (entity instanceof ProcessingMachineBlockEntity1201 proc) {
            proc.dropInventory();
        } else if (entity instanceof MultiOutputMachineBlockEntity1201 multi) {
            multi.dropInventory();
        } else if (entity instanceof GeneratorBlockEntity1201 generator) {
            Containers.dropItemStack(world, pos.getX(), pos.getY(), pos.getZ(), generator.takeFuel());
            Containers.dropItemStack(world, pos.getX(), pos.getY(), pos.getZ(), generator.takeContainer());
            generator.dropExtraSlots(world, pos);
        } else if (entity instanceof StorageBlockEntity1201 storage) {
            long stored = storage.node().buffer().stored();
            long retained = lossless ? stored : Math.round(stored * Ic2Config1201.get().energyRetainedInStorageBlockDrops());
            if (retained > 0) com.ic2port.fabric.v26.util.ItemNbt1206.putLong(drop, "stored", retained);
            Containers.dropContents(world, pos, storage);
            storage.clearContent();
        } else if (entity instanceof PatternStorageBlockEntity1201 ps) {
            Containers.dropContents(world, pos, ps);
            ps.clearContent();
            if (ps.patternCount() > 0) {
                com.ic2port.fabric.v26.util.ItemNbt1206.setBlockEntityNbt(drop, ModBlocks1201.PATTERN_STORAGE_ENTITY, ps.saveWithoutMetadata(world.registryAccess()));
            }
        } else if (entity instanceof LogisticsBlockEntity1201 log) {
            log.dropInventory();
        } else if (entity instanceof TankBlockEntity1201 tank) {
            if (!tank.tank.isResourceBlank() && tank.tank.getAmount() > 0) {
                CompoundTag contents = new CompoundTag();
                com.ic2port.fabric.v26.util.View121.writeTank(tank.tank, contents, world.registryAccess());
                com.ic2port.fabric.v26.util.ItemNbt1206.put(drop, "tank", contents);
            }
        } else if (entity instanceof Container inv
                && !(entity instanceof com.ic2port.fabric.v26.reactor.ReactorChamberBlockEntity1201)
                && !(entity instanceof com.ic2port.fabric.v26.reactor.ReactorPortBlockEntity1201)) {
            Containers.dropContents(world, pos, inv);
            inv.clearContent();
        }
        world.destroyBlock(pos, false, player);
        Block.popResource(world, pos, drop);
        return InteractionResult.CONSUME;
    }
}
