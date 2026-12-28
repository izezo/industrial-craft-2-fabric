package com.ic2port.fabric.v121.machine;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import com.ic2port.fabric.v121.screen.EnergyProperties1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import com.ic2port.fabric.v121.screen.PatternStorageScreenHandler1201;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.util.math.Direction;

/** Pattern Storage block: stores scanned replication patterns for adjacent Scanner & Replicator. */
public final class PatternStorageBlock1201 extends ModelBlockWithEntity1201 {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;

    public PatternStorageBlock1201(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(LIT, false));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState()
                .with(FACING, context.getHorizontalPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new PatternStorageBlockEntity1201(pos, state);
    }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state,
            net.minecraft.entity.LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient && world.getBlockEntity(pos) instanceof PatternStorageBlockEntity1201 ps) {
            ps.updateLitState();
        }
    }

    //? if <1.21.5 {
    @Override public void onStateReplaced(BlockState state, World world, BlockPos pos,
            BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && !moved
                && world.getBlockEntity(pos) instanceof PatternStorageBlockEntity1201 ps) {
            ps.dropInventory();
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
    //? } else {
    /*@Override public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        super.onStateReplaced(state, world, pos, moved);
    }*/
    //? }

    
    @Override
    protected net.minecraft.util.ItemActionResult onUseWithItem(
            net.minecraft.item.ItemStack held, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        return com.ic2port.fabric.v121.util.Use121.toItemResult(onUse(state, world, pos, player, hand, hit));
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, BlockHitResult hit) {
        return onUse(state, world, pos, player, Hand.MAIN_HAND, hit);
    }
    public ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        if (world.isClient) return ActionResult.SUCCESS;
        if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof PatternStorageBlockEntity1201 ps)) return ActionResult.PASS;
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!held.isEmpty() && held.isOf(ModItems1201.MEMORY_CRYSTAL)) {
            if (com.ic2port.fabric.v121.util.ItemNbt1206.get(held) != null && com.ic2port.fabric.v121.util.ItemNbt1206.get(held).contains("scanned")) {
                if (ps.addPattern(com.ic2port.fabric.v121.util.Nbt121.getString(com.ic2port.fabric.v121.util.ItemNbt1206.get(held), "scanned"))) {
                    player.sendMessage(Text.translatable("message.ic2port.pattern_import",
                            com.ic2port.fabric.v121.util.Nbt121.getString(com.ic2port.fabric.v121.util.ItemNbt1206.get(held), "scanned")), true);
                    return ActionResult.CONSUME;
                }
            } else if (!ps.selectedPattern().isEmpty()) {
                com.ic2port.fabric.v121.util.ItemNbt1206.putString(held, "scanned", ps.selectedPattern());
                player.sendMessage(Text.translatable("message.ic2port.pattern_export", ps.selectedPattern()), true);
                return ActionResult.CONSUME;
            }
        }
        if (player.isSneaking() && held.isEmpty()) {
            ps.selectNext();
            player.sendMessage(Text.translatable("message.ic2port.pattern_select", ps.patternCount(),
                    ps.selectedPattern().isEmpty()
                            ? Text.translatable("screen.ic2port.unknown")
                            : Text.literal(ps.selectedPattern())), true);
            return ActionResult.CONSUME;
        }
        var props = new PropertyDelegate() {
            @Override public int get(int i) {
                String sel = ps.selectedPattern();
                return switch (i) {
                    case 0 -> ps.patternCount();
                    case 1 -> ps.selectedIndex();
                    case 2 -> sel.isEmpty() ? 0 : com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.getReplicationCost(sel);
                    case 3 -> sel.isEmpty() ? 0 : (int) (com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.getReplicationEnergyCost(sel) / 1000L);
                    case 4 -> {
                        if (sel.isEmpty()) yield 0;
                        var id = Identifier.tryParse(sel);
                        if (id == null || !Registries.ITEM.containsId(id)) yield 0;
                        yield EnergyProperties1201.low16(Registries.ITEM.getRawId(Registries.ITEM.get(id)));
                    }
                    case 5 -> {
                        if (sel.isEmpty()) yield 0;
                        var id = Identifier.tryParse(sel);
                        if (id == null || !Registries.ITEM.containsId(id)) yield 0;
                        yield EnergyProperties1201.high16(Registries.ITEM.getRawId(Registries.ITEM.get(id)));
                    }
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) { }
            @Override public int size() { return 6; }
        };
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, inv, p) -> new PatternStorageScreenHandler1201(syncId, inv, ps, props, ps),
                state.getBlock().getName()));
        return ActionResult.CONSUME;
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
