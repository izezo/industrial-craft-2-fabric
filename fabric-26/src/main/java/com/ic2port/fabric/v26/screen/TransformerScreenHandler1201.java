package com.ic2port.fabric.v26.screen;

import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.energy.TransformerBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Dedicated ScreenHandler for LV/MV/HV/EV Transformers matching guitransfomer.png. */
public final class TransformerScreenHandler1201 extends AbstractContainerMenu implements Ic2Packets1201.ScreenActionTarget {
    private final ContainerData properties;
    private final ContainerLevelAccess context;
    private final TransformerBlockEntity1201 transformer;
    private final long capacity;
    private final long highLimit;
    private final long lowLimit;

    public TransformerScreenHandler1201(int syncId, Inventory playerInv) {
        this(syncId, playerInv, new SimpleContainerData(12), ContainerLevelAccess.NULL,
                null, TransformerCatalog.find("lv_transformer"));
    }

    public TransformerScreenHandler1201(int syncId, Inventory playerInv,
            ContainerData properties, ContainerLevelAccess context,
            TransformerBlockEntity1201 transformer, TransformerCatalog.TransformerSpec spec) {
        super(ModBlocks1201.TRANSFORMER_SCREEN, syncId);
        checkContainerDataCount(properties, 10);
        this.properties = properties;
        this.context = context;
        this.transformer = transformer;
        this.capacity = spec != null ? spec.buffer() : 2048L;
        this.highLimit = spec != null ? spec.inputTier().packetLimit() : 128L;
        this.lowLimit = spec != null ? spec.outputTier().packetLimit() : 32L;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col + row * 9 + 9, 8 + col * 18, 137 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col, 8 + col * 18, 195));
        }
        addDataSlots(properties);
    }

    public long energy() { return EnergyProperties1201.read(properties, 0); }
    public long capacity() { return Math.max(1L, EnergyProperties1201.read(properties, 4) > 0
            ? EnergyProperties1201.read(properties, 4) : capacity); }
    public int modeOrdinal() { return properties.get(8); }
    public boolean stepUp() { return properties.get(9) != 0; }
    public long highPacket() {
        int synced = properties.getCount() > 10 ? properties.get(10) : 0;
        return synced > 0 ? synced : highLimit;
    }
    public long lowPacket() {
        int synced = properties.getCount() > 11 ? properties.get(11) : 0;
        return synced > 0 ? synced : lowLimit;
    }

    @Override
    public void handleScreenAction(ServerPlayer player, int actionId, int arg) {
        if (transformer != null && stillValid(player)) {
            transformer.handleMachineAction(player, actionId, arg);
            broadcastChanges();
        }
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player player) {
        return transformer == null || context.evaluate((w, p) -> com.ic2port.fabric.v26.util.World121.entityWorld(player) == w && !transformer.isRemoved() && w.getBlockEntity(p) == transformer
                && player.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) <= 64.0, true);
    }
}
