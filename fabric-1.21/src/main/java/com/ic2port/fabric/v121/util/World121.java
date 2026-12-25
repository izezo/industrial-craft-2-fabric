package com.ic2port.fabric.v121.util;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Cross-version World/Entity helper across MC 1.21.x. */
public final class World121 {
    private World121() { }

    public static void updateNeighborsAlways(World world, BlockPos pos, Block block) {
        //? if <1.21.5 {
        world.updateNeighborsAlways(pos, block);
        //? } else {
        /*world.updateNeighborsAlways(pos, block, null);*/
        //? }
    }

    public static World entityWorld(Entity entity) {
        //? if <1.21.9 {
        return entity.getWorld();
        //? } else {
        /*return entity.getEntityWorld();*/
        //? }
    }

    public static Vec3d entityPos(Entity entity) {
        //? if <1.21.9 {
        return entity.getPos();
        //? } else {
        /*return entity.getEntityPos();*/
        //? }
    }

    public static BlockPos spawnPos(ServerWorld world) {
        //? if <1.21.9 {
        return world.getSpawnPos();
        //? } else {
        /*return world.getSpawnPoint().getPos();*/
        //? }
    }

    public static int spawnProtectionRadius(MinecraftServer server) {
        //? if <1.21.9 {
        return server.getSpawnProtectionRadius();
        //? } else {
        /*return server instanceof net.minecraft.server.dedicated.MinecraftDedicatedServer ds ? ds.getSpawnProtectionRadius() : 0;*/
        //? }
    }

    public static EquipmentSlot slotForHand(Hand hand) {
        return hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
    }

    public static int comparatorOutput(BlockState state, World world, BlockPos pos, Direction direction) {
        //? if <1.21.9 {
        return state.getComparatorOutput(world, pos);
        //? } else {
        /*return state.getComparatorOutput(world, pos, direction);*/
        //? }
    }

    public static boolean startRiding(Entity rider, Entity vehicle, boolean force) {
        //? if <1.21.9 {
        return rider.startRiding(vehicle, force);
        //? } else {
        /*return rider.startRiding(vehicle, force, true);*/
        //? }
    }

    public static void markVelocityDirty(Entity entity) {
        //? if <1.21.11 {
        entity.velocityModified = true;
        //? } else {
        /*entity.velocityDirty = true;*/
        //? }
    }

    public static boolean hasOpPermission(net.minecraft.entity.player.PlayerEntity player) {
        //? if <1.21.11 {
        return player.hasPermissionLevel(2);
        //? } else {
        /*return player.getPermissions().hasPermission(new net.minecraft.command.permission.Permission.Level(net.minecraft.command.permission.PermissionLevel.GAMEMASTERS));*/
        //? }
    }

    public static boolean isUltrawarm(World world) {
        //? if <1.21.11 {
        return world.getDimension().ultrawarm();
        //? } else {
        /*return Boolean.TRUE.equals(world.getEnvironmentAttributes().getAttributeValue(net.minecraft.world.attribute.EnvironmentAttributes.WATER_EVAPORATES_GAMEPLAY));*/
        //? }
    }

    public static boolean doEntityDrops(ServerWorld world) {
        //? if <1.21.11 {
        return world.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_ENTITY_DROPS);
        //? } else {
        /*return Boolean.TRUE.equals(world.getGameRules().getValue(net.minecraft.world.rule.GameRules.ENTITY_DROPS));*/
        //? }
    }

    public static boolean doTileDrops(ServerWorld world) {
        //? if <1.21.11 {
        return world.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_TILE_DROPS);
        //? } else {
        /*return Boolean.TRUE.equals(world.getGameRules().getValue(net.minecraft.world.rule.GameRules.DO_TILE_DROPS));*/
        //? }
    }
}
