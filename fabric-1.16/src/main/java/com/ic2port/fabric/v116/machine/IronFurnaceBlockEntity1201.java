package com.ic2port.fabric.v116.machine;

import com.ic2port.fabric.v116.ModBlocks1201;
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

    public IronFurnaceBlockEntity1201() { super(ModBlocks1201.IRON_FURNACE_ENTITY, RecipeType.SMELTING); }
    public int cookProgressPercent() {
        int total = propertyDelegate.get(3);
        int cook = propertyDelegate.get(2);
        return (propertyDelegate.get(0) > 0 && total > 0 && cook > 0) ? Math.min(100, cook * 100 / total) : 0;
    }
    @Override protected Text getContainerName() { return com.ic2port.fabric.v116.util.Text119.translatable("block.ic2port.iron_furnace"); }
    @Override protected ScreenHandler createScreenHandler(int id, PlayerInventory player) { return new FurnaceScreenHandler(id, player, this, propertyDelegate); }

    @Override public void tick() {
        if (world != null && !world.isClient) {
            int burn = propertyDelegate.get(0);
            int cook = propertyDelegate.get(2);
            int total = propertyDelegate.get(3);
            if (burn > 0 && cook > 0 && total > 1) {
                if (++speedCounter >= 4) {
                    speedCounter = 0;
                    if (cook < total - 1) {
                        propertyDelegate.set(2, cook + 1);
                        markDirty();
                    }
                }
            } else {
                speedCounter = 1;
            }
        }
        super.tick();
    }

    /** 1.25x smelting speed (160 ticks/item, 10 items per coal) with zero extra fuel consumption. */
    public static void tick(World world, BlockPos pos, BlockState state, IronFurnaceBlockEntity1201 entity) {
        entity.tick();
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putInt("speedCounter", speedCounter);
    

        return nbt;

    }

    @Override public void fromTag(net.minecraft.block.BlockState state, NbtCompound nbt) {
        super.fromTag(state, nbt);
        speedCounter = Math.max(0, Math.min(3, nbt.getInt("speedCounter")));
    }
}
