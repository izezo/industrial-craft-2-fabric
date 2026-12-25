package com.ic2port.fabric.v1206.machine;

import com.ic2port.fabric.v1206.ModBlocks1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.recipe.RecipeType;
import net.minecraft.screen.*;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class IronFurnaceBlockEntity1201 extends AbstractFurnaceBlockEntity {
    private int speedCounter;

    public IronFurnaceBlockEntity1201(BlockPos pos, BlockState state) { super(ModBlocks1201.IRON_FURNACE_ENTITY, pos, state, RecipeType.SMELTING); }
    public int cookProgressPercent() {
        int total = propertyDelegate.get(3);
        int cook = propertyDelegate.get(2);
        return (propertyDelegate.get(0) > 0 && total > 0 && cook > 0) ? Math.min(100, cook * 100 / total) : 0;
    }
    @Override protected Text getContainerName() { return Text.translatable("block.ic2port.iron_furnace"); }
    @Override protected ScreenHandler createScreenHandler(int id, PlayerInventory player) { return new FurnaceScreenHandler(id, player, this, propertyDelegate); }

    /** 1.25x smelting speed (160 ticks/item, 10 items per coal) with zero extra fuel consumption. */
    public static void tick(World world, BlockPos pos, BlockState state, IronFurnaceBlockEntity1201 entity) {
        if (!world.isClient) {
            int burn = entity.propertyDelegate.get(0);
            int cook = entity.propertyDelegate.get(2);
            int total = entity.propertyDelegate.get(3);
            if (burn > 0 && cook > 0 && total > 1) {
                if (++entity.speedCounter >= 4) {
                    entity.speedCounter = 0;
                    if (cook < total - 1) {
                        entity.propertyDelegate.set(2, cook + 1);
                        entity.markDirty();
                    }
                }
            } else {
                // Seed at 1 so the current cook=0 tick counts as tick 1 of the 4-tick cycle (exact 160 ticks/item).
                entity.speedCounter = 1;
            }
        }
        AbstractFurnaceBlockEntity.tick(world, pos, state, entity);
    }

    @Override protected void writeNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        nbt.putInt("speedCounter", speedCounter);
    }

    @Override public void readNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        speedCounter = Math.max(0, Math.min(3, nbt.getInt("speedCounter")));
    }
}
