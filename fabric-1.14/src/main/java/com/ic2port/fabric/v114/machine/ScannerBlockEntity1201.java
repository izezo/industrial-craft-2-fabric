package com.ic2port.fabric.v114.machine;

import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import com.ic2port.fabric.v114.network.Ic2Packets1201;

/** Scans samples into an encoded Memory Crystal and/or adjacent Pattern Storage. */
public final class ScannerBlockEntity1201 extends MatterMachineBlockEntity1201
        implements Ic2Packets1201.MachineActionHandler {
    public static final int INPUT_SLOT = 0, CRYSTAL_SLOT = 1, OUTPUT_SLOT = 2, SIZE = 3;
    public static final int ACTION_SCANNER_SAVE = 10, ACTION_SCANNER_DELETE = 11;
    private String lastScannedId = "";

    public ScannerBlockEntity1201() {
        super(ModBlocks1201.SCANNER_ENTITY, VoltageTier.HV, 512_000);
    }

    @Override protected int extraMetric() { return lastScannedId.isEmpty() ? 0 : 1; }
    @Override protected int machineKind() { return 1; }
    @Override protected int selectedItemRawId() {
        String idStr = !lastScannedId.isEmpty() ? lastScannedId
                : (progress > 0 && !inventory[INPUT_SLOT].isEmpty()
                        ? Reg119.ITEM.getId(inventory[INPUT_SLOT].getItem()).toString() : "");
        if (idStr.isEmpty()) return 0;
        Identifier id = Identifier.tryParse(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(idStr));
        if (id == null || !com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, id)) return 0;
        return Reg119.ITEM.getRawId(Reg119.ITEM.get(id));
    }

    @Override public void handleMachineAction(ServerPlayerEntity player, int actionId, int arg) {
        if (actionId == ACTION_SCANNER_SAVE && !lastScannedId.isEmpty()) {
            PatternStorageBlockEntity1201 adjacentStorage = findAdjacentPatternStorage();
            boolean hasCrystal = isValidInvStack(CRYSTAL_SLOT, inventory[CRYSTAL_SLOT]) && inventory[OUTPUT_SLOT].isEmpty();
            boolean saved = false;
            if (adjacentStorage != null && adjacentStorage.addPattern(lastScannedId)) { /* LOW-SCAN */
                saved = true;
            }
            if (hasCrystal) {
                ItemStack pattern = new ItemStack(ModItems1201.MEMORY_CRYSTAL);
                pattern.getOrCreateTag().putString("scanned", lastScannedId);
                inventory[OUTPUT_SLOT] = pattern;
                inventory[CRYSTAL_SLOT].decrement(1);
                saved = true;
            }
            if (saved) {
                lastScannedId = "";
                markDirty();
            }
        } else if (actionId == ACTION_SCANNER_DELETE) {
            lastScannedId = "";
            resetProgress();
            markDirty();
        }
    }

    private PatternStorageBlockEntity1201 findAdjacentPatternStorage() {
        if (world == null) return null;
        for (Direction dir : Direction.values()) {
            BlockPos adj = pos.offset(dir);
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj)) continue;
            BlockEntity be = world.getBlockEntity(adj);
            if (be instanceof PatternStorageBlockEntity1201) { PatternStorageBlockEntity1201 ps = (PatternStorageBlockEntity1201) (be); return ps; }
        }
        return null;
    }

    @Override protected boolean processTick() {
        PatternStorageBlockEntity1201 adjacentStorage = findAdjacentPatternStorage();
        boolean hasCrystal = isValidInvStack(CRYSTAL_SLOT, inventory[CRYSTAL_SLOT]);
        boolean directTarget = hasCrystal || adjacentStorage != null;
        if (!lastScannedId.isEmpty() || !isValidInvStack(INPUT_SLOT, inventory[INPUT_SLOT])) {
            resetProgress();
            return false;
        }
        trackInput(inventory[INPUT_SLOT]);
        if (hasCrystal && !inventory[OUTPUT_SLOT].isEmpty()) return false;
        if (energy.buffer().stored() < 256) return false;
        energy.buffer().extract(256);
        if (++progress >= duration()) {
            String id = com.ic2port.fabric.v114.util.Misc116.toCoreItemId(
                    Reg119.ITEM.getId(inventory[INPUT_SLOT].getItem()).toString());
            if (directTarget) {
                boolean saved = false;
                if (adjacentStorage != null) {
                    saved |= adjacentStorage.addPattern(id);
                }
                if (hasCrystal) {
                    ItemStack pattern = new ItemStack(ModItems1201.MEMORY_CRYSTAL);
                    pattern.getOrCreateTag().putString("scanned", id);
                    inventory[OUTPUT_SLOT] = pattern;
                    inventory[CRYSTAL_SLOT].decrement(1);
                    saved = true;
                }
                if (!saved) {
                    lastScannedId = id;
                }
            } else {
                lastScannedId = id;
            }
            inventory[INPUT_SLOT].decrement(1);
            resetProgress();
        }
        return true;
    }

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        if (!lastScannedId.isEmpty()) nbt.putString("lastScanned", lastScannedId);
    

        return nbt;

    }

    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        String saved = com.ic2port.fabric.v114.util.Misc116.toCoreItemId(nbt.getString("lastScanned"));
        Identifier sid = saved == null ? null : Identifier.tryParse(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(saved));
        lastScannedId = sid != null && com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, sid)
                && ReplicationRecipes.canReplicate(saved) ? saved : "";
    }

    @Override protected int duration() { return 3_300; }
    @Override protected int outputSlot() { return OUTPUT_SLOT; }
    @Override protected String[] inventoryKeys() { return new String[]{"input", "crystal", "output"}; }
    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (slot == CRYSTAL_SLOT) return com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.MEMORY_CRYSTAL)
                && (stack.getTag() == null || !stack.getTag().contains("scanned"));
        return slot == INPUT_SLOT
                && ReplicationRecipes.canReplicate(com.ic2port.fabric.v114.util.Misc116.toCoreItemId(
                        Reg119.ITEM.getId(stack.getItem()).toString()));
    }
}
