package com.ic2port.fabric.v114;

import com.ic2port.fabric.v114.item.ChainsawItem1201;
import com.ic2port.fabric.v114.item.ElectricArmorItem1201;
import com.ic2port.fabric.v114.item.MiningLaserItem1201;
import com.ic2port.fabric.v114.special.ExplosiveEntity1201;
//? if >=1.19 {
/*import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
*///?}
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.advancement.Advancement;
import net.minecraft.advancement.AdvancementProgress;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import com.ic2port.fabric.v114.util.Damage119;
//? if >=1.19.4 {
/*import net.minecraft.entity.damage.DamageTypes;
*///?}
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.item.ItemStack;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Set;

/** Grants the 36 classic IC2 Experimental achievements via Minecraft 1.20.1 Fabric advancements. */
public final class Ic2Advancements1201 {
    public static final List<String> ALL_IDS = com.ic2port.fabric.v114.util.Col116.listOf(
            "root",
            "mine_ore",
            "acquire_resin",
            "build_cable",
            "get_zapped",
            "build_generator",
            "explode_machine",
            "acquire_refined_iron",
            "build_macerator",
            "build_coal_diamond",
            "build_elec_furnace",
            "build_ind_furnace",
            "build_compressor",
            "compress_uranium",
            "die_from_own_nuke",
            "build_extractor",
            "build_batbox",
            "build_chainsaw",
            "kill_creeper_chainsaw",
            "build_drill",
            "build_ddrill",
            "build_idrill",
            "build_jetpack",
            "fall_with_jetpack",
            "build_mfe",
            "build_mining_laser",
            "kill_dragon_mining_laser",
            "build_mass_fab",
            "acquire_matter",
            "replicate_object",
            "build_qarmor",
            "starve_with_qhelmet",
            "build_mfs",
            "build_teleporter",
            "teleport_far_away",
            "build_terraformer",
            "terraform_end_cultivation"
    );

    private static final Set<String> IC2_ORE_PATHS = com.ic2port.fabric.v114.util.Col116.setOf(
            "copper_ore", "tin_ore", "lead_ore", "silver_ore", "uranium_ore"
    );

    private Ic2Advancements1201() { }

    public static void grant(ServerPlayerEntity player, String id) {
        if (player == null || player.getServer() == null || id == null) return;
        if (!"root".equals(id)) {
            grant(player, "root");
        }
        Advancement adv = player.getServer().getAdvancementManager()
                .get(new Identifier(Ic2PortFabric1201.MOD_ID, id));
        if (adv == null) return;
        AdvancementProgress progress = player.getAdvancementTracker().getProgress(adv);
        if (progress.isDone()) return;
        for (String criterion : progress.getUnobtainedCriteria()) {
            player.getAdvancementTracker().grantCriterion(adv, criterion);
        }
    }

    public static void grantNearby(ServerWorld world, BlockPos pos, double radius, String id) {
        if (world == null || pos == null || id == null) return;
        double rSq = radius * radius;
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.5;
        double cz = pos.getZ() + 0.5;
        for (ServerPlayerEntity sp : world.getPlayers()) {
            if (sp.squaredDistanceTo(cx, cy, cz) <= rSq) {
                grant(sp, id);
            }
        }
    }

    public static void initialize() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayerEntity)) return; ServerPlayerEntity sp = (ServerPlayerEntity) (player); 
            Identifier blockId = Reg119.BLOCK.getId(state.getBlock());
            boolean isIc2Ore = Ic2PortFabric1201.MOD_ID.equals(blockId.getNamespace())
                    && IC2_ORE_PATHS.contains(blockId.getPath());
            if (isIc2Ore || com.ic2port.fabric.v114.util.Misc116.isOf(state, com.ic2port.fabric.v114.ModBlocks1201.blockById("copper_ore"))) {
                grant(sp, "mine_ore");
            }
        });

        //? if >=1.19 {
        /*ServerLivingEntityEvents.AFTER_DEATH.register(Ic2Advancements1201::onEntityDeath);
        *///?}
    }

    public static void onEntityDeath(net.minecraft.entity.LivingEntity entity,
            net.minecraft.entity.damage.DamageSource source) {
            if (entity instanceof CreeperEntity
                    && source.getAttacker() instanceof ServerPlayerEntity
                    && source.getSource() == source.getAttacker()
                    && ((ServerPlayerEntity) (source.getAttacker())).getMainHandStack().getItem() instanceof ChainsawItem1201) { ServerPlayerEntity sp = (ServerPlayerEntity) (source.getAttacker()); 
                grant(sp, "kill_creeper_chainsaw");
            }
            if (entity instanceof EnderDragonEntity
                    && source.getAttacker() instanceof ServerPlayerEntity
                    && source.getSource() == source.getAttacker()
                    && ((ServerPlayerEntity) (source.getAttacker())).getMainHandStack().getItem() instanceof MiningLaserItem1201) { ServerPlayerEntity sp = (ServerPlayerEntity) (source.getAttacker()); 
                grant(sp, "kill_dragon_mining_laser");
            }
            if (entity instanceof ServerPlayerEntity) { ServerPlayerEntity sp = (ServerPlayerEntity) (entity); 
                ExplosiveEntity1201 exp = source.getSource() instanceof ExplosiveEntity1201 ? (ExplosiveEntity1201) source.getSource()
                        : source.getAttacker() instanceof ExplosiveEntity1201 ? (ExplosiveEntity1201) source.getAttacker() : null;
                if (exp != null && (exp.isNuke() || exp.power() >= 16.0f) && sp.getUuid().equals(exp.placerUuid())) {
                    grant(sp, "die_from_own_nuke");
                }
                if ((Damage119.isStarve(source) || Damage119.isDrown(source))
                        && com.ic2port.fabric.v114.util.Misc116.isOf(sp.getEquippedStack(EquipmentSlot.HEAD), ModItems1201.byId("quantum_helmet"))) {
                    grant(sp, "starve_with_qhelmet");
                }
                if (Damage119.isExactFall(source) || Damage119.isFlyIntoWall(source)) {
                    ItemStack chest = sp.getEquippedStack(EquipmentSlot.CHEST);
                    String chestPath = Reg119.ITEM.getId(chest.getItem()).getPath();
                    if (chestPath.contains("jetpack") || ElectricArmorItem1201.isJetpackAttached(chest)) {
                        grant(sp, "fall_with_jetpack");
                    }
                }
            }
    }
}
