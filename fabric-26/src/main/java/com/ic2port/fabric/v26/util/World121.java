package com.ic2port.fabric.v26.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Cross-version World/Entity helper across MC 26.x. */
public final class World121 {
    private World121() { }

    public static void updateNeighborsAlways(Level world, BlockPos pos, Block block) {
        world.updateNeighborsAt(pos, block, null);
    }

    public static Level entityWorld(Entity entity) {
        return entity.level();
    }

    public static Vec3 entityPos(Entity entity) {
        return entity.position();
    }

    public static BlockPos spawnPos(ServerLevel world) {
        return world.getRespawnData().pos();
    }

    public static int spawnProtectionRadius(MinecraftServer server) {
        return server instanceof net.minecraft.server.dedicated.DedicatedServer ds ? ds.spawnProtectionRadius() : 0;
    }

    public static EquipmentSlot slotForHand(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
    }

    public static int comparatorOutput(BlockState state, Level world, BlockPos pos, Direction direction) {
        return state.getAnalogOutputSignal(world, pos, direction);
    }

    public static boolean startRiding(Entity rider, Entity vehicle, boolean force) {
        return rider.startRiding(vehicle, force, true);
    }

    public static void markVelocityDirty(Entity entity) {
        entity.needsSync = true;
    }

    public static boolean hasOpPermission(net.minecraft.world.entity.player.Player player) {
        return player.permissions().hasPermission(new net.minecraft.server.permissions.Permission.HasCommandLevel(net.minecraft.server.permissions.PermissionLevel.GAMEMASTERS));
    }

    public static boolean isUltrawarm(Level world) {
        return Boolean.TRUE.equals(world.environmentAttributes().getDimensionValue(net.minecraft.world.attribute.EnvironmentAttributes.WATER_EVAPORATES));
    }

    public static boolean doEntityDrops(ServerLevel world) {
        return Boolean.TRUE.equals(world.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.ENTITY_DROPS));
    }

    public static boolean doTileDrops(ServerLevel world) {
        return Boolean.TRUE.equals(world.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.BLOCK_DROPS));
    }

    public static void giveBack(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack stack) {
        //? if <26.3 {
        player.getInventory().placeItemBackInInventory(stack);
        //? } else {
        /*player.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);*///? }
    }

    public static void dropItem(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack stack, boolean dropAround, boolean includeThrower) {
        //? if <26.3 {
        player.drop(stack, dropAround, includeThrower);
        //? } else {
        /*player.drop(stack, dropAround, net.minecraft.util.Prediction.SERVER_ONLY);*///? }
    }

    public static void dropItem(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack stack, boolean dropAround) {
        //? if <26.3 {
        player.drop(stack, dropAround);
        //? } else {
        /*player.drop(stack, dropAround, net.minecraft.util.Prediction.SERVER_ONLY);*///? }
    }

    public static int getInvuln(Entity entity) {
        //? if <26.3 {
        return entity.invulnerableTime;
        //? } else {
        /*return entity instanceof net.minecraft.world.entity.LivingEntity le ? le.damageCooldownTime : entity.getInvulnerableTime();*///? }
    }

    public static void setInvuln(Entity entity, int ticks) {
        //? if <26.3 {
        entity.invulnerableTime = ticks;
        //? } else {
        /*if (entity instanceof net.minecraft.world.entity.LivingEntity le) le.damageCooldownTime = ticks;
        else entity.setInvulnerableTime(ticks);*///? }
    }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    public static void rotatePose(com.mojang.blaze3d.vertex.PoseStack matrices, org.joml.Quaternionfc q) {
        //? if <26.3 {
        matrices.mulPose(q);
        //? } else {
        /*matrices.rotate(q);*///? }
    }

    public static net.minecraft.world.level.material.FluidState waterSource() {
        //? if <26.4 {
        return net.minecraft.world.level.material.Fluids.WATER.getSource(false);
        //? } else {
        /*return net.minecraft.world.level.material.Fluids.WATER.getSource();*///? }
    }

    public static net.minecraft.world.item.Item bucketItemOf(net.minecraft.world.level.material.Fluid fluid) {
        //? if <26.4 {
        return fluid.getBucket();
        //? } else {
        /*return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(fluid.getBucket());*///? }
    }

    public static boolean isSameFluid(net.minecraft.world.level.material.Fluid a, net.minecraft.world.level.material.Fluid b) {
        //? if <26.4 {
        return a.isSame(b);
        //? } else {
        /*return a == b;*///? }
    }

    public static int dyeColorRgb(net.minecraft.world.item.DyeColor color) {
        //? if <26.4 {
        return color == net.minecraft.world.item.DyeColor.WHITE ? 0xF9FFFE : color.getMapColor().col;
        //? } else {
        /*return switch (color) {
            case WHITE -> 0xF9FFFE;
            case ORANGE -> 0xF9801D;
            case MAGENTA -> 0xC74EBD;
            case LIGHT_BLUE -> 0x3AB3DA;
            case YELLOW -> 0xFED83D;
            case LIME -> 0x80C71F;
            case PINK -> 0xF38BAA;
            case GRAY -> 0x474F52;
            case LIGHT_GRAY -> 0x9D9D97;
            case CYAN -> 0x169C9C;
            case PURPLE -> 0x8932B8;
            case BLUE -> 0x3C44AA;
            case BROWN -> 0x835432;
            case GREEN -> 0x5E7C16;
            case RED -> 0xB02E26;
            case BLACK -> 0x1D1D21;
        };*///? }
    }
}
