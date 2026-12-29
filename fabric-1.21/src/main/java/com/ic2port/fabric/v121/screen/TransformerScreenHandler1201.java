package com.ic2port.fabric.v121.screen;

import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.energy.TransformerBlockEntity1201;
import com.ic2port.fabric.v121.network.Ic2Packets1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;

/** Dedicated ScreenHandler for LV/MV/HV/EV Transformers matching guitransfomer.png. */
public final class TransformerScreenHandler1201 extends ScreenHandler implements Ic2Packets1201.ScreenActionTarget {
    private final PropertyDelegate properties;
    private final ScreenHandlerContext context;
    private final TransformerBlockEntity1201 transformer;
    private final long capacity;
    private final long highLimit;
    private final long lowLimit;

    public TransformerScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new ArrayPropertyDelegate(12), ScreenHandlerContext.EMPTY,
                null, TransformerCatalog.find("lv_transformer"));
    }

    public TransformerScreenHandler1201(int syncId, PlayerInventory playerInv,
            PropertyDelegate properties, ScreenHandlerContext context,
            TransformerBlockEntity1201 transformer, TransformerCatalog.TransformerSpec spec) {
        super(ModBlocks1201.TRANSFORMER_SCREEN, syncId);
        checkDataCount(properties, 10);
        this.properties = properties;
        this.context = context;
        this.transformer = transformer;
        this.capacity = spec != null ? spec.buffer() : 2048L;
        this.highLimit = spec != null ? spec.inputTier().packetLimit() : 128L;
        this.lowLimit = spec != null ? spec.outputTier().packetLimit() : 32L;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 137 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 195));
        }
        addProperties(properties);
    }

    public long energy() { return EnergyProperties1201.read(properties, 0); }
    public long capacity() { return Math.max(1L, EnergyProperties1201.read(properties, 4) > 0
            ? EnergyProperties1201.read(properties, 4) : capacity); }
    public int modeOrdinal() { return properties.get(8); }
    public boolean stepUp() { return properties.get(9) != 0; }
    public long highPacket() {
        int synced = properties.size() > 10 ? properties.get(10) : 0;
        return synced > 0 ? synced : highLimit;
    }
    public long lowPacket() {
        int synced = properties.size() > 11 ? properties.get(11) : 0;
        return synced > 0 ? synced : lowLimit;
    }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (transformer != null && canUse(player)) {
            transformer.handleMachineAction(player, actionId, arg);
            sendContentUpdates();
        }
    }

    @Override public ItemStack quickMove(PlayerEntity player, int index) { return ItemStack.EMPTY; }
    @Override public boolean canUse(PlayerEntity player) {
        return transformer == null || context.get((w, p) -> com.ic2port.fabric.v121.util.World121.entityWorld(player) == w && !transformer.isRemoved() && w.getBlockEntity(p) == transformer
                && player.squaredDistanceTo(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) <= 64.0, true);
    }
}
