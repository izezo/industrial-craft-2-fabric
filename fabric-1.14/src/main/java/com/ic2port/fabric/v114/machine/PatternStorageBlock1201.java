package com.ic2port.fabric.v114.machine;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import com.ic2port.fabric.v114.screen.EnergyProperties1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import com.ic2port.fabric.v114.util.Reg119;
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
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.screen.PatternStorageScreenHandler1201;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.SimpleNamedContainerFactory;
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
                .with(FACING, context.getPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new PatternStorageBlockEntity1201();
    }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state,
            net.minecraft.entity.LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient && world.getBlockEntity(pos) instanceof PatternStorageBlockEntity1201) { PatternStorageBlockEntity1201 ps = (PatternStorageBlockEntity1201) (world.getBlockEntity(pos)); 
            ps.updateLitState();
        }
    }

    @Override public void onBlockRemoved(BlockState state, World world, BlockPos pos,
            BlockState newState, boolean moved) {
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock()) && !moved
                && world.getBlockEntity(pos) instanceof PatternStorageBlockEntity1201) { PatternStorageBlockEntity1201 ps = (PatternStorageBlockEntity1201) (world.getBlockEntity(pos)); 
            ps.dropInventory();
        }
        super.onBlockRemoved(state, world, pos, newState, moved);
    }

    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {


        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;


    }


    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        if (world.isClient) return ActionResult.SUCCESS;
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof PatternStorageBlockEntity1201)) return ActionResult.PASS; PatternStorageBlockEntity1201 ps = (PatternStorageBlockEntity1201) (world.getBlockEntity(pos)); 
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!held.isEmpty() && com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.MEMORY_CRYSTAL)) {
            if (held.getTag() != null && held.getTag().contains("scanned")) {
                if (ps.addPattern(held.getTag().getString("scanned"))) {
                    player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.pattern_import",
                            held.getTag().getString("scanned")), true);
                    return ActionResult.SUCCESS;
                }
            } else if (!ps.selectedPattern().isEmpty()) {
                held.getOrCreateTag().putString("scanned", ps.selectedPattern());
                player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.pattern_export", ps.selectedPattern()), true);
                return ActionResult.SUCCESS;
            }
        }
        if (player.isSneaking() && held.isEmpty()) {
            ps.selectNext();
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.pattern_select", ps.patternCount(),
                    ps.selectedPattern().isEmpty()
                            ? com.ic2port.fabric.v114.util.Text119.translatable("screen.ic2port.unknown")
                            : com.ic2port.fabric.v114.util.Text119.literal(ps.selectedPattern())), true);
            return ActionResult.SUCCESS;
        }
        PropertyDelegate props = new PropertyDelegate() {
            @Override public int get(int i) {
                String sel = ps.selectedPattern();
                switch (i) {
    case 0:
return ps.patternCount();
    case 1:
return ps.selectedIndex();
    case 2:
return sel.isEmpty() ? 0 : ReplicationRecipes.getCost(sel);
    case 3:
return sel.isEmpty() ? 0 : (int) (ReplicationRecipes.getEnergyCost(sel) / 1000L);
    case 4:
if (sel.isEmpty()) return 0;
net.minecraft.util.Identifier parsedId = Identifier.tryParse(sel);
if (parsedId == null || !com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, parsedId)) return 0;
return EnergyProperties1201.low16(Reg119.ITEM.getRawId(Reg119.ITEM.get(parsedId)));
    case 5:
if (sel.isEmpty()) return 0;
net.minecraft.util.Identifier parsedId2 = Identifier.tryParse(sel);
if (parsedId2 == null || !com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, parsedId2)) return 0;
return EnergyProperties1201.high16(Reg119.ITEM.getRawId(Reg119.ITEM.get(parsedId2)));
    default:
return 0;
}
            }
            @Override public void set(int i, int v) { }
            @Override public int size() { return 6; }
        };
        player.openContainer(new SimpleNamedContainerFactory(
                (syncId, inv, p) -> new PatternStorageScreenHandler1201(syncId, inv, ps, props, ps),
                com.ic2port.fabric.v114.util.Misc116.nameOf(state.getBlock())));
        return ActionResult.SUCCESS;
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
