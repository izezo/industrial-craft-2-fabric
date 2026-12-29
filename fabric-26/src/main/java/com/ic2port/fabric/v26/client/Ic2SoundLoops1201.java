package com.ic2port.fabric.v26.client;

import com.ic2port.fabric.v26.ModSounds1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.item.NanoSaberItem1201;
import com.ic2port.fabric.v26.machine.GeneratorBlock1201;
import com.ic2port.fabric.v26.machine.IronFurnaceBlock1201;
import com.ic2port.fabric.v26.machine.MatterMachineBlock1201;
import com.ic2port.fabric.v26.machine.MinerBlock1201;
import com.ic2port.fabric.v26.machine.MultiOutputMachineBlock1201;
import com.ic2port.fabric.v26.machine.ProcessingMachineBlock1201;
import com.ic2port.fabric.v26.machine.PumpBlock1201;
import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v26.reactor.ReactorBlock1201;
import com.ic2port.fabric.v26.reactor.ReactorBlockEntity1201;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.BooleanSupplier;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;

/**
 * Client-side moving & looping audio manager: player-tracking loops (Jetpack, Nano Saber),
 * non-positional Geiger clicks, and bounded single-instance machine loops.
 */
public final class Ic2SoundLoops1201 {
    private static final int MAX_ACTIVE_MACHINE_LOOPS = 6;
    private static int tickCounter;
    private static Level lastWorld;
    private static PlayerTrackingLoopSound jetpackLoop;
    private static PlayerTrackingLoopSound saberLoop;
    private static final Map<BlockPos, MachineLoopSound> ACTIVE_MACHINES = new HashMap<>();

    @FunctionalInterface
    private interface FloatSupplier {
        float getAsFloat();
    }

    private Ic2SoundLoops1201() { }

    public static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> stopAllLoops(client));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null || client.level != lastWorld) {
                stopAllLoops(client);
                lastWorld = client.level;
            }
            if (client.player == null || client.level == null || client.isPaused()) {
                return;
            }
            tickCounter++;
            var player = client.player;
            SoundManager sm = client.getSoundManager();
            boolean masterAudible = client.options.getFinalSoundSourceVolume(SoundSource.MASTER) > 0.0f;
            boolean playersAudible = masterAudible && client.options.getFinalSoundSourceVolume(SoundSource.PLAYERS) > 0.0f;
            boolean blocksAudible = masterAudible && client.options.getFinalSoundSourceVolume(SoundSource.BLOCKS) > 0.0f;

            // Geiger counter clicks when irradiated or carrying unprotected radioactive materials
            if (playersAudible && tickCounter % 15 == 0
                    && Ic2Config1201.get().enableRadiation()
                    && !player.isCreative() && !player.isSpectator()
                    && (player.hasEffect(RadiationStatusEffect1201.RADIATION)
                    || (!RadiationStatusEffect1201.hasHazmatProtection(player)
                    && RadiationStatusEffect1201.carriesRadioactive(player)))) {
                var radEffect = player.getEffect(RadiationStatusEffect1201.RADIATION);
                var sound = radEffect == null ? ModSounds1201.GEIGER_LOW
                        : (radEffect.getAmplifier() >= 1 ? ModSounds1201.GEIGER_HIGH : ModSounds1201.GEIGER_MED);
                sm.play(new SimpleSoundInstance(sound, SoundSource.PLAYERS, 0.30f, 1.0f,
                        RandomSource.create(),
                        player.getX(), player.getY(), player.getZ()));
            }

            // Active Nano Saber idle hum (tracks player smoothly)
            if (playersAudible && isSaberActive(player)) {
                if (saberLoop == null || saberLoop.isStopped() || !sm.isActive(saberLoop)) {
                    saberLoop = new PlayerTrackingLoopSound(
                            player,
                            ModSounds1201.NANO_SABER_IDLE,
                            SoundSource.PLAYERS,
                            () -> isSaberActive(player),
                            () -> 0.25f,
                            () -> 1.0f);
                    sm.play(saberLoop);
                }
            } else if (saberLoop != null) {
                sm.stop(saberLoop);
                saberLoop = null;
            }

            // Jetpack thrust/hover loop (tracks player smoothly, stops on landing/release/empty)
            if (playersAudible && isJetpackAudioActive(player, client.options.keyJump.isDown())) {
                if (jetpackLoop == null || jetpackLoop.isStopped() || !sm.isActive(jetpackLoop)) {
                    jetpackLoop = new PlayerTrackingLoopSound(
                            player,
                            ModSounds1201.JETPACK_LOOP,
                            SoundSource.PLAYERS,
                            () -> isJetpackAudioActive(player, client.options.keyJump.isDown()),
                            () -> client.options.keyJump.isDown() ? 0.35f : 0.18f,
                            () -> client.options.keyJump.isDown() ? 1.0f : 0.82f);
                    sm.play(jetpackLoop);
                }
            } else if (jetpackLoop != null) {
                sm.stop(jetpackLoop);
                jetpackLoop = null;
            }

            // Managed single-instance machine loops within 8 blocks (no overlapping duplicates)
            if (!blocksAudible) {
                if (!ACTIVE_MACHINES.isEmpty()) {
                    for (MachineLoopSound m : ACTIVE_MACHINES.values()) sm.stop(m);
                    ACTIVE_MACHINES.clear();
                }
            } else if (tickCounter % 20 == 0) {
                Iterator<Map.Entry<BlockPos, MachineLoopSound>> it = ACTIVE_MACHINES.entrySet().iterator();
                while (it.hasNext()) {
                    MachineLoopSound m = it.next().getValue();
                    if (m.isStopped() || !sm.isActive(m)) {
                        it.remove();
                    }
                }
                if (ACTIVE_MACHINES.size() < MAX_ACTIVE_MACHINE_LOOPS) {
                    //? if <26.3 {
                    for (BlockPos p : BlockPos.withinManhattan(player.blockPosition(), 8, 4, 8)) {
                    //? } else {
                    /*for (BlockPos p : BlockPos.withinManhattan(player.blockPosition(), 8)) {*///? }
                        if (ACTIVE_MACHINES.size() >= MAX_ACTIVE_MACHINE_LOOPS) break;
                        if (ACTIVE_MACHINES.containsKey(p)) continue;
                        BlockState state = client.level.getBlockState(p);
                        SoundEvent sound = activeMachineSound(client.level, p, state);
                        if (sound != null) {
                            BlockPos key = p.immutable();
                            MachineLoopSound loop = new MachineLoopSound(player, client.level, key, sound);
                            ACTIVE_MACHINES.put(key, loop);
                            sm.play(loop);
                        }
                    }
                }
            }
        });
    }

    private static void stopAllLoops(Minecraft client) {
        SoundManager smCleanup = client.getSoundManager();
        if (jetpackLoop != null) { smCleanup.stop(jetpackLoop); jetpackLoop = null; }
        if (saberLoop != null) { smCleanup.stop(saberLoop); saberLoop = null; }
        for (MachineLoopSound m : ACTIVE_MACHINES.values()) smCleanup.stop(m);
        ACTIVE_MACHINES.clear();
        Ic2ClientPackets1201.clearBeams();
        lastWorld = null;
    }

    private static boolean isSaberActive(Player player) {
        if (!player.isAlive()) return false;
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        return (main.getItem() instanceof NanoSaberItem1201 && NanoSaberItem1201.isActive(main))
                || (off.getItem() instanceof NanoSaberItem1201 && NanoSaberItem1201.isActive(off));
    }

    private static boolean isJetpackAudioActive(Player player, boolean jumpPressed) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator()
                || player.isPassenger() || player.isFallFlying()) return false;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!ElectricArmorItem1201.canUseJetpack(chest)) return false;
        if (jumpPressed && (chest.getItem() instanceof ElectricArmorItem1201 || ElectricArmorItem1201.isJetpackAttached(chest))) {
            String cid = ElectricArmorItem1201.effectiveJetpackId(chest);
            return player.getY() < ElectricArmorItem1201.jetpackCeiling(com.ic2port.fabric.v26.util.World121.entityWorld(player), cid);
        }
        return ElectricArmorItem1201.isHoverMode(chest)
                && !player.onGround()
                && !player.isInWater()
                && !player.isInLava()
                && !player.onClimbable();
    }

    private static SoundEvent activeMachineSound(Level world, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
        if (block instanceof ReactorBlock1201
                && (state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT))) {
            return ModSounds1201.NUCLEAR_REACTOR_LOOP;
        }
        boolean lit = state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT);
        if (!lit) return null;
        if (block instanceof MatterMachineBlock1201) {
            return "mass_fabricator".equals(path) ? ModSounds1201.MASS_FAB_LOOP : ModSounds1201.ELECTRO_FURNACE_LOOP;
        }
        if (block instanceof GeneratorBlock1201) {
            if ("solar_generator".equals(path) || "solar_panel".equals(path)
                    || "water_generator".equals(path) || "wind_generator".equals(path)
                    || "wind_kinetic_generator".equals(path) || "water_kinetic_generator".equals(path)
                    || "manual_kinetic_generator".equals(path)
                    || "rt_generator".equals(path) || "rt_heat_generator".equals(path)
                    || "creative_generator".equals(path)) {
                return null;
            }
            return "geothermal_generator".equals(path)
                    ? ModSounds1201.GEOTHERMAL_LOOP : ModSounds1201.GENERATOR_LOOP;
        }
        if (block instanceof MultiOutputMachineBlock1201) {
            return "ore_washer".equals(path) ? ModSounds1201.MACERATOR_OP : ModSounds1201.EXTRACTOR_OP;
        }
        if (block instanceof MinerBlock1201) {
            return ModSounds1201.MINER_OP;
        }
        if (block instanceof PumpBlock1201) {
            return ModSounds1201.PUMP_OP;
        }
        if (block instanceof IronFurnaceBlock1201) {
            return ModSounds1201.IRON_FURNACE_OP;
        }
        if (block instanceof ProcessingMachineBlock1201) {
            if ("solar_distiller".equals(path)) return null;
            if ("macerator".equals(path)) return ModSounds1201.MACERATOR_OP;
            if ("compressor".equals(path)) return ModSounds1201.COMPRESSOR_OP;
            if ("extractor".equals(path)) return ModSounds1201.EXTRACTOR_OP;
            if ("recycler".equals(path)) return ModSounds1201.RECYCLER_OP;
            if ("induction_furnace".equals(path)) return ModSounds1201.INDUCTION_LOOP;
            if ("canner".equals(path) || "solid_canner".equals(path) || "fluid_bottler".equals(path)) {
                return ModSounds1201.CANNER_OP;
            }
            if ("electrolyzer".equals(path)) return ModSounds1201.ELECTROLYZER_LOOP;
            return ModSounds1201.ELECTRO_FURNACE_LOOP;
        }
        return null;
    }

    private static final class PlayerTrackingLoopSound extends AbstractTickableSoundInstance {
        private final Player player;
        private final BooleanSupplier keepPlaying;
        private final FloatSupplier volumeFn;
        private final FloatSupplier pitchFn;

        PlayerTrackingLoopSound(Player player, SoundEvent sound, SoundSource category,
                BooleanSupplier keepPlaying, FloatSupplier volumeFn, FloatSupplier pitchFn) {
            super(sound, category, SoundInstance.createUnseededRandom());
            this.player = player;
            this.keepPlaying = keepPlaying;
            this.volumeFn = volumeFn;
            this.pitchFn = pitchFn;
            this.looping = true;
            this.delay = 0;
            this.x = player.getX();
            this.y = player.getY();
            this.z = player.getZ();
            this.volume = volumeFn.getAsFloat();
            this.pitch = pitchFn.getAsFloat();
        }

        @Override
        public void tick() {
            if (player.isRemoved() || !player.isAlive() || !keepPlaying.getAsBoolean()) {
                stop();
                return;
            }
            this.x = player.getX();
            this.y = player.getY();
            this.z = player.getZ();
            this.volume = volumeFn.getAsFloat();
            this.pitch = pitchFn.getAsFloat();
        }
    }

    private static final class MachineLoopSound extends AbstractTickableSoundInstance {
        private static final int FADE_TICKS = 8;
        private final Player player;
        private final Level world;
        private final BlockPos pos;
        private final SoundEvent expectedSound;
        private int ageTicks;
        private int fadeOutTicks = -1;
        private boolean interrupted;

        MachineLoopSound(Player player, Level world, BlockPos pos, SoundEvent sound) {
            super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.player = player;
            this.world = world;
            this.pos = pos;
            this.expectedSound = sound;
            this.looping = true;
            this.delay = 0;
            this.x = pos.getX() + 0.5;
            this.y = pos.getY() + 0.5;
            this.z = pos.getZ() + 0.5;
            this.volume = 0.04f;
            this.pitch = 1.0f;
        }

        @Override
        public void tick() {
            if (player.isRemoved() || !player.isAlive()
                    || Minecraft.getInstance().level != world) {
                stop();
                return;
            }
            double distSq = player.distanceToSqr(this.x, this.y, this.z);
            if (distSq > 144.0) {
                stop();
                return;
            }
            boolean stillRunning = distSq <= 100.0
                    && world.hasChunkAt(pos)
                    && activeMachineSound(world, pos, world.getBlockState(pos)) == expectedSound;
            if (!stillRunning && fadeOutTicks < 0) {
                fadeOutTicks = FADE_TICKS;
                if (!interrupted && ageTicks >= FADE_TICKS && distSq <= 100.0
                        && world.hasChunkAt(pos)
                        && expectedSound != ModSounds1201.NUCLEAR_REACTOR_LOOP) {
                    interrupted = true;
                    Minecraft.getInstance().getSoundManager().play(
                            new SimpleSoundInstance(ModSounds1201.INTERRUPT_ONE, SoundSource.BLOCKS,
                                    0.22f, 1.0f, RandomSource.create(), this.x, this.y, this.z));
                }
            } else if (stillRunning && fadeOutTicks >= 0) {
                fadeOutTicks = -1;
                interrupted = false;
            }
            float base = 0.26f / (float) Math.sqrt(Math.max(1, ACTIVE_MACHINES.size()));
            if (fadeOutTicks >= 0) {
                if (fadeOutTicks <= 0) {
                    stop();
                    return;
                }
                this.volume = Math.max(0.005f, base * ((float) fadeOutTicks / (float) FADE_TICKS));
                fadeOutTicks--;
            } else {
                ageTicks = Math.min(FADE_TICKS, ageTicks + 1);
                this.volume = Math.max(0.01f, base * ((float) ageTicks / (float) FADE_TICKS));
            }
        }
    }
}
