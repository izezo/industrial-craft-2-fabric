package com.ic2port.fabric.v26.machine;

import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Scans samples into an encoded Memory Crystal and/or adjacent Pattern Storage. */
public final class ScannerBlockEntity1201 extends MatterMachineBlockEntity1201
        implements Ic2Packets1201.MachineActionHandler {
    public static final int INPUT_SLOT = 0, CRYSTAL_SLOT = 1, OUTPUT_SLOT = 2, SIZE = 3;
    public static final int ACTION_SCANNER_SAVE = 10, ACTION_SCANNER_DELETE = 11;
    private String lastScannedId = "";

    public ScannerBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.SCANNER_ENTITY, pos, state, VoltageTier.HV, 512_000);
    }

    @Override protected int extraMetric() { return lastScannedId.isEmpty() ? 0 : 1; }
    @Override protected int machineKind() { return 1; }
    @Override protected int selectedItemRawId() {
        String idStr = !lastScannedId.isEmpty() ? lastScannedId
                : (progress > 0 && !inventory[INPUT_SLOT].isEmpty()
                        ? BuiltInRegistries.ITEM.getKey(inventory[INPUT_SLOT].getItem()).toString() : "");
        if (idStr.isEmpty()) return 0;
        Identifier id = Identifier.tryParse(idStr);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return 0;
        return BuiltInRegistries.ITEM.getId(BuiltInRegistries.ITEM.getValue(id));
    }

    @Override public void handleMachineAction(ServerPlayer player, int actionId, int arg) {
        if (actionId == ACTION_SCANNER_SAVE && !lastScannedId.isEmpty()) {
            PatternStorageBlockEntity1201 adjacentStorage = findAdjacentPatternStorage();
            boolean hasCrystal = canPlaceItem(CRYSTAL_SLOT, inventory[CRYSTAL_SLOT]) && inventory[OUTPUT_SLOT].isEmpty();
            boolean saved = false;
            if (adjacentStorage != null && adjacentStorage.addPattern(lastScannedId)) { /* LOW-SCAN */
                saved = true;
            }
            if (hasCrystal) {
                ItemStack pattern = new ItemStack(ModItems1201.MEMORY_CRYSTAL);
                com.ic2port.fabric.v26.util.ItemNbt1206.putString(pattern, "scanned", lastScannedId);
                inventory[OUTPUT_SLOT] = pattern;
                inventory[CRYSTAL_SLOT].shrink(1);
                saved = true;
            }
            if (saved) {
                lastScannedId = "";
                setChanged();
            }
        } else if (actionId == ACTION_SCANNER_DELETE) {
            lastScannedId = "";
            resetProgress();
            setChanged();
        }
    }

    private PatternStorageBlockEntity1201 findAdjacentPatternStorage() {
        if (level == null) return null;
        for (Direction dir : Direction.values()) {
            BlockPos adj = worldPosition.relative(dir);
            if (!level.hasChunkAt(adj)) continue;
            BlockEntity be = level.getBlockEntity(adj);
            if (be instanceof PatternStorageBlockEntity1201 ps) return ps;
        }
        return null;
    }

    @Override protected boolean processTick() {
        PatternStorageBlockEntity1201 adjacentStorage = findAdjacentPatternStorage();
        boolean hasCrystal = canPlaceItem(CRYSTAL_SLOT, inventory[CRYSTAL_SLOT]);
        boolean directTarget = hasCrystal || adjacentStorage != null;
        if (!lastScannedId.isEmpty() || !canPlaceItem(INPUT_SLOT, inventory[INPUT_SLOT])) {
            resetProgress();
            return false;
        }
        trackInput(inventory[INPUT_SLOT]);
        if (hasCrystal && !inventory[OUTPUT_SLOT].isEmpty()) return false;
        if (energy.buffer().stored() < 256) return false;
        energy.buffer().extract(256);
        if (++progress >= duration()) {
            String id = BuiltInRegistries.ITEM.getKey(inventory[INPUT_SLOT].getItem()).toString();
            if (directTarget) {
                boolean saved = false;
                if (adjacentStorage != null) {
                    saved |= adjacentStorage.addPattern(id);
                }
                if (hasCrystal) {
                    ItemStack pattern = new ItemStack(ModItems1201.MEMORY_CRYSTAL);
                    com.ic2port.fabric.v26.util.ItemNbt1206.putString(pattern, "scanned", id);
                    inventory[OUTPUT_SLOT] = pattern;
                    inventory[CRYSTAL_SLOT].shrink(1);
                    saved = true;
                }
                if (!saved) {
                    lastScannedId = id;
                }
            } else {
                lastScannedId = id;
            }
            inventory[INPUT_SLOT].shrink(1);
            resetProgress();
        }
        return true;
    }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {if (!lastScannedId.isEmpty()) nbt.putString("lastScanned", lastScannedId);
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {*///? }
        String saved = com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "lastScanned");
        Identifier sid = Identifier.tryParse(saved);
        lastScannedId = sid != null && BuiltInRegistries.ITEM.containsKey(sid)
                && com.ic2port.fabric.v26.recipe.ModernVanillaCompat26.canReplicate(saved) ? saved : "";
    }

    @Override protected int duration() { return 3_300; }
    @Override protected int outputSlot() { return OUTPUT_SLOT; }
    @Override protected String[] inventoryKeys() { return new String[]{"input", "crystal", "output"}; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (slot == CRYSTAL_SLOT) return stack.is(ModItems1201.MEMORY_CRYSTAL)
                && (com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null || !com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("scanned"));
        return slot == INPUT_SLOT
                && com.ic2port.fabric.v26.recipe.ModernVanillaCompat26.canReplicate(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            net.minecraft.world.Containers.dropContents(level, pos, this); clearContent();
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
