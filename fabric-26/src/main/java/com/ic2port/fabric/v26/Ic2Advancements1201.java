package com.ic2port.fabric.v26;

import com.ic2port.fabric.v26.item.ChainsawItem1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.item.MiningLaserItem1201;
import com.ic2port.fabric.v26.special.ExplosiveEntity1201;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import java.util.List;
import java.util.Set;

/** Grants the 36 classic IC2 Experimental achievements via Minecraft 1.20.1 Fabric advancements. */
public final class Ic2Advancements1201 {
    public static final List<String> ALL_IDS = List.of(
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

    private static final Set<String> IC2_ORE_PATHS = Set.of(
            "copper_ore", "tin_ore", "deepslate_tin_ore", "lead_ore", "deepslate_lead_ore",
            "silver_ore", "deepslate_silver_ore", "uranium_ore", "deepslate_uranium_ore",
            "deepslate_iridium_ore"
    );

    private Ic2Advancements1201() { }

    public static void grant(ServerPlayer player, String id) {
        if (player == null || player.level().getServer() == null || id == null) return;
        var server = player.level().getServer();
        if (!"root".equals(id)) {
            grant(player, "root");
        }
        var adv = server.getAdvancements()
                .get(Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, id));
        if (adv == null) return;
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(adv);
        if (progress.isDone()) return;
        for (String criterion : progress.getRemainingCriteria()) {
            player.getAdvancements().award(adv, criterion);
        }
    }

    public static void grantNearby(ServerLevel world, BlockPos pos, double radius, String id) {
        if (world == null || pos == null || id == null) return;
        double rSq = radius * radius;
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.5;
        double cz = pos.getZ() + 0.5;
        for (ServerPlayer sp : world.players()) {
            if (sp.distanceToSqr(cx, cy, cz) <= rSq) {
                grant(sp, id);
            }
        }
    }

    public static void initialize() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayer sp)) return;
            Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            boolean isIc2Ore = Ic2PortFabric1201.MOD_ID.equals(blockId.getNamespace())
                    && IC2_ORE_PATHS.contains(blockId.getPath());
            if (isIc2Ore || state.is(Blocks.COPPER_ORE) || state.is(Blocks.DEEPSLATE_COPPER_ORE)) {
                grant(sp, "mine_ore");
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof Creeper
                    && source.getEntity() instanceof ServerPlayer sp
                    && source.getDirectEntity() == sp
                    && sp.getMainHandItem().getItem() instanceof ChainsawItem1201) {
                grant(sp, "kill_creeper_chainsaw");
            }
            if (entity instanceof EnderDragon
                    && source.getEntity() instanceof ServerPlayer sp
                    && source.is(Ic2DamageTypes1201.MINING_LASER)) {
                grant(sp, "kill_dragon_mining_laser");
            }
            if (entity instanceof ServerPlayer sp) {
                ExplosiveEntity1201 exp = source.getDirectEntity() instanceof ExplosiveEntity1201 e ? e
                        : source.getEntity() instanceof ExplosiveEntity1201 e ? e : null;
                if (exp != null && (exp.isNuke() || exp.power() >= 16.0f) && sp.getUUID().equals(exp.placerUuid())) {
                    grant(sp, "die_from_own_nuke");
                }
                if ((source.is(DamageTypes.STARVE) || source.is(DamageTypes.DROWN))
                        && sp.getItemBySlot(EquipmentSlot.HEAD).is(ModItems1201.byId("quantum_helmet"))) {
                    grant(sp, "starve_with_qhelmet");
                }
                if (source.is(DamageTypes.FALL) || source.is(DamageTypes.FLY_INTO_WALL)) {
                    ItemStack chest = sp.getItemBySlot(EquipmentSlot.CHEST);
                    String chestPath = BuiltInRegistries.ITEM.getKey(chest.getItem()).getPath();
                    if (chestPath.contains("jetpack") || ElectricArmorItem1201.isJetpackAttached(chest)) {
                        grant(sp, "fall_with_jetpack");
                    }
                }
            }
        });
    }
}
