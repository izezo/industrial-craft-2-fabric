package com.ic2port.fabric.v26.machine;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.screen.EnergyProperties1201;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.screen.PatternStorageScreenHandler1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Pattern Storage block: stores scanned replication patterns for adjacent Scanner & Replicator. */
public final class PatternStorageBlock1201 extends ModelBlockWithEntity1201 {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public PatternStorageBlock1201(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(LIT, false);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PatternStorageBlockEntity1201(pos, state);
    }

    @Override public void setPlacedBy(Level world, BlockPos pos, BlockState state,
            net.minecraft.world.entity.LivingEntity placer, ItemStack itemStack) {
        super.setPlacedBy(world, pos, state, placer, itemStack);
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof PatternStorageBlockEntity1201 ps) {
            ps.updateLitState();
        }
    }

    @Override public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    
    @Override
    protected net.minecraft.world.InteractionResult useItemOn(
            net.minecraft.world.item.ItemStack held, BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        return com.ic2port.fabric.v26.util.Use121.toItemResult(onUse(state, world, pos, player, hand, hit));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos,
            Player player, BlockHitResult hit) {
        return onUse(state, world, pos, player, InteractionHand.MAIN_HAND, hit);
    }
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof PatternStorageBlockEntity1201 ps)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if (!held.isEmpty() && held.is(ModItems1201.MEMORY_CRYSTAL)) {
            if (com.ic2port.fabric.v26.util.ItemNbt1206.get(held) != null && com.ic2port.fabric.v26.util.ItemNbt1206.get(held).contains("scanned")) {
                if (ps.addPattern(com.ic2port.fabric.v26.util.Nbt121.getString(com.ic2port.fabric.v26.util.ItemNbt1206.get(held), "scanned"))) {
                    player.sendOverlayMessage(Component.translatable("message.ic2port.pattern_import",
                            com.ic2port.fabric.v26.util.Nbt121.getString(com.ic2port.fabric.v26.util.ItemNbt1206.get(held), "scanned")));
                    return InteractionResult.CONSUME;
                }
            } else if (!ps.selectedPattern().isEmpty()) {
                com.ic2port.fabric.v26.util.ItemNbt1206.putString(held, "scanned", ps.selectedPattern());
                player.sendOverlayMessage(Component.translatable("message.ic2port.pattern_export", ps.selectedPattern()));
                return InteractionResult.CONSUME;
            }
        }
        if (player.isShiftKeyDown() && held.isEmpty()) {
            ps.selectNext();
            player.sendOverlayMessage(Component.translatable("message.ic2port.pattern_select", ps.patternCount(),
                    ps.selectedPattern().isEmpty()
                            ? Component.translatable("screen.ic2port.unknown")
                            : Component.literal(ps.selectedPattern())));
            return InteractionResult.CONSUME;
        }
        var props = new ContainerData() {
            @Override public int get(int i) {
                String sel = ps.selectedPattern();
                return switch (i) {
                    case 0 -> ps.patternCount();
                    case 1 -> ps.selectedIndex();
                    case 2 -> sel.isEmpty() ? 0 : com.ic2port.fabric.v26.recipe.ModernVanillaCompat26.getReplicationCost(sel);
                    case 3 -> sel.isEmpty() ? 0 : (int) (com.ic2port.fabric.v26.recipe.ModernVanillaCompat26.getReplicationEnergyCost(sel) / 1000L);
                    case 4 -> {
                        if (sel.isEmpty()) yield 0;
                        var id = Identifier.tryParse(sel);
                        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) yield 0;
                        yield EnergyProperties1201.low16(BuiltInRegistries.ITEM.getId(BuiltInRegistries.ITEM.getValue(id)));
                    }
                    case 5 -> {
                        if (sel.isEmpty()) yield 0;
                        var id = Identifier.tryParse(sel);
                        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) yield 0;
                        yield EnergyProperties1201.high16(BuiltInRegistries.ITEM.getId(BuiltInRegistries.ITEM.getValue(id)));
                    }
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) { }
            @Override public int getCount() { return 6; }
        };
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new PatternStorageScreenHandler1201(syncId, inv, ps, props, ps),
                state.getBlock().getName()));
        return InteractionResult.CONSUME;
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
