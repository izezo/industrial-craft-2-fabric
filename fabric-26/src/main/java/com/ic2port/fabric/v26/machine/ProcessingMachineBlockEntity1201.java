package com.ic2port.fabric.v26.machine;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.MachineSpec;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.core.recipe.MachineOutput;
import com.ic2port.core.recipe.MachineRecipe;
import com.ic2port.core.recipe.ProcessingMachineNode;
import com.ic2port.core.recipe.RecipeBook;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v26.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v26.inventory.SidedAccessPolicy1201;
import com.ic2port.fabric.v26.recipe.ModernVanillaCompat26;
import com.ic2port.fabric.v26.recipe.TagRecipeResolver1201;
import com.ic2port.core.machine.RecipeBooks;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.energy.HeatSourceProvider1201;
import com.ic2port.fabric.v26.item.CFSprayerItem1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.item.UpgradeItem1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import com.ic2port.fabric.v26.screen.EnergyProperties1201;
import com.ic2port.fabric.v26.util.Fuel121;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import java.util.List;

/**
 * One block entity implementation for every processing machine. The machine id
 * comes from the block, so adding a machine is a catalog change rather than a
 * new class.
 *
 * <p>Slots: 0 input, 1 output, 2..5 upgrades.</p>
 */
public final class ProcessingMachineBlockEntity1201 extends BlockEntity
        implements WorldlyContainer, EnergyNodeProvider1201,
        Ic2Packets1201.MachineActionHandler,
        HeatSourceProvider1201 {
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    public static final int UPGRADE_SLOT_START = 2;
    public static final int UPGRADE_SLOTS = 4;
    public static final int UPGRADE_SLOT_END = UPGRADE_SLOT_START + UPGRADE_SLOTS;
    public static final int AUX_INPUT_SLOT = 6;
    public static final int AUX_OUTPUT_SLOT = 7;
    public static final int TOOL_SLOT = 8;
    public static final int DISCHARGE_SLOT = 9;
    public static final int SIZE = 10;
    public static final int ACTION_CYCLE_MODE = 1;
    private static final int[] NO_SLOTS = new int[0];
    private static final int[] OUTPUT_SLOTS = {OUTPUT_SLOT, AUX_OUTPUT_SLOT};
    private static final int[] BLAST_OUTPUT_SLOTS = {OUTPUT_SLOT, AUX_OUTPUT_SLOT, TOOL_SLOT};
    private static final int[] INPUT_OUTPUT_SLOTS = {
            INPUT_SLOT, OUTPUT_SLOT, AUX_INPUT_SLOT, AUX_OUTPUT_SLOT, TOOL_SLOT
    };

    private final String machineId;
    private final MachineSpec spec;
    private final ProcessingMachineNode machine;
    private final SingleFluidStorage fluidTank =
            SingleFluidStorage.withFixedCapacity(
                    FluidConstants.BUCKET * 4, this::setChanged);
    private final SingleFluidStorage fluidOutputTank =
            SingleFluidStorage.withFixedCapacity(
                    FluidConstants.BUCKET * 4, this::setChanged);
    private final SingleFluidStorage fluidByproductTank =
            SingleFluidStorage.withFixedCapacity(
                    FluidConstants.BUCKET * 4, this::setChanged);
    private int fluidProgress;
    private ItemStack dynamicSmeltInput = ItemStack.EMPTY;
    private int dynamicSmeltProgress;
    private ItemStack dynamicAuxSmeltInput = ItemStack.EMPTY;
    private int machineMode;
    private int heat;
    private int auxProgress;
    private String auxActiveInput;
    private int recyclerProgress;
    private int fermenterCycle;
    private int burningTicks;
    private int burningDuration;
    private String cannerFluidId = "";
    private String lastEnrichFluidId = "";
    private String lastEnrichAdditiveId = "";
    private int multiblockCheckCooldown;
    private boolean cachedCokeMultiblock;
    private int itemEjectorRange;
    private int itemPullingRange;
    private int fluidEjectorRange;
    private int fluidPullingRange;
    private Direction itemEjectDir;
    private Direction itemPullDir;
    private Direction fluidEjectDir;
    private Direction fluidPullDir;
    private boolean redstoneInverter;
    private ItemStack input = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    private ItemStack auxInput = ItemStack.EMPTY;
    private ItemStack auxOutput = ItemStack.EMPTY;
    private ItemStack toolSlot = ItemStack.EMPTY;
    private ItemStack dischargeSlot = ItemStack.EMPTY;
    private final ItemStack[] upgrades = new ItemStack[UPGRADE_SLOTS];
    private final ContainerData properties = new ContainerData() {
        @Override public int get(int index) {
            if (index == 0) return EnergyProperties1201.low16(machine.storedEnergy());
            if (index == 1) return EnergyProperties1201.low16(currentProgress());
            if (index == 2) return EnergyProperties1201.low16(currentDuration());
            if (index == 3) return machine.overclockLevel();
            if (index == 4) return Math.max(0, Math.min(10_000, heat));
            if (index == 5) return machineMode;
            if (index == 6) return (int) (fluidTank.getAmount() * 1000L
                    / FluidConstants.BUCKET);
            if (index == 7) return (int) (fluidOutputTank.getAmount() * 1000L
                    / FluidConstants.BUCKET);
            if (index == 8) return EnergyProperties1201.high16(machine.storedEnergy());
            if (index == 9) return EnergyProperties1201.low16(machine.energyCapacity());
            if (index == 10) return EnergyProperties1201.high16(machine.energyCapacity());
            if (index == 11) return auxSlotFlags();
            if (index == 12) return maxHeatCapacity();
            if (index == 13) return fluidTank.isResourceBlank() ? 0
                    : BuiltInRegistries.FLUID.getId(fluidTank.getResource().getFluid());
            if (index == 14) return fluidOutputTank.isResourceBlank() ? 0
                    : BuiltInRegistries.FLUID.getId(fluidOutputTank.getResource().getFluid());
            if (index == 15) return (int) (fluidByproductTank.getAmount() * 1000L
                    / FluidConstants.BUCKET);
            if (index == 16) return fluidByproductTank.isResourceBlank() ? 0
                    : BuiltInRegistries.FLUID.getId(fluidByproductTank.getResource().getFluid());
            if (index == 17) return EnergyProperties1201.high16(currentProgress());
            if (index == 18) return EnergyProperties1201.high16(currentDuration());
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 19; }
    };

    public static int auxSlotFlagsFor(String machineId) {
        int flags = 0;
        if ("induction_furnace".equals(machineId) || "blast_furnace".equals(machineId)
                || "solid_canner".equals(machineId) || "canner".equals(machineId)
                || "uu_assembly_bench".equals(machineId)) {
            flags |= 1;
        }
        if ("induction_furnace".equals(machineId) || "blast_furnace".equals(machineId)
                || "uu_assembly_bench".equals(machineId)) {
            flags |= 2;
        }
        if ("block_cutter".equals(machineId) || "liquid_heat_exchanger".equals(machineId)
                || "condenser".equals(machineId) || "blast_furnace".equals(machineId)) {
            flags |= 4;
        }
        if (isNonEuMachineId(machineId)) {
            flags |= 8;  // Hide battery/discharge slot on non-EU machines
            flags |= 16; // Hide electric upgrade slots on non-EU machines
        }
        if ("liquid_heat_exchanger".equals(machineId) || "condenser".equals(machineId)
                || "electrolyzer".equals(machineId) || "solar_distiller".equals(machineId)) {
            flags |= 32; // Hide unused item input/output slots on fluid-only machines
        }
        return flags;
    }

    private int auxSlotFlags() {
        return auxSlotFlagsFor(machineId);
    }

    private int maxHeatCapacity() {
        return switch (machineId) {
            case "induction_furnace" -> 10_000;
            case "fermenter", "coke_kiln", "crucible" -> 4_000;
            case "burning_box" -> 2_000;
            case "liquid_heat_exchanger" -> Math.max(200, heatConductorCount() * 200);
            default -> 5_000;
        };
    }

    public ProcessingMachineBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.PROCESSING_ENTITY, pos, state);
        this.machineId = ModBlocks1201.machineId(state);
        this.spec = MachineCatalog.find(machineId);
        if (spec == null) throw new IllegalStateException("unknown machine block: " + machineId);
        this.machine = new ProcessingMachineNode(spec.tier(), spec.energyCapacity(),
                ModernVanillaCompat26.bookForMachine(machineId, spec.recipes()));
        if ("solid_canner".equals(machineId)) this.machineMode = 2;
        for (int i = 0; i < UPGRADE_SLOTS; i++) upgrades[i] = ItemStack.EMPTY;
    }

    public String machineId() { return machineId; }
    public MachineSpec spec() { return spec; }
    public int machineMode() { return machineMode; }
    public int heat() { return heat; }
    public int auxProgress() { return auxProgress; }
    public int progress() { return currentProgress(); }
    public int duration() { return currentDuration(); }

    private int currentProgress() {
        if ("recycler".equals(machineId)) return recyclerProgress;
        if ("burning_box".equals(machineId)) return burningTicks;
        if ("induction_furnace".equals(machineId)) return Math.max(Math.max(machine.progress(), auxProgress), dynamicSmeltProgress);
        if ("electric_furnace".equals(machineId) && !dynamicSmeltInput.isEmpty()) return dynamicSmeltProgress;
        if (fluidProgress > 0) return fluidProgress;
        return machine.progress();
    }

    private int currentDuration() {
        int oc = machine.overclockLevel();
        if ("recycler".equals(machineId)) return ProcessingMachineNode.effectiveDuration(45, oc);
        if ("burning_box".equals(machineId)) return burningTicks > 0 ? Math.max(1, burningDuration) : 0;
        if ("induction_furnace".equals(machineId)) {
            if (machine.activeDuration() > 0) return machine.activeDuration();
            if (auxActiveInput != null) {
                MachineRecipe r = machine.findRecipe(auxActiveInput);
                return r != null ? ProcessingMachineNode.effectiveDuration(r.duration(), oc) : 0;
            }
            if (!dynamicSmeltInput.isEmpty() || !dynamicAuxSmeltInput.isEmpty()) {
                return ProcessingMachineNode.effectiveDuration(100, oc);
            }
            return 0;
        }
        if ("electric_furnace".equals(machineId) && !dynamicSmeltInput.isEmpty()) {
            return ProcessingMachineNode.effectiveDuration(100, oc);
        }
        if ("solar_distiller".equals(machineId)) return solarDistillerDuration();
        if ("electrolyzer".equals(machineId)) {
            return ProcessingMachineNode.effectiveDuration(100, oc);
        }
        if ("condenser".equals(machineId)) {
            int baseDur = Math.max(5, 25 / (1 + heatVentCount()));
            return machine.storedEnergy() >= ProcessingMachineNode.scaledCost(8L, oc)
                    ? ProcessingMachineNode.effectiveDuration(baseDur, oc) : 100;
        }
        if ("uu_assembly_bench".equals(machineId)) {
            String sampleId = uuSampleId(auxInput);
            return (int) uuBenchTiming(sampleId, oc)[1];
        }
        if ("fermenter".equals(machineId)) return 200;
        if ("coke_kiln".equals(machineId)) return 100;
        if (fluidProgress > 0) {
            if ("blast_furnace".equals(machineId) && !input.isEmpty()) {
                String resolved = TagRecipeResolver1201.resolveMachineInputId(input, machine.recipes());
                MachineRecipe r = resolved == null ? null : machine.findRecipe(resolved);
                return r != null ? r.duration() : 6000;
            }
            if ("crucible".equals(machineId) && !input.isEmpty()) {
                RecipeBook furnace = ModernVanillaCompat26.book("electric_furnace");
                String resolved = TagRecipeResolver1201.resolveMachineInputId(input, furnace);
                MachineRecipe r = furnace != null && resolved != null ? furnace.find(resolved) : null;
                return r != null ? r.duration() : 200;
            }
            if (isCanner(machineId) || "solid_canner".equals(machineId)) {
                boolean cf = machineMode == 0 && !input.isEmpty()
                        && (input.is(ModItems1201.byId("cf_pack")) || input.is(ModItems1201.byId("foam_sprayer"))
                        || input.is(ModItems1201.byId("jetpack"))
                        || (ElectricArmorItem1201.isJetpackAttached(input)
                        && !ElectricArmorItem1201.isAttachedElectricJetpack(input)));
                return ProcessingMachineNode.effectiveDuration(cf ? 20 : 50, oc);
            }
            return 100;
        }
        return machine.activeDuration();
    }

    @Override public void handleMachineAction(ServerPlayer player, int actionId, int arg) {
        if (actionId != ACTION_CYCLE_MODE) return;
        if ("metal_former".equals(machineId)) {
            int next = (arg >= 0 && arg < 3) ? arg : (machineMode + 1) % 3;
            setMetalFormerMode(next);
        } else if (isCanner(machineId)) {
            if ("solid_canner".equals(machineId)) {
                machineMode = 2;
            } else if ("fluid_bottler".equals(machineId)) {
                int next = (arg >= 0 && arg < 2) ? arg : (machineMode == 0 ? 1 : 0);
                setCannerMode(next);
            } else {
                int next = (arg >= 0 && arg < 4) ? arg : (machineMode + 1) % 4;
                setCannerMode(next);
            }
        }
    }

    public void setMetalFormerMode(int mode) {
        if (!"metal_former".equals(machineId)) return;
        int next = Math.max(0, Math.min(2, mode));
        if (next != machineMode) {
            machineMode = next;
            applyMetalFormerMode();
            setChanged();
        }
    }

    public void setCannerMode(int mode) {
        if (!isCanner(machineId)) return;
        int next = Math.max(0, Math.min(3, mode));
        if (next != machineMode) {
            refundCannerInFlight();
            machineMode = next;
            fluidProgress = 0;
            lastEnrichFluidId = "";
            lastEnrichAdditiveId = "";
            setChanged();
        }
    }

    private void refundCannerInFlight() {
        if (!machine.active()) return;
        String activeId = machine.activeInput();
        int count = machine.activeInputCount();
        ItemStack customRefund = ItemStack.EMPTY;
        if (!cannerFluidId.isEmpty()) {
            boolean universal = cannerFluidId.startsWith("universal|");
            boolean blankFluidCell = cannerFluidId.startsWith("fluidcell|");
            String rawFluid = universal ? cannerFluidId.substring("universal|".length())
                    : (blankFluidCell ? cannerFluidId.substring("fluidcell|".length()) : cannerFluidId);
            Fluid fluid = BuiltInRegistries.FLUID.getValue(Identifier.tryParse(rawFluid));
            boolean inserted = false;
            if (fluid != Fluids.EMPTY) {
                try (var tx = Transaction.openOuter()) {
                    if (fluidTank.insert(FluidVariant.of(fluid),
                            FluidConstants.BUCKET, tx)
                            == FluidConstants.BUCKET) {
                        tx.commit();
                        inserted = true;
                    }
                }
            }
            if (inserted) {
                if (universal) activeId = "ic2port:universal_fluid_cell";
                else if (blankFluidCell) activeId = "ic2port:fluid_cell";
            } else if (fluid != Fluids.EMPTY) {
                FluidVariant fv = FluidVariant.of(fluid);
                if (universal) {
                    customRefund = new ItemStack(ModItems1201.byId("universal_fluid_cell"), Math.max(1, count));
                    FluidCellItem1201.setFluid(customRefund, fv);
                } else if (blankFluidCell) {
                    customRefund = new ItemStack(ModItems1201.byId("fluid_cell"), Math.max(1, count));
                    FluidCellItem1201.setFluid(customRefund, fv);
                } else {
                    ItemStack filled = FluidCellItem1201.filledCell(fv);
                    if (!filled.isEmpty()) {
                        customRefund = filled.copyWithCount(Math.max(1, count));
                    }
                }
            }
            cannerFluidId = "";
        }
        if (!customRefund.isEmpty()) {
            if (input.isEmpty()) {
                input = customRefund;
            } else if (ItemStack.isSameItemSameComponents(input, customRefund)
                    && input.getCount() + customRefund.getCount() <= input.getMaxStackSize()) {
                input.grow(customRefund.getCount());
            } else {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), customRefund);
            }
        } else {
            restoreInput(activeId, count);
        }
        machine.restoreProgress(null, 0);
    }

    private void applyMetalFormerMode() {
        if (!"metal_former".equals(machineId)) return;
        String bookId = switch (machineMode) {
            case 1 -> "metal_former_extruding";
            case 2 -> "metal_former_cutting";
            default -> "metal_former_rolling";
        };
        RecipeBook book = ModernVanillaCompat26.book(bookId);
        if (book != null && book != machine.recipes()) {
            if (machine.active()) {
                restoreInput(machine.activeInput(), machine.activeInputCount());
                machine.restoreProgress(null, 0);
            }
            machine.setRecipes(book);
        }
    }

    @Override public int requestHeat(Direction onSideOfSource, int maxHu) {
        if (maxHu <= 0 || heat <= 0) return 0;
        if ("liquid_heat_exchanger".equals(machineId)) {
            if (onSideOfSource != automationDirection()) return 0;
            int conductors = heatConductorCount();
            int limit = Math.min(maxHu, Math.min(heat, conductors * 10));
            heat -= limit;
            if (limit > 0) setChanged();
            return limit;
        }
        if ("burning_box".equals(machineId)) {
            int limit = Math.min(maxHu, Math.min(heat, 20));
            heat -= limit;
            if (limit > 0) setChanged();
            return limit;
        }
        return 0;
    }

    private int heatVentCount() {
        if ("condenser".equals(machineId) && !toolSlot.isEmpty() && toolSlot.is(ModItems1201.byId("heat_vent"))) {
            return Math.min(4, toolSlot.getCount());
        }
        return 0;
    }

    private int heatConductorCount() {
        if (!toolSlot.isEmpty() && toolSlot.is(ModItems1201.byId("heat_conductor"))) {
            return Math.min(10, toolSlot.getCount());
        }
        return 0;
    }

    public static void tick(Level world, BlockPos pos, BlockState state, ProcessingMachineBlockEntity1201 entity) {
        if (world.isClientSide()) return;
        if (!entity.isNonEuMachine()) {
            WorldEnergyNetworks1201.get(world).networkFor(pos);
        }
        entity.applyUpgrades();
        boolean dirty = false;
        if (!entity.isNonEuMachine() && !entity.dischargeSlot.isEmpty() && entity.canDischargeTier(entity.dischargeSlot)) {
            long room = Math.max(0L, entity.machine.energyCapacity() - entity.machine.storedEnergy());
            if (room > 0L) {
                long pull = ChargeableItem1201.discharge(
                        entity.dischargeSlot, entity.machine.packetLimit(), room, entity.machine.energyCapacity());
                if (pull > 0L) {
                    entity.machine.restoreEnergy(entity.machine.storedEnergy() + pull);
                    if (entity.dischargeSlot.isEmpty()) entity.dischargeSlot = ItemStack.EMPTY;
                    dirty = true;
                }
            }
        }
        entity.pullItems();
        entity.pullFluids();
        boolean rsActive = "induction_furnace".equals(entity.machineId) || "blast_furnace".equals(entity.machineId);
        if (!rsActive && entity.redstoneInverter() && world.hasNeighborSignal(pos)) {
            entity.pushItems();
            entity.pushFluids();
            entity.updateLitState(world, pos, state, false);
            if (dirty) entity.setChanged();
            return;
        }
        long prevEnergy = entity.machine.storedEnergy();
        int prevHeat = entity.heat;
        int prevProg = entity.currentProgress();
        boolean active = isSpecializedMachine(entity.machineId)
                ? entity.tickSpecializedMachine(world, pos)
                : entity.tickStandardRecipeMachine(world);
        entity.pushItems();
        entity.pushFluids();
        if (active && world.getGameTime() % 20 == 0) {
            if (world instanceof ServerLevel sw) {
                sw.sendParticles(ParticleTypes.SMOKE,
                        pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 2, 0.15, 0.05, 0.15, 0.01);
            }
        }
        entity.updateLitState(world, pos, state, active);
        if (dirty || active || entity.machine.storedEnergy() != prevEnergy
                || entity.heat != prevHeat || entity.currentProgress() != prevProg) {
            entity.setChanged();
        }
    }

    private void updateLitState(Level world, BlockPos pos, BlockState state, boolean lit) {
        if (state.hasProperty(ProcessingMachineBlock1201.LIT)
                && state.getValue(ProcessingMachineBlock1201.LIT) != lit) {
            world.setBlock(pos, state.setValue(ProcessingMachineBlock1201.LIT, lit),
                    Block.UPDATE_CLIENTS);
        }
    }

    private boolean tickStandardRecipeMachine(Level world) {
        if ("electric_furnace".equals(machineId) && !dynamicSmeltInput.isEmpty()) {
            return tickDynamicElectricSmelt();
        }
        String id = machine.activeInput();
        if (id == null && !input.isEmpty()) {
            String candidate = TagRecipeResolver1201.resolveMachineInputId(input, machine.recipes());
            if (candidate != null) {
                if ("block_cutter".equals(machineId) && !canRunBlockCutter(candidate)) {
                    return false;
                }
                int required = machine.requiredInputCount(candidate);
                if (input.getCount() >= required && machine.canStart(candidate)
                        && canAcceptRecipeOutput(candidate)) {
                    input = input.copyWithCount(input.getCount() - required);
                    id = candidate;
                }
            } else if ("electric_furnace".equals(machineId)) {
                ItemStack smeltOut = findVanillaSmeltOutput(input);
                if (canAcceptStack(output, smeltOut)
                        && machine.storedEnergy() >= ProcessingMachineNode.scaledCost(3L, machine.overclockLevel())) {
                    dynamicSmeltInput = input.copyWithCount(1);
                    dynamicSmeltProgress = 0;
                    input = input.copyWithCount(input.getCount() - 1);
                    return tickDynamicElectricSmelt();
                }
            }
        }
        if (id == null || !canAcceptRecipeOutput(id)) return false;
        if ("block_cutter".equals(machineId) && !canRunBlockCutter(id)) return false;
        int prevProgress = machine.progress();
        MachineOutput result = machine.tick(id);
        boolean progressed = result != null || machine.progress() != prevProgress;
        if (result != null) {
            insertOutput(result, id, machine.requiredInputCount(id));
            if ("block_cutter".equals(machineId) && !toolSlot.isEmpty() && toolSlot.isDamageableItem()
                    && world instanceof net.minecraft.server.level.ServerLevel sw) {
                toolSlot.hurtAndBreak(1, sw, null, item -> toolSlot = ItemStack.EMPTY);
            }
        }
        return progressed;
    }

    private boolean tickDynamicElectricSmelt() {
        ItemStack smeltOut = findVanillaSmeltOutput(dynamicSmeltInput);
        if (smeltOut.isEmpty() || !canAcceptStack(output, smeltOut)) return false;
        int oc = machine.overclockLevel();
        long perTick = ProcessingMachineNode.scaledCost(3L, oc);
        if (!machine.consumeEnergy(perTick)) return false;
        int dur = ProcessingMachineNode.effectiveDuration(100, oc);
        if (++dynamicSmeltProgress >= dur) {
            output = insertItemStackInto(output, smeltOut);
            dynamicSmeltInput = ItemStack.EMPTY;
            dynamicSmeltProgress = 0;
        }
        return true;
    }

    private static boolean isSpecializedMachine(String id) {
        return switch (id) {
            case "induction_furnace", "recycler", "blast_furnace", "fermenter",
                    "liquid_heat_exchanger", "canner", "fluid_bottler", "solid_canner",
                    "coke_kiln", "burning_box", "crucible", "electrolyzer",
                    "condenser", "solar_distiller", "uu_assembly_bench" -> true;
            default -> false;
        };
    }

    private boolean tickSpecializedMachine(Level world, BlockPos pos) {
        return switch (machineId) {
            case "induction_furnace" -> tickInductionFurnace();
            case "recycler" -> tickRecycler(world);
            case "blast_furnace" -> tickBlastFurnace(world, pos);
            case "fermenter" -> tickFermenter(world, pos);
            case "liquid_heat_exchanger" -> tickLiquidHeatExchanger();
            case "canner", "fluid_bottler", "solid_canner" -> tickCannerModes();
            case "coke_kiln" -> tickCokeKiln(world, pos);
            case "burning_box" -> tickBurningBox();
            case "crucible" -> tickCrucible(world, pos);
            case "electrolyzer", "condenser", "solar_distiller" -> tickFluidProcessor();
            case "uu_assembly_bench" -> tickUuAssemblyBench();
            default -> false;
        };
    }

    private boolean canRunBlockCutter(String inputId) {
        MachineRecipe recipe = machine.findRecipe(inputId);
        if (recipe == null) return false;
        int bladeHardness = cuttingBladeHardness(toolSlot);
        int reqHardness = recipe.hardness() > 0 ? recipe.hardness() : 2;
        return bladeHardness >= reqHardness;
    }

    public static int cuttingBladeHardness(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return switch (path) {
            case "cutting_blade_iron", "block_cutting_blade" -> 3;
            case "cutting_blade_steel", "cutting_blade_refined_iron" -> 6;
            case "cutting_blade_diamond", "diamond_block_cutting_blade" -> 9;
            default -> 0;
        };
    }

    private boolean canInductionLaneWork(ItemStack inSlot, ItemStack outSlot, String activeRecId, ItemStack dynIn) {
        if (!dynIn.isEmpty()) {
            ItemStack out = findVanillaSmeltOutput(dynIn);
            return !out.isEmpty() && canAcceptStack(outSlot, out);
        }
        if (activeRecId != null) {
            MachineRecipe r = machine.findRecipe(activeRecId);
            return r != null && canAcceptInto(outSlot, r.output(), r.outputCount());
        }
        if (inSlot.isEmpty()) return false;
        String cand = TagRecipeResolver1201.resolveMachineInputId(inSlot, machine.recipes());
        if (cand != null) {
            MachineRecipe r = machine.findRecipe(cand);
            return r != null && inSlot.getCount() >= r.inputCount()
                    && canAcceptInto(outSlot, r.output(), r.outputCount());
        }
        ItemStack out = findVanillaSmeltOutput(inSlot);
        return !out.isEmpty() && canAcceptStack(outSlot, out);
    }

    private boolean tickInductionFurnace() {
        boolean rsSignal = redstoneInverter != level.hasNeighborSignal(worldPosition);
        boolean heated = false;
        int heatMult = Math.max(1, 1 + (heat / 1250));
        long flatCost = ProcessingMachineNode.scaledCost(16L, machine.overclockLevel());
        int effVanillaDur = ProcessingMachineNode.effectiveDuration(100, machine.overclockLevel());
        boolean worked = false;

        // Primary lane readiness (input -> output)
        String primaryId = machine.activeInput();
        ItemStack primaryVanillaOut = ItemStack.EMPTY;
        if (!dynamicSmeltInput.isEmpty()) {
            primaryVanillaOut = findVanillaSmeltOutput(dynamicSmeltInput);
            if (primaryVanillaOut.isEmpty()) {
                dynamicSmeltInput = ItemStack.EMPTY;
                dynamicSmeltProgress = 0;
            }
        } else if (primaryId == null && !input.isEmpty() && machine.storedEnergy() >= flatCost) {
            String cand = TagRecipeResolver1201.resolveMachineInputId(input, machine.recipes());
            if (cand != null) {
                int req = machine.requiredInputCount(cand);
                if (input.getCount() >= req && machine.canStart(cand) && canAcceptRecipeOutput(cand)) {
                    input = input.copyWithCount(input.getCount() - req);
                    primaryId = cand;
                }
            } else {
                ItemStack smeltOut = findVanillaSmeltOutput(input);
                if (!smeltOut.isEmpty() && canAcceptStack(output, smeltOut)) {
                    dynamicSmeltInput = input.copyWithCount(1);
                    dynamicSmeltProgress = 0;
                    input = input.copyWithCount(input.getCount() - 1);
                    primaryVanillaOut = smeltOut;
                }
            }
        }
        boolean primaryDynamicReady = !dynamicSmeltInput.isEmpty()
                && !primaryVanillaOut.isEmpty() && canAcceptStack(output, primaryVanillaOut);
        boolean primaryRecipeReady = dynamicSmeltInput.isEmpty()
                && primaryId != null && canAcceptRecipeOutput(primaryId);

        // Secondary lane readiness (auxInput -> auxOutput)
        ItemStack auxVanillaOut = ItemStack.EMPTY;
        if (auxActiveInput == null && dynamicAuxSmeltInput.isEmpty()
                && !auxInput.isEmpty() && machine.storedEnergy() >= flatCost) {
            String cand = TagRecipeResolver1201.resolveMachineInputId(auxInput, machine.recipes());
            MachineRecipe r = cand == null ? null : machine.findRecipe(cand);
            if (r != null && auxInput.getCount() >= r.inputCount()
                    && canAcceptInto(auxOutput, r.output(), r.outputCount())) {
                auxInput = auxInput.copyWithCount(auxInput.getCount() - r.inputCount());
                auxActiveInput = cand;
                auxProgress = 0;
            } else if (cand == null) {
                ItemStack smeltOut = findVanillaSmeltOutput(auxInput);
                if (!smeltOut.isEmpty() && canAcceptStack(auxOutput, smeltOut)) {
                    dynamicAuxSmeltInput = auxInput.copyWithCount(1);
                    auxInput = auxInput.copyWithCount(auxInput.getCount() - 1);
                    auxProgress = 0;
                }
            }
        }
        if (!dynamicAuxSmeltInput.isEmpty()) {
            auxVanillaOut = findVanillaSmeltOutput(dynamicAuxSmeltInput);
            if (auxVanillaOut.isEmpty()) {
                dynamicAuxSmeltInput = ItemStack.EMPTY;
                auxProgress = 0;
            }
        } else if (auxActiveInput != null && machine.findRecipe(auxActiveInput) == null) {
            auxActiveInput = null;
            auxProgress = 0;
        }
        boolean auxDynamicReady = !dynamicAuxSmeltInput.isEmpty()
                && !auxVanillaOut.isEmpty() && canAcceptStack(auxOutput, auxVanillaOut);
        MachineRecipe auxRecipe = auxActiveInput == null ? null : machine.findRecipe(auxActiveInput);
        boolean auxRecipeReady = dynamicAuxSmeltInput.isEmpty()
                && auxRecipe != null && canAcceptInto(auxOutput, auxRecipe.output(), auxRecipe.outputCount());

        // Single flat EU draw powers both active lanes simultaneously at heatMult speed
        if ((primaryDynamicReady || primaryRecipeReady || auxDynamicReady || auxRecipeReady)
                && machine.consumeEnergy(flatCost)) {
            worked = true;
            if (primaryDynamicReady) {
                for (int step = 0; step < heatMult; step++) {
                    if (++dynamicSmeltProgress >= effVanillaDur) {
                        output = insertItemStackInto(output, primaryVanillaOut);
                        dynamicSmeltInput = ItemStack.EMPTY;
                        dynamicSmeltProgress = 0;
                        break;
                    }
                }
            } else if (primaryRecipeReady) {
                for (int step = 0; step < heatMult; step++) {
                    MachineOutput res = machine.tickWithFixedBaseEu(primaryId, 0L);
                    if (res != null) {
                        insertOutput(res, primaryId, machine.requiredInputCount(primaryId));
                        break;
                    }
                }
            }
            if (auxDynamicReady) {
                for (int step = 0; step < heatMult; step++) {
                    if (++auxProgress >= effVanillaDur) {
                        auxOutput = insertItemStackInto(auxOutput, auxVanillaOut);
                        dynamicAuxSmeltInput = ItemStack.EMPTY;
                        auxProgress = 0;
                        break;
                    }
                }
            } else if (auxRecipeReady) {
                int effAuxDur = ProcessingMachineNode.effectiveDuration(auxRecipe.duration(), machine.overclockLevel());
                for (int step = 0; step < heatMult; step++) {
                    if (++auxProgress >= effAuxDur) {
                        auxOutput = insertStackInto(auxOutput, auxRecipe.output(), auxRecipe.outputCount());
                        auxActiveInput = null;
                        auxProgress = 0;
                        break;
                    }
                }
            }
        }
        boolean wantsHeat = rsSignal || worked
                || canInductionLaneWork(input, output, machine.activeInput(), dynamicSmeltInput)
                || canInductionLaneWork(auxInput, auxOutput, auxActiveInput, dynamicAuxSmeltInput);
        if (wantsHeat && (worked || machine.storedEnergy() >= 1)) {
            if (!worked) {
                machine.consumeEnergy(1);
            }
            heat = Math.min(10000, heat + 10);
            heated = true;
        } else if (heat > 0) {
            heat = Math.max(0, heat - 1);
        }
        return worked || (heated && rsSignal);
    }

    private boolean tickRecycler(Level world) {
        if (input.isEmpty()) {
            recyclerProgress = 0;
            return false;
        }
        String inputId = BuiltInRegistries.ITEM.getKey(input.getItem()).toString();
        if (Ic2Config1201.get().isRecyclerBlacklisted(inputId)) {
            recyclerProgress = 0;
            return false;
        }
        if (!canAcceptInto(output, "ic2port:scrap", 1)) {
            return false;
        }
        int effDur = ProcessingMachineNode.effectiveDuration(45, machine.overclockLevel());
        long cost = ProcessingMachineNode.scaledCost(1L, machine.overclockLevel());
        if (!machine.consumeEnergy(cost)) return false;
        if (++recyclerProgress >= effDur) {
            input = input.copyWithCount(input.getCount() - 1);
            recyclerProgress = 0;
            int denom = Math.max(1, Ic2Config1201.get().recyclerChanceDenominator());
            if (world.getRandom().nextInt(denom) == 0) {
                output = insertStackInto(output, "ic2port:scrap", 1);
            }
        }
        return true;
    }

    private boolean tickBlastFurnace(Level world, BlockPos pos) {
        int wanted = heat < 5000 ? Math.min(50, 5000 - heat) : 1;
        int pulled = HeatSourceProvider1201.pullAdjacentHeat(world, pos, wanted);
        if (pulled > 0) heat = Math.min(5000, heat + pulled);
        else if (heat > 0) heat = Math.max(0, heat - 1);
        var airResource = fluidTank.getResource();
        long bucket = FluidConstants.BUCKET;
        boolean hasAirTank = TagRecipeResolver1201.isFluid(airResource, TagRecipeResolver1201.FLUID_AIR)
                && fluidTank.getAmount() >= bucket;
        boolean hasAirCell = !auxInput.isEmpty() && (auxInput.is(ModItems1201.byId("air_cell"))
                || auxInput.is(ModItems1201.byId("compressed_air_cell")));
        if (input.isEmpty() || (!hasAirTank && !hasAirCell)) {
            if (input.isEmpty()) fluidProgress = 0;
            return false;
        }
        String id = TagRecipeResolver1201.resolveMachineInputId(input, machine.recipes());
        MachineRecipe recipe = id == null ? null : machine.findRecipe(id);
        if (recipe == null || input.getCount() < recipe.inputCount()) {
            fluidProgress = 0;
            return false;
        }
        if (!canAcceptInto(output, recipe.output(), recipe.outputCount())
                || !canAcceptInto(auxOutput, "ic2port:slag", 1)
                || (!hasAirTank && !canAcceptInto(toolSlot, "ic2port:empty_cell", 1))) {
            return false;
        }
        int requiredHeat = Math.max(100, recipe.minHeat());
        if (heat < requiredHeat) return false;
        heat -= Math.min(1, heat);
        fluidProgress += 1;
        if (fluidProgress >= recipe.duration()) {
            boolean airPaid = false;
            if (hasAirTank) {
                try (var tx = Transaction.openOuter()) {
                    if (fluidTank.extract(airResource, bucket, tx) == bucket) {
                        tx.commit();
                        airPaid = true;
                    }
                }
            }
            if (!airPaid && hasAirCell) {
                auxInput = auxInput.copyWithCount(auxInput.getCount() - 1);
                toolSlot = insertStackInto(toolSlot, "ic2port:empty_cell", 1);
                airPaid = true;
            }
            if (airPaid) {
                input = input.copyWithCount(input.getCount() - recipe.inputCount());
                output = insertStackInto(output, recipe.output(), recipe.outputCount());
                auxOutput = insertStackInto(auxOutput, "ic2port:slag", 1);
            }
            fluidProgress = 0;
        }
        return true;
    }

    private boolean tickFermenter(Level world, BlockPos pos) {
        int pulled = heat < 4000
                ? HeatSourceProvider1201.pullAdjacentHeat(world, pos, Math.min(50, 4000 - heat))
                : 0;
        if (pulled > 0) heat = Math.min(4000, heat + pulled);
        else if (heat > 0) heat = Math.max(0, heat - 1);
        FluidVariant biomassIn = fluidTank.getResource();
        FluidVariant biogas = fluid("ic2port:biogas");
        long mb = FluidConstants.BUCKET / 1000L;
        long inAmount = 20L * mb;
        long outAmount = 400L * mb;
        if (!TagRecipeResolver1201.isFluid(biomassIn, TagRecipeResolver1201.FLUID_BIOMASS)
                || fluidTank.getAmount() < inAmount) {
            fluidProgress = 0;
            return false;
        }
        if (!fits(fluidOutputTank, biogas, outAmount)) {
            return false;
        }
        if (heat < 20) return false;
        heat -= 20;
        if (++fluidProgress >= 200) { /* BUG-39-F */
            boolean committed = false;
            try (var tx = Transaction.openOuter()) {
                if (fluidTank.extract(biomassIn, inAmount, tx) == inAmount
                        && fluidOutputTank.insert(biogas, outAmount, tx) == outAmount) {
                    tx.commit();
                    committed = true;
                }
            }
            if (committed) {
                fluidProgress = 0;
                if ((fermenterCycle + 1) % 25 == 0) {
                    if (canAcceptInto(output, "ic2port:fertilizer", 1)) {
                        output = insertStackInto(output, "ic2port:fertilizer", 1);
                        fermenterCycle++;
                    }
                } else {
                    fermenterCycle++;
                }
            } else {
                fluidProgress = 199;
            }
        }
        return true;
    }

    private boolean tickLiquidHeatExchanger() {
        int conductors = heatConductorCount();
        if (conductors <= 0) return false;
        int maxBuffer = conductors * 200;
        if (heat >= maxBuffer) return false;
        var inRes = fluidTank.getResource();
        FluidVariant inVariant;
        FluidVariant outVariant;
        if (TagRecipeResolver1201.isFluid(inRes, TagRecipeResolver1201.FLUID_HOT_COOLANT)) {
            inVariant = inRes;
            outVariant = fluid("ic2port:coolant");
        } else if (TagRecipeResolver1201.isLava(inRes)) {
            inVariant = inRes;
            outVariant = fluid("ic2port:pahoehoe_lava");
        } else {
            return false;
        }
        if (outVariant.isBlank() || fluidTank.getAmount() <= 0) return false;
        long dropletPerMb = FluidConstants.BUCKET / 1000L;
        int roomHu = maxBuffer - heat;
        int mbNeeded = Math.min(conductors, (roomHu + 9) / 10);
        if (mbNeeded <= 0) return false;
        long maxDroplets = Math.min(fluidTank.getAmount(), mbNeeded * dropletPerMb);
        long mb = maxDroplets / dropletPerMb;
        if (mb <= 0) return false;
        long droplets = mb * dropletPerMb;
        try (var tx = Transaction.openOuter()) {
            long ext = fluidTank.extract(inVariant, droplets, tx);
            long ins = ext > 0 ? fluidOutputTank.insert(outVariant, ext, tx) : 0;
            if (ins == ext && ext > 0) {
                tx.commit();
                heat = Math.min(maxBuffer, heat + (int) ((ext / dropletPerMb) * 10L));
                return true;
            }
        }
        return false;
    }

    private boolean tickCannerModes() {
        int oc = machine.overclockLevel();
        int eff50 = ProcessingMachineNode.effectiveDuration(50, oc);
        int eff20 = ProcessingMachineNode.effectiveDuration(20, oc);
        long cannerEu = ProcessingMachineNode.scaledCost(2L, oc);
        if (machineMode == 1) {
            // EMPTY_CELL (also empties vanilla/IC2 buckets)
            if (input.isEmpty()) {
                fluidProgress = 0;
                return false;
            }
            long bucket = FluidConstants.BUCKET;
            long cellAmount = bucket;
            FluidVariant inFluid = FluidVariant.blank();
            String emptyOutId = null;
            if (input.is(ModItems1201.byId("biofuel_cell"))) {
                inFluid = fluid("ic2port:biogas");
                emptyOutId = "ic2port:empty_cell";
            } else if (input.getItem() instanceof FluidCellItem1201) {
                int mb = FluidCellItem1201.amountMb(input);
                if (mb > 0) {
                    inFluid = FluidCellItem1201.fluid(input);
                    cellAmount = (long) mb * (bucket / 1000L);
                }
                boolean wasUniversal = input.is(ModItems1201.byId("universal_fluid_cell"));
                boolean wasFluidCell = input.is(ModItems1201.byId("fluid_cell"));
                emptyOutId = wasUniversal ? "ic2port:universal_fluid_cell"
                        : (wasFluidCell ? "ic2port:fluid_cell" : "ic2port:empty_cell");
            } else if (input.is(Items.MILK_BUCKET)) {
                inFluid = fluid("ic2port:milk");
                emptyOutId = "minecraft:bucket";
            } else if (input.getItem() instanceof BucketItem) {
                for (Fluid f : BuiltInRegistries.FLUID) {
                    if (f != Fluids.EMPTY && f.isSource(f.defaultFluidState())
                            //? if <26.4 {
                                    && f.getBucket() == input.getItem()) {
                                    //? } else {
                                    /*&& BuiltInRegistries.ITEM.getValue(f.getBucket()) == input.getItem()) {*///? }
                        inFluid = FluidVariant.of(f);
                        emptyOutId = "minecraft:bucket";
                        break;
                    }
                }
            }
            if (emptyOutId == null || inFluid.isBlank() || cellAmount <= 0) {
                fluidProgress = 0;
                return false;
            }
            if (!fits(fluidOutputTank, inFluid, cellAmount)
                    || !canAcceptInto(output, emptyOutId, 1)) {
                return false;
            }
            if (!machine.consumeEnergy(cannerEu)) return false;
            if (++fluidProgress >= eff50) {
                try (var tx = Transaction.openOuter()) {
                    if (fluidOutputTank.insert(inFluid, cellAmount, tx) == cellAmount) {
                        tx.commit();
                        input = input.copyWithCount(input.getCount() - 1);
                        output = insertStackInto(output, emptyOutId, 1);
                    }
                }
                fluidProgress = 0;
            }
            return true;
        }
        if (machineMode == 2 || "solid_canner".equals(machineId)) {
            // BOTTLING / SOLID_CANNER (food tin cans & nuclear fuel rod canning)
            if (!input.isEmpty() && (input.is(ModItems1201.byId("fuel_rod"))
                    || input.is(ModItems1201.byId("empty_fuel_rod"))) && !auxInput.isEmpty()) {
                String auxPath = BuiltInRegistries.ITEM.getKey(auxInput.getItem()).getPath();
                String rodOut = ("enriched_uranium_nuclear_fuel".equals(auxPath) || "uranium_fuel_ingot".equals(auxPath))
                        ? "ic2port:uranium_fuel_rod"
                        : ("mox_nuclear_fuel".equals(auxPath) || "mox_fuel".equals(auxPath) || "mox_fuel_ingot".equals(auxPath))
                        ? "ic2port:mox_fuel_rod"
                        : null;
                if (rodOut == null) {
                    fluidProgress = 0;
                    return false;
                }
                if (!canAcceptInto(output, rodOut, 1)) {
                    return false;
                }
                if (!machine.consumeEnergy(cannerEu)) return false;
                if (++fluidProgress >= eff50) {
                    ItemStack rem = cannerAuxRemainder(auxInput);
                    input = input.copyWithCount(input.getCount() - 1);
                    auxInput = auxInput.copyWithCount(auxInput.getCount() - 1);
                    output = insertStackInto(output, rodOut, 1);
                    if (!rem.isEmpty()) scatter(rem);
                    fluidProgress = 0;
                }
                return true;
            }
            if (!input.isEmpty() && input.is(ModItems1201.byId("fuel_can_empty")) && !auxInput.isEmpty()) {
                String auxP = BuiltInRegistries.ITEM.getKey(auxInput.getItem()).getPath();
                boolean validFuelFill = auxInput.is(Items.COAL)
                        || auxInput.is(Items.CHARCOAL)
                        || auxInput.is(ModItems1201.byId("biofuel_cell"))
                        || "coal_fuel".equals(auxP)
                        || "coal_fuel_cell".equals(auxP)
                        || "coalfuel_cell".equals(auxP);
                if (!validFuelFill) {
                    fluidProgress = 0;
                    return false;
                }
                if (!canAcceptInto(output, "ic2port:fuel_can_full", 1)) {
                    return false;
                }
                if (!machine.consumeEnergy(cannerEu)) return false;
                if (++fluidProgress >= eff50) {
                    ItemStack rem = cannerAuxRemainder(auxInput);
                    input = input.copyWithCount(input.getCount() - 1);
                    auxInput = auxInput.copyWithCount(auxInput.getCount() - 1);
                    output = insertStackInto(output, "ic2port:fuel_can_full", 1);
                    if (!rem.isEmpty()) scatter(rem);
                    fluidProgress = 0;
                }
                return true;
            }
            if (input.isEmpty() || !input.is(ModItems1201.byId("tin_can"))
                    || auxInput.isEmpty() || !auxInput.has(net.minecraft.core.component.DataComponents.FOOD)
                    || auxInput.is(ModItems1201.byId("filled_tin_can"))) {
                fluidProgress = 0;
                return false;
            }
            var food = auxInput.get(net.minecraft.core.component.DataComponents.FOOD);
            int cans = food == null ? 1 : Math.max(1, (food.nutrition() + 1) / 2);
            if (input.getCount() < cans) {
                fluidProgress = 0;
                return false;
            }
            if (!canAcceptInto(output, "ic2port:filled_tin_can", cans)) {
                return false;
            }
            if (!machine.consumeEnergy(cannerEu)) return false;
            if (++fluidProgress >= eff50) {
                ItemStack rem = cannerAuxRemainder(auxInput);
                input = input.copyWithCount(input.getCount() - cans);
                auxInput = auxInput.copyWithCount(auxInput.getCount() - 1);
                output = insertStackInto(output, "ic2port:filled_tin_can", cans);
                if (!rem.isEmpty()) scatter(rem);
                fluidProgress = 0;
            }
            return true;
        }
        if (machineMode == 3) {
            // FLUID_ENRICH
            long bucket = FluidConstants.BUCKET;
            FluidVariant outFluid = resolveFluidEnrichOutput();
            int reqAdditive = resolveFluidEnrichAdditiveCount();
            if (outFluid.isBlank() || auxInput.getCount() < reqAdditive
                    || fluidTank.getAmount() < bucket) {
                fluidProgress = 0;
                lastEnrichFluidId = "";
                lastEnrichAdditiveId = "";
                return false;
            }
            if (!fits(fluidOutputTank, outFluid, bucket)) {
                return false;
            }
            String curFluidId = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluidTank.getResource().getFluid()));
            String curAdditiveId = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(auxInput.getItem()));
            if (!curFluidId.equals(lastEnrichFluidId) || !curAdditiveId.equals(lastEnrichAdditiveId)) {
                fluidProgress = 0;
                lastEnrichFluidId = curFluidId;
                lastEnrichAdditiveId = curAdditiveId;
            }
            if (!machine.consumeEnergy(cannerEu)) return false;
            if (++fluidProgress >= eff50) {
                boolean committed = false;
                try (var tx = Transaction.openOuter()) {
                    if (fluidTank.extract(fluidTank.getResource(), bucket, tx) == bucket
                            && fluidOutputTank.insert(outFluid, bucket, tx) == bucket) {
                        tx.commit();
                        committed = true;
                    }
                }
                if (committed) {
                    auxInput = auxInput.copyWithCount(auxInput.getCount() - reqAdditive);
                }
                fluidProgress = 0;
                lastEnrichFluidId = "";
                lastEnrichAdditiveId = "";
            }
            return true;
        }
        // Mode 0: FILL_CELL (also refills cf_pack / foam_sprayer from cf, and fuel jetpack from biogas)
        boolean isCfGear = !input.isEmpty() && (
                (input.is(ModItems1201.byId("cf_pack"))
                        && ElectricArmorItem1201.getCfFoam(input) < 2560)
                || (input.is(ModItems1201.byId("foam_sprayer"))
                        && CFSprayerItem1201.getFoam(input) < CFSprayerItem1201.MAX_FOAM));
        boolean isFuelJetpack = !input.isEmpty() && (
                input.is(ModItems1201.byId("jetpack"))
                || (ElectricArmorItem1201.isJetpackAttached(input)
                        && !ElectricArmorItem1201.isAttachedElectricJetpack(input)));
        if (!isCfGear && isFuelJetpack
                && ElectricArmorItem1201.getFuel(input) < 30_000) {
            var biogasVariant = fluidTank.getResource();
            long bucket = FluidConstants.BUCKET;
            if (!TagRecipeResolver1201.isFluid(biogasVariant, TagRecipeResolver1201.FLUID_BIOGAS) || fluidTank.getAmount() < bucket) {
                fluidProgress = 0;
                return false;
            }
            if (!machine.consumeEnergy(cannerEu)) return false;
            if (++fluidProgress >= eff20) {
                try (var tx = Transaction.openOuter()) {
                    if (fluidTank.extract(biogasVariant, bucket, tx) == bucket) {
                        tx.commit();
                        ElectricArmorItem1201.addFuel(input, 1000);
                        boolean full = ElectricArmorItem1201.getFuel(input) >= 30_000;
                        if ((full || fluidTank.getAmount() < bucket) && output.isEmpty()) {
                            output = input;
                            input = ItemStack.EMPTY;
                        }
                    }
                }
                fluidProgress = 0;
            }
            return true;
        }
        if (isCfGear) {
            var cfVariant = fluidTank.getResource();
            long bucket = FluidConstants.BUCKET;
            if (!TagRecipeResolver1201.isFluid(cfVariant, TagRecipeResolver1201.FLUID_CONSTRUCTION_FOAM) || fluidTank.getAmount() < bucket) {
                fluidProgress = 0;
                return false;
            }
            if (!machine.consumeEnergy(cannerEu)) return false;
            if (++fluidProgress >= eff20) {
                try (var tx = Transaction.openOuter()) {
                    if (fluidTank.extract(cfVariant, bucket, tx) == bucket) {
                        tx.commit();
                        if (input.is(ModItems1201.byId("cf_pack"))) {
                            ElectricArmorItem1201.addCfFoam(input, 640);
                            boolean full = ElectricArmorItem1201.getCfFoam(input) >= 2560;
                            if ((full || fluidTank.getAmount() < bucket) && output.isEmpty()) {
                                output = input;
                                input = ItemStack.EMPTY;
                            }
                        } else {
                            CFSprayerItem1201.addFoam(input, 64);
                            if ((CFSprayerItem1201.getFoam(input) >= CFSprayerItem1201.MAX_FOAM
                                    || fluidTank.getAmount() < bucket) && output.isEmpty()) {
                                output = input;
                                input = ItemStack.EMPTY;
                            }
                        }
                    }
                }
                fluidProgress = 0;
            }
            return true;
        }
        if (!input.isEmpty() && input.is(Items.BUCKET)) {
            var content = fluidTank.getResource();
            long bucket = FluidConstants.BUCKET;
            if (!content.isBlank() && fluidTank.getAmount() >= bucket) {
                Item bucketOut = TagRecipeResolver1201.isFluid(content, TagRecipeResolver1201.FLUID_MILK)
                        ? Items.MILK_BUCKET
                        : com.ic2port.fabric.v26.util.World121.bucketItemOf(content.getFluid());
                String outId = bucketOut == Items.AIR ? null : BuiltInRegistries.ITEM.getKey(bucketOut).toString();
                if (outId != null) {
                    if (!canAcceptInto(output, outId, 1)) return false;
                    if (!machine.consumeEnergy(cannerEu)) return false;
                    if (++fluidProgress >= eff50) {
                        try (var tx = Transaction.openOuter()) {
                            if (fluidTank.extract(content, bucket, tx) == bucket) {
                                tx.commit();
                                input = input.copyWithCount(input.getCount() - 1);
                                output = insertStackInto(output, outId, 1);
                            }
                        }
                        fluidProgress = 0;
                    }
                    return true;
                }
            }
            fluidProgress = 0;
            return false;
        }
        boolean isUniversalEmpty = !input.isEmpty()
                && input.is(ModItems1201.byId("universal_fluid_cell"))
                && FluidCellItem1201.fluid(input).isBlank();
        boolean isBlankFluidCell = !input.isEmpty()
                && input.is(ModItems1201.byId("fluid_cell"))
                && FluidCellItem1201.fluid(input).isBlank();
        boolean waitingForCannerWater = machine.activeInput() == null && !input.isEmpty()
                && (input.is(ModItems1201.byId("empty_cell")) || isUniversalEmpty || isBlankFluidCell);
        if (waitingForCannerWater) {
            String emptyCell = "ic2port:empty_cell";
            var content = fluidTank.getResource();
            long bucket = FluidConstants.BUCKET;
            if (!content.isBlank() && fluidTank.getAmount() >= bucket
                    && machine.canStart(emptyCell) && outputCanAcceptCell(content, isUniversalEmpty, isBlankFluidCell)) {
                try (var tx = Transaction.openOuter()) {
                    if (fluidTank.extract(content, bucket, tx) == bucket) {
                        tx.commit();
                        String fId = BuiltInRegistries.FLUID.getKey(content.getFluid()).toString();
                        cannerFluidId = isUniversalEmpty ? "universal|" + fId
                                : (isBlankFluidCell ? "fluidcell|" + fId : fId);
                        input = input.copyWithCount(input.getCount() - 1);
                        MachineOutput started = machine.tick(emptyCell);
                        if (started != null) {
                            String usedCell = isUniversalEmpty ? "ic2port:universal_fluid_cell"
                                    : (isBlankFluidCell ? "ic2port:fluid_cell" : "ic2port:empty_cell");
                            insertOutput(started, usedCell, 1);
                        }
                        return true;
                    }
                }
            }
            return false;
        }
        if (machine.activeInput() != null && "ic2port:empty_cell".equals(machine.activeInput())) {
            boolean isUniversal = cannerFluidId.startsWith("universal|");
            boolean isFluidCell = cannerFluidId.startsWith("fluidcell|");
            String rawFluid = isUniversal ? cannerFluidId.substring("universal|".length())
                    : (isFluidCell ? cannerFluidId.substring("fluidcell|".length()) : cannerFluidId);
            FluidVariant pendingVar = rawFluid.isEmpty() ? FluidVariant.blank() : fluid(rawFluid);
            if (!pendingVar.isBlank() && !outputCanAcceptCell(pendingVar, isUniversal, isFluidCell)) {
                return false;
            }
            int prevProgress = machine.progress();
            MachineOutput result = machine.tick("ic2port:empty_cell");
            if (result != null) {
                String usedCell = isUniversal ? "ic2port:universal_fluid_cell"
                        : (isFluidCell ? "ic2port:fluid_cell" : "ic2port:empty_cell");
                insertOutput(result, usedCell, 1);
            }
            return result != null || machine.progress() != prevProgress;
        }
        return false;
    }

    private FluidVariant resolveFluidEnrichOutput() {
        if (auxInput.isEmpty() || fluidTank.isResourceBlank()) return FluidVariant.blank();
        String additive = BuiltInRegistries.ITEM.getKey(auxInput.getItem()).toString();
        Fluid in = fluidTank.getResource().getFluid();
        if (TagRecipeResolver1201.isWater(in)) {
            if ("ic2port:bio_chaff".equals(additive)) return fluid("ic2port:biomass");
            if ("ic2port:cf_powder".equals(additive) || "ic2port:construction_foam_powder".equals(additive)) {
                return fluid("ic2port:construction_foam");
            }
            if ("ic2port:milk_dust".equals(additive) || auxInput.is(TagRecipeResolver1201.ITEM_MILK_DUST)) {
                return fluid("ic2port:milk");
            }
            if (TagRecipeResolver1201.isLapis(auxInput)) {
                return fluid("ic2port:coolant");
            }
        }
        if (TagRecipeResolver1201.isFluid(in, TagRecipeResolver1201.FLUID_DISTILLED_WATER)
                && TagRecipeResolver1201.isLapis(auxInput)) {
            return fluid("ic2port:coolant");
        }
        return FluidVariant.blank();
    }

    private int resolveFluidEnrichAdditiveCount() {
        if (auxInput.isEmpty() || fluidTank.isResourceBlank()) return 1;
        if (TagRecipeResolver1201.isWater(fluidTank.getResource()) && TagRecipeResolver1201.isLapis(auxInput)) {
            return 8;
        }
        return 1;
    }

    public static boolean isCannerAuxInput(String machineId, ItemStack stack) {
        if (stack.isEmpty()) return false;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return (stack.has(net.minecraft.core.component.DataComponents.FOOD) && !stack.is(ModItems1201.byId("filled_tin_can")))
                        || stack.is(Items.COAL)
                        || stack.is(Items.CHARCOAL)
                        || stack.is(ModItems1201.byId("biofuel_cell"))
                        || "coal_fuel".equals(path)
                        || "coal_fuel_cell".equals(path)
                        || "coalfuel_cell".equals(path)
                        || "enriched_uranium_nuclear_fuel".equals(path)
                        || "uranium_fuel_ingot".equals(path)
                        || "mox_nuclear_fuel".equals(path)
                        || "mox_fuel".equals(path)
                        || "mox_fuel_ingot".equals(path)
                        || ("canner".equals(machineId) && isFluidEnrichAdditive(stack));
    }

    private static boolean isFluidEnrichAdditive(ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return "ic2port:bio_chaff".equals(id) || "ic2port:cf_powder".equals(id)
                || "ic2port:construction_foam_powder".equals(id)
                || stack.is(TagRecipeResolver1201.ITEM_MILK_DUST)
                || TagRecipeResolver1201.isLapis(stack);
    }

    public static Boolean checkCokeKilnMultiblockComplete(Level world, BlockPos controllerPos) {
        if (world == null) return null;
        Block kiln = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:coke_kiln"));
        Block bricks = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:refractory_bricks"));
        Block grate = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:coke_kiln_grate"));
        Block hatch = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:coke_kiln_hatch"));
        boolean sawUnloaded = false;
        for (Direction inward : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            BlockPos center = controllerPos.relative(inward);
            if (!world.hasChunkAt(center)) {
                sawUnloaded = true;
                continue;
            }
            if (!world.getBlockState(center).isAir()) continue;
            boolean valid = true;
            boolean hasGrate = false;
            boolean hasHatch = false;
            for (int dx = -1; dx <= 1 && valid; dx++) {
                for (int dy = -1; dy <= 1 && valid; dy++) {
                    for (int dz = -1; dz <= 1 && valid; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos p = center.offset(dx, dy, dz);
                        if (!world.hasChunkAt(p)) {
                            sawUnloaded = true;
                            valid = false;
                            break;
                        }
                        BlockState bs = world.getBlockState(p);
                        if (bs.is(grate)) hasGrate = true;
                        else if (bs.is(hatch)) hasHatch = true;
                        else if (!bs.is(kiln) && !bs.is(bricks)) valid = false;
                    }
                }
            }
            if (valid && hasGrate && hasHatch) return Boolean.TRUE;
        }
        return sawUnloaded ? null : Boolean.FALSE;
    }

    public static boolean isCokeKilnMultiblockComplete(Level world, BlockPos controllerPos) {
        return Boolean.TRUE.equals(checkCokeKilnMultiblockComplete(world, controllerPos));
    }

    public static boolean isPartOfAssembledCokeKiln(Level world, BlockPos controllerPos, BlockPos memberPos) {
        if (world == null || controllerPos == null || memberPos == null) return false;
        Block kiln = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:coke_kiln"));
        Block bricks = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:refractory_bricks"));
        Block grate = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:coke_kiln_grate"));
        Block hatch = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:coke_kiln_hatch"));
        for (Direction inward : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            BlockPos center = controllerPos.relative(inward);
            int maxDist = Math.max(Math.abs(memberPos.getX() - center.getX()),
                    Math.max(Math.abs(memberPos.getY() - center.getY()),
                            Math.abs(memberPos.getZ() - center.getZ())));
            if (maxDist != 1) continue;
            if (!world.hasChunkAt(center) || !world.getBlockState(center).isAir()) continue;
            boolean valid = true;
            boolean hasGrate = false;
            boolean hasHatch = false;
            for (int dx = -1; dx <= 1 && valid; dx++) {
                for (int dy = -1; dy <= 1 && valid; dy++) {
                    for (int dz = -1; dz <= 1 && valid; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos p = center.offset(dx, dy, dz);
                        if (!world.hasChunkAt(p)) {
                            valid = false;
                            break;
                        }
                        BlockState bs = world.getBlockState(p);
                        if (bs.is(grate)) hasGrate = true;
                        else if (bs.is(hatch)) hasHatch = true;
                        else if (!bs.is(kiln) && !bs.is(bricks)) valid = false;
                    }
                }
            }
            if (valid && hasGrate && hasHatch) return true;
        }
        return false;
    }

    private static ItemStack cannerAuxRemainder(ItemStack aux) {
        if (aux.isEmpty()) return ItemStack.EMPTY;
        var remTpl = aux.getItem().getCraftingRemainder();
        if (remTpl != null) {
            ItemStack remStack = remTpl.create();
            if (!remStack.isEmpty()) return remStack;
        }
        if (aux.is(Items.MUSHROOM_STEW) || aux.is(Items.RABBIT_STEW)
                || aux.is(Items.BEETROOT_SOUP) || aux.is(Items.SUSPICIOUS_STEW)) {
            return new ItemStack(Items.BOWL);
        }
        if (aux.is(Items.HONEY_BOTTLE)) {
            return new ItemStack(Items.GLASS_BOTTLE);
        }
        if (aux.is(ModItems1201.byId("biofuel_cell"))) {
            return new ItemStack(ModItems1201.byId("empty_cell"));
        }
        String p = BuiltInRegistries.ITEM.getKey(aux.getItem()).getPath();
        if ("coal_fuel_cell".equals(p) || "coalfuel_cell".equals(p)) {
            return new ItemStack(ModItems1201.byId("empty_cell"));
        }
        return ItemStack.EMPTY;
    }

    private static String uuSampleId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
        if (nbt != null) {
            String direct = com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "scanned");
            if (direct != null && !direct.isEmpty()) return direct;
        }
        CompoundTag beTag = com.ic2port.fabric.v26.util.ItemNbt1206.getBlockEntityNbt(stack);
        if (beTag != null) {
            ListTag patterns = com.ic2port.fabric.v26.util.Nbt121.getList(beTag, "patterns", 8);
            if (!patterns.isEmpty()) {
                int idx = Math.max(0, Math.min(patterns.size() - 1, com.ic2port.fabric.v26.util.Nbt121.getInt(beTag, "selected")));
                String selected = com.ic2port.fabric.v26.util.Nbt121.listString(patterns, idx);
                if (selected != null && !selected.isEmpty()) return selected;
            }
        }
        return "";
    }

    private boolean tickCokeKiln(Level world, BlockPos pos) {
        int pulled = heat < 4000
                ? HeatSourceProvider1201.pullAdjacentHeat(world, pos, Math.min(50, 4000 - heat))
                : 0;
        if (pulled > 0) heat = Math.min(4000, heat + pulled);
        else if (heat > 0) heat = Math.max(0, heat - 1);
        if (input.isEmpty()) {
            fluidProgress = 0;
            return false;
        }
        boolean isCoal = input.is(Items.COAL);
        boolean isLog = input.is(ItemTags.LOGS);
        if (!isCoal && !isLog) {
            fluidProgress = 0;
            return false;
        }
        String outItem = isCoal ? "ic2port:coke" : "minecraft:charcoal";
        if (!canAcceptInto(output, outItem, 1)) {
            return false;
        }
        if (multiblockCheckCooldown <= 0) {
            Boolean check = checkCokeKilnMultiblockComplete(world, pos);
            if (check == null) return false;
            multiblockCheckCooldown = 20;
            cachedCokeMultiblock = check;
        } else {
            multiblockCheckCooldown--;
        }
        if (!cachedCokeMultiblock) {
            fluidProgress = 0;
            return false;
        }
        FluidVariant creosote = fluid("ic2port:creosote");
        long creosoteAmount = isCoal
                ? FluidConstants.BUCKET / 2
                : FluidConstants.BUCKET / 4;
        if (!fits(fluidOutputTank, creosote, creosoteAmount)) {
            return false;
        }
        if (heat < 20) return false;
        heat -= 20;
        if (++fluidProgress >= 100) { /* BUG-39-C */
            boolean committed = false;
            try (var tx = Transaction.openOuter()) {
                if (fluidOutputTank.insert(creosote, creosoteAmount, tx) == creosoteAmount) {
                    tx.commit();
                    committed = true;
                }
            }
            if (committed) {
                input = input.copyWithCount(input.getCount() - 1);
                output = insertStackInto(output, outItem, 1);
                fluidProgress = 0;
            } else {
                fluidProgress = 99;
            }
        }
        return true;
    }

    private boolean tickBurningBox() {
        if (burningTicks <= 0 && heat < 2000 && !input.isEmpty()) {
            int rawTicks = fuelBurnTicks(input.getItem());
            int ticks = input.is(Items.LAVA_BUCKET) ? 1000 : (rawTicks > 0 ? Math.max(1, rawTicks / 4) : 0);
        var remTpl = input.getItem().getCraftingRemainder();
        ItemStack remStack = remTpl == null ? ItemStack.EMPTY : remTpl.create();
        Item remainder = remStack.isEmpty() ? null : remStack.getItem();
            String remainderId = (remainder != null && remainder != Items.AIR)
                    ? BuiltInRegistries.ITEM.getKey(remainder).toString() : null;
            if (ticks > 0 && (remainderId == null || canAcceptInto(output, remainderId, 1))) {
                burningTicks = ticks;
                burningDuration = ticks;
                input = input.copyWithCount(input.getCount() - 1);
                if (remainderId != null) {
                    output = insertStackInto(output, remainderId, 1);
                }
            }
        }
        if (burningTicks > 0) {
            burningTicks--;
            heat = Math.min(2000, heat + 20);
            return true;
        } else if (heat > 0) {
            burningDuration = 0;
            heat = Math.max(0, heat - 1);
        } else {
            burningDuration = 0;
        }
        return false;
    }

    private boolean tickCrucible(Level world, BlockPos pos) {
        int pulled = heat < 4000
                ? HeatSourceProvider1201.pullAdjacentHeat(world, pos, Math.min(50, 4000 - heat))
                : 0;
        if (pulled > 0) heat = Math.min(4000, heat + pulled);
        else if (heat > 0) heat = Math.max(0, heat - 1);
        RecipeBook furnace = ModernVanillaCompat26.book("electric_furnace");
        if (input.isEmpty() || furnace == null) {
            fluidProgress = 0;
            return false;
        }
        String id = TagRecipeResolver1201.resolveMachineInputId(input, furnace);
        MachineRecipe r = id == null ? null : furnace.find(id);
        ItemStack vanillaOut = r == null ? findVanillaSmeltOutput(input) : ItemStack.EMPTY;
        int reqCount = r != null ? r.inputCount() : 1;
        int targetDuration = r != null ? r.duration() : 200;
        if ((r == null && vanillaOut.isEmpty()) || input.getCount() < reqCount) {
            fluidProgress = 0;
            return false;
        }
        if (r != null ? !canAcceptInto(output, r.output(), r.outputCount()) : !canAcceptStack(output, vanillaOut)) {
            return false;
        }
        if (heat < 20) return false;
        heat -= 20;
        if (++fluidProgress >= targetDuration) {
            input = input.copyWithCount(input.getCount() - reqCount);
            if (r != null) {
                output = insertStackInto(output, r.output(), r.outputCount());
            } else {
                output = insertItemStackInto(output, vanillaOut);
            }
            fluidProgress = 0;
        }
        return true;
    }

    public static boolean isValidClientInput(String machineId, ItemStack stack, RecipeBook recipes, Level world) {
        if (stack.isEmpty()) return false;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if ("recycler".equals(machineId)) return !Ic2Config1201.get().isRecyclerBlacklisted(id);
        if ("coke_kiln".equals(machineId)) return stack.is(Items.COAL) || stack.is(ItemTags.LOGS);
        if ("burning_box".equals(machineId)) return fuelBurnTicks(stack.getItem()) > 0;
        if ("crucible".equals(machineId)) {
            RecipeBook furnace = ModernVanillaCompat26.book("electric_furnace");
            return (furnace != null && TagRecipeResolver1201.resolveMachineInputId(stack, furnace) != null)
                    || !(world instanceof net.minecraft.server.level.ServerLevel) || !findVanillaSmeltOutputStatic(world, stack).isEmpty();
        }
        if ("solid_canner".equals(machineId)) {
            return stack.is(ModItems1201.byId("tin_can"))
                    || stack.is(ModItems1201.byId("fuel_can_empty"))
                    || stack.is(ModItems1201.byId("fuel_rod"))
                    || stack.is(ModItems1201.byId("empty_fuel_rod"))
                    || (recipes != null && TagRecipeResolver1201.resolveMachineInputId(stack, recipes) != null);
        }
        if ("uu_assembly_bench".equals(machineId)) {
            return stack.getItem() instanceof FluidCellItem1201
                    && TagRecipeResolver1201.isFluid(FluidCellItem1201.fluid(stack), TagRecipeResolver1201.FLUID_UU_MATTER);
        }
        if ("fluid_bottler".equals(machineId)) {
            return stack.is(ModItems1201.byId("empty_cell"))
                    || stack.is(ModItems1201.byId("cf_pack"))
                    || stack.is(ModItems1201.byId("foam_sprayer"))
                    || stack.is(ModItems1201.byId("jetpack"))
                    || (ElectricArmorItem1201.isJetpackAttached(stack)
                    && !ElectricArmorItem1201.isAttachedElectricJetpack(stack))
                    || stack.is(ModItems1201.byId("biofuel_cell"))
                    || stack.is(Items.BUCKET)
                    || stack.is(Items.MILK_BUCKET)
                    || stack.getItem() instanceof BucketItem
                    || stack.getItem() instanceof FluidCellItem1201;
        }
        if (isCanner(machineId)) {
            return stack.is(ModItems1201.byId("empty_cell"))
                    || stack.is(ModItems1201.byId("tin_can"))
                    || stack.is(ModItems1201.byId("fuel_can_empty"))
                    || stack.is(ModItems1201.byId("fuel_rod"))
                    || stack.is(ModItems1201.byId("empty_fuel_rod"))
                    || stack.is(ModItems1201.byId("cf_pack"))
                    || stack.is(ModItems1201.byId("foam_sprayer"))
                    || stack.is(ModItems1201.byId("jetpack"))
                    || (ElectricArmorItem1201.isJetpackAttached(stack)
                    && !ElectricArmorItem1201.isAttachedElectricJetpack(stack))
                    || stack.is(ModItems1201.byId("biofuel_cell"))
                    || stack.is(Items.BUCKET)
                    || stack.is(Items.MILK_BUCKET)
                    || stack.getItem() instanceof BucketItem
                    || stack.getItem() instanceof FluidCellItem1201
                    || (recipes != null && TagRecipeResolver1201.resolveMachineInputId(stack, recipes) != null);
        }
        if ("electric_furnace".equals(machineId) || "induction_furnace".equals(machineId)) {
            return (recipes != null && TagRecipeResolver1201.resolveMachineInputId(stack, recipes) != null)
                    || !(world instanceof net.minecraft.server.level.ServerLevel) || !findVanillaSmeltOutputStatic(world, stack).isEmpty();
        }
        return recipes != null && TagRecipeResolver1201.resolveMachineInputId(stack, recipes) != null;
    }

    private static ItemStack findVanillaSmeltOutputStatic(Level world, ItemStack stack) {
        if (world == null || stack.isEmpty()) return ItemStack.EMPTY;
        var single = com.ic2port.fabric.v26.util.Recipe121.singleInput(stack.copyWithCount(1));
        var match = com.ic2port.fabric.v26.util.Recipe121.matchSmelting(world, single);
        if (match.isEmpty()) return ItemStack.EMPTY;
        return com.ic2port.fabric.v26.util.Recipe121.smeltResult(match.get().value(), single, world);
    }

    private ItemStack findVanillaSmeltOutput(ItemStack stack) {
        return findVanillaSmeltOutputStatic(level, stack);
    }

    private static boolean canAcceptStack(ItemStack slotStack, ItemStack produced) {
        if (produced.isEmpty()) return false;
        return slotStack.isEmpty() || (ItemStack.isSameItemSameComponents(slotStack, produced)
                && slotStack.getCount() + produced.getCount() <= slotStack.getMaxStackSize());
    }

    private static ItemStack insertItemStackInto(ItemStack slotStack, ItemStack produced) {
        if (produced.isEmpty()) return slotStack;
        if (slotStack.isEmpty()) return produced.copy();
        if (ItemStack.isSameItemSameComponents(slotStack, produced)) {
            slotStack.grow(produced.getCount());
        }
        return slotStack;
    }

    private static int fuelBurnTicks(Item item) {
        if (item == Items.COAL || item == Items.CHARCOAL) return 1600;
        if (item == Items.COAL_BLOCK) return 16000;
        if (item == Items.STICK) return 100;
        Integer fuel = Fuel121.get(item);
        return fuel != null ? fuel : 0;
    }

    private boolean canAcceptInto(ItemStack slotStack, String itemId, int count) {
        Identifier id = Identifier.tryParse(itemId);
        Item item = id == null ? null : BuiltInRegistries.ITEM.getValue(id);
        if (item == null || item == Items.AIR) return false;
        return slotStack.isEmpty() || (ItemStack.isSameItemSameComponents(slotStack, new ItemStack(item))
                && slotStack.getCount() + count <= slotStack.getMaxStackSize());
    }

    private ItemStack insertStackInto(ItemStack slotStack, String itemId, int count) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.tryParse(itemId));
        if (item == null || item == Items.AIR) return slotStack;
        if (slotStack.isEmpty()) return new ItemStack(item, count);
        if (ItemStack.isSameItemSameComponents(slotStack, new ItemStack(item))) slotStack.grow(count);
        return slotStack;
    }

    private void applyUpgrades() {
        int overclocks = 0;
        int transformers = 0;
        int storage = 0;
        int ejectors = 0;
        int advancedEjectors = 0;
        int pullers = 0;
        int advancedPullers = 0;
        int fluidEjectors = 0;
        int fluidPullers = 0;
        int advancedFluidEjectors = 0;
        int advancedFluidPullers = 0;
        boolean inverter = false;
        Direction ejDir = null;
        Direction pullDir = null;
        Direction fEjDir = null;
        Direction fPullDir = null;
        for (ItemStack stack : upgrades) {
            if (stack.isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            UpgradeCatalog.UpgradeSpec upgrade = UpgradeCatalog.find(id);
            if (upgrade == null) continue;
            int count = stack.getCount();
            switch (upgrade.type()) {
                case OVERCLOCKER: overclocks += count; break;
                case TRANSFORMER: transformers += count; break;
                case ENERGY_STORAGE: storage += count; break;
                case REDSTONE_INVERTER: inverter = true; break;
                case EJECTOR:
                    ejectors += count;
                    ejDir = UpgradeItem1201.configuredDirection(stack, ejDir);
                    break;
                case PULLING:
                    pullers += count;
                    pullDir = UpgradeItem1201.configuredDirection(stack, pullDir);
                    break;
                case ADVANCED_PULLING:
                    advancedPullers += count;
                    pullDir = UpgradeItem1201.configuredDirection(stack, pullDir);
                    break;
                case FLUID_EJECTOR:
                    fluidEjectors += count;
                    fEjDir = UpgradeItem1201.configuredDirection(stack, fEjDir);
                    break;
                case FLUID_PULLING:
                    fluidPullers += count;
                    fPullDir = UpgradeItem1201.configuredDirection(stack, fPullDir);
                    break;
                case ADVANCED_EJECTOR:
                    advancedEjectors += count;
                    ejDir = UpgradeItem1201.configuredDirection(stack, ejDir);
                    break;
                case ADVANCED_FLUID_EJECTOR:
                    advancedFluidEjectors += count;
                    fEjDir = UpgradeItem1201.configuredDirection(stack, fEjDir);
                    break;
                case ADVANCED_FLUID_PULLING:
                    advancedFluidPullers += count;
                    fPullDir = UpgradeItem1201.configuredDirection(stack, fPullDir);
                    break;
                default: break;
            }
        }
        int oldOc = machine.overclockLevel();
        int newOc = Math.min(16, overclocks);
        if (newOc != oldOc) {
            int baseFluidDur = activeFluidBaseDuration();
            if (fluidProgress > 0 && baseFluidDur > 0) {
                int oldD = ProcessingMachineNode.effectiveDuration(baseFluidDur, oldOc);
                int newD = ProcessingMachineNode.effectiveDuration(baseFluidDur, newOc);
                fluidProgress = Math.max(0, Math.min(newD - 1, (int) ((long) fluidProgress * newD / oldD)));
            }
            if (dynamicSmeltProgress > 0) {
                int oldD = ProcessingMachineNode.effectiveDuration(100, oldOc);
                int newD = ProcessingMachineNode.effectiveDuration(100, newOc);
                dynamicSmeltProgress = Math.max(0, Math.min(newD - 1, (int) ((long) dynamicSmeltProgress * newD / oldD)));
            }
            if (auxProgress > 0) {
                int baseAuxDur = activeAuxBaseDuration();
                int oldD = ProcessingMachineNode.effectiveDuration(baseAuxDur, oldOc);
                int newD = ProcessingMachineNode.effectiveDuration(baseAuxDur, newOc);
                auxProgress = Math.max(0, Math.min(newD - 1, (int) ((long) auxProgress * newD / oldD)));
            }
            if (recyclerProgress > 0) {
                int oldD = ProcessingMachineNode.effectiveDuration(45, oldOc);
                int newD = ProcessingMachineNode.effectiveDuration(45, newOc);
                recyclerProgress = Math.max(0, Math.min(newD - 1, (int) ((long) recyclerProgress * newD / oldD)));
            }
        }
        machine.setOverclockLevel(newOc);
        machine.setTierBonus(Math.min(4, transformers));
        long capBonus = 10_000L * storage;
        if (!isNonEuMachine() && newOc > 0) {
            long baseEu = activeOverclockBaseEu();
            if (baseEu > 0L) {
                long minNeeded = ProcessingMachineNode.scaledCost(baseEu, newOc);
                if (minNeeded > spec.energyCapacity() + capBonus) {
                    capBonus = minNeeded - spec.energyCapacity();
                }
            }
        }
        machine.setCapacityBonus(capBonus);
        itemEjectorRange = advancedEjectors > 0 ? 2 : (ejectors > 0 ? 1 : 0);
        itemPullingRange = advancedPullers > 0 ? 2 : (pullers > 0 ? 1 : 0);
        fluidEjectorRange = advancedFluidEjectors > 0 ? 2 : (fluidEjectors > 0 ? 1 : 0);
        fluidPullingRange = advancedFluidPullers > 0 ? 2 : (fluidPullers > 0 ? 1 : 0);
        itemEjectDir = ejDir;
        itemPullDir = pullDir;
        fluidEjectDir = fEjDir;
        fluidPullDir = fPullDir;
        redstoneInverter = inverter;
    }

    private boolean tickFluidProcessor() {
        FluidProcess recipe = FluidProcess.forMachine(machineId);
        if (recipe == null) return false;
        if ("solar_distiller".equals(machineId)) {
            if (level == null || !level.dimensionType().hasSkyLight()
                    || !level.isBrightOutside() || !level.canSeeSky(worldPosition.above())) return false;
            boolean rainingHere = level.isRaining() && level.getBiome(worldPosition).value().hasPrecipitation();
            if (rainingHere) return false;
        }
        FluidVariant inputFluid = fluid(recipe.inputFluid);
        if ("electrolyzer".equals(machineId)
                && (TagRecipeResolver1201.isWater(fluidTank.getResource())
                || TagRecipeResolver1201.isFluid(fluidTank.getResource(), TagRecipeResolver1201.FLUID_DISTILLED_WATER))) {
            inputFluid = fluidTank.getResource();
        } else if ("solar_distiller".equals(machineId) && TagRecipeResolver1201.isWater(fluidTank.getResource())) {
            inputFluid = fluidTank.getResource();
        } else if ("condenser".equals(machineId)) {
            if (TagRecipeResolver1201.isFluid(fluidTank.getResource(), TagRecipeResolver1201.FLUID_SUPERHEATED_STEAM)) {
                inputFluid = fluidTank.getResource();
            } else if (TagRecipeResolver1201.isFluid(fluidTank.getResource(), TagRecipeResolver1201.FLUID_STEAM)) {
                inputFluid = fluidTank.getResource();
            }
        }
        FluidVariant outputFluid = fluid(recipe.outputFluid);
        FluidVariant byproductFluid = recipe.byproductFluid == null
                ? FluidVariant.blank() : fluid(recipe.byproductFluid);
        if (!fits(fluidOutputTank, outputFluid, recipe.outputAmount)
                || (recipe.byproductAmount > 0 && !fits(fluidByproductTank, byproductFluid, recipe.byproductAmount))) {
            return false;
        }
        if (!fluidTank.getResource().equals(inputFluid) || fluidTank.getAmount() < recipe.inputAmount) {
            fluidProgress = 0;
            return false;
        }
        int baseDur = "condenser".equals(machineId) ? Math.max(5, 25 / (1 + heatVentCount())) : recipe.duration;
        int effDur = "solar_distiller".equals(machineId)
                ? solarDistillerDuration()
                : ProcessingMachineNode.effectiveDuration(baseDur, machine.overclockLevel());
        long stepEu = recipe.euPerTick == 0 ? 0L : ProcessingMachineNode.scaledCost(recipe.euPerTick, machine.overclockLevel());
        if (stepEu > 0 && !machine.consumeEnergy(stepEu)) {
            if ("condenser".equals(machineId)) {
                // Passive unpowered condensation runs at a fixed slow rate without Overclocker/vent speedups
                effDur = 100;
                if (level != null && (level.getGameTime() & 1L) != 0L) return true;
            } else {
                return false;
            }
        }
        if (++fluidProgress >= effDur) {
            try (Transaction transaction =
                    Transaction.openOuter()) {
                boolean complete = fluidTank.extract(inputFluid, recipe.inputAmount, transaction) == recipe.inputAmount
                        && fluidOutputTank.insert(outputFluid, recipe.outputAmount, transaction) == recipe.outputAmount
                        && (recipe.byproductAmount == 0 || fluidByproductTank.insert(
                                byproductFluid, recipe.byproductAmount, transaction) == recipe.byproductAmount);
                if (complete) transaction.commit();
            }
            fluidProgress = 0;
        }
        return true;
    }

    private int activeFluidBaseDuration() {
        if ("electrolyzer".equals(machineId)) return 100;
        if ("condenser".equals(machineId)) return Math.max(5, 25 / (1 + heatVentCount()));
        if (isCanner(machineId) || "solid_canner".equals(machineId)) {
            boolean cf = machineMode == 0 && !input.isEmpty()
                    && (input.is(ModItems1201.byId("cf_pack")) || input.is(ModItems1201.byId("foam_sprayer"))
                    || input.is(ModItems1201.byId("jetpack"))
                    || (ElectricArmorItem1201.isJetpackAttached(input)
                    && !ElectricArmorItem1201.isAttachedElectricJetpack(input)));
            return cf ? 20 : 50;
        }
        if ("uu_assembly_bench".equals(machineId)) {
            String sampleId = uuSampleId(auxInput);
            long totalEu = sampleId.isEmpty() ? 6400L : Math.max(6400L, ModernVanillaCompat26.getReplicationEnergyCost(sampleId));
            long euPerTickBase = Math.min(512L, Math.max(64L, (totalEu + 99L) / 100L));
            return Math.max(100, (int) Math.ceil((double) totalEu / euPerTickBase));
        }
        return 0;
    }

    private int activeAuxBaseDuration() {
        if (auxActiveInput != null) {
            MachineRecipe r = machine.findRecipe(auxActiveInput);
            if (r != null) return r.duration();
        }
        return 100;
    }

    private long activeOverclockBaseEu() {
        return switch (machineId) {
            case "electric_furnace" -> 3L;
            case "induction_furnace" -> 16L;
            case "recycler" -> 1L;
            case "canner", "fluid_bottler", "solid_canner" -> 2L;
            case "electrolyzer" -> 16L;
            case "condenser" -> 8L;
            case "uu_assembly_bench" -> {
                String sampleId = uuSampleId(auxInput);
                long totalEu = sampleId.isEmpty() ? 6400L : Math.max(6400L, ModernVanillaCompat26.getReplicationEnergyCost(sampleId));
                yield Math.min(512L, Math.max(64L, (totalEu + 99L) / 100L));
            }
            default -> 0L;
        };
    }

    private long[] uuBenchTiming(String sampleId, int oc) {
        long totalEu = sampleId == null || sampleId.isEmpty()
                ? 6400L : Math.max(6400L, ModernVanillaCompat26.getReplicationEnergyCost(sampleId));
        long euPerTickBase = Math.min(512L, Math.max(64L, (totalEu + 99L) / 100L));
        int baseDur = Math.max(100, (int) Math.ceil((double) totalEu / euPerTickBase));
        long euStep = ProcessingMachineNode.scaledCost(euPerTickBase, oc);
        return new long[]{euStep, ProcessingMachineNode.effectiveDuration(baseDur, oc)};
    }

    private boolean tickUuAssemblyBench() {
        var uuVariant = fluid("ic2port:uu_matter");
        if (uuVariant.isBlank()) return false;
        long bucket = FluidConstants.BUCKET;
        if (!input.isEmpty() && input.getItem() instanceof FluidCellItem1201
                && TagRecipeResolver1201.isFluid(FluidCellItem1201.fluid(input),
                        TagRecipeResolver1201.FLUID_UU_MATTER)) {
            int mb = FluidCellItem1201.amountMb(input);
            long addDroplets = (long) mb * (bucket / 1000L);
            if (mb > 0 && fluidTank.getCapacity() - fluidTank.getAmount() >= addDroplets) {
                boolean wasUniversal = input.is(ModItems1201.byId("universal_fluid_cell"));
                boolean wasFluidCell = input.is(ModItems1201.byId("fluid_cell"));
                String emptyOut = wasUniversal ? "ic2port:universal_fluid_cell"
                        : (wasFluidCell ? "ic2port:fluid_cell" : "ic2port:empty_cell");
                if (canAcceptInto(auxOutput, emptyOut, 1)) {
                    try (var tx = Transaction.openOuter()) {
                        if (fluidTank.insert(uuVariant, addDroplets, tx) == addDroplets) {
                            tx.commit();
                            input = input.copyWithCount(input.getCount() - 1);
                            auxOutput = insertStackInto(auxOutput, emptyOut, 1);
                        }
                    }
                }
            }
        }
        if (auxInput.isEmpty() || !(auxInput.is(ModItems1201.MEMORY_CRYSTAL) || auxInput.is(ModItems1201.PATTERN_STORAGE))) {
            fluidProgress = 0;
            return false;
        }
        String sampleId = uuSampleId(auxInput);
        Identifier sampleIdent = Identifier.tryParse(sampleId);
        if (sampleIdent == null || !BuiltInRegistries.ITEM.containsKey(sampleIdent)
                || !ModernVanillaCompat26.canReplicate(sampleId)) {
            fluidProgress = 0;
            return false;
        }
        if (!canAcceptInto(output, sampleId, 1)) {
            return false;
        }
        long mbDroplets = (long) ModernVanillaCompat26.getReplicationCost(sampleId) * (bucket / 1000L);
        var tankUu = fluidTank.getResource();
        if (!TagRecipeResolver1201.isFluid(tankUu, TagRecipeResolver1201.FLUID_UU_MATTER) || fluidTank.getAmount() < mbDroplets) {
            return false;
        }
        long[] timing = uuBenchTiming(sampleId, machine.overclockLevel());
        long euStep = timing[0];
        int effDur = (int) timing[1];
        if (!machine.consumeEnergy(euStep)) return false;
        if (++fluidProgress >= effDur) {
            try (var tx = Transaction.openOuter()) {
                if (fluidTank.extract(tankUu, mbDroplets, tx) == mbDroplets) {
                    tx.commit();
                    output = insertStackInto(output, sampleId, 1);
                }
            }
            fluidProgress = 0;
        }
        return true;
    }

    private int solarDistillerDuration() {
        if (level == null) return 72;
        float temp = level.getBiome(worldPosition).value().getBaseTemperature();
        if (temp >= 1.5f) return 36;
        if (temp < 0.2f) return 144;
        return 72;
    }

    private static FluidVariant fluid(String path) {
        Identifier id = Identifier.tryParse(path);
        Fluid fluid = id == null ? Fluids.EMPTY
                : BuiltInRegistries.FLUID.getValue(id);
        return fluid == Fluids.EMPTY
                ? FluidVariant.blank()
                : FluidVariant.of(fluid);
    }

    private static boolean fits(Storage<
            FluidVariant> tank,
            FluidVariant fluid, long amount) {
        if (amount == 0) return true;
        try (Transaction transaction =
                Transaction.openOuter()) {
            return tank.insert(fluid, amount, transaction) == amount;
        }
    }

    private static final class FluidProcess {
        final String inputFluid, outputFluid, byproductFluid;
        final long inputAmount, outputAmount, byproductAmount, euPerTick;
        final int duration;

        FluidProcess(String inputFluid, long inputAmount, String outputFluid, long outputAmount,
                String byproductFluid, long byproductAmount, long euPerTick, int duration) {
            this.inputFluid = inputFluid;
            this.inputAmount = inputAmount;
            this.outputFluid = outputFluid;
            this.outputAmount = outputAmount;
            this.byproductFluid = byproductFluid;
            this.byproductAmount = byproductAmount;
            this.euPerTick = euPerTick;
            this.duration = duration;
        }

        static FluidProcess forMachine(String id) {
            long bucket = FluidConstants.BUCKET;
            return switch (id) {
                case "electrolyzer" -> new FluidProcess("ic2port:distilled_water", bucket,
                        "ic2port:hydrogen", bucket / 2, "ic2port:oxygen", bucket / 2, 16, 100);
                case "condenser" -> new FluidProcess("ic2port:steam", bucket,
                        "ic2port:distilled_water", bucket / 100L, null, 0, 8, 100);
                case "solar_distiller" -> {
                    long mb = FluidConstants.BUCKET / 1000L;
                    yield new FluidProcess("minecraft:water", mb, "ic2port:distilled_water", mb, null, 0, 0, 72);
                }
                default -> null;
            };
        }
    }

    private boolean redstoneInverter() { return redstoneInverter; }

    private Direction automationDirection() {
        if (level == null) return Direction.NORTH;
        BlockState state = level.getBlockState(worldPosition);
        return state.hasProperty(ProcessingMachineBlock1201.FACING)
                ? state.getValue(ProcessingMachineBlock1201.FACING) : Direction.NORTH;
    }

    private void pullItems() {
        if (itemPullingRange == 0 || level == null) return;
        boolean inputFull = !input.isEmpty() && input.getCount() >= 64;
        boolean auxFull = (auxSlotFlags() & 1) == 0 || (!auxInput.isEmpty() && auxInput.getCount() >= 64);
        if (inputFull && auxFull) return;
        Direction[] dirs = itemPullDir != null ? new Direction[]{itemPullDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= itemPullingRange; distance++) {
                inputFull = !input.isEmpty() && input.getCount() >= 64;
                auxFull = (auxSlotFlags() & 1) == 0 || (!auxInput.isEmpty() && auxInput.getCount() >= 64);
                if (inputFull && auxFull) return;
                BlockPos adjPos = worldPosition.relative(direction, distance);
                if (!level.hasChunkAt(adjPos)) continue;
                Container source = com.ic2port.fabric.v26.inventory.BlockInventoryHelper1201.getBlockInventory(level, adjPos);
                if (source == null) continue;
                Direction sourceSide = direction.getOpposite();
                int[] slots = source instanceof WorldlyContainer
                        ? ((WorldlyContainer) source).getSlotsForFace(sourceSide)
                        : allSlots(source);
                for (int slot : slots) {
                    if (slot < 0 || slot >= source.getContainerSize()) continue;
                    ItemStack candidate = source.getItem(slot);
                    if (candidate.isEmpty()
                            || (source instanceof WorldlyContainer
                            && !((WorldlyContainer) source).canTakeItemThroughFace(slot, candidate, sourceSide))) continue;
                    if (canPlaceItem(INPUT_SLOT, candidate) && (input.isEmpty() || input.getCount() < 64)) {
                        ItemStack prevIn = input.copy();
                        ItemStack moved = candidate.copy();
                        int amount = insertInput(moved);
                        if (amount > 0) { /* BUG-38 */
                            ItemStack taken = source.removeItem(slot, amount);
                            if (taken.getCount() < amount) {
                                input = prevIn;
                                if (!taken.isEmpty()) insertInput(taken);
                            }
                            continue;
                        }
                    }
                    if ((auxSlotFlags() & 1) != 0 && canPlaceItem(AUX_INPUT_SLOT, candidate)
                            && (auxInput.isEmpty() || (ItemStack.isSameItemSameComponents(auxInput, candidate)
                                    && auxInput.getCount() < Math.min(getMaxStackSize(), auxInput.getMaxStackSize())))) {
                        int maxAllowed = Math.min(getMaxStackSize(), candidate.getMaxStackSize());
                        int room = auxInput.isEmpty()
                                ? maxAllowed
                                : (maxAllowed - auxInput.getCount());
                        int move = Math.min(room, candidate.getCount());
                        if (move > 0) {
                            ItemStack taken = source.removeItem(slot, move);
                            if (!taken.isEmpty()) {
                                int add = Math.min(room, taken.getCount());
                                if (add > 0) {
                                    if (auxInput.isEmpty()) auxInput = taken.copyWithCount(add);
                                    else auxInput.grow(add);
                                }
                                if (taken.getCount() > add) {
                                    scatter(taken.copyWithCount(taken.getCount() - add));
                                }
                                setChanged();
                            }
                        }
                    }
                }
            }
        }
    }

    private void pushItems() {
        boolean pushTool = "blast_furnace".equals(machineId) && !toolSlot.isEmpty();
        if (itemEjectorRange == 0 || level == null || (output.isEmpty() && auxOutput.isEmpty() && !pushTool)) return;
        Direction[] dirs = itemEjectDir != null ? new Direction[]{itemEjectDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= itemEjectorRange; distance++) {
                pushTool = "blast_furnace".equals(machineId) && !toolSlot.isEmpty();
                if (output.isEmpty() && auxOutput.isEmpty() && !pushTool) return;
                BlockPos adjPos = worldPosition.relative(direction, distance);
                if (!level.hasChunkAt(adjPos)) continue;
                Container target = com.ic2port.fabric.v26.inventory.BlockInventoryHelper1201.getBlockInventory(level, adjPos);
                if (target == null) continue;
                Direction targetSide = direction.getOpposite();
                if (!output.isEmpty()) {
                    ItemStack moving = output.copy();
                    int moved = insertIntoInventory(target, targetSide, moving);
                    if (moved > 0) {
                        output.shrink(moved);
                        if (output.isEmpty()) output = ItemStack.EMPTY;
                        setChanged();
                    }
                }
                if (!auxOutput.isEmpty()) {
                    ItemStack moving = auxOutput.copy();
                    int moved = insertIntoInventory(target, targetSide, moving);
                    if (moved > 0) {
                        auxOutput.shrink(moved);
                        if (auxOutput.isEmpty()) auxOutput = ItemStack.EMPTY;
                        setChanged();
                    }
                }
                if (pushTool && !toolSlot.isEmpty()) {
                    ItemStack moving = toolSlot.copy();
                    int moved = insertIntoInventory(target, targetSide, moving);
                    if (moved > 0) {
                        toolSlot.shrink(moved);
                        if (toolSlot.isEmpty()) toolSlot = ItemStack.EMPTY;
                        setChanged();
                    }
                }
            }
        }
    }

    private static int[] allSlots(Container inventory) {
        int[] slots = new int[inventory.getContainerSize()];
        for (int i = 0; i < slots.length; i++) slots[i] = i;
        return slots;
    }

    private static int insertIntoInventory(Container target, Direction side, ItemStack moving) {
        int moved = 0;
        int[] slots = target instanceof WorldlyContainer
                ? ((WorldlyContainer) target).getSlotsForFace(side) : allSlots(target);
        for (int slot : slots) {
            if (moving.isEmpty() || slot < 0 || slot >= target.getContainerSize()) break;
            if (target instanceof WorldlyContainer sided && !sided.canPlaceItemThroughFace(slot, moving, side)) continue;
            if (!target.canPlaceItem(slot, moving)) continue;
            ItemStack existing = target.getItem(slot);
            if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, moving)) continue;
            int limit = Math.min(target.getMaxStackSize(), moving.getMaxStackSize());
            int space = limit - (existing.isEmpty() ? 0 : existing.getCount());
            if (space <= 0) continue;
            int amount = Math.min(space, moving.getCount());
            if (existing.isEmpty()) target.setItem(slot, moving.copyWithCount(amount));
            else existing.grow(amount);
            moving.shrink(amount);
            moved += amount;
        }
        if (moved > 0) target.setChanged();
        return moved;
    }

    private void pullFluids() {
        if (!hasFluidTanks() || fluidPullingRange == 0 || level == null) return;
        Direction[] dirs = fluidPullDir != null ? new Direction[]{fluidPullDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= fluidPullingRange; distance++) {
                BlockPos adjPos = worldPosition.relative(direction, distance);
                if (!level.hasChunkAt(adjPos)) continue;
                Storage<FluidVariant> source =
                        FluidStorage.SIDED.find(
                                level, adjPos, direction.getOpposite());
                if (source != null && transferFluid(source, filteredInputTank(),
                        FluidConstants.BUCKET * 4)) return;
            }
        }
    }

    private void pushFluids() {
        if (!hasFluidTanks() || fluidEjectorRange == 0 || level == null
                || (fluidOutputTank.getAmount() == 0 && fluidByproductTank.getAmount() == 0)) return;
        Direction[] dirs = fluidEjectDir != null ? new Direction[]{fluidEjectDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= fluidEjectorRange; distance++) {
                BlockPos adjPos = worldPosition.relative(direction, distance);
                if (!level.hasChunkAt(adjPos)) continue;
                Storage<FluidVariant> target =
                        FluidStorage.SIDED.find(
                                level, adjPos, direction.getOpposite());
                if (target == null) continue;
                if (fluidOutputTank.getAmount() > 0) {
                    transferFluid(fluidOutputTank, target, fluidOutputTank.getAmount());
                }
                if (fluidByproductTank.getAmount() > 0) {
                    transferFluid(fluidByproductTank, target, fluidByproductTank.getAmount());
                }
            }
        }
    }

    private static boolean transferFluid(
            Storage<FluidVariant> source,
            Storage<FluidVariant> target,
            long amount) {
        if (amount <= 0) return false;
        return StorageUtil.move(
                source, target, fv -> !fv.isBlank(), amount, null) > 0;
    }

    private void insertOutput(MachineOutput result, String consumedInputId, int consumedInputCount) {
        String outputId = result.itemId();
        FluidVariant cannedFluid = null;
        ItemStack produced = ItemStack.EMPTY;
        if (isCanner(machineId) && "ic2port:water_cell".equals(outputId) && !cannerFluidId.isEmpty()) {
            boolean universal = cannerFluidId.startsWith("universal|");
            boolean blankFluidCell = cannerFluidId.startsWith("fluidcell|");
            String rawFluid = universal ? cannerFluidId.substring("universal|".length())
                    : (blankFluidCell ? cannerFluidId.substring("fluidcell|".length()) : cannerFluidId);
            Fluid fluid = BuiltInRegistries.FLUID.getValue(Identifier.tryParse(rawFluid));
            if (fluid != Fluids.EMPTY) {
                cannedFluid = FluidVariant.of(fluid);
                if (universal) {
                    outputId = "ic2port:universal_fluid_cell";
                    produced = new ItemStack(ModItems1201.byId("universal_fluid_cell"), result.count());
                    FluidCellItem1201.setFluid(produced, cannedFluid);
                } else if (blankFluidCell) {
                    outputId = "ic2port:fluid_cell";
                    produced = new ItemStack(ModItems1201.byId("fluid_cell"), result.count());
                    FluidCellItem1201.setFluid(produced, cannedFluid);
                } else {
                    produced = FluidCellItem1201.filledCell(cannedFluid);
                    if (!produced.isEmpty()) {
                        produced.setCount(result.count());
                        outputId = BuiltInRegistries.ITEM.getKey(produced.getItem()).toString();
                    }
                }
                cannerFluidId = "";
            }
        }
        if (produced.isEmpty()) {
            Identifier identifier = Identifier.tryParse(outputId);
            Item item = identifier == null ? null : BuiltInRegistries.ITEM.getValue(identifier);
            if (item == null || item == Items.AIR) {
                if (cannedFluid != null) {
                    try (var tx = Transaction.openOuter()) {
                        if (fluidTank.insert(cannedFluid, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                            tx.commit();
                        }
                    }
                }
                restoreInput(consumedInputId, consumedInputCount);
                return;
            }
            produced = new ItemStack(item, result.count());
        }
        if (output.isEmpty()) {
            output = produced;
        } else if (ItemStack.isSameItemSameComponents(output, produced)
                && output.getCount() + result.count() <= output.getMaxStackSize()) {
            output.grow(result.count());
        } else {
            if (cannedFluid != null) { /* BUG-34 */
                boolean restoredFluid = false;
                try (var tx = Transaction.openOuter()) {
                    if (fluidTank.insert(cannedFluid, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        restoredFluid = true;
                    }
                }
                if (!restoredFluid) {
                    net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), produced);
                    return;
                }
            }
            restoreInput(consumedInputId, consumedInputCount);
        }
    }

    private static boolean isCanner(String id) {
        return id.equals("canner") || id.equals("fluid_bottler");
    }

    private void restoreInput(String inputId, int count) {
        if (count <= 0) return;
        Item inputItem = inputId == null ? null : BuiltInRegistries.ITEM.getValue(Identifier.tryParse(inputId));
        if (inputItem == null || inputItem == Items.AIR) return;
        if (input.isEmpty()) {
            input = new ItemStack(inputItem, count);
        } else if (ItemStack.isSameItemSameComponents(input, new ItemStack(inputItem)) && input.getCount() + count <= input.getMaxStackSize()) {
            input.grow(count);
        } else {
            // The input slot cannot hold the refund; drop it instead of losing it.
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), new ItemStack(inputItem, count));
        }
    }

    public ItemStack collectOutput(int amount) {
        if (amount <= 0 || output.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = output.split(amount);
        if (output.isEmpty()) output = ItemStack.EMPTY;
        setChanged();
        return result;
    }

    private boolean canAcceptRecipeOutput(String inputId) {
        Identifier id = Identifier.tryParse(inputId);
        if (id == null) return false;
        MachineRecipe recipe = machine.findRecipe(inputId);
        if (recipe == null) return false;
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.tryParse(recipe.output()));
        return item != null && item != Items.AIR
                && (output.isEmpty() || (ItemStack.isSameItemSameComponents(output, new ItemStack(item))
                && output.getCount() + recipe.outputCount() <= output.getMaxStackSize()));
    }

    private boolean outputCanAcceptCell(FluidVariant fluid, boolean universal, boolean blankFluidCell) {
        ItemStack probe;
        if (universal) {
            probe = new ItemStack(ModItems1201.byId("universal_fluid_cell"), 1);
            FluidCellItem1201.setFluid(probe, fluid);
        } else if (blankFluidCell) {
            probe = new ItemStack(ModItems1201.byId("fluid_cell"), 1);
            FluidCellItem1201.setFluid(probe, fluid);
        } else {
            probe = FluidCellItem1201.filledCell(fluid);
            if (probe.isEmpty()) return false;
        }
        return output.isEmpty() || (ItemStack.isSameItemSameComponents(output, probe) && output.getCount() < output.getMaxStackSize());
    }

    /** Moves up to the input slot's free space out of {@code stack}; returns the moved count. */
    public int insertInput(ItemStack stack) {
        if (stack.isEmpty() || !canPlaceItem(INPUT_SLOT, stack)
                || (!input.isEmpty() && !ItemStack.isSameItemSameComponents(input, stack))) return 0;
        int limit = Math.min(getMaxStackSize(), stack.getMaxStackSize());
        int space = limit - (input.isEmpty() ? 0 : input.getCount());
        if (space <= 0) return 0;
        int moved = Math.min(space, stack.getCount());
        if (input.isEmpty()) input = stack.copyWithCount(moved);
        else input.grow(moved);
        stack.shrink(moved);
        setChanged();
        return moved;
    }

    public boolean hasFluidTanks() {
        return switch (machineId) {
            case "canner", "fluid_bottler", "fermenter", "liquid_heat_exchanger",
                    "coke_kiln", "electrolyzer", "condenser", "solar_distiller",
                    "blast_furnace", "uu_assembly_bench" -> true;
            default -> false;
        };
    }

    public boolean interactBucket(Player player, InteractionHand hand) {
        if (!hasFluidTanks()) return false;
        ItemStack held = player.getItemInHand(hand);
        boolean isUniversal = FluidCellItem1201.isUniversalCell(held);
        boolean canExtractUniversal = isUniversal && FluidCellItem1201.amountMb(held) < 1000;
        if (held.is(Items.BUCKET)
                || (held.getItem() instanceof FluidCellItem1201 && FluidCellItem1201.isFillableEmptyCell(held))
                || canExtractUniversal) {
            FluidVariant cellFluid = isUniversal ? FluidCellItem1201.fluid(held) : FluidVariant.blank();
            if (!fluidOutputTank.isResourceBlank()
                    && (canExtractUniversal
                            ? (fluidOutputTank.getAmount() > 0L
                                    && (cellFluid.isBlank() || cellFluid.equals(fluidOutputTank.getResource())))
                            : fluidOutputTank.getAmount() >= FluidConstants.BUCKET)
                    && FluidStorageUtil.interactWithFluidStorage(
                            FilteringStorage.extractOnlyOf(fluidOutputTank), player, hand)) {
                return true;
            }
            if (!fluidByproductTank.isResourceBlank()
                    && (canExtractUniversal
                            ? (fluidByproductTank.getAmount() > 0L
                                    && (cellFluid.isBlank() || cellFluid.equals(fluidByproductTank.getResource())))
                            : fluidByproductTank.getAmount() >= FluidConstants.BUCKET)
                    && FluidStorageUtil.interactWithFluidStorage(
                            FilteringStorage.extractOnlyOf(fluidByproductTank), player, hand)) {
                return true;
            }
        }
        return FluidStorageUtil.interactWithFluidStorage(
                filteredInputTank(), player, hand);
    }

    private boolean acceptsInputFluid(FluidVariant variant) {
        if (!hasFluidTanks() || variant == null || variant.isBlank()) return false;
        return switch (machineId) {
            case "electrolyzer" -> TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_DISTILLED_WATER)
                    || TagRecipeResolver1201.isWater(variant);
            case "condenser" -> TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_STEAM)
                    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_SUPERHEATED_STEAM);
            case "solar_distiller" -> TagRecipeResolver1201.isWater(variant);
            case "fermenter" -> TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOMASS);
            case "liquid_heat_exchanger" -> TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_HOT_COOLANT)
                    || TagRecipeResolver1201.isLava(variant);
            case "uu_assembly_bench" -> TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_UU_MATTER);
            case "blast_furnace" -> TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_AIR);
            case "coke_kiln" -> false;
            default -> true;
        };
    }

    private Storage<FluidVariant> filteredInputTank() {
        return new FilteringStorage<>(fluidTank) {
            @Override protected boolean canInsert(FluidVariant resource) {
                return acceptsInputFluid(resource);
            }
            @Override protected boolean canExtract(FluidVariant resource) {
                return false;
            }
        };
    }

    public ItemStack takeOutput() {
        ItemStack result = output.copy();
        output = ItemStack.EMPTY;
        setChanged();
        return result;
    }

    public ProcessingMachineNode machine() { return machine; }
    public SingleFluidStorage fluidTank() { return fluidTank; }
    public SingleFluidStorage fluidOutputTank() { return fluidOutputTank; }
    public SingleFluidStorage fluidByproductTank() { return fluidByproductTank; }
    public Storage<FluidVariant>
            fluidStorage(Direction side) {
        if (!hasFluidTanks()) return null;
        if (side == null) {
            if ("electrolyzer".equals(machineId)) {
                return new CombinedStorage<>(List.of(
                        filteredInputTank(),
                        FilteringStorage.extractOnlyOf(fluidOutputTank),
                        FilteringStorage.extractOnlyOf(fluidByproductTank)));
            }
            return new CombinedStorage<>(List.of(
                    filteredInputTank(),
                    FilteringStorage.extractOnlyOf(fluidOutputTank)));
        }
        if (side == Direction.UP) {
            return filteredInputTank();
        }
        if (side == Direction.DOWN) {
            return FilteringStorage.extractOnlyOf(fluidOutputTank);
        }
        if ("electrolyzer".equals(machineId)) {
            return new CombinedStorage<>(List.of(
                    FilteringStorage.extractOnlyOf(fluidByproductTank),
                    FilteringStorage.extractOnlyOf(fluidOutputTank),
                    filteredInputTank()));
        }
        return new CombinedStorage<>(List.of(
                filteredInputTank(),
                FilteringStorage.extractOnlyOf(fluidOutputTank)));
    }
    public ContainerData properties() { return properties; }

    public static boolean isNonEuMachineId(String machineId) {
        return switch (machineId) {
            case "blast_furnace", "fermenter", "coke_kiln", "crucible",
                    "burning_box", "liquid_heat_exchanger", "solar_distiller" -> true;
            default -> false;
        };
    }

    public boolean isNonEuMachine() {
        return isNonEuMachineId(machineId);
    }

    @Override public EnergyNode energyNode() { return machine; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canAcceptFrom(Direction side) { return !isNonEuMachine(); }
    @Override public boolean canEmitTo(Direction side) { return false; }

    public void dropInventory() {
        if (level == null || level.isClientSide()) return;
        if (machine.active()) {
            String activeId = machine.activeInput();
            int count = machine.activeInputCount();
            boolean isUniversal = isCanner(machineId) && cannerFluidId.startsWith("universal|");
            boolean isFluidCell = isCanner(machineId) && cannerFluidId.startsWith("fluidcell|");
            if (isUniversal) {
                activeId = "ic2port:universal_fluid_cell";
            } else if (isFluidCell) {
                activeId = "ic2port:fluid_cell";
            }
            Identifier id = activeId == null ? null : Identifier.tryParse(activeId);
            Item item = id == null ? null : BuiltInRegistries.ITEM.getValue(id);
            if (item != null && item != Items.AIR && count > 0) {
                ItemStack dropped = new ItemStack(item, count);
                if (isCanner(machineId) && !cannerFluidId.isEmpty() && "ic2port:empty_cell".equals(machine.activeInput())) {
                    String rawFluid = isUniversal ? cannerFluidId.substring("universal|".length())
                            : (isFluidCell ? cannerFluidId.substring("fluidcell|".length()) : cannerFluidId);
                    FluidVariant pending = fluid(rawFluid);
                    if (!pending.isBlank()) {
                        if (isUniversal) {
                            dropped = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
                            FluidCellItem1201.setFluid(dropped, pending);
                        } else if (isFluidCell) {
                            dropped = new ItemStack(ModItems1201.byId("fluid_cell"));
                            FluidCellItem1201.setFluid(dropped, pending);
                        } else {
                            dropped = FluidCellItem1201.filledCell(pending);
                        }
                        cannerFluidId = "";
                    }
                }
                scatter(dropped);
            }
            machine.restoreProgress(null, 0);
        }
        if (auxActiveInput != null) {
            MachineRecipe auxRec = machine.findRecipe(auxActiveInput);
            Identifier id = Identifier.tryParse(auxActiveInput);
            Item item = id == null ? null : BuiltInRegistries.ITEM.getValue(id);
            if (auxRec != null && item != null && item != Items.AIR) {
                scatter(new ItemStack(item, auxRec.inputCount()));
            }
            auxActiveInput = null;
            auxProgress = 0;
        }
        scatter(dynamicSmeltInput);
        scatter(dynamicAuxSmeltInput);
        dynamicSmeltInput = ItemStack.EMPTY;
        dynamicSmeltProgress = 0;
        dynamicAuxSmeltInput = ItemStack.EMPTY;
        scatter(input);
        scatter(output);
        scatter(auxInput);
        scatter(auxOutput);
        scatter(toolSlot);
        scatter(dischargeSlot);
        for (ItemStack upgrade : upgrades) scatter(upgrade);
        input = ItemStack.EMPTY;
        output = ItemStack.EMPTY;
        auxInput = ItemStack.EMPTY;
        auxOutput = ItemStack.EMPTY;
        toolSlot = ItemStack.EMPTY;
        dischargeSlot = ItemStack.EMPTY;
        for (int i = 0; i < UPGRADE_SLOTS; i++) upgrades[i] = ItemStack.EMPTY;
    }

    private void scatter(ItemStack stack) {
        if (!stack.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
        }
    }

    @Override public int[] getSlotsForFace(Direction side) {
        if (side == null) return NO_SLOTS;
        if (SidedAccessPolicy1201.isBottom(side.ordinal())) {
            return "blast_furnace".equals(machineId) ? BLAST_OUTPUT_SLOTS : OUTPUT_SLOTS;
        }
        return INPUT_OUTPUT_SLOTS;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (side == null) return false;
        if (slot == AUX_INPUT_SLOT || slot == TOOL_SLOT) {
            return !SidedAccessPolicy1201.isBottom(side.ordinal()) && canPlaceItem(slot, stack);
        }
        return SidedAccessPolicy1201.canInsert(side.ordinal(), slot) && canPlaceItem(INPUT_SLOT, stack);
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (side == null) return false;
        if (slot == AUX_OUTPUT_SLOT || (slot == TOOL_SLOT && "blast_furnace".equals(machineId))) {
            return SidedAccessPolicy1201.isBottom(side.ordinal())
                    || SidedAccessPolicy1201.canExtract(side.ordinal(), OUTPUT_SLOT);
        }
        return SidedAccessPolicy1201.canExtract(side.ordinal(), slot);
    }

    @Override public int getContainerSize() { return SIZE; }
    @Override public boolean isEmpty() {
        if (!input.isEmpty() || !output.isEmpty() || !auxInput.isEmpty()
                || !auxOutput.isEmpty() || !toolSlot.isEmpty() || !dischargeSlot.isEmpty()) return false;
        for (ItemStack upgrade : upgrades) if (!upgrade.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getItem(int slot) {
        if (slot == INPUT_SLOT) return input;
        if (slot == OUTPUT_SLOT) return output;
        if (slot == AUX_INPUT_SLOT) return auxInput;
        if (slot == AUX_OUTPUT_SLOT) return auxOutput;
        if (slot == TOOL_SLOT) return toolSlot;
        if (slot == DISCHARGE_SLOT) return dischargeSlot;
        int index = slot - UPGRADE_SLOT_START;
        return index >= 0 && index < UPGRADE_SLOTS ? upgrades[index] : ItemStack.EMPTY;
    }
    @Override public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0) return ItemStack.EMPTY;
        ItemStack current = getItem(slot);
        if (current.isEmpty()) return ItemStack.EMPTY;
        ItemStack removed = current.split(amount);
        if (current.isEmpty()) setItem(slot, ItemStack.EMPTY);
        else setChanged();
        return removed;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack removed = getItem(slot).copy();
        setItem(slot, ItemStack.EMPTY);
        return removed;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        if (slot == INPUT_SLOT) {
            boolean itemChanged = input.isEmpty() != stack.isEmpty() || !ItemStack.isSameItemSameComponents(input, stack);
            if ("recycler".equals(machineId) && itemChanged) {
                recyclerProgress = 0;
            }
            if (itemChanged && ("coke_kiln".equals(machineId) || "crucible".equals(machineId)
                    || "blast_furnace".equals(machineId)
                    || ("canner".equals(machineId) && machineMode != 3)
                    || "solid_canner".equals(machineId) || "fluid_bottler".equals(machineId))) {
                fluidProgress = 0;
            }
            input = stack;
        }
        else if (slot == OUTPUT_SLOT) output = stack;
        else if (slot == AUX_INPUT_SLOT) {
            boolean auxChanged = auxInput.isEmpty() != stack.isEmpty() || !ItemStack.isSameItemSameComponents(auxInput, stack);
            if (auxChanged && ("canner".equals(machineId) || "solid_canner".equals(machineId)
                    || "uu_assembly_bench".equals(machineId))) {
                fluidProgress = 0;
            }
            auxInput = stack;
        }
        else if (slot == AUX_OUTPUT_SLOT) auxOutput = stack;
        else if (slot == TOOL_SLOT) toolSlot = stack;
        else if (slot == DISCHARGE_SLOT) dischargeSlot = stack;
        else upgrades[slot - UPGRADE_SLOT_START] = stack;
        setChanged();
    }
    @Override public boolean stillValid(Player player) {
        return level != null && player.level() == level && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (slot == INPUT_SLOT) {
            if ("recycler".equals(machineId)) {
                return !Ic2Config1201.get().isRecyclerBlacklisted(id);
            }
            if ("coke_kiln".equals(machineId)) {
                return stack.is(Items.COAL)
                        || stack.is(ItemTags.LOGS);
            }
            if ("burning_box".equals(machineId)) {
                return fuelBurnTicks(stack.getItem()) > 0;
            }
            if ("crucible".equals(machineId)) {
                RecipeBook furnace = ModernVanillaCompat26.book("electric_furnace");
                return (furnace != null && TagRecipeResolver1201.resolveMachineInputId(stack, furnace) != null)
                        || !findVanillaSmeltOutput(stack).isEmpty();
            }
            if ("solid_canner".equals(machineId)) {
                return stack.is(ModItems1201.byId("tin_can"))
                        || stack.is(ModItems1201.byId("fuel_can_empty"))
                        || stack.is(ModItems1201.byId("fuel_rod"))
                        || stack.is(ModItems1201.byId("empty_fuel_rod"))
                        || TagRecipeResolver1201.resolveMachineInputId(stack, machine.recipes()) != null;
            }
            if ("uu_assembly_bench".equals(machineId)) {
                return stack.getItem() instanceof FluidCellItem1201
                        && TagRecipeResolver1201.isFluid(
                                FluidCellItem1201.fluid(stack),
                                TagRecipeResolver1201.FLUID_UU_MATTER);
            }
            if ("fluid_bottler".equals(machineId)) {
                return stack.is(ModItems1201.byId("empty_cell"))
                        || stack.is(ModItems1201.byId("cf_pack"))
                        || stack.is(ModItems1201.byId("foam_sprayer"))
                        || stack.is(ModItems1201.byId("jetpack"))
                        || (ElectricArmorItem1201.isJetpackAttached(stack)
                        && !ElectricArmorItem1201.isAttachedElectricJetpack(stack))
                        || stack.is(ModItems1201.byId("biofuel_cell"))
                        || stack.is(Items.BUCKET)
                        || stack.is(Items.MILK_BUCKET)
                        || stack.getItem() instanceof BucketItem
                        || stack.getItem() instanceof FluidCellItem1201;
            }
            if (isCanner(machineId)) {
                return stack.is(ModItems1201.byId("empty_cell"))
                        || stack.is(ModItems1201.byId("tin_can"))
                        || stack.is(ModItems1201.byId("fuel_can_empty"))
                        || stack.is(ModItems1201.byId("fuel_rod"))
                        || stack.is(ModItems1201.byId("empty_fuel_rod"))
                        || stack.is(ModItems1201.byId("cf_pack"))
                        || stack.is(ModItems1201.byId("foam_sprayer"))
                        || stack.is(ModItems1201.byId("jetpack"))
                        || (ElectricArmorItem1201.isJetpackAttached(stack)
                        && !ElectricArmorItem1201.isAttachedElectricJetpack(stack))
                        || stack.is(ModItems1201.byId("biofuel_cell"))
                        || stack.is(Items.BUCKET)
                        || stack.is(Items.MILK_BUCKET)
                        || stack.getItem() instanceof BucketItem
                        || stack.getItem() instanceof FluidCellItem1201
                        || TagRecipeResolver1201.resolveMachineInputId(stack, machine.recipes()) != null;
            }
            if ("electric_furnace".equals(machineId) || "induction_furnace".equals(machineId)) {
                return TagRecipeResolver1201.resolveMachineInputId(stack, machine.recipes()) != null
                        || !findVanillaSmeltOutput(stack).isEmpty();
            }
            return TagRecipeResolver1201.resolveMachineInputId(stack, machine.recipes()) != null;
        }
        if (slot == AUX_INPUT_SLOT) {
            if ("induction_furnace".equals(machineId)) {
                return TagRecipeResolver1201.resolveMachineInputId(stack, machine.recipes()) != null
                        || !findVanillaSmeltOutput(stack).isEmpty();
            }
            if ("uu_assembly_bench".equals(machineId)) {
                return stack.is(ModItems1201.MEMORY_CRYSTAL) || stack.is(ModItems1201.PATTERN_STORAGE);
            }
            if ("blast_furnace".equals(machineId)) {
                return stack.is(ModItems1201.byId("air_cell")) || stack.is(ModItems1201.byId("compressed_air_cell"));
            }
            if ("canner".equals(machineId) || "solid_canner".equals(machineId)) {
                String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                return (stack.has(net.minecraft.core.component.DataComponents.FOOD) && !stack.is(ModItems1201.byId("filled_tin_can")))
                        || stack.is(Items.COAL)
                        || stack.is(Items.CHARCOAL)
                        || stack.is(ModItems1201.byId("biofuel_cell"))
                        || "coal_fuel".equals(path)
                        || "coal_fuel_cell".equals(path)
                        || "coalfuel_cell".equals(path)
                        || "enriched_uranium_nuclear_fuel".equals(path)
                        || "uranium_fuel_ingot".equals(path)
                        || "mox_nuclear_fuel".equals(path)
                        || "mox_fuel".equals(path)
                        || "mox_fuel_ingot".equals(path)
                        || ("canner".equals(machineId) && isFluidEnrichAdditive(stack));
            }
            return false;
        }
        if (slot == TOOL_SLOT) {
            if ("block_cutter".equals(machineId)) return cuttingBladeHardness(stack) > 0;
            if ("liquid_heat_exchanger".equals(machineId)) return stack.is(ModItems1201.byId("heat_conductor"));
            if ("condenser".equals(machineId)) return stack.is(ModItems1201.byId("heat_vent"));
            return false;
        }
        if (slot == DISCHARGE_SLOT) {
            return ChargeableItem1201.isDischargeable(stack) && canDischargeTier(stack);
        }
        if (slot >= UPGRADE_SLOT_START && slot < UPGRADE_SLOT_END) {
            return !isNonEuMachine() && UpgradeCatalog.find(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()) != null;
        }
        return false;
    }
    private boolean canDischargeTier(ItemStack stack) {
        if (ChargeableItem1201.capacityOf(stack) <= 0L) return true;
        return ChargeableItem1201.tierOf(stack).level() <= machine.effectiveTier().level();
    }

    @Override public void clearContent() {
        input = ItemStack.EMPTY;
        output = ItemStack.EMPTY;
        auxInput = ItemStack.EMPTY;
        auxOutput = ItemStack.EMPTY;
        toolSlot = ItemStack.EMPTY;
        dischargeSlot = ItemStack.EMPTY;
        for (int i = 0; i < UPGRADE_SLOTS; i++) upgrades[i] = ItemStack.EMPTY;
        setChanged();
    }
    @Override public int getMaxStackSize() { return 64; }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putString("machine", machineId);
        nbt.putLong("energy", machine.storedEnergy());
        CompoundTag fluidNbt = new CompoundTag();
        com.ic2port.fabric.v26.util.View121.writeTank(fluidTank, fluidNbt, registryLookup);
        nbt.put("fluidTank", fluidNbt);
        CompoundTag outputNbt = new CompoundTag();
        com.ic2port.fabric.v26.util.View121.writeTank(fluidOutputTank, outputNbt, registryLookup);
        nbt.put("fluidOutputTank", outputNbt);
        CompoundTag byproductNbt = new CompoundTag();
        com.ic2port.fabric.v26.util.View121.writeTank(fluidByproductTank, byproductNbt, registryLookup);
        nbt.put("fluidByproductTank", byproductNbt);
        nbt.putInt("fluidProgress", fluidProgress);
        nbt.putInt("machineMode", machineMode);
        nbt.putInt("heat", heat);
        nbt.putInt("auxProgress", auxProgress);
        if (auxActiveInput != null) nbt.putString("auxActiveInput", auxActiveInput);
        nbt.putInt("recyclerProgress", recyclerProgress);
        nbt.putInt("fermenterCycle", fermenterCycle);
        nbt.putInt("burningTicks", burningTicks);
        nbt.putInt("burningDuration", burningDuration);
        nbt.putString("cannerFluid", cannerFluidId);
        if (machine.active()) {
            nbt.putString("activeInput", machine.activeInput());
            nbt.putInt("progress", machine.progress());
        }
        if (!dynamicSmeltInput.isEmpty()) {
            nbt.put("dynamicSmeltInput", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(dynamicSmeltInput, registryLookup));
            nbt.putInt("dynamicSmeltProgress", dynamicSmeltProgress);
        }
        if (!dynamicAuxSmeltInput.isEmpty()) {
            nbt.put("dynamicAuxSmeltInput", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(dynamicAuxSmeltInput, registryLookup));
        }
        if (!input.isEmpty()) nbt.put("input", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(input, registryLookup));
        if (!output.isEmpty()) nbt.put("output", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(output, registryLookup));
        if (!auxInput.isEmpty()) nbt.put("auxInput", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(auxInput, registryLookup));
        if (!auxOutput.isEmpty()) nbt.put("auxOutput", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(auxOutput, registryLookup));
        if (!toolSlot.isEmpty()) nbt.put("toolSlot", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(toolSlot, registryLookup));
        if (!dischargeSlot.isEmpty()) nbt.put("discharge", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(dischargeSlot, registryLookup));
        ListTag upgradeList = new ListTag();
        for (ItemStack upgrade : upgrades) {
            upgradeList.add(upgrade.isEmpty() ? new CompoundTag() : com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(upgrade, registryLookup));
        }
        nbt.put("upgrades", upgradeList);
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {input = nbt.contains("input") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "input")) : ItemStack.EMPTY;
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {input = nbt.contains("input") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "input")) : ItemStack.EMPTY;*///? }
        output = nbt.contains("output") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "output")) : ItemStack.EMPTY;
        auxInput = nbt.contains("auxInput") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "auxInput")) : ItemStack.EMPTY;
        auxOutput = nbt.contains("auxOutput") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "auxOutput")) : ItemStack.EMPTY;
        toolSlot = nbt.contains("toolSlot") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "toolSlot")) : ItemStack.EMPTY;
        dischargeSlot = nbt.contains("discharge") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "discharge")) : ItemStack.EMPTY;
        int maxMode = "metal_former".equals(machineId) ? 2
                : ("fluid_bottler".equals(machineId) ? 1
                : ("canner".equals(machineId) ? 3 : 0));
        machineMode = "solid_canner".equals(machineId) ? 2
                : Math.max(0, Math.min(maxMode, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "machineMode")));
        if ("metal_former".equals(machineId)) applyMetalFormerMode();
        heat = Math.max(0, Math.min(100_000, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "heat")));
        auxActiveInput = nbt.contains("auxActiveInput") ? com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "auxActiveInput") : null;
        fermenterCycle = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "fermenterCycle"));
        burningTicks = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "burningTicks"));
        burningDuration = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "burningDuration"));
        ListTag upgradeList = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "upgrades", 10);
        for (int i = 0; i < UPGRADE_SLOTS; i++) {
            upgrades[i] = i < upgradeList.size() && !com.ic2port.fabric.v26.util.Nbt121.listCompound(upgradeList, i).isEmpty()
                    ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.listCompound(upgradeList, i)) : ItemStack.EMPTY;
        }
        // Upgrades must be installed before energy and progress are restored: an energy
        // storage upgrade grows the buffer, and restoring progress before applyUpgrades()
        // would re-compress it by 0.7^N on every chunk reload.
        applyUpgrades();
        auxProgress = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "auxProgress"));
        recyclerProgress = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "recyclerProgress"));
        String activeInput = nbt.contains("activeInput") ? com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "activeInput") : null;
        try {
            machine.restoreProgress(activeInput, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "progress"));
        } catch (IllegalArgumentException ignored) {
            machine.restoreProgress(null, 0);
        }
        machine.restoreEnergy(com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "energy"));
        if (nbt.contains("fluidTank")) {
            com.ic2port.fabric.v26.util.View121.readTank(fluidTank, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "fluidTank"), registryLookup);
            fluidTank.amount = Math.max(0L, Math.min(fluidTank.getCapacity(), fluidTank.amount));
            if (fluidTank.amount == 0L || fluidTank.variant.isBlank()) {
                fluidTank.amount = 0L;
                fluidTank.variant = FluidVariant.blank();
            }
        }
        if (nbt.contains("fluidOutputTank")) {
            com.ic2port.fabric.v26.util.View121.readTank(fluidOutputTank, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "fluidOutputTank"), registryLookup);
            fluidOutputTank.amount = Math.max(0L, Math.min(fluidOutputTank.getCapacity(), fluidOutputTank.amount));
            if (fluidOutputTank.amount == 0L || fluidOutputTank.variant.isBlank()) {
                fluidOutputTank.amount = 0L;
                fluidOutputTank.variant = FluidVariant.blank();
            }
        }
        if (nbt.contains("fluidByproductTank")) {
            com.ic2port.fabric.v26.util.View121.readTank(fluidByproductTank, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "fluidByproductTank"), registryLookup);
            fluidByproductTank.amount = Math.max(0L, Math.min(fluidByproductTank.getCapacity(), fluidByproductTank.amount));
            if (fluidByproductTank.amount == 0L || fluidByproductTank.variant.isBlank()) {
                fluidByproductTank.amount = 0L;
                fluidByproductTank.variant = FluidVariant.blank();
            }
        }
        fluidProgress = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "fluidProgress"));
        cannerFluidId = com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "cannerFluid");
        if (nbt.contains("dynamicSmeltInput")) {
            dynamicSmeltInput = com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "dynamicSmeltInput"));
            dynamicSmeltProgress = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "dynamicSmeltProgress"));
        } else {
            dynamicSmeltInput = ItemStack.EMPTY;
            dynamicSmeltProgress = 0;
        }
        dynamicAuxSmeltInput = nbt.contains("dynamicAuxSmeltInput")
                ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "dynamicAuxSmeltInput")) : ItemStack.EMPTY;
    }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            dropInventory();
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
