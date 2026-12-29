package com.ic2port.fabric.v116.machine;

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
import com.ic2port.fabric.v116.ModBlocks1201;
import com.ic2port.fabric.v116.ModItems1201;
import com.ic2port.fabric.v116.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v116.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v116.inventory.SidedAccessPolicy1201;
import com.ic2port.fabric.v116.recipe.TagRecipeResolver1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import com.ic2port.fabric.v116.util.Reg119;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import com.ic2port.core.machine.RecipeBooks;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v116.config.Ic2Config1201;
import com.ic2port.fabric.v116.energy.HeatSourceProvider1201;
import com.ic2port.fabric.v116.item.CFSprayerItem1201;
import com.ic2port.fabric.v116.item.ChargeableItem1201;
import com.ic2port.fabric.v116.item.ElectricArmorItem1201;
import com.ic2port.fabric.v116.item.FluidCellItem1201;
import com.ic2port.fabric.v116.item.UpgradeItem1201;
import com.ic2port.fabric.v116.network.Ic2Packets1201;
import com.ic2port.fabric.v116.screen.EnergyProperties1201;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import com.ic2port.fabric.v116.fluid.compat.FluidConstants;
import com.ic2port.fabric.v116.fluid.compat.FluidStorage;
/* fsu */
import com.ic2port.fabric.v116.fluid.compat.FluidVariant;
import com.ic2port.fabric.v116.fluid.compat.SingleFluidStorage;
import com.ic2port.fabric.v116.fluid.compat.Storage;
import com.ic2port.fabric.v116.fluid.compat.StorageUtil;
import com.ic2port.fabric.v116.fluid.compat.CombinedStorage;
import com.ic2port.fabric.v116.fluid.compat.FilteringStorage;
import com.ic2port.fabric.v116.fluid.compat.Transaction;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.recipe.RecipeType;
import net.minecraft.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import java.util.List;

/**
 * One block entity implementation for every processing machine. The machine id
 * comes from the block, so adding a machine is a catalog change rather than a
 * new class.
 *
 * <p>Slots: 0 input, 1 output, 2..5 upgrades.</p>
 */
public final class ProcessingMachineBlockEntity1201 extends BlockEntity implements SidedInventory, EnergyNodeProvider1201,
        Ic2Packets1201.MachineActionHandler,
        HeatSourceProvider1201, net.minecraft.util.Tickable{
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }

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

    private String machineId;
    private MachineSpec spec;
    private ProcessingMachineNode machine;
    private final SingleFluidStorage fluidTank =
            SingleFluidStorage.withFixedCapacity(
                    FluidConstants.BUCKET * 4, this::markDirty);
    private final SingleFluidStorage fluidOutputTank =
            SingleFluidStorage.withFixedCapacity(
                    FluidConstants.BUCKET * 4, this::markDirty);
    private final SingleFluidStorage fluidByproductTank =
            SingleFluidStorage.withFixedCapacity(
                    FluidConstants.BUCKET * 4, this::markDirty);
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
    private final PropertyDelegate properties = new PropertyDelegate() {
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
                    : Reg119.FLUID.getRawId(fluidTank.getResource().getFluid());
            if (index == 14) return fluidOutputTank.isResourceBlank() ? 0
                    : Reg119.FLUID.getRawId(fluidOutputTank.getResource().getFluid());
            if (index == 15) return (int) (fluidByproductTank.getAmount() * 1000L
                    / FluidConstants.BUCKET);
            if (index == 16) return fluidByproductTank.isResourceBlank() ? 0
                    : Reg119.FLUID.getRawId(fluidByproductTank.getResource().getFluid());
            if (index == 17) return EnergyProperties1201.high16(currentProgress());
            if (index == 18) return EnergyProperties1201.high16(currentDuration());
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int size() { return 19; }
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
        switch (machineId) {
    case "induction_furnace":
return 10_000;
    case "fermenter":
    case "coke_kiln":
    case "crucible":
return 4_000;
    case "burning_box":
return 2_000;
    case "liquid_heat_exchanger":
return Math.max(200, heatConductorCount() * 200);
    default:
return 5_000;
}
    }

    private void initFromState(BlockState state) {
        if (state == null) return;
        String nextId = ModBlocks1201.machineId(state);
        if (nextId == null || nextId.equals(this.machineId)) return;
        MachineSpec nextSpec = MachineCatalog.find(nextId);
        if (nextSpec == null) throw new IllegalStateException("unknown machine block: " + nextId);
        this.machineId = nextId;
        this.spec = nextSpec;
        this.machine = new ProcessingMachineNode(nextSpec.tier(), nextSpec.energyCapacity(), nextSpec.recipes());
        if ("solid_canner".equals(nextId)) this.machineMode = 2;
    }

    public ProcessingMachineBlockEntity1201() { this(ModBlocks1201.blockById("macerator").getDefaultState()); }
    public ProcessingMachineBlockEntity1201(BlockState state) {
        super(ModBlocks1201.PROCESSING_ENTITY);
        initFromState(state);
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
                RecipeBook furnace = RecipeBooks.book("electric_furnace");
                String resolved = TagRecipeResolver1201.resolveMachineInputId(input, furnace);
                MachineRecipe r = furnace != null && resolved != null ? furnace.find(resolved) : null;
                return r != null ? r.duration() : 200;
            }
            if (isCanner(machineId) || "solid_canner".equals(machineId)) {
                boolean cf = machineMode == 0 && !input.isEmpty()
                        && (com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("cf_pack")) || com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("foam_sprayer"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("jetpack"))
                        || (ElectricArmorItem1201.isJetpackAttached(input)
                        && !ElectricArmorItem1201.isAttachedElectricJetpack(input)));
                return ProcessingMachineNode.effectiveDuration(cf ? 20 : 50, oc);
            }
            return 100;
        }
        return machine.activeDuration();
    }

    @Override public void handleMachineAction(ServerPlayerEntity player, int actionId, int arg) {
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
            markDirty();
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
            markDirty();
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
            Fluid fluid = Reg119.FLUID.get(Identifier.tryParse(rawFluid));
            boolean inserted = false;
            if (fluid != Fluids.EMPTY) {
                try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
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
                        customRefund = com.ic2port.fabric.v116.util.Misc119.copyWithCount(filled, Math.max(1, count));
                    }
                }
            }
            cannerFluidId = "";
        }
        if (!customRefund.isEmpty()) {
            if (input.isEmpty()) {
                input = customRefund;
            } else if (com.ic2port.fabric.v116.util.Misc116.canCombine(input, customRefund)
                    && input.getCount() + customRefund.getCount() <= input.getMaxCount()) {
                input.increment(customRefund.getCount());
            } else {
                ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), customRefund);
            }
        } else {
            restoreInput(activeId, count);
        }
        machine.restoreProgress(null, 0);
    }

    private void applyMetalFormerMode() {
        if (!"metal_former".equals(machineId)) return;
        String bookId = ((java.util.function.Supplier<String>) (() -> { switch (machineMode) {
            case 1:
                return "metal_former_extruding";
            case 2:
                return "metal_former_cutting";
            default:
                return "metal_former_rolling";
        } })).get();
        RecipeBook book = RecipeBooks.book(bookId);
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
            if (limit > 0) markDirty();
            return limit;
        }
        if ("burning_box".equals(machineId)) {
            int limit = Math.min(maxHu, Math.min(heat, 20));
            heat -= limit;
            if (limit > 0) markDirty();
            return limit;
        }
        return 0;
    }

    private int heatVentCount() {
        if ("condenser".equals(machineId) && !toolSlot.isEmpty() && com.ic2port.fabric.v116.util.Misc116.isOf(toolSlot, ModItems1201.byId("heat_vent"))) {
            return Math.min(4, toolSlot.getCount());
        }
        return 0;
    }

    private int heatConductorCount() {
        if (!toolSlot.isEmpty() && com.ic2port.fabric.v116.util.Misc116.isOf(toolSlot, ModItems1201.byId("heat_conductor"))) {
            return Math.min(10, toolSlot.getCount());
        }
        return 0;
    }

    public static void tick(World world, BlockPos pos, BlockState state, ProcessingMachineBlockEntity1201 entity) {
        if (world.isClient) return;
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
        if (!rsActive && entity.redstoneInverter() && world.isReceivingRedstonePower(pos)) {
            entity.pushItems();
            entity.pushFluids();
            entity.updateLitState(world, pos, state, false);
            if (dirty) entity.markDirty();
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
        if (active && world.getTime() % 20 == 0) {
            if (world instanceof ServerWorld) { ServerWorld sw = (ServerWorld) (world); 
                sw.spawnParticles(ParticleTypes.SMOKE,
                        pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 2, 0.15, 0.05, 0.15, 0.01);
            }
        }
        entity.updateLitState(world, pos, state, active);
        if (dirty || active || entity.machine.storedEnergy() != prevEnergy
                || entity.heat != prevHeat || entity.currentProgress() != prevProg) {
            entity.markDirty();
        }
    }

    private void updateLitState(World world, BlockPos pos, BlockState state, boolean lit) {
        if (state.contains(ProcessingMachineBlock1201.LIT)
                && state.get(ProcessingMachineBlock1201.LIT) != lit) {
            world.setBlockState(pos, state.with(ProcessingMachineBlock1201.LIT, lit),
                    2);
        }
    }

    private boolean tickStandardRecipeMachine(World world) {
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
                    input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - required);
                    id = candidate;
                }
            } else if ("electric_furnace".equals(machineId)) {
                ItemStack smeltOut = findVanillaSmeltOutput(input);
                if (canAcceptStack(output, smeltOut)
                        && machine.storedEnergy() >= ProcessingMachineNode.scaledCost(3L, machine.overclockLevel())) {
                    dynamicSmeltInput = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, 1);
                    dynamicSmeltProgress = 0;
                    input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - 1);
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
            if ("block_cutter".equals(machineId) && !toolSlot.isEmpty() && toolSlot.isDamageable()) {
                if (toolSlot.damage(1, world.random, null)) {
                    toolSlot = ItemStack.EMPTY;
                }
            }
            insertOutput(result, id, machine.requiredInputCount(id));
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
        switch (id) {
    case "induction_furnace":
    case "recycler":
    case "blast_furnace":
    case "fermenter":
    case "liquid_heat_exchanger":
    case "canner":
    case "fluid_bottler":
    case "solid_canner":
    case "coke_kiln":
    case "burning_box":
    case "crucible":
    case "electrolyzer":
    case "condenser":
    case "solar_distiller":
    case "uu_assembly_bench":
return true;
    default:
return false;
}
    }

    private boolean tickSpecializedMachine(World world, BlockPos pos) {
        switch (machineId) {
    case "induction_furnace":
return tickInductionFurnace();
    case "recycler":
return tickRecycler(world);
    case "blast_furnace":
return tickBlastFurnace(world, pos);
    case "fermenter":
return tickFermenter(world, pos);
    case "liquid_heat_exchanger":
return tickLiquidHeatExchanger();
    case "canner":
    case "fluid_bottler":
    case "solid_canner":
return tickCannerModes();
    case "coke_kiln":
return tickCokeKiln(world, pos);
    case "burning_box":
return tickBurningBox();
    case "crucible":
return tickCrucible(world, pos);
    case "electrolyzer":
    case "condenser":
    case "solar_distiller":
return tickFluidProcessor();
    case "uu_assembly_bench":
return tickUuAssemblyBench();
    default:
return false;
}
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
        String path = Reg119.ITEM.getId(stack.getItem()).getPath();
        switch (path) {
    case "cutting_blade_iron":
    case "block_cutting_blade":
return 3;
    case "cutting_blade_steel":
    case "cutting_blade_refined_iron":
return 6;
    case "cutting_blade_diamond":
    case "diamond_block_cutting_blade":
return 9;
    default:
return 0;
}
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
        boolean rsSignal = redstoneInverter != world.isReceivingRedstonePower(pos);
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
                    input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - req);
                    primaryId = cand;
                }
            } else {
                ItemStack smeltOut = findVanillaSmeltOutput(input);
                if (!smeltOut.isEmpty() && canAcceptStack(output, smeltOut)) {
                    dynamicSmeltInput = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, 1);
                    dynamicSmeltProgress = 0;
                    input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - 1);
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
                auxInput = com.ic2port.fabric.v116.util.Misc119.copyWithCount(auxInput, auxInput.getCount() - r.inputCount());
                auxActiveInput = cand;
                auxProgress = 0;
            } else if (cand == null) {
                ItemStack smeltOut = findVanillaSmeltOutput(auxInput);
                if (!smeltOut.isEmpty() && canAcceptStack(auxOutput, smeltOut)) {
                    dynamicAuxSmeltInput = com.ic2port.fabric.v116.util.Misc119.copyWithCount(auxInput, 1);
                    auxInput = com.ic2port.fabric.v116.util.Misc119.copyWithCount(auxInput, auxInput.getCount() - 1);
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

    private boolean tickRecycler(World world) {
        if (input.isEmpty()) {
            recyclerProgress = 0;
            return false;
        }
        String inputId = Reg119.ITEM.getId(input.getItem()).toString();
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
            input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - 1);
            recyclerProgress = 0;
            int denom = Math.max(1, Ic2Config1201.get().recyclerChanceDenominator());
            if (world.random.nextInt(denom) == 0) {
                output = insertStackInto(output, "ic2port:scrap", 1);
            }
        }
        return true;
    }

    private boolean tickBlastFurnace(World world, BlockPos pos) {
        int wanted = heat < 5000 ? Math.min(50, 5000 - heat) : 1;
        int pulled = HeatSourceProvider1201.pullAdjacentHeat(world, pos, wanted);
        if (pulled > 0) heat = Math.min(5000, heat + pulled);
        else if (heat > 0) heat = Math.max(0, heat - 1);
        com.ic2port.fabric.v116.fluid.compat.FluidVariant airResource = fluidTank.getResource();
        long bucket = FluidConstants.BUCKET;
        boolean hasAirTank = TagRecipeResolver1201.isFluid(airResource, TagRecipeResolver1201.FLUID_AIR)
                && fluidTank.getAmount() >= bucket;
        boolean hasAirCell = !auxInput.isEmpty() && (com.ic2port.fabric.v116.util.Misc116.isOf(auxInput, ModItems1201.byId("air_cell"))
                || com.ic2port.fabric.v116.util.Misc116.isOf(auxInput, ModItems1201.byId("compressed_air_cell")));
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
                try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.extract(airResource, bucket, tx) == bucket) {
                        tx.commit();
                        airPaid = true;
                    }
                }
            }
            if (!airPaid && hasAirCell) {
                auxInput = com.ic2port.fabric.v116.util.Misc119.copyWithCount(auxInput, auxInput.getCount() - 1);
                toolSlot = insertStackInto(toolSlot, "ic2port:empty_cell", 1);
                airPaid = true;
            }
            if (airPaid) {
                input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - recipe.inputCount());
                output = insertStackInto(output, recipe.output(), recipe.outputCount());
                auxOutput = insertStackInto(auxOutput, "ic2port:slag", 1);
            }
            fluidProgress = 0;
        }
        return true;
    }

    private boolean tickFermenter(World world, BlockPos pos) {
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
            try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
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
        com.ic2port.fabric.v116.fluid.compat.FluidVariant inRes = fluidTank.getResource();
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
        try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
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
            if (com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("biofuel_cell"))) {
                inFluid = fluid("ic2port:biogas");
                emptyOutId = "ic2port:empty_cell";
            } else if (input.getItem() instanceof FluidCellItem1201) {
                int mb = FluidCellItem1201.amountMb(input);
                if (mb > 0) {
                    inFluid = FluidCellItem1201.fluid(input);
                    cellAmount = (long) mb * (bucket / 1000L);
                }
                boolean wasUniversal = com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("universal_fluid_cell"));
                boolean wasFluidCell = com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("fluid_cell"));
                emptyOutId = wasUniversal ? "ic2port:universal_fluid_cell"
                        : (wasFluidCell ? "ic2port:fluid_cell" : "ic2port:empty_cell");
            } else if (com.ic2port.fabric.v116.util.Misc116.isOf(input, Items.MILK_BUCKET)) {
                inFluid = fluid("ic2port:milk");
                emptyOutId = "minecraft:bucket";
            } else if (input.getItem() instanceof BucketItem) {
                for (Fluid f : Reg119.FLUID) {
                    if (f != Fluids.EMPTY && f.isStill(f.getDefaultState())
                            && f.getBucketItem() == input.getItem()) {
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
                try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
                    if (fluidOutputTank.insert(inFluid, cellAmount, tx) == cellAmount) {
                        tx.commit();
                        input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - 1);
                        output = insertStackInto(output, emptyOutId, 1);
                    }
                }
                fluidProgress = 0;
            }
            return true;
        }
        if (machineMode == 2 || "solid_canner".equals(machineId)) {
            // BOTTLING / SOLID_CANNER (food tin cans & nuclear fuel rod canning)
            if (!input.isEmpty() && (com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("fuel_rod"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("empty_fuel_rod"))) && !auxInput.isEmpty()) {
                String auxPath = Reg119.ITEM.getId(auxInput.getItem()).getPath();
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
                    input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - 1);
                    auxInput = com.ic2port.fabric.v116.util.Misc119.copyWithCount(auxInput, auxInput.getCount() - 1);
                    output = insertStackInto(output, rodOut, 1);
                    if (!rem.isEmpty()) scatter(rem);
                    fluidProgress = 0;
                }
                return true;
            }
            if (!input.isEmpty() && com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("fuel_can_empty")) && !auxInput.isEmpty()) {
                String auxP = Reg119.ITEM.getId(auxInput.getItem()).getPath();
                boolean validFuelFill = com.ic2port.fabric.v116.util.Misc116.isOf(auxInput, Items.COAL)
                        || com.ic2port.fabric.v116.util.Misc116.isOf(auxInput, Items.CHARCOAL)
                        || com.ic2port.fabric.v116.util.Misc116.isOf(auxInput, ModItems1201.byId("biofuel_cell"))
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
                    input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - 1);
                    auxInput = com.ic2port.fabric.v116.util.Misc119.copyWithCount(auxInput, auxInput.getCount() - 1);
                    output = insertStackInto(output, "ic2port:fuel_can_full", 1);
                    if (!rem.isEmpty()) scatter(rem);
                    fluidProgress = 0;
                }
                return true;
            }
            if (input.isEmpty() || !com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("tin_can"))
                    || auxInput.isEmpty() || !auxInput.isFood()
                    || com.ic2port.fabric.v116.util.Misc116.isOf(auxInput, ModItems1201.byId("filled_tin_can"))) {
                fluidProgress = 0;
                return false;
            }
            net.minecraft.item.FoodComponent food = auxInput.getItem().getFoodComponent();
            int cans = food == null ? 1 : Math.max(1, (food.getHunger() + 1) / 2);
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
                input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - cans);
                auxInput = com.ic2port.fabric.v116.util.Misc119.copyWithCount(auxInput, auxInput.getCount() - 1);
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
            String curFluidId = String.valueOf(Reg119.FLUID.getId(fluidTank.getResource().getFluid()));
            String curAdditiveId = String.valueOf(Reg119.ITEM.getId(auxInput.getItem()));
            if (!curFluidId.equals(lastEnrichFluidId) || !curAdditiveId.equals(lastEnrichAdditiveId)) {
                fluidProgress = 0;
                lastEnrichFluidId = curFluidId;
                lastEnrichAdditiveId = curAdditiveId;
            }
            if (!machine.consumeEnergy(cannerEu)) return false;
            if (++fluidProgress >= eff50) {
                boolean committed = false;
                try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.extract(fluidTank.getResource(), bucket, tx) == bucket
                            && fluidOutputTank.insert(outFluid, bucket, tx) == bucket) {
                        tx.commit();
                        committed = true;
                    }
                }
                if (committed) {
                    auxInput = com.ic2port.fabric.v116.util.Misc119.copyWithCount(auxInput, auxInput.getCount() - reqAdditive);
                }
                fluidProgress = 0;
                lastEnrichFluidId = "";
                lastEnrichAdditiveId = "";
            }
            return true;
        }
        // Mode 0: FILL_CELL (also refills cf_pack / foam_sprayer from cf, and fuel jetpack from biogas)
        boolean isCfGear = !input.isEmpty() && (
                (com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("cf_pack"))
                        && ElectricArmorItem1201.getCfFoam(input) < 2560)
                || (com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("foam_sprayer"))
                        && CFSprayerItem1201.getFoam(input) < CFSprayerItem1201.MAX_FOAM));
        boolean isFuelJetpack = !input.isEmpty() && (
                com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("jetpack"))
                || (ElectricArmorItem1201.isJetpackAttached(input)
                        && !ElectricArmorItem1201.isAttachedElectricJetpack(input)));
        if (!isCfGear && isFuelJetpack
                && ElectricArmorItem1201.getFuel(input) < 30_000) {
            com.ic2port.fabric.v116.fluid.compat.FluidVariant biogasVariant = fluidTank.getResource();
            long bucket = FluidConstants.BUCKET;
            if (!TagRecipeResolver1201.isFluid(biogasVariant, TagRecipeResolver1201.FLUID_BIOGAS) || fluidTank.getAmount() < bucket) {
                fluidProgress = 0;
                return false;
            }
            if (!machine.consumeEnergy(cannerEu)) return false;
            if (++fluidProgress >= eff20) {
                try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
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
            com.ic2port.fabric.v116.fluid.compat.FluidVariant cfVariant = fluidTank.getResource();
            long bucket = FluidConstants.BUCKET;
            if (!TagRecipeResolver1201.isFluid(cfVariant, TagRecipeResolver1201.FLUID_CONSTRUCTION_FOAM) || fluidTank.getAmount() < bucket) {
                fluidProgress = 0;
                return false;
            }
            if (!machine.consumeEnergy(cannerEu)) return false;
            if (++fluidProgress >= eff20) {
                try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.extract(cfVariant, bucket, tx) == bucket) {
                        tx.commit();
                        if (com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("cf_pack"))) {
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
        if (!input.isEmpty() && com.ic2port.fabric.v116.util.Misc116.isOf(input, Items.BUCKET)) {
            com.ic2port.fabric.v116.fluid.compat.FluidVariant content = fluidTank.getResource();
            long bucket = FluidConstants.BUCKET;
            if (!content.isBlank() && fluidTank.getAmount() >= bucket) {
                Item bucketOut = TagRecipeResolver1201.isFluid(content, TagRecipeResolver1201.FLUID_MILK)
                        ? Items.MILK_BUCKET
                        : content.getFluid().getBucketItem();
                String outId = bucketOut == Items.AIR ? null : Reg119.ITEM.getId(bucketOut).toString();
                if (outId != null) {
                    if (!canAcceptInto(output, outId, 1)) return false;
                    if (!machine.consumeEnergy(cannerEu)) return false;
                    if (++fluidProgress >= eff50) {
                        try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
                            if (fluidTank.extract(content, bucket, tx) == bucket) {
                                tx.commit();
                                input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - 1);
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
                && com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("universal_fluid_cell"))
                && FluidCellItem1201.fluid(input).isBlank();
        boolean isBlankFluidCell = !input.isEmpty()
                && com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("fluid_cell"))
                && FluidCellItem1201.fluid(input).isBlank();
        boolean waitingForCannerWater = machine.activeInput() == null && !input.isEmpty()
                && (com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("empty_cell")) || isUniversalEmpty || isBlankFluidCell);
        if (waitingForCannerWater) {
            String emptyCell = "ic2port:empty_cell";
            com.ic2port.fabric.v116.fluid.compat.FluidVariant content = fluidTank.getResource();
            long bucket = FluidConstants.BUCKET;
            if (!content.isBlank() && fluidTank.getAmount() >= bucket
                    && machine.canStart(emptyCell) && outputCanAcceptCell(content, isUniversalEmpty, isBlankFluidCell)) {
                try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.extract(content, bucket, tx) == bucket) {
                        tx.commit();
                        String fId = Reg119.FLUID.getId(content.getFluid()).toString();
                        cannerFluidId = isUniversalEmpty ? "universal|" + fId
                                : (isBlankFluidCell ? "fluidcell|" + fId : fId);
                        input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - 1);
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
        String additive = Reg119.ITEM.getId(auxInput.getItem()).toString();
        Fluid in = fluidTank.getResource().getFluid();
        if (TagRecipeResolver1201.isWater(in)) {
            if ("ic2port:bio_chaff".equals(additive)) return fluid("ic2port:biomass");
            if ("ic2port:cf_powder".equals(additive) || "ic2port:construction_foam_powder".equals(additive)) {
                return fluid("ic2port:construction_foam");
            }
            if ("ic2port:milk_dust".equals(additive) || com.ic2port.fabric.v116.util.Misc116.isIn(auxInput, TagRecipeResolver1201.ITEM_MILK_DUST)) {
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
        String path = Reg119.ITEM.getId(stack.getItem()).getPath();
        return (stack.isFood() && !com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("filled_tin_can")))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.COAL)
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.CHARCOAL)
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("biofuel_cell"))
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
        String id = Reg119.ITEM.getId(stack.getItem()).toString();
        return "ic2port:bio_chaff".equals(id) || "ic2port:cf_powder".equals(id)
                || "ic2port:construction_foam_powder".equals(id)
                || com.ic2port.fabric.v116.util.Misc116.isIn(stack, TagRecipeResolver1201.ITEM_MILK_DUST)
                || TagRecipeResolver1201.isLapis(stack);
    }

    public static Boolean checkCokeKilnMultiblockComplete(World world, BlockPos controllerPos) {
        if (world == null) return null;
        Block kiln = Reg119.BLOCK.get(new Identifier("ic2port:coke_kiln"));
        Block bricks = Reg119.BLOCK.get(new Identifier("ic2port:refractory_bricks"));
        Block grate = Reg119.BLOCK.get(new Identifier("ic2port:coke_kiln_grate"));
        Block hatch = Reg119.BLOCK.get(new Identifier("ic2port:coke_kiln_hatch"));
        boolean sawUnloaded = false;
        for (Direction inward : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            BlockPos center = controllerPos.offset(inward);
            if (!world.isChunkLoaded(center)) {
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
                        BlockPos p = center.add(dx, dy, dz);
                        if (!world.isChunkLoaded(p)) {
                            sawUnloaded = true;
                            valid = false;
                            break;
                        }
                        BlockState bs = world.getBlockState(p);
                        if (bs.isOf(grate)) hasGrate = true;
                        else if (bs.isOf(hatch)) hasHatch = true;
                        else if (!bs.isOf(kiln) && !bs.isOf(bricks)) valid = false;
                    }
                }
            }
            if (valid && hasGrate && hasHatch) return Boolean.TRUE;
        }
        return sawUnloaded ? null : Boolean.FALSE;
    }

    public static boolean isCokeKilnMultiblockComplete(World world, BlockPos controllerPos) {
        return Boolean.TRUE.equals(checkCokeKilnMultiblockComplete(world, controllerPos));
    }

    public static boolean isPartOfAssembledCokeKiln(World world, BlockPos controllerPos, BlockPos memberPos) {
        if (world == null || controllerPos == null || memberPos == null) return false;
        Block kiln = Reg119.BLOCK.get(new Identifier("ic2port:coke_kiln"));
        Block bricks = Reg119.BLOCK.get(new Identifier("ic2port:refractory_bricks"));
        Block grate = Reg119.BLOCK.get(new Identifier("ic2port:coke_kiln_grate"));
        Block hatch = Reg119.BLOCK.get(new Identifier("ic2port:coke_kiln_hatch"));
        for (Direction inward : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            BlockPos center = controllerPos.offset(inward);
            int maxDist = Math.max(Math.abs(memberPos.getX() - center.getX()),
                    Math.max(Math.abs(memberPos.getY() - center.getY()),
                            Math.abs(memberPos.getZ() - center.getZ())));
            if (maxDist != 1) continue;
            if (!world.isChunkLoaded(center) || !world.getBlockState(center).isAir()) continue;
            boolean valid = true;
            boolean hasGrate = false;
            boolean hasHatch = false;
            for (int dx = -1; dx <= 1 && valid; dx++) {
                for (int dy = -1; dy <= 1 && valid; dy++) {
                    for (int dz = -1; dz <= 1 && valid; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos p = center.add(dx, dy, dz);
                        if (!world.isChunkLoaded(p)) {
                            valid = false;
                            break;
                        }
                        BlockState bs = world.getBlockState(p);
                        if (bs.isOf(grate)) hasGrate = true;
                        else if (bs.isOf(hatch)) hasHatch = true;
                        else if (!bs.isOf(kiln) && !bs.isOf(bricks)) valid = false;
                    }
                }
            }
            if (valid && hasGrate && hasHatch) return true;
        }
        return false;
    }

    private static ItemStack cannerAuxRemainder(ItemStack aux) {
        if (aux.isEmpty()) return ItemStack.EMPTY;
        Item rem = aux.getItem().getRecipeRemainder();
        if (rem != null && rem != Items.AIR) return new ItemStack(rem);
        if (com.ic2port.fabric.v116.util.Misc116.isOf(aux, Items.MUSHROOM_STEW)
                || com.ic2port.fabric.v116.util.Misc116.isOf(aux, Items.SUSPICIOUS_STEW)
                || com.ic2port.fabric.v116.util.Misc116.isOf(aux, Items.BEETROOT_SOUP)
                || com.ic2port.fabric.v116.util.Misc116.isOf(aux, Items.RABBIT_STEW)) {
            return new ItemStack(Items.BOWL);
        }
        if (com.ic2port.fabric.v116.util.Misc116.isOf(aux, Items.HONEY_BOTTLE)) {
            return new ItemStack(Items.GLASS_BOTTLE);
        }
        if (com.ic2port.fabric.v116.util.Misc116.isOf(aux, ModItems1201.byId("biofuel_cell"))) {
            return new ItemStack(ModItems1201.byId("empty_cell"));
        }
        String p = Reg119.ITEM.getId(aux.getItem()).getPath();
        if ("coal_fuel_cell".equals(p) || "coalfuel_cell".equals(p)) {
            return new ItemStack(ModItems1201.byId("empty_cell"));
        }
        return ItemStack.EMPTY;
    }

    private static String uuSampleId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        NbtCompound nbt = stack.getTag();
        if (nbt == null) return "";
        String direct = nbt.getString("scanned");
        if (direct != null && !direct.isEmpty()) return direct;
        if (nbt.contains("BlockEntityTag")) {
            NbtCompound beTag = nbt.getCompound("BlockEntityTag");
            NbtList patterns = beTag.getList("patterns", 8);
            if (!patterns.isEmpty()) {
                int idx = Math.max(0, Math.min(patterns.size() - 1, beTag.getInt("selected")));
                String selected = patterns.getString(idx);
                if (selected != null && !selected.isEmpty()) return selected;
            }
        }
        return "";
    }

    private static ItemStack findVanillaSmeltOutputStatic(World world, ItemStack stack) {
        if (world == null || stack.isEmpty()) return ItemStack.EMPTY;
        java.util.Optional<net.minecraft.recipe.SmeltingRecipe> match = world.getRecipeManager().getFirstMatch(
                RecipeType.SMELTING,
                new SimpleInventory(com.ic2port.fabric.v116.util.Misc119.copyWithCount(stack, 1)), world);
        if (!match.isPresent()) return ItemStack.EMPTY;
        //? if >=1.19.4 {
        /*return match.get().getOutput().copy();
        *///?} else {
        return match.get().getOutput().copy();
        //?}
    }

    public static boolean isValidClientInput(String machineId, ItemStack stack, World world) {
        if (stack == null || stack.isEmpty()) return false;
        String id = Reg119.ITEM.getId(stack.getItem()).toString();
        if ("recycler".equals(machineId)) {
            return !Ic2Config1201.get().isRecyclerBlacklisted(id);
        }
        if ("coke_kiln".equals(machineId)) {
            return com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.COAL)
                    || com.ic2port.fabric.v116.util.Misc116.isIn(stack, ItemTags.LOGS);
        }
        if ("burning_box".equals(machineId)) {
            return fuelBurnTicks(stack.getItem()) > 0;
        }
        if ("crucible".equals(machineId)) {
            RecipeBook furnace = RecipeBooks.book("electric_furnace");
            return (furnace != null && TagRecipeResolver1201.resolveMachineInputId(stack, furnace) != null)
                    || !findVanillaSmeltOutputStatic(world, stack).isEmpty();
        }
        if ("solid_canner".equals(machineId)) {
            MachineSpec ms = MachineCatalog.find(machineId);
            return com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("tin_can"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("fuel_can_empty"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("fuel_rod"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("empty_fuel_rod"))
                    || (ms != null && TagRecipeResolver1201.resolveMachineInputId(stack, ms.recipes()) != null);
        }
        if ("uu_assembly_bench".equals(machineId)) {
            return stack.getItem() instanceof FluidCellItem1201
                    && TagRecipeResolver1201.isFluid(FluidCellItem1201.fluid(stack), TagRecipeResolver1201.FLUID_UU_MATTER);
        }
        if ("fluid_bottler".equals(machineId)) {
            return com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("empty_cell"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("cf_pack"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("foam_sprayer"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("jetpack"))
                    || (ElectricArmorItem1201.isJetpackAttached(stack) && !ElectricArmorItem1201.isAttachedElectricJetpack(stack))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("biofuel_cell"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.BUCKET)
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.MILK_BUCKET)
                    || stack.getItem() instanceof BucketItem
                    || stack.getItem() instanceof FluidCellItem1201;
        }
        if (isCanner(machineId)) {
            MachineSpec ms = MachineCatalog.find(machineId);
            return com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("empty_cell"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("tin_can"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("fuel_can_empty"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("fuel_rod"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("empty_fuel_rod"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("cf_pack"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("foam_sprayer"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("jetpack"))
                    || (ElectricArmorItem1201.isJetpackAttached(stack) && !ElectricArmorItem1201.isAttachedElectricJetpack(stack))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("biofuel_cell"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.BUCKET)
                    || com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.MILK_BUCKET)
                    || stack.getItem() instanceof BucketItem
                    || stack.getItem() instanceof FluidCellItem1201
                    || (ms != null && TagRecipeResolver1201.resolveMachineInputId(stack, ms.recipes()) != null);
        }
        if ("electric_furnace".equals(machineId) || "induction_furnace".equals(machineId)) {
            MachineSpec ms = MachineCatalog.find(machineId);
            return (ms != null && TagRecipeResolver1201.resolveMachineInputId(stack, ms.recipes()) != null)
                    || !findVanillaSmeltOutputStatic(world, stack).isEmpty();
        }
        if ("metal_former".equals(machineId)) {
            for (String b : new String[]{"metal_former_rolling", "metal_former_extruding", "metal_former_cutting"}) {
                RecipeBook rb = RecipeBooks.book(b);
                if (rb != null && TagRecipeResolver1201.resolveMachineInputId(stack, rb) != null) return true;
            }
            return false;
        }
        MachineSpec ms = MachineCatalog.find(machineId);
        return ms != null && TagRecipeResolver1201.resolveMachineInputId(stack, ms.recipes()) != null;
    }

    private boolean tickCokeKiln(World world, BlockPos pos) {
        int pulled = heat < 4000
                ? HeatSourceProvider1201.pullAdjacentHeat(world, pos, Math.min(50, 4000 - heat))
                : 0;
        if (pulled > 0) heat = Math.min(4000, heat + pulled);
        else if (heat > 0) heat = Math.max(0, heat - 1);
        if (input.isEmpty()) {
            fluidProgress = 0;
            return false;
        }
        boolean isCoal = com.ic2port.fabric.v116.util.Misc116.isOf(input, Items.COAL);
        boolean isLog = com.ic2port.fabric.v116.util.Misc116.isIn(input, ItemTags.LOGS);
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
            try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
                if (fluidOutputTank.insert(creosote, creosoteAmount, tx) == creosoteAmount) {
                    tx.commit();
                    committed = true;
                }
            }
            if (committed) {
                input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - 1);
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
            int ticks = com.ic2port.fabric.v116.util.Misc116.isOf(input, Items.LAVA_BUCKET) ? 1000 : (rawTicks > 0 ? Math.max(1, rawTicks / 4) : 0);
            Item remainder = input.getItem().getRecipeRemainder();
            String remainderId = (remainder != null && remainder != Items.AIR)
                    ? Reg119.ITEM.getId(remainder).toString() : null;
            if (ticks > 0 && (remainderId == null || canAcceptInto(output, remainderId, 1))) {
                burningTicks = ticks;
                burningDuration = ticks;
                input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - 1);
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

    private boolean tickCrucible(World world, BlockPos pos) {
        int pulled = heat < 4000
                ? HeatSourceProvider1201.pullAdjacentHeat(world, pos, Math.min(50, 4000 - heat))
                : 0;
        if (pulled > 0) heat = Math.min(4000, heat + pulled);
        else if (heat > 0) heat = Math.max(0, heat - 1);
        RecipeBook furnace = RecipeBooks.book("electric_furnace");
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
            input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - reqCount);
            if (r != null) {
                output = insertStackInto(output, r.output(), r.outputCount());
            } else {
                output = insertItemStackInto(output, vanillaOut);
            }
            fluidProgress = 0;
        }
        return true;
    }

    private ItemStack findVanillaSmeltOutput(ItemStack stack) {
        if (world == null || stack.isEmpty()) return ItemStack.EMPTY;
        java.util.Optional<net.minecraft.recipe.SmeltingRecipe> match = world.getRecipeManager().getFirstMatch(
                RecipeType.SMELTING,
                new SimpleInventory(com.ic2port.fabric.v116.util.Misc119.copyWithCount(stack, 1)), world);
        if (!(match).isPresent()) return ItemStack.EMPTY;
        //? if >=1.19.4 {
        /*return match.get().getOutput().copy();
        *///?} else {
        return match.get().getOutput().copy();
        //?}
    }

    private static boolean canAcceptStack(ItemStack slotStack, ItemStack produced) {
        if (produced.isEmpty()) return false;
        return slotStack.isEmpty() || (com.ic2port.fabric.v116.util.Misc116.canCombine(slotStack, produced)
                && slotStack.getCount() + produced.getCount() <= slotStack.getMaxCount());
    }

    private static ItemStack insertItemStackInto(ItemStack slotStack, ItemStack produced) {
        if (produced.isEmpty()) return slotStack;
        if (slotStack.isEmpty()) return produced.copy();
        if (com.ic2port.fabric.v116.util.Misc116.canCombine(slotStack, produced)) {
            slotStack.increment(produced.getCount());
        }
        return slotStack;
    }

    private static int fuelBurnTicks(Item item) {
        if (item == Items.COAL || item == Items.CHARCOAL) return 1600;
        if (item == Items.COAL_BLOCK) return 16000;
        if (item == Items.STICK) return 100;
        Integer fuel = FuelRegistry.INSTANCE.get(item);
        return fuel != null ? fuel : 0;
    }

    private boolean canAcceptInto(ItemStack slotStack, String itemId, int count) {
        Identifier id = Identifier.tryParse(com.ic2port.fabric.v116.util.Misc116.remap116ItemId(itemId));
        Item item = id == null ? null : Reg119.ITEM.get(id);
        if (item == null || item == Items.AIR) return false;
        return slotStack.isEmpty() || (com.ic2port.fabric.v116.util.Misc116.canCombine(slotStack, new ItemStack(item))
                && slotStack.getCount() + count <= slotStack.getMaxCount());
    }

    private ItemStack insertStackInto(ItemStack slotStack, String itemId, int count) {
        Item item = Reg119.ITEM.get(Identifier.tryParse(com.ic2port.fabric.v116.util.Misc116.remap116ItemId(itemId)));
        if (item == null || item == Items.AIR) return slotStack;
        if (slotStack.isEmpty()) return new ItemStack(item, count);
        if (com.ic2port.fabric.v116.util.Misc116.canCombine(slotStack, new ItemStack(item))) slotStack.increment(count);
        return slotStack;
    }

    private int activeFluidBaseDuration() {
        if ("condenser".equals(machineId)) return Math.max(5, 25 / (1 + heatVentCount()));
        if ("electrolyzer".equals(machineId)) return 100;
        if ("uu_assembly_bench".equals(machineId)) {
            long[] base = uuBenchTiming(uuSampleId(auxInput), 0);
            return (int) Math.max(1L, base[1]);
        }
        if (isCanner(machineId) || "solid_canner".equals(machineId)) {
            boolean cf = machineMode == 0 && !input.isEmpty()
                    && (com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("cf_pack"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("foam_sprayer"))
                    || com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("jetpack"))
                    || (ElectricArmorItem1201.isJetpackAttached(input)
                    && !ElectricArmorItem1201.isAttachedElectricJetpack(input)));
            return cf ? 20 : 50;
        }
        return 0;
    }

    private int activeAuxBaseDuration() {
        if (auxActiveInput != null) {
            MachineRecipe r = machine.findRecipe(auxActiveInput);
            if (r != null) return Math.max(1, r.duration());
        }
        return 100;
    }

    private long activeOverclockBaseEu() {
        long base = 0L;
        if ("recycler".equals(machineId)) base = 1L;
        else if ("induction_furnace".equals(machineId)) base = 16L;
        else if ("electric_furnace".equals(machineId)) base = !dynamicSmeltInput.isEmpty() ? 3L : 0L;
        else if ("electrolyzer".equals(machineId)) base = 16L;
        else if ("condenser".equals(machineId)) base = 8L;
        else if (isCanner(machineId) || "solid_canner".equals(machineId)) base = 2L;
        else if ("uu_assembly_bench".equals(machineId)) base = uuBenchTiming(uuSampleId(auxInput), 0)[0];
        if (machine.active()) {
            MachineRecipe r = machine.findRecipe(machine.activeInput());
            if (r != null && r.duration() > 0) {
                long rPerTick = (r.energyCost() + r.duration() - 1L) / r.duration();
                if (rPerTick > base) base = rPerTick;
            }
        }
        return base;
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
            String id = Reg119.ITEM.getId(stack.getItem()).getPath();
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
            int fluidBase = activeFluidBaseDuration();
            if (fluidProgress > 0 && fluidBase > 0) {
                int oldD = ProcessingMachineNode.effectiveDuration(fluidBase, oldOc);
                int newD = ProcessingMachineNode.effectiveDuration(fluidBase, newOc);
                fluidProgress = Math.max(0, Math.min(newD - 1, (int) ((long) fluidProgress * newD / oldD)));
            }
            if (dynamicSmeltProgress > 0) {
                int oldD = ProcessingMachineNode.effectiveDuration(100, oldOc);
                int newD = ProcessingMachineNode.effectiveDuration(100, newOc);
                dynamicSmeltProgress = Math.max(0, Math.min(newD - 1, (int) ((long) dynamicSmeltProgress * newD / oldD)));
            }
            if (auxProgress > 0) {
                int auxBase = activeAuxBaseDuration();
                int oldD = ProcessingMachineNode.effectiveDuration(auxBase, oldOc);
                int newD = ProcessingMachineNode.effectiveDuration(auxBase, newOc);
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
        long baseEu = activeOverclockBaseEu();
        if (baseEu > 0L && newOc > 0) {
            long minNeeded = ProcessingMachineNode.scaledCost(baseEu, newOc);
            long baseCap = spec != null ? spec.energyCapacity() : machine.energyCapacity();
            if (baseCap + capBonus < minNeeded) {
                capBonus = minNeeded - baseCap;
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
            if (world == null || !world.getDimension().hasSkyLight()
                    || !world.isDay() || !world.isSkyVisible(pos.up())) return false;
            boolean rainingHere = world.isRaining() && world.getBiome(pos).getPrecipitation() != net.minecraft.world.biome.Biome.Precipitation.NONE;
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
                if (world != null && (world.getTime() & 1L) != 0L) return true;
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

    private long[] uuBenchTiming(String sampleId, int oc) {
        long totalEu = sampleId == null || sampleId.isEmpty()
                ? 6400L : Math.max(6400L, ReplicationRecipes.getEnergyCost(sampleId));
        long euPerTickBase = Math.min(512L, Math.max(64L, (totalEu + 99L) / 100L));
        int baseDur = Math.max(100, (int) Math.ceil((double) totalEu / euPerTickBase));
        long euStep = ProcessingMachineNode.scaledCost(euPerTickBase, oc);
        return new long[]{euStep, ProcessingMachineNode.effectiveDuration(baseDur, oc)};
    }

    private boolean tickUuAssemblyBench() {
        com.ic2port.fabric.v116.fluid.compat.FluidVariant uuVariant = fluid("ic2port:uu_matter");
        if (uuVariant.isBlank()) return false;
        long bucket = FluidConstants.BUCKET;
        if (!input.isEmpty() && input.getItem() instanceof FluidCellItem1201
                && TagRecipeResolver1201.isFluid(FluidCellItem1201.fluid(input),
                        TagRecipeResolver1201.FLUID_UU_MATTER)) {
            int mb = FluidCellItem1201.amountMb(input);
            long addDroplets = (long) mb * (bucket / 1000L);
            if (mb > 0 && fluidTank.getCapacity() - fluidTank.getAmount() >= addDroplets) {
                boolean wasUniversal = com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("universal_fluid_cell"));
                boolean wasFluidCell = com.ic2port.fabric.v116.util.Misc116.isOf(input, ModItems1201.byId("fluid_cell"));
                String emptyOut = wasUniversal ? "ic2port:universal_fluid_cell"
                        : (wasFluidCell ? "ic2port:fluid_cell" : "ic2port:empty_cell");
                if (canAcceptInto(auxOutput, emptyOut, 1)) {
                    try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
                        if (fluidTank.insert(uuVariant, addDroplets, tx) == addDroplets) {
                            tx.commit();
                            input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(input, input.getCount() - 1);
                            auxOutput = insertStackInto(auxOutput, emptyOut, 1);
                        }
                    }
                }
            }
        }
        if (auxInput.isEmpty() || !(com.ic2port.fabric.v116.util.Misc116.isOf(auxInput, ModItems1201.MEMORY_CRYSTAL) || com.ic2port.fabric.v116.util.Misc116.isOf(auxInput, ModItems1201.PATTERN_STORAGE))) {
            fluidProgress = 0;
            return false;
        }
        String sampleId = uuSampleId(auxInput);
        Identifier sampleIdent = Identifier.tryParse(sampleId);
        if (sampleIdent == null || !com.ic2port.fabric.v116.util.Reg119.containsId(Reg119.ITEM, sampleIdent)
                || !ReplicationRecipes.canReplicate(sampleId)) {
            fluidProgress = 0;
            return false;
        }
        if (!canAcceptInto(output, sampleId, 1)) {
            return false;
        }
        long mbDroplets = (long) ReplicationRecipes.getCost(sampleId) * (bucket / 1000L);
        com.ic2port.fabric.v116.fluid.compat.FluidVariant tankUu = fluidTank.getResource();
        if (!TagRecipeResolver1201.isFluid(tankUu, TagRecipeResolver1201.FLUID_UU_MATTER) || fluidTank.getAmount() < mbDroplets) {
            return false;
        }
        long[] timing = uuBenchTiming(sampleId, machine.overclockLevel());
        long euStep = timing[0];
        int effDur = (int) timing[1];
        if (!machine.consumeEnergy(euStep)) return false;
        if (++fluidProgress >= effDur) {
            try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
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
        if (world == null) return 72;
        float temp = world.getBiome(pos).getTemperature();
        if (temp >= 1.5f) return 36;
        if (temp < 0.2f) return 144;
        return 72;
    }

    private static FluidVariant fluid(String path) {
        Identifier id = Identifier.tryParse(path);
        Fluid fluid = id == null ? Fluids.EMPTY
                : Reg119.FLUID.get(id);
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
            switch (id) {
    case "electrolyzer":
return new FluidProcess("ic2port:distilled_water", bucket,
"ic2port:hydrogen", bucket / 2, "ic2port:oxygen", bucket / 2, 16, 100);
    case "condenser":
return new FluidProcess("ic2port:steam", bucket,
"ic2port:distilled_water", bucket / 100L, null, 0, 8, 100);
    case "solar_distiller":
long mb = FluidConstants.BUCKET / 1000L;
    return new FluidProcess("minecraft:water", mb, "ic2port:distilled_water", mb, null, 0, 0, 72);
    default:
return null;
}
        }
    }

    private boolean redstoneInverter() { return redstoneInverter; }

    private Direction automationDirection() {
        if (world == null) return Direction.NORTH;
        BlockState state = world.getBlockState(pos);
        return state.contains(ProcessingMachineBlock1201.FACING)
                ? state.get(ProcessingMachineBlock1201.FACING) : Direction.NORTH;
    }

    private void pullItems() {
        if (itemPullingRange == 0 || world == null) return;
        boolean inputFull = !input.isEmpty() && input.getCount() >= 64;
        boolean auxFull = (auxSlotFlags() & 1) == 0 || (!auxInput.isEmpty() && auxInput.getCount() >= 64);
        if (inputFull && auxFull) return;
        Direction[] dirs = itemPullDir != null ? new Direction[]{itemPullDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= itemPullingRange; distance++) {
                inputFull = !input.isEmpty() && input.getCount() >= 64;
                auxFull = (auxSlotFlags() & 1) == 0 || (!auxInput.isEmpty() && auxInput.getCount() >= 64);
                if (inputFull && auxFull) return;
                BlockPos adjPos = pos.offset(direction, distance);
                if (!world.isChunkLoaded(adjPos)) continue;
                Inventory source = com.ic2port.fabric.v116.inventory.BlockInventoryHelper1201.getBlockInventory(world, adjPos);
                if (source == null) continue;
                Direction sourceSide = direction.getOpposite();
                int[] slots = source instanceof SidedInventory
                        ? ((SidedInventory) source).getAvailableSlots(sourceSide)
                        : allSlots(source);
                for (int slot : slots) {
                    if (slot < 0 || slot >= source.size()) continue;
                    ItemStack candidate = source.getStack(slot);
                    if (candidate.isEmpty()
                            || (source instanceof SidedInventory
                            && !((SidedInventory) source).canExtract(slot, candidate, sourceSide))) continue;
                    if (isValid(INPUT_SLOT, candidate) && (input.isEmpty() || input.getCount() < 64)) {
                        ItemStack prevIn = input.copy();
                        ItemStack moved = candidate.copy();
                        int amount = insertInput(moved);
                        if (amount > 0) { /* BUG-38 */
                            ItemStack taken = source.removeStack(slot, amount);
                            if (taken.getCount() < amount) {
                                input = prevIn;
                                if (!taken.isEmpty()) insertInput(taken);
                            }
                            continue;
                        }
                    }
                    if ((auxSlotFlags() & 1) != 0 && isValid(AUX_INPUT_SLOT, candidate)
                            && (auxInput.isEmpty() || (com.ic2port.fabric.v116.util.Misc116.canCombine(auxInput, candidate)
                                    && auxInput.getCount() < Math.min(getMaxCountPerStack(), auxInput.getMaxCount())))) {
                        int maxCount = Math.min(getMaxCountPerStack(), candidate.getMaxCount());
                        int room = auxInput.isEmpty()
                                ? maxCount
                                : (maxCount - auxInput.getCount());
                        int move = Math.min(room, candidate.getCount());
                        if (move > 0) {
                            ItemStack taken = source.removeStack(slot, move);
                            if (!taken.isEmpty()) {
                                if (auxInput.isEmpty()) {
                                    auxInput = taken.copy();
                                } else if (com.ic2port.fabric.v116.util.Misc116.canCombine(auxInput, taken)) {
                                    int canFit = Math.max(0, Math.min(getMaxCountPerStack(), auxInput.getMaxCount()) - auxInput.getCount());
                                    int add = Math.min(canFit, taken.getCount());
                                    auxInput.increment(add);
                                    if (taken.getCount() > add) scatter(com.ic2port.fabric.v116.util.Misc119.copyWithCount(taken, taken.getCount() - add));
                                } else {
                                    scatter(taken);
                                }
                                markDirty();
                            }
                        }
                    }
                }
            }
        }
    }

    private void pushItems() {
        boolean pushTool = "blast_furnace".equals(machineId) && !toolSlot.isEmpty();
        if (itemEjectorRange == 0 || world == null || (output.isEmpty() && auxOutput.isEmpty() && !pushTool)) return;
        Direction[] dirs = itemEjectDir != null ? new Direction[]{itemEjectDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= itemEjectorRange; distance++) {
                pushTool = "blast_furnace".equals(machineId) && !toolSlot.isEmpty();
                if (output.isEmpty() && auxOutput.isEmpty() && !pushTool) return;
                BlockPos adjPos = pos.offset(direction, distance);
                if (!world.isChunkLoaded(adjPos)) continue;
                Inventory target = com.ic2port.fabric.v116.inventory.BlockInventoryHelper1201.getBlockInventory(world, adjPos);
                if (target == null) continue;
                Direction targetSide = direction.getOpposite();
                if (!output.isEmpty()) {
                    ItemStack moving = output.copy();
                    int moved = insertIntoInventory(target, targetSide, moving);
                    if (moved > 0) {
                        output.decrement(moved);
                        if (output.isEmpty()) output = ItemStack.EMPTY;
                        markDirty();
                    }
                }
                if (!auxOutput.isEmpty()) {
                    ItemStack moving = auxOutput.copy();
                    int moved = insertIntoInventory(target, targetSide, moving);
                    if (moved > 0) {
                        auxOutput.decrement(moved);
                        if (auxOutput.isEmpty()) auxOutput = ItemStack.EMPTY;
                        markDirty();
                    }
                }
                if (pushTool && !toolSlot.isEmpty()) {
                    ItemStack moving = toolSlot.copy();
                    int moved = insertIntoInventory(target, targetSide, moving);
                    if (moved > 0) {
                        toolSlot.decrement(moved);
                        if (toolSlot.isEmpty()) toolSlot = ItemStack.EMPTY;
                        markDirty();
                    }
                }
            }
        }
    }

    private static int[] allSlots(Inventory inventory) {
        int[] slots = new int[inventory.size()];
        for (int i = 0; i < slots.length; i++) slots[i] = i;
        return slots;
    }

    private static int insertIntoInventory(Inventory target, Direction side, ItemStack moving) {
        int moved = 0;
        int[] slots = target instanceof SidedInventory
                ? ((SidedInventory) target).getAvailableSlots(side) : allSlots(target);
        for (int slot : slots) {
            if (moving.isEmpty() || slot < 0 || slot >= target.size()) break;
            if (target instanceof SidedInventory && !((SidedInventory) (target)).canInsert(slot, moving, side)) { SidedInventory sided = (SidedInventory) (target); continue; }
            if (!target.isValid(slot, moving)) continue;
            ItemStack existing = target.getStack(slot);
            if (!existing.isEmpty() && !com.ic2port.fabric.v116.util.Misc116.canCombine(existing, moving)) continue;
            int limit = Math.min(target.getMaxCountPerStack(), moving.getMaxCount());
            int space = limit - (existing.isEmpty() ? 0 : existing.getCount());
            if (space <= 0) continue;
            int amount = Math.min(space, moving.getCount());
            if (existing.isEmpty()) target.setStack(slot, com.ic2port.fabric.v116.util.Misc119.copyWithCount(moving, amount));
            else existing.increment(amount);
            moving.decrement(amount);
            moved += amount;
        }
        if (moved > 0) target.markDirty();
        return moved;
    }

    private void pullFluids() {
        if (!hasFluidTanks() || fluidPullingRange == 0 || world == null) return;
        Direction[] dirs = fluidPullDir != null ? new Direction[]{fluidPullDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= fluidPullingRange; distance++) {
                BlockPos adjPos = pos.offset(direction, distance);
                if (!world.isChunkLoaded(adjPos)) continue;
                Storage<FluidVariant> source =
                        FluidStorage.SIDED.find(
                                world, adjPos, direction.getOpposite());
                if (source != null && transferFluid(source, filteredInputTank(),
                        FluidConstants.BUCKET * 4)) return;
            }
        }
    }

    private void pushFluids() {
        if (!hasFluidTanks() || fluidEjectorRange == 0 || world == null
                || (fluidOutputTank.getAmount() == 0 && fluidByproductTank.getAmount() == 0)) return;
        Direction[] dirs = fluidEjectDir != null ? new Direction[]{fluidEjectDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= fluidEjectorRange; distance++) {
                BlockPos adjPos = pos.offset(direction, distance);
                if (!world.isChunkLoaded(adjPos)) continue;
                Storage<FluidVariant> target =
                        FluidStorage.SIDED.find(
                                world, adjPos, direction.getOpposite());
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
        boolean universalCellOut = false;
        boolean blankFluidCellOut = false;
        ItemStack produced = null;
        if (isCanner(machineId) && "ic2port:water_cell".equals(outputId) && !cannerFluidId.isEmpty()) {
            universalCellOut = cannerFluidId.startsWith("universal|");
            blankFluidCellOut = cannerFluidId.startsWith("fluidcell|");
            String rawFluid = universalCellOut ? cannerFluidId.substring("universal|".length())
                    : (blankFluidCellOut ? cannerFluidId.substring("fluidcell|".length()) : cannerFluidId);
            Fluid fluid = Reg119.FLUID.get(Identifier.tryParse(rawFluid));
            if (fluid != Fluids.EMPTY) {
                cannedFluid = FluidVariant.of(fluid);
                if (universalCellOut) {
                    outputId = "ic2port:universal_fluid_cell";
                    produced = new ItemStack(ModItems1201.byId("universal_fluid_cell"), result.count());
                    FluidCellItem1201.setFluid(produced, cannedFluid);
                } else if (blankFluidCellOut) {
                    outputId = "ic2port:fluid_cell";
                    produced = new ItemStack(ModItems1201.byId("fluid_cell"), result.count());
                    FluidCellItem1201.setFluid(produced, cannedFluid);
                } else {
                    ItemStack filled = FluidCellItem1201.filledCell(cannedFluid);
                    if (!filled.isEmpty()) {
                        produced = com.ic2port.fabric.v116.util.Misc119.copyWithCount(filled, result.count());
                        outputId = Reg119.ITEM.getId(filled.getItem()).toString();
                    }
                }
                cannerFluidId = "";
            }
        }
        if (produced == null) {
            Identifier identifier = Identifier.tryParse(com.ic2port.fabric.v116.util.Misc116.remap116ItemId(outputId));
            Item item = identifier == null ? null : Reg119.ITEM.get(identifier);
            if (item == null || item == Items.AIR) {
                if (cannedFluid != null) {
                    try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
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
        } else if (com.ic2port.fabric.v116.util.Misc116.canCombine(output, produced)
                && output.getCount() + result.count() <= output.getMaxCount()) {
            output.increment(result.count());
        } else {
            if (cannedFluid != null) { /* BUG-34 */
                boolean restoredFluid = false;
                try (com.ic2port.fabric.v116.fluid.compat.Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.insert(cannedFluid, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        restoredFluid = true;
                    }
                }
                if (!restoredFluid) {
                    ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), produced);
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
        Item inputItem = inputId == null ? null : Reg119.ITEM.get(Identifier.tryParse(com.ic2port.fabric.v116.util.Misc116.remap116ItemId(inputId)));
        if (inputItem == null || inputItem == Items.AIR) return;
        if (input.isEmpty()) {
            input = new ItemStack(inputItem, count);
        } else if (com.ic2port.fabric.v116.util.Misc116.canCombine(input, new ItemStack(inputItem)) && input.getCount() + count <= input.getMaxCount()) {
            input.increment(count);
        } else {
            // The input slot cannot hold the refund; drop it instead of losing it.
            ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(inputItem, count));
        }
    }

    public ItemStack collectOutput(int amount) {
        if (amount <= 0 || output.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = output.split(amount);
        if (output.isEmpty()) output = ItemStack.EMPTY;
        markDirty();
        return result;
    }

    private boolean canAcceptRecipeOutput(String inputId) {
        Identifier id = Identifier.tryParse(inputId);
        if (id == null) return false;
        MachineRecipe recipe = machine.findRecipe(inputId);
        if (recipe == null) return false;
        Item item = Reg119.ITEM.get(Identifier.tryParse(com.ic2port.fabric.v116.util.Misc116.remap116ItemId(recipe.output())));
        return item != null && item != Items.AIR
                && (output.isEmpty() || (com.ic2port.fabric.v116.util.Misc116.canCombine(output, new ItemStack(item))
                && output.getCount() + recipe.outputCount() <= output.getMaxCount()));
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
        return output.isEmpty() || (com.ic2port.fabric.v116.util.Misc116.canCombine(output, probe) && output.getCount() < output.getMaxCount());
    }

    /** Moves up to the input slot's free space out of {@code stack}; returns the moved count. */
    public int insertInput(ItemStack stack) {
        if (stack.isEmpty() || !isValid(INPUT_SLOT, stack)
                || (!input.isEmpty() && !com.ic2port.fabric.v116.util.Misc116.canCombine(input, stack))) return 0;
        int limit = Math.min(getMaxCountPerStack(), stack.getMaxCount());
        int space = limit - (input.isEmpty() ? 0 : input.getCount());
        if (space <= 0) return 0;
        int moved = Math.min(space, stack.getCount());
        if (input.isEmpty()) input = com.ic2port.fabric.v116.util.Misc119.copyWithCount(stack, moved);
        else input.increment(moved);
        stack.decrement(moved);
        markDirty();
        return moved;
    }

    public boolean hasFluidTanks() {
        switch (machineId) {
    case "canner":
    case "fluid_bottler":
    case "fermenter":
    case "liquid_heat_exchanger":
    case "coke_kiln":
    case "electrolyzer":
    case "condenser":
    case "solar_distiller":
    case "blast_furnace":
    case "uu_assembly_bench":
return true;
    default:
return false;
}
    }

    public boolean interactBucket(PlayerEntity player, Hand hand) {
        if (!hasFluidTanks()) return false;
        ItemStack held = player.getStackInHand(hand);
        boolean isUniversal = FluidCellItem1201.isUniversalCell(held);
        boolean canExtractUniversal = isUniversal && FluidCellItem1201.amountMb(held) < 1000;
        if (com.ic2port.fabric.v116.util.Misc116.isOf(held, Items.BUCKET)
                || (held.getItem() instanceof FluidCellItem1201 && FluidCellItem1201.isFillableEmptyCell(held))
                || canExtractUniversal) {
            FluidVariant cellFluid = isUniversal ? FluidCellItem1201.fluid(held) : FluidVariant.blank();
            if (!fluidOutputTank.isResourceBlank()
                    && (canExtractUniversal
                            ? (fluidOutputTank.getAmount() > 0L
                                    && (cellFluid.isBlank() || cellFluid.equals(fluidOutputTank.getResource())))
                            : fluidOutputTank.getAmount() >= FluidConstants.BUCKET)
                    && com.ic2port.fabric.v116.util.Fluid119.interactWithFluidStorage(
                            FilteringStorage.extractOnlyOf(fluidOutputTank), player, hand)) {
                return true;
            }
            if (!fluidByproductTank.isResourceBlank()
                    && (canExtractUniversal
                            ? (fluidByproductTank.getAmount() > 0L
                                    && (cellFluid.isBlank() || cellFluid.equals(fluidByproductTank.getResource())))
                            : fluidByproductTank.getAmount() >= FluidConstants.BUCKET)
                    && com.ic2port.fabric.v116.util.Fluid119.interactWithFluidStorage(
                            FilteringStorage.extractOnlyOf(fluidByproductTank), player, hand)) {
                return true;
            }
        }
        return com.ic2port.fabric.v116.util.Fluid119.interactWithFluidStorage(
                filteredInputTank(), player, hand);
    }

    private boolean acceptsInputFluid(FluidVariant variant) {
        if (!hasFluidTanks() || variant == null || variant.isBlank()) return false;
        switch (machineId) {
    case "electrolyzer":
return TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_DISTILLED_WATER)
    || TagRecipeResolver1201.isWater(variant);
    case "condenser":
return TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_STEAM)
    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_SUPERHEATED_STEAM);
    case "solar_distiller":
return TagRecipeResolver1201.isWater(variant);
    case "fermenter":
return TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOMASS);
    case "liquid_heat_exchanger":
return TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_HOT_COOLANT)
    || TagRecipeResolver1201.isLava(variant);
    case "uu_assembly_bench":
return TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_UU_MATTER);
    case "blast_furnace":
return TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_AIR);
    case "coke_kiln":
return false;
    default:
return true;
}
    }

    private Storage<FluidVariant> filteredInputTank() {
        return new FilteringStorage<FluidVariant>(fluidTank) {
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
        markDirty();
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
                return new CombinedStorage<>(com.ic2port.fabric.v116.util.Col116.listOf(
                        filteredInputTank(),
                        FilteringStorage.extractOnlyOf(fluidOutputTank),
                        FilteringStorage.extractOnlyOf(fluidByproductTank)));
            }
            return new CombinedStorage<>(com.ic2port.fabric.v116.util.Col116.listOf(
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
            return FilteringStorage.extractOnlyOf(fluidByproductTank);
        }
        return new CombinedStorage<>(com.ic2port.fabric.v116.util.Col116.listOf(
                filteredInputTank(),
                FilteringStorage.extractOnlyOf(fluidOutputTank)));
    }
    public PropertyDelegate properties() { return properties; }

    public static boolean isNonEuMachineId(String machineId) {
        switch (machineId) {
    case "blast_furnace":
    case "fermenter":
    case "coke_kiln":
    case "crucible":
    case "burning_box":
    case "liquid_heat_exchanger":
    case "solar_distiller":
return true;
    default:
return false;
}
    }

    public boolean isNonEuMachine() {
        return isNonEuMachineId(machineId);
    }

    @Override public EnergyNode energyNode() { return machine; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canAcceptFrom(Direction side) { return !isNonEuMachine(); }
    @Override public boolean canEmitTo(Direction side) { return false; }

    public void dropInventory() {
        if (world == null || world.isClient) return;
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
            Item item = id == null ? null : Reg119.ITEM.get(id);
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
            Item item = id == null ? null : Reg119.ITEM.get(id);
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
            ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    @Override public int[] getAvailableSlots(Direction side) {
        if (side == null) return NO_SLOTS;
        if (SidedAccessPolicy1201.isBottom(side.ordinal())) {
            return "blast_furnace".equals(machineId) ? BLAST_OUTPUT_SLOTS : OUTPUT_SLOTS;
        }
        return INPUT_OUTPUT_SLOTS;
    }

    @Override public boolean canInsert(int slot, ItemStack stack, Direction side) {
        if (side == null) return false;
        if (slot == AUX_INPUT_SLOT || slot == TOOL_SLOT) {
            return !SidedAccessPolicy1201.isBottom(side.ordinal()) && isValid(slot, stack);
        }
        return SidedAccessPolicy1201.canInsert(side.ordinal(), slot) && isValid(INPUT_SLOT, stack);
    }

    @Override public boolean canExtract(int slot, ItemStack stack, Direction side) {
        if (side == null) return false;
        if (slot == AUX_OUTPUT_SLOT || (slot == TOOL_SLOT && "blast_furnace".equals(machineId))) {
            return SidedAccessPolicy1201.isBottom(side.ordinal())
                    || SidedAccessPolicy1201.canExtract(side.ordinal(), OUTPUT_SLOT);
        }
        return SidedAccessPolicy1201.canExtract(side.ordinal(), slot);
    }

    @Override public int size() { return SIZE; }
    @Override public boolean isEmpty() {
        if (!input.isEmpty() || !output.isEmpty() || !auxInput.isEmpty()
                || !auxOutput.isEmpty() || !toolSlot.isEmpty() || !dischargeSlot.isEmpty()) return false;
        for (ItemStack upgrade : upgrades) if (!upgrade.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getStack(int slot) {
        if (slot == INPUT_SLOT) return input;
        if (slot == OUTPUT_SLOT) return output;
        if (slot == AUX_INPUT_SLOT) return auxInput;
        if (slot == AUX_OUTPUT_SLOT) return auxOutput;
        if (slot == TOOL_SLOT) return toolSlot;
        if (slot == DISCHARGE_SLOT) return dischargeSlot;
        int index = slot - UPGRADE_SLOT_START;
        return index >= 0 && index < UPGRADE_SLOTS ? upgrades[index] : ItemStack.EMPTY;
    }
    @Override public ItemStack removeStack(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0) return ItemStack.EMPTY;
        ItemStack current = getStack(slot);
        if (current.isEmpty()) return ItemStack.EMPTY;
        ItemStack removed = current.split(amount);
        if (current.isEmpty()) setStack(slot, ItemStack.EMPTY);
        else markDirty();
        return removed;
    }
    @Override public ItemStack removeStack(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack removed = getStack(slot).copy();
        setStack(slot, ItemStack.EMPTY);
        return removed;
    }
    @Override public void setStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        if (slot == INPUT_SLOT) {
            boolean itemChanged = input.isEmpty() != stack.isEmpty() || !com.ic2port.fabric.v116.util.Misc116.canCombine(input, stack);
            if ("recycler".equals(machineId) && itemChanged) {
                recyclerProgress = 0;
            }
            if (itemChanged && ("coke_kiln".equals(machineId) || "crucible".equals(machineId)
                    || "blast_furnace".equals(machineId) || "solid_canner".equals(machineId)
                    || "fluid_bottler".equals(machineId)
                    || ("canner".equals(machineId) && machineMode != 3))) {
                fluidProgress = 0;
            }
            input = stack;
        }
        else if (slot == OUTPUT_SLOT) output = stack;
        else if (slot == AUX_INPUT_SLOT) {
            boolean auxChanged = auxInput.isEmpty() != stack.isEmpty() || !com.ic2port.fabric.v116.util.Misc116.canCombine(auxInput, stack);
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
        markDirty();
    }
    @Override public boolean canPlayerUse(PlayerEntity player) {
        return world != null && player.world == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public boolean isValid(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        String id = Reg119.ITEM.getId(stack.getItem()).toString();
        if (slot == INPUT_SLOT) {
            if ("recycler".equals(machineId)) {
                return !Ic2Config1201.get().isRecyclerBlacklisted(id);
            }
            if ("coke_kiln".equals(machineId)) {
                return com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.COAL)
                        || com.ic2port.fabric.v116.util.Misc116.isIn(stack, ItemTags.LOGS);
            }
            if ("burning_box".equals(machineId)) {
                return fuelBurnTicks(stack.getItem()) > 0;
            }
            if ("crucible".equals(machineId)) {
                RecipeBook furnace = RecipeBooks.book("electric_furnace");
                return (furnace != null && TagRecipeResolver1201.resolveMachineInputId(stack, furnace) != null)
                        || !findVanillaSmeltOutput(stack).isEmpty();
            }
            if ("solid_canner".equals(machineId)) {
                return com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("tin_can"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("fuel_can_empty"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("fuel_rod"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("empty_fuel_rod"))
                        || TagRecipeResolver1201.resolveMachineInputId(stack, machine.recipes()) != null;
            }
            if ("uu_assembly_bench".equals(machineId)) {
                return stack.getItem() instanceof FluidCellItem1201
                        && TagRecipeResolver1201.isFluid(
                                FluidCellItem1201.fluid(stack),
                                TagRecipeResolver1201.FLUID_UU_MATTER);
            }
            if ("fluid_bottler".equals(machineId)) {
                return com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("empty_cell"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("cf_pack"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("foam_sprayer"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("jetpack"))
                        || (ElectricArmorItem1201.isJetpackAttached(stack)
                        && !ElectricArmorItem1201.isAttachedElectricJetpack(stack))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("biofuel_cell"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.BUCKET)
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.MILK_BUCKET)
                        || stack.getItem() instanceof BucketItem
                        || stack.getItem() instanceof FluidCellItem1201;
            }
            if (isCanner(machineId)) {
                return com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("empty_cell"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("tin_can"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("fuel_can_empty"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("fuel_rod"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("empty_fuel_rod"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("cf_pack"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("foam_sprayer"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("jetpack"))
                        || (ElectricArmorItem1201.isJetpackAttached(stack)
                        && !ElectricArmorItem1201.isAttachedElectricJetpack(stack))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("biofuel_cell"))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.BUCKET)
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.MILK_BUCKET)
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
                return com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.MEMORY_CRYSTAL) || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.PATTERN_STORAGE);
            }
            if ("blast_furnace".equals(machineId)) {
                return com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("air_cell")) || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("compressed_air_cell"));
            }
            if ("canner".equals(machineId) || "solid_canner".equals(machineId)) {
                String path = Reg119.ITEM.getId(stack.getItem()).getPath();
                return (stack.isFood() && !com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("filled_tin_can")))
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.COAL)
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, Items.CHARCOAL)
                        || com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("biofuel_cell"))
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
            if ("liquid_heat_exchanger".equals(machineId)) return com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("heat_conductor"));
            if ("condenser".equals(machineId)) return com.ic2port.fabric.v116.util.Misc116.isOf(stack, ModItems1201.byId("heat_vent"));
            return false;
        }
        if (slot == DISCHARGE_SLOT) {
            return ChargeableItem1201.isDischargeable(stack) && canDischargeTier(stack);
        }
        if (slot >= UPGRADE_SLOT_START && slot < UPGRADE_SLOT_END) {
            return !isNonEuMachine() && UpgradeCatalog.find(Reg119.ITEM.getId(stack.getItem()).getPath()) != null;
        }
        return false;
    }
    private boolean canDischargeTier(ItemStack stack) {
        if (ChargeableItem1201.capacityOf(stack) <= 0L) return true;
        return ChargeableItem1201.tierOf(stack).level() <= machine.effectiveTier().level();
    }

    @Override public void clear() {
        input = ItemStack.EMPTY;
        output = ItemStack.EMPTY;
        auxInput = ItemStack.EMPTY;
        auxOutput = ItemStack.EMPTY;
        toolSlot = ItemStack.EMPTY;
        dischargeSlot = ItemStack.EMPTY;
        for (int i = 0; i < UPGRADE_SLOTS; i++) upgrades[i] = ItemStack.EMPTY;
        markDirty();
    }
    @Override public int getMaxCountPerStack() { return 64; }

    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putString("machine", machineId);
        nbt.putLong("energy", machine.storedEnergy());
        NbtCompound fluidNbt = new NbtCompound();
        fluidTank.writeNbt(fluidNbt);
        nbt.put("fluidTank", fluidNbt);
        NbtCompound outputNbt = new NbtCompound();
        fluidOutputTank.writeNbt(outputNbt);
        nbt.put("fluidOutputTank", outputNbt);
        NbtCompound byproductNbt = new NbtCompound();
        fluidByproductTank.writeNbt(byproductNbt);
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
            nbt.put("dynamicSmeltInput", dynamicSmeltInput.writeNbt(new NbtCompound()));
            nbt.putInt("dynamicSmeltProgress", dynamicSmeltProgress);
        }
        if (!dynamicAuxSmeltInput.isEmpty()) {
            nbt.put("dynamicAuxSmeltInput", dynamicAuxSmeltInput.writeNbt(new NbtCompound()));
        }
        if (!input.isEmpty()) nbt.put("input", input.writeNbt(new NbtCompound()));
        if (!output.isEmpty()) nbt.put("output", output.writeNbt(new NbtCompound()));
        if (!auxInput.isEmpty()) nbt.put("auxInput", auxInput.writeNbt(new NbtCompound()));
        if (!auxOutput.isEmpty()) nbt.put("auxOutput", auxOutput.writeNbt(new NbtCompound()));
        if (!toolSlot.isEmpty()) nbt.put("toolSlot", toolSlot.writeNbt(new NbtCompound()));
        if (!dischargeSlot.isEmpty()) nbt.put("discharge", dischargeSlot.writeNbt(new NbtCompound()));
        NbtList upgradeList = new NbtList();
        for (ItemStack upgrade : upgrades) {
            upgradeList.add(upgrade.isEmpty() ? new NbtCompound() : upgrade.writeNbt(new NbtCompound()));
        }
        nbt.put("upgrades", upgradeList);
    

        return nbt;

    }

    @Override public void fromTag(net.minecraft.block.BlockState state, NbtCompound nbt) {
        super.fromTag(state, nbt);
        initFromState(state);
        input = nbt.contains("input") ? ItemStack.fromNbt(nbt.getCompound("input")) : ItemStack.EMPTY;
        output = nbt.contains("output") ? ItemStack.fromNbt(nbt.getCompound("output")) : ItemStack.EMPTY;
        auxInput = nbt.contains("auxInput") ? ItemStack.fromNbt(nbt.getCompound("auxInput")) : ItemStack.EMPTY;
        auxOutput = nbt.contains("auxOutput") ? ItemStack.fromNbt(nbt.getCompound("auxOutput")) : ItemStack.EMPTY;
        toolSlot = nbt.contains("toolSlot") ? ItemStack.fromNbt(nbt.getCompound("toolSlot")) : ItemStack.EMPTY;
        dischargeSlot = nbt.contains("discharge") ? ItemStack.fromNbt(nbt.getCompound("discharge")) : ItemStack.EMPTY;
        int maxMode = "metal_former".equals(machineId) ? 2
                : ("fluid_bottler".equals(machineId) ? 1
                : ("canner".equals(machineId) ? 3 : 0));
        machineMode = "solid_canner".equals(machineId) ? 2
                : Math.max(0, Math.min(maxMode, nbt.getInt("machineMode")));
        if ("metal_former".equals(machineId)) applyMetalFormerMode();
        heat = Math.max(0, Math.min(100_000, nbt.getInt("heat")));
        auxActiveInput = nbt.contains("auxActiveInput") ? nbt.getString("auxActiveInput") : null;
        fermenterCycle = Math.max(0, nbt.getInt("fermenterCycle"));
        burningTicks = Math.max(0, nbt.getInt("burningTicks"));
        burningDuration = Math.max(0, nbt.getInt("burningDuration"));
        NbtList upgradeList = nbt.getList("upgrades", 10);
        for (int i = 0; i < UPGRADE_SLOTS; i++) {
            upgrades[i] = i < upgradeList.size() && !upgradeList.getCompound(i).isEmpty()
                    ? ItemStack.fromNbt(upgradeList.getCompound(i)) : ItemStack.EMPTY;
        }
        // Upgrades must be installed before energy and progress are restored: an energy
        // storage upgrade grows the buffer, and restoring progress before applyUpgrades()
        // would re-compress it by 0.7^N on every chunk reload.
        applyUpgrades();
        auxProgress = Math.max(0, nbt.getInt("auxProgress"));
        recyclerProgress = Math.max(0, nbt.getInt("recyclerProgress"));
        String activeInput = nbt.contains("activeInput") ? nbt.getString("activeInput") : null;
        try {
            machine.restoreProgress(activeInput, nbt.getInt("progress"));
        } catch (IllegalArgumentException ignored) {
            machine.restoreProgress(null, 0);
        }
        machine.restoreEnergy(nbt.getLong("energy"));
        if (nbt.contains("fluidTank")) {
            fluidTank.readNbt(nbt.getCompound("fluidTank"));
            fluidTank.amount = Math.max(0L, Math.min(fluidTank.getCapacity(), fluidTank.amount));
            if (fluidTank.amount == 0L || fluidTank.variant.isBlank()) {
                fluidTank.amount = 0L;
                fluidTank.variant = FluidVariant.blank();
            }
        }
        if (nbt.contains("fluidOutputTank")) {
            fluidOutputTank.readNbt(nbt.getCompound("fluidOutputTank"));
            fluidOutputTank.amount = Math.max(0L, Math.min(fluidOutputTank.getCapacity(), fluidOutputTank.amount));
            if (fluidOutputTank.amount == 0L || fluidOutputTank.variant.isBlank()) {
                fluidOutputTank.amount = 0L;
                fluidOutputTank.variant = FluidVariant.blank();
            }
        }
        if (nbt.contains("fluidByproductTank")) {
            fluidByproductTank.readNbt(nbt.getCompound("fluidByproductTank"));
            fluidByproductTank.amount = Math.max(0L, Math.min(fluidByproductTank.getCapacity(), fluidByproductTank.amount));
            if (fluidByproductTank.amount == 0L || fluidByproductTank.variant.isBlank()) {
                fluidByproductTank.amount = 0L;
                fluidByproductTank.variant = FluidVariant.blank();
            }
        }
        fluidProgress = Math.max(0, nbt.getInt("fluidProgress"));
        cannerFluidId = nbt.getString("cannerFluid");
        if (nbt.contains("dynamicSmeltInput")) {
            dynamicSmeltInput = ItemStack.fromNbt(nbt.getCompound("dynamicSmeltInput"));
            dynamicSmeltProgress = Math.max(0, nbt.getInt("dynamicSmeltProgress"));
        } else {
            dynamicSmeltInput = ItemStack.EMPTY;
            dynamicSmeltProgress = 0;
        }
        dynamicAuxSmeltInput = nbt.contains("dynamicAuxSmeltInput")
                ? ItemStack.fromNbt(nbt.getCompound("dynamicAuxSmeltInput")) : ItemStack.EMPTY;
    }
}
