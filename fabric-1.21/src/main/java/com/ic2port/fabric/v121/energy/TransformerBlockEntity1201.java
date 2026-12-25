package com.ic2port.fabric.v121.energy;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.core.energy.TransformerNode;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.network.Ic2Packets1201;
import com.ic2port.fabric.v121.screen.EnergyProperties1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.block.Block;

/** Converts between voltage tiers in step-down or step-up mode; energy is buffered, never created. */
public final class TransformerBlockEntity1201 extends BlockEntity
        implements EnergyNodeProvider1201, Ic2Packets1201.MachineActionHandler {
    public enum Mode { REDSTONE_STEP_UP, FIXED_STEP_DOWN, FIXED_STEP_UP }

    private final String transformerId;
    private final TransformerCatalog.TransformerSpec spec;
    private final TransformerNode node;
    private Mode mode = Mode.REDSTONE_STEP_UP;
    private final PropertyDelegate properties;

    public TransformerBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.TRANSFORMER_ENTITY, pos, state);
        this.transformerId = ModBlocks1201.transformerId(state);
        this.spec = TransformerCatalog.find(transformerId);
        if (spec == null) throw new IllegalStateException("unknown transformer block: " + transformerId);
        this.node = new TransformerNode(spec);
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

    public String transformerId() { return transformerId; }
    public TransformerCatalog.TransformerSpec spec() { return spec; }
    public Mode mode() { return mode; }

    public Direction highVoltageFacing() {
        BlockState state = getCachedState();
        return state.contains(TransformerBlock1201.FACING) ? state.get(TransformerBlock1201.FACING) : Direction.NORTH;
    }

    public void refreshMode(World world) {
        boolean wantStepUp = switch (mode) {
            case FIXED_STEP_DOWN -> false;
            case FIXED_STEP_UP -> true;
            case REDSTONE_STEP_UP -> world != null && world.isReceivingRedstonePower(pos);
        };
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
            String modeKey = switch (mode) {
                case FIXED_STEP_DOWN -> "screen.ic2port.transformer_mode_full.1";
                case FIXED_STEP_UP -> "screen.ic2port.transformer_mode_full.2";
                default -> "screen.ic2port.transformer_mode_full.0";
            };
            player.sendMessage(Text.translatable("message.ic2port.transformer_mode", Text.translatable(modeKey)), true);
        }
    }

    public static void tick(World world, BlockPos pos, BlockState state, TransformerBlockEntity1201 entity) {
        if (world.isClient) return;
        entity.refreshMode(world);
        if (state.contains(TransformerBlock1201.LIT)) {
            boolean lit = entity.node.stepUp() || entity.node.buffer().stored() > 0;
            if (state.get(TransformerBlock1201.LIT) != lit) {
                world.setBlockState(pos, state.with(TransformerBlock1201.LIT, lit), Block.NOTIFY_LISTENERS);
            }
        }
        WorldEnergyNetworks1201.get(world).networkFor(pos);
    }

    //? if <1.21.6 {
    @Override protected void writeNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        writeIc2Nbt(nbt, registryLookup);
    }
    //? } else {
    /*@Override protected void writeData(net.minecraft.storage.WriteView view) {
        super.writeData(view);
        NbtCompound _ic2Nbt = new NbtCompound();
        writeIc2Nbt(_ic2Nbt, getWorld() != null ? getWorld().getRegistryManager() : com.ic2port.fabric.v121.util.ItemNbt1206.registries());
        com.ic2port.fabric.v121.util.View121.putAll(view, _ic2Nbt);
    }*/
    //? }
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {nbt.putString("transformer", transformerId);
        nbt.putLong("stored", node.buffer().stored());
        nbt.putInt("mode", mode.ordinal());
        nbt.putBoolean("stepUp", node.stepUp());
    }

    //? if <1.21.6 {
    @Override public void readNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        readIc2Nbt(nbt, registryLookup);
    }
    //? } else {
    /*@Override protected void readData(net.minecraft.storage.ReadView view) {
        super.readData(view);
        readIc2Nbt(com.ic2port.fabric.v121.util.View121.toNbt(view), view.getRegistries());
    }*/
    //? }
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {node.buffer().setStored(Math.max(0, Math.min(node.buffer().capacity(), com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "stored"))));
        int idx = com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "mode");
        Mode[] values = Mode.values();
        mode = (idx >= 0 && idx < values.length) ? values[idx] : Mode.REDSTONE_STEP_UP;
        node.setStepUp(nbt.contains("stepUp") ? com.ic2port.fabric.v121.util.Nbt121.getBoolean(nbt, "stepUp") : (mode == Mode.FIXED_STEP_UP));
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
