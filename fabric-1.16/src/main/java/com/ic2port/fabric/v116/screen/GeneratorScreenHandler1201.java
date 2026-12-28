package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.item.ChargeableItem1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.Slot;
import com.ic2port.fabric.v116.ModBlocks1201;
import com.ic2port.fabric.v116.network.Ic2Packets1201;
import net.minecraft.inventory.SimpleInventory;
import com.ic2port.fabric.v116.util.Reg119;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.server.network.ServerPlayerEntity;

public final class GeneratorScreenHandler1201 extends ScreenHandler
        implements Ic2Packets1201.ScreenActionTarget {
    private final Inventory machineInventory;
    private final PropertyDelegate properties;
    private final ScreenHandlerContext context;
    private final String generatorId;

    public GeneratorScreenHandler1201(int syncId, PlayerInventory inventory) {
        this(syncId, inventory, new SimpleInventory(3), defaultProps(), ScreenHandlerContext.EMPTY, "generator");
    }

    private static PropertyDelegate defaultProps() {
        ArrayPropertyDelegate d = new ArrayPropertyDelegate(22);
        d.set(21, 7);
        return d;
    }

    private static int defaultSlotMask(String id) {
        switch (id) {
    case "geothermal_generator":
    case "semifluid_generator":
    case "water_generator":
return 7;
    case "solid_heat_generator":
    case "fluid_heat_generator":
return 3;
    case "solar_generator":
    case "wind_generator":
    case "stirling_generator":
    case "kinetic_generator":
    case "creative_generator":
return 4;
    case "generator":
    case "rt_generator":
    case "electric_heat_generator":
    case "electric_kinetic_generator":
return 5;
    case "rt_heat_generator":
    case "wind_kinetic_generator":
    case "water_kinetic_generator":
    case "steam_kinetic_generator":
return 1;
    case "steam_generator":
    case "stirling_kinetic_generator":
    case "steam_repressurizer":
    case "manual_kinetic_generator":
    case "steam_engine":
return 0;
    default:
return 7;
}
    }

    public GeneratorScreenHandler1201(int syncId, PlayerInventory inventory, PacketByteBuf buf) {
        this(syncId, inventory, new SimpleInventory(3), buf.readString(64));
    }

    private GeneratorScreenHandler1201(int syncId, PlayerInventory inventory, Inventory inv, String generatorId) {
        this(syncId, inventory, inv, defaultPropsFor(generatorId), ScreenHandlerContext.EMPTY, generatorId);
    }

    private static PropertyDelegate defaultPropsFor(String id) {
        ArrayPropertyDelegate d = new ArrayPropertyDelegate(22);
        d.set(21, defaultSlotMask(id));
        return d;
    }

    public GeneratorScreenHandler1201(int syncId, PlayerInventory inventory, Inventory machineInventory, PropertyDelegate properties, ScreenHandlerContext context) {
        this(syncId, inventory, machineInventory, properties, context,
                machineInventory instanceof com.ic2port.fabric.v116.machine.GeneratorBlockEntity1201 ? ((com.ic2port.fabric.v116.machine.GeneratorBlockEntity1201) machineInventory).generatorId() : "generator");
    }

    public GeneratorScreenHandler1201(int syncId, PlayerInventory inventory, Inventory machineInventory,
            PropertyDelegate properties, ScreenHandlerContext context, String generatorId) {
        super(ModBlocks1201.GENERATOR_SCREEN, syncId);
        this.machineInventory = machineInventory;
        this.properties = properties;
        this.context = context;
        this.generatorId = generatorId == null || generatorId.isEmpty() ? "generator" : generatorId;
        checkDataCount(properties, 2);
        addProperties(properties);
        machineInventory.onOpen(inventory.player);
        int[] s0 = slotPos(this.generatorId, 0);
        int[] s1 = slotPos(this.generatorId, 1);
        int[] s2 = slotPos(this.generatorId, 2);
        addSlot(new FuelSlot(machineInventory, 0, s0[0], s0[1]));
        addSlot(new Slot(machineInventory, 1, s1[0], s1[1]) {
            @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT) @Override public boolean doDrawHoveringEffect() { return isEnabled(); }
            public boolean isEnabled() { return (slotMask() & 2) != 0; }
            @Override public boolean canInsert(ItemStack stack) { return false; }
        });
        addSlot(new Slot(machineInventory, 2, s2[0], s2[1]) {
            @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT) @Override public boolean doDrawHoveringEffect() { return isEnabled(); }
            public boolean isEnabled() { return (slotMask() & 4) != 0; }
            @Override public boolean canInsert(ItemStack stack) {
                if (!isEnabled()) return false;
                if (machineInventory instanceof SimpleInventory) {
                    int maxTier = clientChargeTierLevel();
                    return ("electric_heat_generator".equals(generatorId) || "electric_kinetic_generator".equals(generatorId))
                            ? (ChargeableItem1201.isDischargeable(stack)
                            && (ChargeableItem1201.capacityOf(stack) <= 0L
                            || ChargeableItem1201.tierOf(stack).level() <= maxTier))
                            : (ChargeableItem1201.capacityOf(stack) > 0
                            && ChargeableItem1201.tierOf(stack).level() <= maxTier);
                }
                return machineInventory.isValid(2, stack);
            }
            @Override public int getMaxItemCount(ItemStack stack) {
                return ChargeableItem1201.capacityOf(stack) > 0 ? 1 : 64;
            }
        });
        if (!"steam_generator".equals(this.generatorId)) {
            addPlayerInventory(inventory, playerInvY(this.generatorId));
        }
    }

    public String generatorId() { return generatorId; }
    private int clientChargeTierLevel() {
        switch (generatorId) {
            case "creative_generator": return 4;
            case "kinetic_generator":
            case "electric_heat_generator":
            case "electric_kinetic_generator": return 3;
            default: return 1;
        }
    }
    public int panelWidth() { return 176; }
    public int panelHeight() {
        switch (generatorId) {
    case "steam_generator":
return 220;
    case "stirling_kinetic_generator":
return 204;
    default:
return 166;
}
    }

    private static int playerInvY(String id) {
        return "stirling_kinetic_generator".equals(id) ? 122 : 84;
    }

    private static int[] slotPos(String id, int slot) {
        switch (id) {
    case "generator":
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 0:
return new int[]{57, 53};
    case 2:
return new int[]{57, 17};
    default:
return new int[]{112, 53};
} })).get();
    case "geothermal_generator":
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 0:
return new int[]{27, 17};
    case 1:
return new int[]{27, 53};
    default:
return new int[]{115, 49};
} })).get();
    case "semifluid_generator":
    case "fluid_heat_generator":
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 0:
return new int[]{27, 21};
    case 1:
return new int[]{27, 54};
    default:
return new int[]{117, 49};
} })).get();
    case "solar_generator":
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 2:
return new int[]{80, 26};
    default:
return new int[]{80, 53};
} })).get();
    case "wind_generator":
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 2:
return new int[]{81, 27};
    default:
return new int[]{81, 53};
} })).get();
    case "water_generator":
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 0:
return new int[]{81, 54};
    case 1:
return new int[]{115, 54};
    default:
return new int[]{81, 18};
} })).get();
    case "rt_generator":
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 0:
return new int[]{49, 35};
    case 2:
return new int[]{81, 53};
    default:
return new int[]{49, 53};
} })).get();
    case "creative_generator":
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 2:
return new int[]{80, 35};
    default:
return new int[]{44, 35};
} })).get();
    case "solid_heat_generator":
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 0:
return new int[]{80, 45};
    case 1:
return new int[]{113, 45};
    default:
return new int[]{152, 45};
} })).get();
    case "electric_heat_generator":
    case "electric_kinetic_generator":
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 0:
return new int[]{44, 27};
    case 2:
return new int[]{8, 62};
    default:
return new int[]{152, 27};
} })).get();
    case "rt_heat_generator":
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 0:
return new int[]{62, 27};
    default:
return new int[]{152, 27};
} })).get();
    case "stirling_generator":
    case "kinetic_generator":
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 2:
return new int[]{152, 35};
    default:
return new int[]{8, 35};
} })).get();
    case "wind_kinetic_generator":
    case "water_kinetic_generator":
    case "steam_kinetic_generator":
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 0:
return new int[]{80, 26};
    default:
return new int[]{152, 26};
} })).get();
    default:
return ((java.util.function.Supplier<int[]>) (() -> { switch (slot) {
    case 0:
return new int[]{80, 44};
    case 1:
return new int[]{112, 44};
    default:
return new int[]{80, 18};
} })).get();
}
    }

    private void addPlayerInventory(PlayerInventory inv, int invY) {
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, invY + 58));
    }
    public int burnTicks() { return properties.get(0) & 0xFFFF; } /* R3-BUG-06 */
    public int totalBurnTicks() { return properties.get(1) & 0xFFFF; }
    public long energy() {
        if (properties.size() > 8) return EnergyProperties1201.read32(properties, 2, 8);
        return properties.size() > 2 ? (properties.get(2) & 0xFFFFL) : 0L;
    }
    public long energyCapacity() {
        return properties.size() > 10
                ? Math.max(1L, EnergyProperties1201.read32(properties, 9, 10))
                : 4000L;
    }
    public int heat() { return properties.size() > 3 ? (properties.get(3) & 0xFFFF) : 0; }
    public int kinetic() { return properties.size() > 4 ? properties.get(4) : 0; }
    public int boilerTemp() { return properties.size() > 5 ? properties.get(5) : 0; }
    public int fluidInMb() { return properties.size() > 6 ? properties.get(6) : 0; }
    public int fluidOutMb() { return properties.size() > 7 ? properties.get(7) : 0; }
    public int pressureSetting() { return properties.size() > 11 ? properties.get(11) : 0; }
    public int waterRateMb() { return properties.size() > 12 ? properties.get(12) : 10; }
    public boolean isLit() { return properties.size() > 13 && properties.get(13) != 0; }
    public int kineticRate() { return properties.size() > 14 ? properties.get(14) : 0; }
    public int windStrength() { return properties.size() > 15 ? properties.get(15) : 0; }
    public int kineticStatus() { return properties.size() > 16 ? properties.get(16) : 0; }
    public int requiredWind() { return properties.size() > 17 ? properties.get(17) : 0; }
    public int boilerCalcificationPct() { return properties.size() > 18 ? properties.get(18) : 0; }
    public int inputFluidRawId() { return properties.size() > 19 ? (properties.get(19) & 0xFFFF) : 0; }
    public int outputFluidRawId() { return properties.size() > 20 ? (properties.get(20) & 0xFFFF) : 0; }
    public int slotMask() { return properties.size() > 21 ? properties.get(21) : 7; }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (machineInventory instanceof Ic2Packets1201.MachineActionHandler
                && canUse(player)) { Ic2Packets1201.MachineActionHandler handler = (Ic2Packets1201.MachineActionHandler) (machineInventory); 
            handler.handleMachineAction(player, actionId, arg);
        }
    }
    @Override public ItemStack transferSlot(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasStack()) return ItemStack.EMPTY;
        ItemStack moving = slot.getStack(); ItemStack original = moving.copy();
        if (slots.size() <= 3) return ItemStack.EMPTY;
        if (index < 3) {
            if (!insertItem(moving, 3, slots.size(), true)) return ItemStack.EMPTY;
        } else if (isSlot2PriorityItem(moving) && com.ic2port.fabric.v116.util.Misc116.slotEnabled(slots.get(2)) && slots.get(2).canInsert(moving)) {
            if (!insertRespectingSlotLimit(moving, 2, 3)) return ItemStack.EMPTY;
        } else if (com.ic2port.fabric.v116.util.Misc116.slotEnabled(slots.get(0)) && slots.get(0).canInsert(moving)) {
            if (!insertRespectingSlotLimit(moving, 0, 1)) return ItemStack.EMPTY;
        } else if (com.ic2port.fabric.v116.util.Misc116.slotEnabled(slots.get(2)) && slots.get(2).canInsert(moving)) {
            if (!insertRespectingSlotLimit(moving, 2, 3)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) slot.setStack(ItemStack.EMPTY); else slot.markDirty(); return original;
    }

    private static boolean isSlot2PriorityItem(ItemStack stack) {
        return ChargeableItem1201.capacityOf(stack) > 0;
    }

    private boolean insertRespectingSlotLimit(ItemStack stack, int startIndex, int endIndex) {
        boolean moved = false;
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = startIndex; i < endIndex && !stack.isEmpty(); i++) {
                Slot dst = slots.get(i);
                if (!com.ic2port.fabric.v116.util.Misc116.slotEnabled(dst) || !dst.canInsert(stack)) continue;
                int limit = Math.min(dst.getMaxItemCount(stack), stack.getMaxCount());
                if (limit <= 0) continue;
                ItemStack cur = dst.getStack();
                if (pass == 0 && !cur.isEmpty() && com.ic2port.fabric.v116.util.Misc116.canCombine(cur, stack) && cur.getCount() < limit) {
                    int add = Math.min(stack.getCount(), limit - cur.getCount());
                    cur.increment(add);
                    stack.decrement(add);
                    dst.markDirty();
                    moved = true;
                } else if (pass == 1 && cur.isEmpty()) {
                    int add = Math.min(stack.getCount(), limit);
                    dst.setStack(stack.split(add));
                    dst.markDirty();
                    moved = true;
                }
            }
        }
        return moved;
    }
    @Override public boolean canUse(PlayerEntity player) {
        return machineInventory.canPlayerUse(player);
    }
    @Override public void close(PlayerEntity player) {
        super.close(player);
        machineInventory.onClose(player);
    }
    private final class FuelSlot extends Slot {
        private final int slotIndex;
        FuelSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
            this.slotIndex = index;
        }
        @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT) @Override public boolean doDrawHoveringEffect() { return isEnabled(); }
        public boolean isEnabled() { return (slotMask() & 1) != 0; }
        @Override public boolean canInsert(ItemStack stack) {
            if (!isEnabled() || stack.isEmpty()) return false;
            if (inventory instanceof SimpleInventory) {
                String path = Reg119.ITEM.getId(stack.getItem()).getPath();
                switch (generatorId) {
    case "rt_generator":
    case "rt_heat_generator":
return "radioisotope_heat_generator_pellet".equals(path);
    case "electric_heat_generator":
return "coil".equals(path);
    case "electric_kinetic_generator":
return "electric_motor".equals(path);
    case "wind_kinetic_generator":
return (path.startsWith("rotor_") || path.endsWith("_rotor")) && !"water_kinetic_generator_rotor".equals(path);
    case "water_kinetic_generator":
return path.startsWith("rotor_") || path.endsWith("_rotor");
    case "steam_kinetic_generator":
return "steam_turbine".equals(path);
    case "water_generator":
return com.ic2port.fabric.v116.util.Misc116.isOf(stack, net.minecraft.item.Items.WATER_BUCKET)
    || (stack.getItem() instanceof com.ic2port.fabric.v116.item.FluidCellItem1201
    && com.ic2port.fabric.v116.item.FluidCellItem1201.fluid(stack).isOf(net.minecraft.fluid.Fluids.WATER));
    case "geothermal_generator":
return com.ic2port.fabric.v116.util.Misc116.isOf(stack, net.minecraft.item.Items.LAVA_BUCKET)
    || (stack.getItem() instanceof com.ic2port.fabric.v116.item.FluidCellItem1201
    && com.ic2port.fabric.v116.item.FluidCellItem1201.fluid(stack).isOf(net.minecraft.fluid.Fluids.LAVA));
    case "semifluid_generator":
    case "fluid_heat_generator":
return (stack.getItem() instanceof net.minecraft.item.BucketItem && !com.ic2port.fabric.v116.util.Misc116.isOf(stack, net.minecraft.item.Items.BUCKET))
    || (stack.getItem() instanceof com.ic2port.fabric.v116.item.FluidCellItem1201
    && !com.ic2port.fabric.v116.item.FluidCellItem1201.fluid(stack).isBlank())
    || "biofuel_cell".equals(path);
    default:
return !com.ic2port.fabric.v116.util.Misc116.isOf(stack, net.minecraft.item.Items.LAVA_BUCKET)
    && net.fabricmc.fabric.api.registry.FuelRegistry.INSTANCE.get(stack.getItem()) != null;
}
            }
            return inventory.isValid(this.slotIndex, stack);
        }
        @Override public int getMaxItemCount(ItemStack stack) {
            String p = Reg119.ITEM.getId(stack.getItem()).getPath();
            if ("radioisotope_heat_generator_pellet".equals(p)) return 6;
            if ("coil".equals(p) || "electric_motor".equals(p)) return 10;
            if ("steam_turbine".equals(p) || p.startsWith("rotor_") || p.endsWith("_rotor")) return 1;
            return 64;
        }
    }
}
