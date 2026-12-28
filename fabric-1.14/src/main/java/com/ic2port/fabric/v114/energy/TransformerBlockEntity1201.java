package com.ic2port.fabric.v114.energy;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.core.energy.TransformerNode;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.network.Ic2Packets1201;
import com.ic2port.fabric.v114.screen.EnergyProperties1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.block.Block;

/** Converts between voltage tiers in step-down or step-up mode; energy is buffered, never created. */
public final class TransformerBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201, Ic2Packets1201.MachineActionHandler, net.minecraft.util.Tickable{
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }

    public enum Mode { REDSTONE_STEP_UP, FIXED_STEP_DOWN, FIXED_STEP_UP }

    private String transformerId;
    private TransformerCatalog.TransformerSpec spec;
    private TransformerNode node;
    private Mode mode = Mode.REDSTONE_STEP_UP;
    private PropertyDelegate properties;

    private void initFromState(BlockState state) {
        if (state == null) return;
        String nextId = ModBlocks1201.transformerId(state);
        if (nextId == null || nextId.equals(this.transformerId)) return;
        TransformerCatalog.TransformerSpec nextSpec = TransformerCatalog.find(nextId);
        if (nextSpec == null) throw new IllegalStateException("unknown transformer block: " + nextId);
        this.transformerId = nextId;
        this.spec = nextSpec;
        this.node = new TransformerNode(nextSpec);
        this.properties = new PropertyDelegate() {
            private final EnergyProperties1201 energyProps = new EnergyProperties1201(
                    () -> node.buffer().stored(), () -> spec.buffer());

            @Override public int get(int index) {
                if (index < EnergyProperties1201.SIZE) return energyProps.get(index);
                if (index == 8) return mode.ordinal();
                if (index == 9) return node.stepUp() ? 1 : 0;
                if (index == 10) return (int) spec.inputTier().packetLimit();
                if (index == 11) return (int) spec.outputTier().packetLimit();
                return 0;
            }
            @Override public void set(int index, int value) { }
            @Override public int size() { return 12; }
        };
    }

    public TransformerBlockEntity1201() { this(ModBlocks1201.blockById("lv_transformer").getDefaultState()); }
    public TransformerBlockEntity1201(BlockState state) {
        super(ModBlocks1201.TRANSFORMER_ENTITY);
        initFromState(state);
    }

    public String transformerId() { return transformerId; }
    public TransformerCatalog.TransformerSpec spec() { return spec; }
    public Mode mode() { return mode; }

    public Direction highVoltageFacing() {
        if (!hasWorld()) return Direction.NORTH;
        BlockState state = getCachedState();
        return state.contains(TransformerBlock1201.FACING) ? state.get(TransformerBlock1201.FACING) : Direction.NORTH;
    }

    public void refreshMode(World world) {
        boolean wantStepUp = ((java.util.function.Supplier<Boolean>) (() -> { switch (mode) {
            case FIXED_STEP_DOWN:
                return false;
            case FIXED_STEP_UP:
                return true;
            case REDSTONE_STEP_UP:
                return world != null && world.isReceivingRedstonePower(pos);
        } throw new AssertionError(); })).get();
        if (wantStepUp != node.stepUp()) {
            node.setStepUp(wantStepUp);
            if (world != null && !world.isClient) EnergyNetworkHooks1201.invalidate(world, pos);
            markDirty();
        }
    }

    @Override public void handleMachineAction(ServerPlayerEntity player, int actionId, int arg) {
        Mode[] values = Mode.values();
        if (actionId == 1 && arg >= 0 && arg < values.length) {
            mode = values[arg];
        } else if (actionId == 1 || actionId == 2) {
            mode = values[(mode.ordinal() + 1) % values.length];
        } else {
            return;
        }
        refreshMode(world);
        markDirty();
        if (player != null) {
            String modeKey = ((java.util.function.Supplier<String>) (() -> { switch (mode) {
            case FIXED_STEP_DOWN:
                return "screen.ic2port.transformer_mode_full.1";
            case FIXED_STEP_UP:
                return "screen.ic2port.transformer_mode_full.2";
            default:
                return "screen.ic2port.transformer_mode_full.0";
        } })).get();
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.transformer_mode", com.ic2port.fabric.v114.util.Text119.translatable(modeKey)), true);
        }
    }

    public static void tick(World world, BlockPos pos, BlockState state, TransformerBlockEntity1201 entity) {
        if (world.isClient) return;
        entity.refreshMode(world);
        if (state.contains(TransformerBlock1201.LIT)) {
            boolean lit = entity.node.stepUp() || entity.node.buffer().stored() > 0;
            if (state.get(TransformerBlock1201.LIT) != lit) {
                world.setBlockState(pos, state.with(TransformerBlock1201.LIT, lit), 2);
            }
        }
        WorldEnergyNetworks1201.get(world).networkFor(pos);
    }

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        nbt.putString("transformer", transformerId);
        nbt.putLong("stored", node.buffer().stored());
        nbt.putInt("mode", mode.ordinal());
        nbt.putBoolean("stepUp", node.stepUp());
    

        return nbt;

    }

    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        if (hasWorld()) initFromState(getCachedState());
        else if (nbt.contains("transformer")) {
            net.minecraft.block.Block b = ModBlocks1201.blockById(nbt.getString("transformer"));
            if (b != null) initFromState(b.getDefaultState());
        }
        node.buffer().setStored(Math.max(0, Math.min(node.buffer().capacity(), nbt.getLong("stored"))));
        int idx = nbt.getInt("mode");
        Mode[] values = Mode.values();
        mode = (idx >= 0 && idx < values.length) ? values[idx] : Mode.REDSTONE_STEP_UP;
        node.setStepUp(nbt.contains("stepUp") ? nbt.getBoolean("stepUp") : (mode == Mode.FIXED_STEP_UP));
    }

    public TransformerNode node() { return node; }
    public PropertyDelegate properties() { return properties; }

    @Override public EnergyNode energyNode() { return node; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.BUFFER; }
    @Override public boolean isDirectional() { return true; }
    @Override public int maxPacketsPerTick() { return node.stepUp() ? 1 : 4; }

    @Override public boolean canEmitTo(Direction side) {
        return node.stepUp() ? side == highVoltageFacing() : side != highVoltageFacing();
    }

    @Override public boolean canAcceptFrom(Direction side) {
        return node.stepUp() ? side != highVoltageFacing() : side == highVoltageFacing();
    }
}
