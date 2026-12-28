package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class GeneratorScreenHandler1201 extends AbstractContainerMenu
        implements Ic2Packets1201.ScreenActionTarget {
    private final Container machineInventory;
    private final ContainerData properties;
    private final ContainerLevelAccess context;
    private final String generatorId;

    public GeneratorScreenHandler1201(int syncId, Inventory inventory) {
        this(syncId, inventory, new SimpleContainer(3), defaultProps(), ContainerLevelAccess.NULL, "generator");
    }

    private static ContainerData defaultProps() {
        SimpleContainerData d = new SimpleContainerData(22);
        d.set(21, 7);
        return d;
    }

    private static int defaultSlotMask(String id) {
        return switch (id) {
            case "geothermal_generator", "semifluid_generator", "water_generator" -> 7;
            case "solid_heat_generator", "fluid_heat_generator" -> 3;
            case "solar_generator", "wind_generator", "stirling_generator", "kinetic_generator", "creative_generator" -> 4;
            case "generator", "rt_generator", "electric_heat_generator", "electric_kinetic_generator" -> 5;
            case "rt_heat_generator", "wind_kinetic_generator", "water_kinetic_generator", "steam_kinetic_generator" -> 1;
            case "steam_generator", "stirling_kinetic_generator", "steam_repressurizer", "manual_kinetic_generator", "steam_engine" -> 0;
            default -> 7;
        };
    }

    public GeneratorScreenHandler1201(int syncId, Inventory inventory, String generatorId) {
        this(syncId, inventory, new SimpleContainer(3), generatorId);
    }

    private GeneratorScreenHandler1201(int syncId, Inventory inventory, Container inv, String generatorId) {
        this(syncId, inventory, inv, defaultPropsFor(generatorId), ContainerLevelAccess.NULL, generatorId);
    }

    private static ContainerData defaultPropsFor(String id) {
        SimpleContainerData d = new SimpleContainerData(22);
        d.set(21, defaultSlotMask(id));
        return d;
    }

    public GeneratorScreenHandler1201(int syncId, Inventory inventory, Container machineInventory, ContainerData properties, ContainerLevelAccess context) {
        this(syncId, inventory, machineInventory, properties, context,
                machineInventory instanceof com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201 g ? g.generatorId() : "generator");
    }

    public GeneratorScreenHandler1201(int syncId, Inventory inventory, Container machineInventory,
            ContainerData properties, ContainerLevelAccess context, String generatorId) {
        super(ModBlocks1201.GENERATOR_SCREEN, syncId);
        this.machineInventory = machineInventory;
        this.properties = properties;
        this.context = context;
        this.generatorId = generatorId == null || generatorId.isEmpty() ? "generator" : generatorId;
        checkContainerDataCount(properties, 2);
        addDataSlots(properties);
        machineInventory.startOpen(inventory.player);
        int[] s0 = slotPos(this.generatorId, 0);
        int[] s1 = slotPos(this.generatorId, 1);
        int[] s2 = slotPos(this.generatorId, 2);
        addSlot(new FuelSlot(machineInventory, 0, s0[0], s0[1]));
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(machineInventory, 1, s1[0], s1[1]) {
            @Override public boolean isActive() { return (slotMask() & 2) != 0; }
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(machineInventory, 2, s2[0], s2[1]) {
            @Override public boolean isActive() { return (slotMask() & 4) != 0; }
            @Override public boolean mayPlace(ItemStack stack) {
                if (!isActive()) return false;
                if (machineInventory instanceof SimpleContainer) {
                    int maxTier = clientChargeTierLevel();
                    return ("electric_heat_generator".equals(generatorId) || "electric_kinetic_generator".equals(generatorId))
                            ? (ChargeableItem1201.isDischargeable(stack)
                            && (ChargeableItem1201.capacityOf(stack) <= 0L
                            || ChargeableItem1201.tierOf(stack).level() <= maxTier))
                            : (ChargeableItem1201.capacityOf(stack) > 0
                            && ChargeableItem1201.tierOf(stack).level() <= maxTier);
                }
                return machineInventory.canPlaceItem(2, stack);
            }
            @Override public int getMaxStackSize(ItemStack stack) {
                return ChargeableItem1201.capacityOf(stack) > 0 ? 1 : 64;
            }
        });
        if (!"steam_generator".equals(this.generatorId)) {
            addPlayerInventory(inventory, playerInvY(this.generatorId));
        }
    }

    public String generatorId() { return generatorId; }
    private int clientChargeTierLevel() {
        return switch (generatorId) {
            case "creative_generator" -> 4;
            case "kinetic_generator", "electric_heat_generator", "electric_kinetic_generator" -> 3;
            default -> 1;
        };
    }
    public int panelWidth() { return 176; }
    public int panelHeight() {
        return switch (generatorId) {
            case "steam_generator" -> 220;
            case "stirling_kinetic_generator" -> 204;
            default -> 166;
        };
    }

    private static int playerInvY(String id) {
        return "stirling_kinetic_generator".equals(id) ? 122 : 84;
    }

    private static int[] slotPos(String id, int slot) {
        return switch (id) {
            case "generator" -> switch (slot) {
                case 0 -> new int[]{57, 53};
                case 2 -> new int[]{57, 17};
                default -> new int[]{112, 53};
            };
            case "geothermal_generator" -> switch (slot) {
                case 0 -> new int[]{27, 17};
                case 1 -> new int[]{27, 53};
                default -> new int[]{115, 49};
            };
            case "semifluid_generator", "fluid_heat_generator" -> switch (slot) {
                case 0 -> new int[]{27, 21};
                case 1 -> new int[]{27, 54};
                default -> new int[]{117, 49};
            };
            case "solar_generator" -> switch (slot) {
                case 2 -> new int[]{80, 26};
                default -> new int[]{80, 53};
            };
            case "wind_generator" -> switch (slot) {
                case 2 -> new int[]{81, 27};
                default -> new int[]{81, 53};
            };
            case "water_generator" -> switch (slot) {
                case 0 -> new int[]{81, 54};
                case 1 -> new int[]{115, 54};
                default -> new int[]{81, 18};
            };
            case "rt_generator" -> switch (slot) {
                case 0 -> new int[]{49, 35};
                case 2 -> new int[]{81, 53};
                default -> new int[]{49, 53};
            };
            case "creative_generator" -> switch (slot) {
                case 2 -> new int[]{80, 35};
                default -> new int[]{44, 35};
            };
            case "solid_heat_generator" -> switch (slot) {
                case 0 -> new int[]{80, 45};
                case 1 -> new int[]{113, 45};
                default -> new int[]{152, 45};
            };
            case "electric_heat_generator", "electric_kinetic_generator" -> switch (slot) {
                case 0 -> new int[]{44, 27};
                case 2 -> new int[]{8, 62};
                default -> new int[]{152, 27};
            };
            case "rt_heat_generator" -> switch (slot) {
                case 0 -> new int[]{62, 27};
                default -> new int[]{152, 27};
            };
            case "stirling_generator", "kinetic_generator" -> switch (slot) {
                case 2 -> new int[]{152, 35};
                default -> new int[]{8, 35};
            };
            case "wind_kinetic_generator", "water_kinetic_generator", "steam_kinetic_generator" -> switch (slot) {
                case 0 -> new int[]{80, 26};
                default -> new int[]{152, 26};
            };
            default -> switch (slot) {
                case 0 -> new int[]{80, 44};
                case 1 -> new int[]{112, 44};
                default -> new int[]{80, 18};
            };
        };
    }

    private void addPlayerInventory(Inventory inv, int invY) {
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inv, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inv, col, 8 + col * 18, invY + 58));
    }
    public int burnTicks() { return properties.get(0) & 0xFFFF; } /* R3-BUG-06 */
    public int totalBurnTicks() { return properties.get(1) & 0xFFFF; }
    public long energy() {
        if (properties.getCount() > 8) return EnergyProperties1201.read32(properties, 2, 8);
        return properties.getCount() > 2 ? (properties.get(2) & 0xFFFFL) : 0L;
    }
    public long energyCapacity() {
        return properties.getCount() > 10
                ? Math.max(1L, EnergyProperties1201.read32(properties, 9, 10))
                : 4000L;
    }
    public int heat() { return properties.getCount() > 3 ? (properties.get(3) & 0xFFFF) : 0; }
    public int kinetic() { return properties.getCount() > 4 ? properties.get(4) : 0; }
    public int boilerTemp() { return properties.getCount() > 5 ? properties.get(5) : 0; }
    public int fluidInMb() { return properties.getCount() > 6 ? properties.get(6) : 0; }
    public int fluidOutMb() { return properties.getCount() > 7 ? properties.get(7) : 0; }
    public int pressureSetting() { return properties.getCount() > 11 ? properties.get(11) : 0; }
    public int waterRateMb() { return properties.getCount() > 12 ? properties.get(12) : 10; }
    public boolean isLit() { return properties.getCount() > 13 && properties.get(13) != 0; }
    public int kineticRate() { return properties.getCount() > 14 ? properties.get(14) : 0; }
    public int windStrength() { return properties.getCount() > 15 ? properties.get(15) : 0; }
    public int kineticStatus() { return properties.getCount() > 16 ? properties.get(16) : 0; }
    public int requiredWind() { return properties.getCount() > 17 ? properties.get(17) : 0; }
    public int boilerCalcificationPct() { return properties.getCount() > 18 ? properties.get(18) : 0; }
    public int inputFluidRawId() { return properties.getCount() > 19 ? (properties.get(19) & 0xFFFF) : 0; }
    public int outputFluidRawId() { return properties.getCount() > 20 ? (properties.get(20) & 0xFFFF) : 0; }
    public int slotMask() { return properties.getCount() > 21 ? properties.get(21) : 7; }

    @Override
    public void handleScreenAction(ServerPlayer player, int actionId, int arg) {
        if (machineInventory instanceof Ic2Packets1201.MachineActionHandler handler
                && stillValid(player)) {
            handler.handleMachineAction(player, actionId, arg);
        }
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack moving = slot.getItem(); ItemStack original = moving.copy();
        if (slots.size() <= 3) return ItemStack.EMPTY;
        if (index < 3) {
            if (!moveItemStackTo(moving, 3, slots.size(), true)) return ItemStack.EMPTY;
        } else if (isSlot2PriorityItem(moving) && slots.get(2).isActive() && slots.get(2).mayPlace(moving)) {
            if (!insertRespectingSlotLimit(moving, 2, 3)) return ItemStack.EMPTY;
        } else if (slots.get(0).isActive() && slots.get(0).mayPlace(moving)) {
            if (!insertRespectingSlotLimit(moving, 0, 1)) return ItemStack.EMPTY;
        } else if (slots.get(2).isActive() && slots.get(2).mayPlace(moving)) {
            if (!insertRespectingSlotLimit(moving, 2, 3)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged(); return original;
    }

    private static boolean isSlot2PriorityItem(ItemStack stack) {
        return ChargeableItem1201.capacityOf(stack) > 0;
    }

    private boolean insertRespectingSlotLimit(ItemStack stack, int startIndex, int endIndex) {
        boolean moved = false;
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = startIndex; i < endIndex && !stack.isEmpty(); i++) {
                Slot dst = slots.get(i);
                if (!dst.isActive() || !dst.mayPlace(stack)) continue;
                int limit = Math.min(dst.getMaxStackSize(stack), stack.getMaxStackSize());
                if (limit <= 0) continue;
                ItemStack cur = dst.getItem();
                if (pass == 0 && !cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, stack) && cur.getCount() < limit) {
                    int add = Math.min(stack.getCount(), limit - cur.getCount());
                    cur.grow(add);
                    stack.shrink(add);
                    dst.setChanged();
                    moved = true;
                } else if (pass == 1 && cur.isEmpty()) {
                    int add = Math.min(stack.getCount(), limit);
                    dst.setByPlayer(stack.split(add));
                    dst.setChanged();
                    moved = true;
                }
            }
        }
        return moved;
    }
    @Override public boolean stillValid(Player player) {
        return machineInventory.stillValid(player);
    }
    @Override public void removed(Player player) {
        super.removed(player);
        machineInventory.stopOpen(player);
    }
    private final class FuelSlot extends com.ic2port.fabric.v26.util.Ic2Slot1201 {
        FuelSlot(Container inventory, int index, int x, int y) { super(inventory, index, x, y); }
        @Override public boolean isActive() { return (slotMask() & 1) != 0; }
        @Override public boolean mayPlace(ItemStack stack) {
            if (!isActive() || stack.isEmpty()) return false;
            if (container instanceof SimpleContainer) {
                String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                return switch (generatorId) {
                    case "rt_generator", "rt_heat_generator" -> "radioisotope_heat_generator_pellet".equals(path);
                    case "electric_heat_generator" -> "coil".equals(path);
                    case "electric_kinetic_generator" -> "electric_motor".equals(path);
                    case "wind_kinetic_generator" -> (path.startsWith("rotor_") || path.endsWith("_rotor"))
                            && !"water_kinetic_generator_rotor".equals(path);
                    case "water_kinetic_generator" -> path.startsWith("rotor_") || path.endsWith("_rotor");
                    case "steam_kinetic_generator" -> "steam_turbine".equals(path);
                    case "water_generator" -> stack.is(net.minecraft.world.item.Items.WATER_BUCKET)
                            || (stack.getItem() instanceof com.ic2port.fabric.v26.item.FluidCellItem1201
                            && com.ic2port.fabric.v26.item.FluidCellItem1201.fluid(stack).isOf(net.minecraft.world.level.material.Fluids.WATER));
                    case "geothermal_generator" -> stack.is(net.minecraft.world.item.Items.LAVA_BUCKET)
                            || (stack.getItem() instanceof com.ic2port.fabric.v26.item.FluidCellItem1201
                            && com.ic2port.fabric.v26.item.FluidCellItem1201.fluid(stack).isOf(net.minecraft.world.level.material.Fluids.LAVA));
                    case "semifluid_generator", "fluid_heat_generator" ->
                            (stack.getItem() instanceof net.minecraft.world.item.BucketItem && !stack.is(net.minecraft.world.item.Items.BUCKET))
                                    || (stack.getItem() instanceof com.ic2port.fabric.v26.item.FluidCellItem1201
                                    && !com.ic2port.fabric.v26.item.FluidCellItem1201.fluid(stack).isBlank())
                                    || "biofuel_cell".equals(path);
                    default -> !stack.is(net.minecraft.world.item.Items.LAVA_BUCKET)
                            && com.ic2port.fabric.v26.util.Fuel121.get(stack.getItem()) != null;
                };
            }
            return container.canPlaceItem(getContainerSlot(), stack);
        }
        @Override public int getMaxStackSize(ItemStack stack) {
            String p = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            if ("radioisotope_heat_generator_pellet".equals(p)) return 6;
            if ("coil".equals(p) || "electric_motor".equals(p)) return 10;
            if ("steam_turbine".equals(p) || p.startsWith("rotor_") || p.endsWith("_rotor")) return 1;
            return 64;
        }
    }
}
