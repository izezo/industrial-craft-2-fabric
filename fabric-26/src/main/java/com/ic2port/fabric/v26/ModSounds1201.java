package com.ic2port.fabric.v26;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/**
 * Registry of authentic IC2 Experimental sound events extracted into sounds.json.
 */
public final class ModSounds1201 {
    public static final Map<String, SoundEvent> ALL = new LinkedHashMap<>();

    public static final SoundEvent MACERATOR_OP = register("machines.macerator_op");
    public static final SoundEvent COMPRESSOR_OP = register("machines.compressor_op");
    public static final SoundEvent EXTRACTOR_OP = register("machines.extractor_op");
    public static final SoundEvent ELECTRO_FURNACE_LOOP = register("machines.electro_furnace_loop");
    public static final SoundEvent INDUCTION_LOOP = register("machines.induction_loop");
    public static final SoundEvent RECYCLER_OP = register("machines.recycler_op");
    public static final SoundEvent CANNER_OP = register("machines.canner_op");
    public static final SoundEvent ELECTROLYZER_LOOP = register("machines.electrolyzer_loop");
    public static final SoundEvent IRON_FURNACE_OP = register("machines.iron_furnace_op");
    public static final SoundEvent MACHINE_OVERLOAD = register("machines.machine_overload");
    public static final SoundEvent INTERRUPT_ONE = register("machines.interrupt_one");
    public static final SoundEvent MINER_OP = register("machines.miner_op");
    public static final SoundEvent PUMP_OP = register("machines.pump_op");
    public static final SoundEvent TELE_USE = register("machines.tele_use");

    public static final SoundEvent GENERATOR_LOOP = register("generators.generator_loop");
    public static final SoundEvent GEOTHERMAL_LOOP = register("generators.geothermal_loop");
    public static final SoundEvent MASS_FAB_LOOP = register("generators.mass_fab_loop");
    public static final SoundEvent GEIGER_LOW = register("generators.geiger_low");
    public static final SoundEvent GEIGER_MED = register("generators.geiger_med");
    public static final SoundEvent GEIGER_HIGH = register("generators.geiger_high");
    public static final SoundEvent NUCLEAR_REACTOR_LOOP = register("generators.nuclear_reactor_loop");

    public static final SoundEvent WRENCH = register("tools.wrench");
    public static final SoundEvent TREETAP = register("tools.treetap");
    public static final SoundEvent MINING_LASER = register("tools.mining_laser");
    public static final SoundEvent MINING_LASER_EXPLOSIVE = register("tools.mining_laser_explosive");
    public static final SoundEvent MINING_LASER_LONG_RANGE = register("tools.mining_laser_long_range");
    public static final SoundEvent MINING_LASER_LOW_FOCUS = register("tools.mining_laser_low_focus");
    public static final SoundEvent MINING_LASER_SCATTER = register("tools.mining_laser_scatter");
    public static final SoundEvent NANO_SABER_IDLE = register("tools.nano_saber_idle");
    public static final SoundEvent NANO_SABER_POWERUP = register("tools.nano_saber_powerup");
    public static final SoundEvent NANO_SABER_SWING = register("tools.nano_saber_swing");
    public static final SoundEvent CHAINSAW_USE = register("tools.chainsaw_use");
    public static final SoundEvent DRILL_USE = register("tools.drill_use");
    public static final SoundEvent JETPACK_LOOP = register("tools.jetpack_loop");
    public static final SoundEvent OD_SCANNER = register("tools.od_scanner");
    public static final SoundEvent PAINTER = register("tools.painter");
    public static final SoundEvent BATTERY_USE = register("tools.battery_use");
    public static final SoundEvent NUKE_EXPLOSION = register("tools.nuke_explosion");
    public static final SoundEvent ELECTROSHOCK = register("player.electroshock");

    private ModSounds1201() { }

    private static SoundEvent register(String key) {
        Identifier id = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, key);
        SoundEvent event = SoundEvent.createVariableRangeEvent(id);
        Registry.register(BuiltInRegistries.SOUND_EVENT, id, event);
        ALL.put(key, event);
        return event;
    }

    public static void initialize() {
        // Static fields register all sound events during class initialization.
    }

    public static void playMachineSound(Level world, BlockPos pos, String machineId) {
        if (world == null || world.isClientSide()) return;
        SoundEvent sound = ELECTRO_FURNACE_LOOP;
        if ("macerator".equals(machineId)) sound = MACERATOR_OP;
        else if ("compressor".equals(machineId)) sound = COMPRESSOR_OP;
        else if ("extractor".equals(machineId)) sound = EXTRACTOR_OP;
        else if ("recycler".equals(machineId)) sound = RECYCLER_OP;
        else if ("induction_furnace".equals(machineId)) sound = INDUCTION_LOOP;
        else if ("canner".equals(machineId) || "solid_canner".equals(machineId) || "fluid_bottler".equals(machineId)) sound = CANNER_OP;
        else if ("electrolyzer".equals(machineId)) sound = ELECTROLYZER_LOOP;
        world.playSound(null, pos, sound, SoundSource.BLOCKS, 0.35f, 1.0f);
    }
}
