package com.ic2port.fabric.v114.client;

import com.ic2port.fabric.v114.ModSounds1201;
import com.ic2port.fabric.v114.item.ElectricArmorItem1201;
import com.ic2port.fabric.v114.item.NanoSaberItem1201;
import com.ic2port.fabric.v114.machine.GeneratorBlock1201;
import com.ic2port.fabric.v114.machine.IronFurnaceBlock1201;
import com.ic2port.fabric.v114.machine.MatterMachineBlock1201;
import com.ic2port.fabric.v114.machine.MinerBlock1201;
import com.ic2port.fabric.v114.machine.MultiOutputMachineBlock1201;
import com.ic2port.fabric.v114.machine.ProcessingMachineBlock1201;
import com.ic2port.fabric.v114.machine.PumpBlock1201;
import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v114.reactor.ReactorBlock1201;
import com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.BooleanSupplier;
import com.ic2port.fabric.v114.config.Ic2Config1201;
import com.ic2port.fabric.v114.network.Ic2ClientPackets1201;
import net.minecraft.client.MinecraftClient;
/*mc-rng*/import java.util.Random;

/**
 * Client-side moving & looping audio manager: player-tracking loops (Jetpack, Nano Saber),
 * non-positional Geiger clicks, and bounded single-instance machine loops.
 */
public final class Ic2SoundLoops1201 {
    private static final int MAX_ACTIVE_MACHINE_LOOPS = 6;
    private static int tickCounter;
    private static World lastWorld;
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
            if (client.player == null || client.world == null || client.world != lastWorld) {
                stopAllLoops(client);
                lastWorld = client.world;
            }
            if (client.player == null || client.world == null || client.isPaused()) {
                return;
            }
            tickCounter++;
            net.minecraft.client.network.ClientPlayerEntity player = client.player;
            SoundManager sm = client.getSoundManager();
            boolean masterAudible = client.options.getSoundVolume(SoundCategory.MASTER) > 0.0f;
            boolean playersAudible = masterAudible && client.options.getSoundVolume(SoundCategory.PLAYERS) > 0.0f;
            boolean blocksAudible = masterAudible && client.options.getSoundVolume(SoundCategory.BLOCKS) > 0.0f;

            // Geiger counter clicks when irradiated or carrying unprotected radioactive materials
            if (playersAudible && tickCounter % 15 == 0
                    && Ic2Config1201.get().enableRadiation()
                    && !player.isCreative() && !player.isSpectator()
                    && (player.hasStatusEffect(RadiationStatusEffect1201.RADIATION)
                    || (!RadiationStatusEffect1201.hasHazmatProtection(player)
                    && RadiationStatusEffect1201.carriesRadioactive(player)))) {
                net.minecraft.entity.effect.StatusEffectInstance radEffect = player.getStatusEffect(RadiationStatusEffect1201.RADIATION);
                net.minecraft.sound.SoundEvent sound = radEffect == null ? ModSounds1201.GEIGER_LOW
                        : (radEffect.getAmplifier() >= 1 ? ModSounds1201.GEIGER_HIGH : ModSounds1201.GEIGER_MED);
                //? if >=1.19 {
                /*sm.play(new PositionedSoundInstance(sound, SoundCategory.PLAYERS, 0.30f, 1.0f,
                        com.ic2port.fabric.v114.util.Rand119.create(),
                        (float) player.x, (float) player.y, (float) player.z));
                *///?} else {
                sm.play(new PositionedSoundInstance(sound, SoundCategory.PLAYERS, 0.30f, 1.0f,
                        (float) player.x, (float) player.y, (float) player.z));
                //?}
            }

            // Active Nano Saber idle hum (tracks player smoothly)
            if (playersAudible && isSaberActive(player)) {
                if (saberLoop == null || saberLoop.isDone() || !sm.isPlaying(saberLoop)) {
                    saberLoop = new PlayerTrackingLoopSound(
                            player,
                            ModSounds1201.NANO_SABER_IDLE,
                            SoundCategory.PLAYERS,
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
            if (playersAudible && isJetpackAudioActive(player, client.options.keyJump.isPressed())) {
                if (jetpackLoop == null || jetpackLoop.isDone() || !sm.isPlaying(jetpackLoop)) {
                    jetpackLoop = new PlayerTrackingLoopSound(
                            player,
                            ModSounds1201.JETPACK_LOOP,
                            SoundCategory.PLAYERS,
                            () -> isJetpackAudioActive(player, client.options.keyJump.isPressed()),
                            () -> client.options.keyJump.isPressed() ? 0.35f : 0.18f,
                            () -> client.options.keyJump.isPressed() ? 1.0f : 0.82f);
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
                    if (m.isDone() || !sm.isPlaying(m)) {
                        it.remove();
                    }
                }
                if (ACTIVE_MACHINES.size() < MAX_ACTIVE_MACHINE_LOOPS) {
                    BlockPos origin = player.getBlockPos();
                    java.util.List<BlockPos> candidates = new java.util.ArrayList<BlockPos>();
                    for (BlockPos p : BlockPos.iterate(origin.add(-8, -4, -8), origin.add(8, 4, 8))) {
                        candidates.add(p.toImmutable());
                    }
                    candidates.sort(java.util.Comparator.comparingDouble(p -> p.getSquaredDistance(origin)));
                    for (BlockPos p : candidates) {
                        if (ACTIVE_MACHINES.size() >= MAX_ACTIVE_MACHINE_LOOPS) break;
                        if (ACTIVE_MACHINES.containsKey(p)) continue;
                        BlockState state = client.world.getBlockState(p);
                        SoundEvent sound = activeMachineSound(client.world, p, state);
                        if (sound != null) {
                            MachineLoopSound loop = new MachineLoopSound(player, client.world, p, sound);
                            ACTIVE_MACHINES.put(p, loop);
                            sm.play(loop);
                        }
                    }
                }
            }
        });
    }

    private static void stopAllLoops(MinecraftClient client) {
        SoundManager smCleanup = client.getSoundManager();
        if (jetpackLoop != null) { smCleanup.stop(jetpackLoop); jetpackLoop = null; }
        if (saberLoop != null) { smCleanup.stop(saberLoop); saberLoop = null; }
        for (MachineLoopSound m : ACTIVE_MACHINES.values()) smCleanup.stop(m);
        ACTIVE_MACHINES.clear();
        Ic2ClientPackets1201.clearBeams();
        lastWorld = null;
    }

    private static boolean isSaberActive(PlayerEntity player) {
        if (!player.isAlive()) return false;
        ItemStack main = player.getMainHandStack();
        ItemStack off = player.getOffHandStack();
        return (main.getItem() instanceof NanoSaberItem1201 && NanoSaberItem1201.isActive(main))
                || (off.getItem() instanceof NanoSaberItem1201 && NanoSaberItem1201.isActive(off));
    }

    private static boolean isJetpackAudioActive(PlayerEntity player, boolean jumpPressed) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator()
                || player.hasVehicle() || player.isFallFlying()) return false;
        ItemStack chest = player.getEquippedStack(EquipmentSlot.CHEST);
        if (!ElectricArmorItem1201.canUseJetpack(chest)) return false;
        if (jumpPressed && (chest.getItem() instanceof ElectricArmorItem1201 || ElectricArmorItem1201.isJetpackAttached(chest))) {
            String cid = ElectricArmorItem1201.effectiveJetpackId(chest);
            return player.y < ElectricArmorItem1201.jetpackCeiling(player.world, cid);
        }
        return ElectricArmorItem1201.isHoverMode(chest)
                && !player.onGround
                && !player.isTouchingWater()
                && !player.isInLava()
                && !player.isClimbing();
    }

    private static SoundEvent activeMachineSound(World world, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        String path = Reg119.BLOCK.getId(block).getPath();
        if (block instanceof ReactorBlock1201
                && (state.contains(Properties.LIT) && state.get(Properties.LIT))) {
            return ModSounds1201.NUCLEAR_REACTOR_LOOP;
        }
        boolean lit = state.contains(Properties.LIT) && state.get(Properties.LIT);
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

    private static final class PlayerTrackingLoopSound extends MovingSoundInstance {
        private final PlayerEntity player;
        private final BooleanSupplier keepPlaying;
        private final FloatSupplier volumeFn;
        private final FloatSupplier pitchFn;

        PlayerTrackingLoopSound(PlayerEntity player, SoundEvent sound, SoundCategory category,
                BooleanSupplier keepPlaying, FloatSupplier volumeFn, FloatSupplier pitchFn) {
            //? if >=1.19 {
            /*super(sound, category, SoundInstance.createRandom());
            *///?} else {
            super(sound, category);
            //?}
            this.player = player;
            this.keepPlaying = keepPlaying;
            this.volumeFn = volumeFn;
            this.pitchFn = pitchFn;
            this.repeat = true;
            this.repeatDelay = 0;
            this.x = (float) player.x;
            this.y = (float) player.y;
            this.z = (float) player.z;
            this.volume = volumeFn.getAsFloat();
            this.pitch = pitchFn.getAsFloat();
        }

        @Override
        public void tick() {
            if (player.removed || !player.isAlive() || !keepPlaying.getAsBoolean()) {
                this.done = true;
                return;
            }
            this.x = (float) player.x;
            this.y = (float) player.y;
            this.z = (float) player.z;
            this.volume = volumeFn.getAsFloat();
            this.pitch = pitchFn.getAsFloat();
        }
    }

    private static final class MachineLoopSound extends MovingSoundInstance {
        private static final int FADE_TICKS = 8;
        private final PlayerEntity player;
        private final World world;
        private final BlockPos pos;
        private final SoundEvent expectedSound;
        private int ageTicks;
        private int fadeOutTicks = -1;
        private boolean interrupted;

        MachineLoopSound(PlayerEntity player, World world, BlockPos pos, SoundEvent sound) {
            //? if >=1.19 {
            /*super(sound, SoundCategory.BLOCKS, SoundInstance.createRandom());
            *///?} else {
            super(sound, SoundCategory.BLOCKS);
            //?}
            this.player = player;
            this.world = world;
            this.pos = pos;
            this.expectedSound = sound;
            this.repeat = true;
            this.repeatDelay = 0;
            this.x = (float) (pos.getX() + 0.5);
            this.y = (float) (pos.getY() + 0.5);
            this.z = (float) (pos.getZ() + 0.5);
            this.volume = 0.04f;
            this.pitch = 1.0f;
        }

        @Override
        public void tick() {
            if (player.removed || !player.isAlive()
                    || MinecraftClient.getInstance().world != world) {
                this.done = true;
                return;
            }
            double distSq = player.squaredDistanceTo(this.x, this.y, this.z);
            if (distSq > 144.0) {
                this.done = true;
                return;
            }
            boolean stillRunning = distSq <= 100.0
                    && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, pos)
                    && activeMachineSound(world, pos, world.getBlockState(pos)) == expectedSound;
            if (!stillRunning && fadeOutTicks < 0) {
                fadeOutTicks = FADE_TICKS;
                if (!interrupted && ageTicks >= FADE_TICKS && distSq <= 100.0
                        && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, pos)
                        && expectedSound != ModSounds1201.NUCLEAR_REACTOR_LOOP) {
                    interrupted = true;
                    MinecraftClient.getInstance().getSoundManager().play(
                            new PositionedSoundInstance(ModSounds1201.INTERRUPT_ONE, SoundCategory.BLOCKS,
                                    0.22f, 1.0f, /*? >=1.19 {*//*com.ic2port.fabric.v114.util.Rand119.create(), *//*?}*/this.x, this.y, this.z));
                }
            } else if (stillRunning && fadeOutTicks >= 0) {
                fadeOutTicks = -1;
                interrupted = false;
            }
            float base = 0.26f / (float) Math.sqrt(Math.max(1, ACTIVE_MACHINES.size()));
            if (fadeOutTicks >= 0) {
                if (fadeOutTicks <= 0) {
                    this.done = true;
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
