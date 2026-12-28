package com.ic2port.fabric.v26.special;

import com.ic2port.fabric.v26.ModItems1201;
import net.minecraft.world.level.block.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.*;
import net.minecraft.core.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.ic2port.fabric.v26.ModBlocks1201;
import java.util.UUID;

/** Real registry/world regressions for the special-content slice. */
public final class SpecialSelfTest1201 {
    private static void check(boolean value, String label) { if (!value) throw new IllegalStateException("special: " + label); }
    private static SpecialMachineBlockEntity1201 place(ServerLevel world, BlockPos pos, String id) {
        world.getChunk(pos); world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        world.setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("ic2port", id)).defaultBlockState());
        check(world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201, id + " entity");
        return (SpecialMachineBlockEntity1201) world.getBlockEntity(pos);
    }
    public static void run(ServerLevel world, BlockPos origin) {
        Player owner = new Player(
                world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "shop_owner")
        ) {
            { net.minecraft.core.BlockPos _bp = origin; setPos(_bp.getX() + 0.5, _bp.getY(), _bp.getZ() + 0.5); setYRot(0); }
            public boolean isSpectator() { return false; } public boolean isCreative() { return false; }
 @Override public net.minecraft.world.level.GameType gameMode() { return (false) ? net.minecraft.world.level.GameType.CREATIVE : net.minecraft.world.level.GameType.SURVIVAL; }
        };
        Player buyer = new Player(
                world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "shop_buyer")
        ) {
            { net.minecraft.core.BlockPos _bp = origin; setPos(_bp.getX() + 0.5, _bp.getY(), _bp.getZ() + 0.5); setYRot(0); }
            public boolean isSpectator() { return false; } public boolean isCreative() { return false; }
 @Override public net.minecraft.world.level.GameType gameMode() { return (false) ? net.minecraft.world.level.GameType.CREATIVE : net.minecraft.world.level.GameType.SURVIVAL; }
        };
        owner.setPos(Vec3.atCenterOf(origin)); buyer.setPos(Vec3.atCenterOf(origin));
        SpecialMachineBlockEntity1201 shop = place(world, origin, "trade_o_mat"); shop.claim(owner);
        shop.setItem(0, new ItemStack(Items.EMERALD, 2)); shop.setItem(1, new ItemStack(Items.DIAMOND)); shop.setItem(2, new ItemStack(Items.DIAMOND, 3));
        buyer.getInventory().setItem(0, new ItemStack(Items.EMERALD, 4));
        check(shop.trade(buyer), "trade success");
        check(buyer.getInventory().countItem(Items.EMERALD) == 2 && buyer.getInventory().countItem(Items.DIAMOND) == 1
                && shop.getItem(2).getCount() == 2 && shop.getItem(14).getCount() == 2, "trade conservation");
        check(shop.getItem(0).getCount() == 2 && shop.getItem(1).getCount() == 1, "templates preserved");
        buyer.getInventory().clearContent(); check(!shop.trade(buyer) && shop.getItem(2).getCount() == 2, "no payment rollback");
        buyer.getInventory().setItem(0, new ItemStack(Items.EMERALD, 4));
        for (int i = 14; i < 27; i++) shop.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        check(!shop.trade(buyer) && buyer.getInventory().countItem(Items.EMERALD) == 4, "full proceeds rollback");
        for (int i = 14; i < 27; i++) shop.setItem(i, ItemStack.EMPTY);
        for (int i = 0; i < 36; i++) buyer.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        buyer.getInventory().setItem(0, new ItemStack(Items.EMERALD, 4));
        check(!shop.trade(buyer) && shop.getItem(2).getCount() == 2, "full buyer rollback");
        buyer.getInventory().setItem(0, new ItemStack(Items.EMERALD, 2));
        check(shop.trade(buyer), "payment frees product slot");
        check(!shop.trade(owner), "owner cannot buy own trade");
        check(!shop.canPlaceItemThroughFace(0, new ItemStack(Items.STONE), Direction.UP) && !shop.canTakeItemThroughFace(2, shop.getItem(2), Direction.DOWN), "template and stock automation locked");
        check(shop.canPlaceItemThroughFace(3, shop.getItem(1), Direction.UP), "stock automation");
        CompoundTag saved = shop.saveWithoutMetadata(world.registryAccess()); com.ic2port.fabric.v26.util.View121.readBlockEntity(shop, saved, world.registryAccess());
        check(shop.ownedBy(owner) && shop.getItem(2).getCount() == 1, "shop persistence");
        check(shop.energyNode().accept(512) == 0, "shop does not drain EU");
        var customerScreen = new SpecialScreenHandler1201(1, buyer.getInventory(), shop);
        check(customerScreen.isCustomer() && !customerScreen.getSlot(0).mayPickup(buyer)
                && !customerScreen.getSlot(1).mayPlace(new ItemStack(Items.STONE))
                && !customerScreen.getSlot(2).isActive(), "customer templates read-only and stock hidden");
        check(customerScreen.quickMoveStack(buyer, 0).isEmpty(), "customer cannot shift-take templates");

        var safe = place(world, origin.offset(2, 0, 0), "personal_safe"); safe.claim(owner); safe.setItem(0, new ItemStack(Items.DIAMOND, 7));
        check(safe.stillValid(owner) && !safe.stillValid(buyer) && safe.getSlotsForFace(Direction.UP).length == 0, "safe authorization and automation");
        com.ic2port.fabric.v26.util.View121.readBlockEntity(safe, safe.saveWithoutMetadata(world.registryAccess()), world.registryAccess()); check(safe.ownedBy(owner) && safe.getItem(0).getCount() == 7, "safe persistence");
        ItemStack packed = new ItemStack(safe.getBlockState().getBlock());
        com.ic2port.fabric.v26.util.ItemNbt1206.setBlockEntityNbt(packed, ModBlocks1201.SPECIAL_ENTITY, safe.saveWithoutMetadata(world.registryAccess()));
        safe.clearContent();
        check(BlockItem.updateCustomBlockEntityTag(world, owner, safe.getBlockPos(), packed)
                && safe.ownedBy(owner) && safe.getItem(0).getCount() == 7, "safe item NBT placement restores owner and contents");

        BlockPos a = origin.offset(0, 0, 5), b = a.east(8);
        var source = place(world, a, "teleporter"); var target = place(world, b, "teleporter");
        source.link(b); target.link(a);
        world.setBlockAndUpdate(b.above(), Blocks.AIR.defaultBlockState()); world.setBlockAndUpdate(b.above(2), Blocks.AIR.defaultBlockState());
        //? if <26.2 {
        var pig = EntityType.PIG.create(world, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        //? } else {
        /*var pig = net.minecraft.world.entity.EntityTypes.PIG.create(world, net.minecraft.world.entity.EntitySpawnReason.COMMAND);*///? }
        pig.setPos(Vec3.atBottomCenterOf(a.above()));
        check(!source.teleport(pig), "unpowered teleporter"); source.energy.buffer().setStored(100_000);
        world.setBlockAndUpdate(b.above(), Blocks.STONE.defaultBlockState()); check(!source.teleport(pig) && source.energy.buffer().stored() == 100_000, "blocked landing no debit");
        world.setBlockAndUpdate(b.above(), Blocks.AIR.defaultBlockState());
        for (int t = 0; t < 20; t++) SpecialMachineBlockEntity1201.tick(world, a, world.getBlockState(a), source);
        check(source.teleport(pig) && pig.blockPosition().equals(b.above()), "entity teleported");
        long expectedStored = 100_000L - SpecialMachineBlockEntity1201.teleportCost(8.0, 500);
        check(source.energy.buffer().stored() == expectedStored && !target.teleport(pig), "distance cost and bounce cooldown");
        com.ic2port.fabric.v26.util.View121.readBlockEntity(source, source.saveWithoutMetadata(world.registryAccess()), world.registryAccess()); check(b.equals(source.target()) && source.energy.buffer().stored() == expectedStored, "teleporter persistence");
        pig.discard();
        var itemEnt = new ItemEntity(world, a.getX() + 0.5, a.getY() + 1.0, a.getZ() + 0.5, new ItemStack(Items.DIAMOND));
        world.addFreshEntity(itemEnt);
        check(!source.teleport(itemEnt), "teleporter cooldown blocks immediate second warp");
        itemEnt.discard();

        var terraformer = place(world, origin.offset(0, 0, 12), "terraformer");
        String[] programs = {"cultivation", "irrigation", "chilling", "freezing", "desertification", "heating", "flatification", "mushroom"};
        for (String program : programs) {
            BlockPos p = terraformer.getBlockPos().offset(-8, program.equals("flatification") ? 1 : -4, -8);
            BlockState input = switch (program) { case "irrigation" -> Blocks.SAND.defaultBlockState(); case "chilling", "freezing" -> Blocks.WATER.defaultBlockState(); default -> Blocks.DIRT.defaultBlockState(); };
            world.getChunk(p); world.setBlockAndUpdate(p, input); world.setBlockAndUpdate(p.above(), Blocks.AIR.defaultBlockState());
            if (program.equals("mushroom")) world.setBlockAndUpdate(p.above(2), Blocks.STONE.defaultBlockState());
            CompoundTag nbt = terraformer.saveWithoutMetadata(world.registryAccess()); nbt.putInt("cursor", program.equals("flatification") ? 5 * 289 : 0); com.ic2port.fabric.v26.util.View121.readBlockEntity(terraformer, nbt, world.registryAccess());
            terraformer.setItem(0, new ItemStack(ModItems1201.byId("tfbp_" + program))); terraformer.energy.buffer().setStored(0);
            check(!terraformer.terraform(world) && world.getBlockState(p).equals(input), "terraform requires energy");
            nbt = terraformer.saveWithoutMetadata(world.registryAccess()); nbt.putInt("cursor", program.equals("flatification") ? 5 * 289 : 0); com.ic2port.fabric.v26.util.View121.readBlockEntity(terraformer, nbt, world.registryAccess());
            terraformer.energy.buffer().setStored(1000);
            check(terraformer.terraform(world) && terraformer.energy.buffer().stored() == 500, "program " + program);
        }

        BlockPos cablePos = origin.offset(3, 0, 12); world.setBlockAndUpdate(cablePos, ModBlocks1201.CABLE.defaultBlockState());
        var cable = (CableAppearance1201) world.getBlockEntity(cablePos); cable.color = 0x123456; cable.cover = Blocks.STONE.defaultBlockState(); com.ic2port.fabric.v26.util.View121.readBlockEntity(cable, cable.saveWithoutMetadata(world.registryAccess()), world.registryAccess());
        check(cable.color == 0x123456 && cable.cover.is(Blocks.STONE), "cable decoration persistence");
        for (String id : new String[]{"industrial_tnt", "itnt", "nuke", "dynamite", "fluid_dynamite"}) {
            BlockPos p = origin.offset(0, 0, 20); world.setBlockAndUpdate(p, BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("ic2port", id)).defaultBlockState());
            check(world.getBlockState(p).getBlock() instanceof ExplosiveBlock1201, "functional explosive " + id);
            if (id.equals("nuke") && world.getBlockEntity(p) instanceof NukeBlockEntity1201 nukeBe) {
                nukeBe.setItem(NukeBlockEntity1201.EXPLOSIVE_SLOT,
                        new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("ic2port:industrial_tnt")), 16));
            }
            ((ExplosiveBlock1201) world.getBlockState(p).getBlock()).prime(world, p, false);
            check(world.isEmptyBlock(p), "explosive priming removes block");
            for (ExplosiveEntity1201 explosive : world.getEntitiesOfClass(ExplosiveEntity1201.class, new AABB(p).inflate(3), e -> true)) {
                check(id.equals("nuke") ? (explosive.isNuke() && explosive.power() > 10.0f)
                        : explosive.power() == (id.contains("dynamite") ? 2.0f : 5.5f), "explosion strength");
                explosive.discard();
            }
        }
        var explosive = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world);
        explosive.configure(5, 17, true); explosive.setPos(Vec3.atCenterOf(origin.offset(0, 0, 25)));
        CompoundTag explosiveNbt = new CompoundTag(); com.ic2port.fabric.v26.util.View121.writeEntity(explosive, explosiveNbt);
        var reloaded = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world); com.ic2port.fabric.v26.util.View121.readEntity(reloaded, explosiveNbt);
        check(reloaded.power() == 5 && reloaded.sticky() && reloaded.getFuse() == 17, "explosive persistence");
        reloaded.tick(); check(reloaded.getFuse() == 16 && com.ic2port.fabric.v26.util.World121.entityPos(reloaded).equals(com.ic2port.fabric.v26.util.World121.entityPos(explosive)), "sticky charge fixed");
        world.setBlockAndUpdate(reloaded.blockPosition(), Blocks.DIRT.defaultBlockState()); reloaded.configure(2, 1, true); reloaded.tick();
        check(reloaded.isRemoved() && !world.getBlockState(explosive.blockPosition()).is(Blocks.DIRT), "fuse creates world explosion");
        var loot = world.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("ic2port", "gameplay/scrap_box")));
        for (int i = 0; i < 30; i++) {
            var result = loot.getRandomItems(new LootParams.Builder(world)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(origin))
                    .create(LootContextParamSets.CHEST));
            check(result.size() == 1 && !result.get(0).isEmpty(), "weighted scrap loot");
        }
        System.out.println("ic2port selftest: special machines, trades, safe, 8 TFBPs, cables, explosives and scrap loot PASS");
    }
}
