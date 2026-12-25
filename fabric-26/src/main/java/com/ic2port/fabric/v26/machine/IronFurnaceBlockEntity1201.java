package com.ic2port.fabric.v26.machine;

import com.ic2port.fabric.v26.ModBlocks1201;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class IronFurnaceBlockEntity1201 extends AbstractFurnaceBlockEntity {
    private int speedCounter;

    public IronFurnaceBlockEntity1201(BlockPos pos, BlockState state) { super(ModBlocks1201.IRON_FURNACE_ENTITY, pos, state, RecipeType.SMELTING); }
    public int cookProgressPercent() {
        int total = dataAccess.get(3);
        int cook = dataAccess.get(2);
        return (dataAccess.get(0) > 0 && total > 0 && cook > 0) ? Math.min(100, cook * 100 / total) : 0;
    }
    @Override protected Component getDefaultName() { return Component.translatable("block.ic2port.iron_furnace"); }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) { return new FurnaceMenu(id, player, this, dataAccess); }

    /** 1.25x smelting speed (160 ticks/item, 10 items per coal) with zero extra fuel consumption. */
    public static void tick(Level world, BlockPos pos, BlockState state, IronFurnaceBlockEntity1201 entity) {
        if (!world.isClientSide()) {
            int burn = entity.dataAccess.get(0);
            int cook = entity.dataAccess.get(2);
            int total = entity.dataAccess.get(3);
            if (burn > 0 && cook > 0 && total > 1) {
                if (++entity.speedCounter >= 4) {
                    entity.speedCounter = 0;
                    if (cook < total - 1) {
                        entity.dataAccess.set(2, cook + 1);
                        entity.setChanged();
                    }
                }
            } else {
                // Seed at 1 so the current cook=0 tick counts as tick 1 of the 4-tick cycle (exact 160 ticks/item).
                entity.speedCounter = 1;
            }
        }
        if (world instanceof net.minecraft.server.level.ServerLevel sw) {
            AbstractFurnaceBlockEntity.serverTick(sw, pos, state, entity);
        }
    }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putInt("speedCounter", speedCounter);
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {speedCounter = Math.max(0, Math.min(3, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "speedCounter")));
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {speedCounter = Math.max(0, Math.min(3, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "speedCounter")));*///? }
    }
}
