package com.ic2port.fabric.v114.special;

import com.ic2port.fabric.v114.ModBlocks1201;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.util.PacketByteBuf;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.container.*;
import net.minecraft.container.Slot;
import net.minecraft.text.Text;

/** Owner-only shop configuration, or a single program slot for terraforming. */
public final class SpecialScreenHandler1201 extends Container {
    private final Inventory inventory;
    private final Inventory distanceAnchor;
    private final PropertyDelegate properties;
    private final int initialMode;

    public SpecialScreenHandler1201(int id, PlayerInventory player) {
        this(id, player, new BasicInventory(27), null, defaultProps(0));
    }

    public SpecialScreenHandler1201(int id, PlayerInventory player, PacketByteBuf buf) {
        this(id, player, new BasicInventory(27), null, defaultProps(buf.readVarInt()));
    }

    private static PropertyDelegate defaultProps(int mode) {
        net.minecraft.container.ArrayPropertyDelegate props = new ArrayPropertyDelegate(3);
        props.set(0, mode);
        return props;
    }

    public SpecialScreenHandler1201(int id, PlayerInventory player, SpecialMachineBlockEntity1201 machine) {
        this(id, player, machine, (Inventory) null);
    }
    public SpecialScreenHandler1201(int id, PlayerInventory player, SpecialMachineBlockEntity1201 machine, Inventory distanceAnchor) {
        this(id, player, machine, distanceAnchor, new PropertyDelegate() {
            public int size() { return 3; }
            public int get(int index) {
                if (index == 0) {
                    if (machine.isTrade()) return machine.ownedBy(player.player) ? 1 : 2;
                    return machine.isSafe() ? 3 : 0;
                }
                return index == 1
                        ? (int)(machine.energy.buffer().stored() & 65535) : (int)(machine.energy.buffer().stored() >>> 16);
            }
            public void set(int index, int value) { }
        });
    }
    public SpecialScreenHandler1201(int id, PlayerInventory player, Inventory inventory, PropertyDelegate properties) {
        this(id, player, inventory, null, properties);
    }
    private SpecialScreenHandler1201(int id, PlayerInventory player, Inventory inventory, Inventory distanceAnchor, PropertyDelegate properties) {
        super(ModBlocks1201.SPECIAL_SCREEN, id);
        this.inventory = inventory;
        this.distanceAnchor = distanceAnchor;
        this.properties = properties;
        this.initialMode = properties.get(0);
        inventory.onInvOpen(player.player);
        int invY = initialMode == 1 ? 110 : 84;
        for (int i = 0; i < 27; i++) {
            final int slot = i;
            int sx;
            int sy;
            if (initialMode == 0) {
                sx = slot == 0 ? 80 : 8 + (i % 9) * 18;
                sy = slot == 0 ? 35 : 18 + (i / 9) * 18;
            } else if (initialMode == 2) {
                sx = slot == 0 ? 50 : (slot == 1 ? 80 : 8 + (i % 9) * 18);
                sy = (slot < 2) ? 19 : 18 + (i / 9) * 18;
            } else if (initialMode == 1) {
                sx = 8 + (i % 9) * 18;
                sy = 30 + (i / 9) * 18;
            } else {
                sx = 8 + (i % 9) * 18;
                sy = 18 + (i / 9) * 18;
            }
            addSlot(new Slot(inventory, i, sx, sy) {
                @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT) @Override public boolean doDrawHoveringEffect() { return isEnabled(); }
                public boolean isEnabled() { return isCustomer() ? slot < 2 : (isTrade() || isSafe() || slot == 0); }
                @Override public boolean canInsert(ItemStack stack) {
                    if (isCustomer() || !isEnabled()) return false;
                    if (inventory instanceof BasicInventory) {
                        if (initialMode == 0) {
                            net.minecraft.util.Identifier id = Reg119.ITEM.getId(stack.getItem());
                            return slot == 0 && id.getNamespace().equals("ic2port")
                                    && id.getPath().matches("tfbp_(cultivation|irrigation|chilling|desertification|flatification|mushroom|freezing|heating)");
                        }
                        if (initialMode == 1) {
                            return slot >= 0 && slot < 14;
                        }
                    }
                    if (isSafe() && (net.minecraft.block.Block.getBlockFromItem(stack.getItem()) instanceof net.minecraft.block.ShulkerBoxBlock || "personal_safe".equals(com.ic2port.fabric.v114.util.Reg119.ITEM.getId(stack.getItem()).getPath()))) return false;
                    return inventory.isValidInvStack(slot, stack);
                }
                @Override public boolean canTakeItems(PlayerEntity player) { return !isCustomer(); }
            });
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(player, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(player, col, 8 + col * 18, invY + 58));
        addProperties(properties);
    }
    public int mode() { return properties.get(0); }
    public int panelHeight() { return initialMode == 1 ? 192 : 166; }
    public boolean isTrade() { return properties.get(0) == 1 || properties.get(0) == 2; }
    public boolean isCustomer() { return properties.get(0) == 2; }
    public boolean isSafe() { return properties.get(0) == 3; }
    public long energy() { return (properties.get(1) & 65535L) | ((properties.get(2) & 65535L) << 16); }
    @Override public boolean canUse(PlayerEntity player) {
        if (distanceAnchor == null) return inventory.canPlayerUseInv(player);
        if (!distanceAnchor.canPlayerUseInv(player)) return false;
        if (inventory instanceof SpecialMachineBlockEntity1201) { SpecialMachineBlockEntity1201 remote = (SpecialMachineBlockEntity1201) (inventory); 
            if (distanceAnchor instanceof SpecialMachineBlockEntity1201) {
                SpecialMachineBlockEntity1201 relay = (SpecialMachineBlockEntity1201) distanceAnchor;
                if (relay.isRemoved() || !remote.getPos().equals(relay.target())) {
                    return false;
                }
            }
            return !remote.isRemoved() && remote.getWorld() != null && remote.getWorld() == player.world
                    && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(remote.getWorld(), remote.getPos())
                    && remote.getWorld().getBlockEntity(remote.getPos()) == remote;
        }
        return inventory.canPlayerUseInv(player);
    }
    @Override public boolean onButtonClick(PlayerEntity player, int id) {
        if (player.isSpectator() || id != 0 || !isCustomer() || !canUse(player) || !(inventory instanceof SpecialMachineBlockEntity1201)) return false; SpecialMachineBlockEntity1201 machine = (SpecialMachineBlockEntity1201) (inventory); 
        player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable(machine.trade(player, distanceAnchor != null) ? "message.ic2port.trade_ok" : "message.ic2port.trade_failed"), true);
        sendContentUpdates(); return true;
    }
    @Override public ItemStack transferSlot(PlayerEntity player, int index) {
        if (isCustomer() || !canUse(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index); if (!slot.hasStack() || !com.ic2port.fabric.v114.util.Misc116.slotEnabled(slot)) return ItemStack.EMPTY;
        ItemStack moving = slot.getStack(), original = moving.copy();
        if (index < 27) {
            if (!insertItem(moving, 27, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int start = isTrade() ? 2 : 0;
            int maxEnd = isTrade() ? 14 : (isSafe() ? 27 : 1);
            boolean moved = false;
            for (int pass = 0; pass < 2 && !moving.isEmpty(); pass++) {
                for (int i = start; i < maxEnd && !moving.isEmpty(); i++) {
                    Slot dst = slots.get(i);
                    if (!com.ic2port.fabric.v114.util.Misc116.slotEnabled(dst) || !dst.canInsert(moving)) continue;
                    ItemStack cur = dst.getStack();
                    int limit = Math.min(dst.getMaxStackAmount(moving), moving.getMaxCount());
                    if (pass == 0 && !cur.isEmpty() && com.ic2port.fabric.v114.util.Misc116.canCombine(cur, moving) && cur.getCount() < limit) {
                        int add = Math.min(moving.getCount(), limit - cur.getCount());
                        cur.increment(add);
                        moving.decrement(add);
                        dst.markDirty();
                        moved = true;
                    } else if (pass == 1 && cur.isEmpty()) {
                        int add = Math.min(moving.getCount(), limit);
                        dst.setStack(moving.split(add));
                        moved = true;
                    }
                }
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) slot.setStack(ItemStack.EMPTY); else slot.markDirty();
        return original;
    }
    @Override public void close(PlayerEntity player) { super.close(player); inventory.onInvClose(player); }
}
