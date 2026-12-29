package com.ic2port.fabric.v121.machine;

import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import com.ic2port.fabric.v121.network.Ic2Packets1201;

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
                        ? Registries.ITEM.getId(inventory[INPUT_SLOT].getItem()).toString() : "");
        if (idStr.isEmpty()) return 0;
        Identifier id = Identifier.tryParse(idStr);
        if (id == null || !Registries.ITEM.containsId(id)) return 0;
        return Registries.ITEM.getRawId(Registries.ITEM.get(id));
    }

    @Override public void handleMachineAction(ServerPlayerEntity player, int actionId, int arg) {
        if (actionId == ACTION_SCANNER_SAVE && !lastScannedId.isEmpty()) {
            PatternStorageBlockEntity1201 adjacentStorage = findAdjacentPatternStorage();
            boolean hasCrystal = isValid(CRYSTAL_SLOT, inventory[CRYSTAL_SLOT]) && inventory[OUTPUT_SLOT].isEmpty();
            boolean saved = false;
            if (adjacentStorage != null && adjacentStorage.addPattern(lastScannedId)) { /* LOW-SCAN */
                saved = true;
            }
            if (hasCrystal) {
                ItemStack pattern = new ItemStack(ModItems1201.MEMORY_CRYSTAL);
                com.ic2port.fabric.v121.util.ItemNbt1206.putString(pattern, "scanned", lastScannedId);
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
            if (!world.isChunkLoaded(adj)) continue;
            BlockEntity be = world.getBlockEntity(adj);
            if (be instanceof PatternStorageBlockEntity1201 ps) return ps;
        }
        return null;
    }

    @Override protected boolean processTick() {
        PatternStorageBlockEntity1201 adjacentStorage = findAdjacentPatternStorage();
        boolean hasCrystal = isValid(CRYSTAL_SLOT, inventory[CRYSTAL_SLOT]);
        boolean directTarget = hasCrystal || adjacentStorage != null;
        if (!lastScannedId.isEmpty() || !isValid(INPUT_SLOT, inventory[INPUT_SLOT])) {
            resetProgress();
            return false;
        }
        trackInput(inventory[INPUT_SLOT]);
        if (hasCrystal && !inventory[OUTPUT_SLOT].isEmpty()) return false;
        if (energy.buffer().stored() < 256) return false;
        energy.buffer().extract(256);
        if (++progress >= duration()) {
            String id = Registries.ITEM.getId(inventory[INPUT_SLOT].getItem()).toString();
            if (directTarget) {
                boolean saved = false;
                if (adjacentStorage != null) {
                    saved |= adjacentStorage.addPattern(id);
                }
                if (hasCrystal) {
                    ItemStack pattern = new ItemStack(ModItems1201.MEMORY_CRYSTAL);
                    com.ic2port.fabric.v121.util.ItemNbt1206.putString(pattern, "scanned", id);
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
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {if (!lastScannedId.isEmpty()) nbt.putString("lastScanned", lastScannedId);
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
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        String saved = com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "lastScanned");
        Identifier sid = Identifier.tryParse(saved);
        lastScannedId = sid != null && Registries.ITEM.containsId(sid)
                && com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.canReplicate(saved) ? saved : "";
    }

    @Override protected int duration() { return 3_300; }
    @Override protected int outputSlot() { return OUTPUT_SLOT; }
    @Override protected String[] inventoryKeys() { return new String[]{"input", "crystal", "output"}; }
    @Override public boolean isValid(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (slot == CRYSTAL_SLOT) return stack.isOf(ModItems1201.MEMORY_CRYSTAL)
                && (com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null || !com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains("scanned"));
        return slot == INPUT_SLOT
                && com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.canReplicate(Registries.ITEM.getId(stack.getItem()).toString());
    }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
        if (world != null && !world.isClient && !oldState.isOf(world.getBlockState(pos).getBlock())) {
            net.minecraft.util.ItemScatterer.spawn(world, pos, this); clear();
        }
        super.onBlockReplaced(pos, oldState);
    }*/
    //? }
}
