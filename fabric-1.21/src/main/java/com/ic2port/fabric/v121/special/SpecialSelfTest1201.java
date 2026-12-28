package com.ic2port.fabric.v121.special;

import com.ic2port.fabric.v121.ModItems1201;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import com.ic2port.fabric.v121.ModBlocks1201;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import java.util.UUID;

/** Real registry/world regressions for the special-content slice. */
public final class SpecialSelfTest1201 {
    private static void check(boolean value, String label) { if (!value) throw new IllegalStateException("special: " + label); }
    private static SpecialMachineBlockEntity1201 place(ServerWorld world, BlockPos pos, String id) {
        world.getChunk(pos); world.setBlockState(pos, Blocks.AIR.getDefaultState());
        world.setBlockState(pos, Registries.BLOCK.get(Identifier.of("ic2port", id)).getDefaultState());
        check(world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201, id + " entity");
        return (SpecialMachineBlockEntity1201) world.getBlockEntity(pos);
    }
    public static void run(ServerWorld world, BlockPos origin) {
        PlayerEntity owner = new PlayerEntity(
                //? if <1.21.6 {
                world, origin, 0, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "shop_owner")
                //? } else {
                /*world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "shop_owner")*/
                //? }
        ) {
            //? if >=1.21.6 {
            /*{ net.minecraft.util.math.BlockPos _bp = origin; setPosition(_bp.getX() + 0.5, _bp.getY(), _bp.getZ() + 0.5); setYaw(0); }*/
            //? }
            public boolean isSpectator() { return false; } public boolean isCreative() { return false; }
 //? if >=1.21.5 {
 /*@Override public net.minecraft.world.GameMode getGameMode() { return (false) ? net.minecraft.world.GameMode.CREATIVE : net.minecraft.world.GameMode.SURVIVAL; }*/
 //? }
        };
        PlayerEntity buyer = new PlayerEntity(
                //? if <1.21.6 {
                world, origin, 0, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "shop_buyer")
                //? } else {
                /*world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "shop_buyer")*/
                //? }
        ) {
            //? if >=1.21.6 {
            /*{ net.minecraft.util.math.BlockPos _bp = origin; setPosition(_bp.getX() + 0.5, _bp.getY(), _bp.getZ() + 0.5); setYaw(0); }*/
            //? }
            public boolean isSpectator() { return false; } public boolean isCreative() { return false; }
 //? if >=1.21.5 {
 /*@Override public net.minecraft.world.GameMode getGameMode() { return (false) ? net.minecraft.world.GameMode.CREATIVE : net.minecraft.world.GameMode.SURVIVAL; }*/
 //? }
        };
        owner.setPosition(Vec3d.ofCenter(origin)); buyer.setPosition(Vec3d.ofCenter(origin));
        SpecialMachineBlockEntity1201 shop = place(world, origin, "trade_o_mat"); shop.claim(owner);
        shop.setStack(0, new ItemStack(Items.EMERALD, 2)); shop.setStack(1, new ItemStack(Items.DIAMOND)); shop.setStack(2, new ItemStack(Items.DIAMOND, 3));
        buyer.getInventory().setStack(0, new ItemStack(Items.EMERALD, 4));
        check(shop.trade(buyer), "trade success");
        check(buyer.getInventory().count(Items.EMERALD) == 2 && buyer.getInventory().count(Items.DIAMOND) == 1
                && shop.getStack(2).getCount() == 2 && shop.getStack(14).getCount() == 2, "trade conservation");
        check(shop.getStack(0).getCount() == 2 && shop.getStack(1).getCount() == 1, "templates preserved");
        buyer.getInventory().clear(); check(!shop.trade(buyer) && shop.getStack(2).getCount() == 2, "no payment rollback");
        buyer.getInventory().setStack(0, new ItemStack(Items.EMERALD, 4));
        for (int i = 14; i < 27; i++) shop.setStack(i, new ItemStack(Items.COBBLESTONE, 64));
        check(!shop.trade(buyer) && buyer.getInventory().count(Items.EMERALD) == 4, "full proceeds rollback");
        for (int i = 14; i < 27; i++) shop.setStack(i, ItemStack.EMPTY);
        for (int i = 0; i < 36; i++) buyer.getInventory().setStack(i, new ItemStack(Items.COBBLESTONE, 64));
        buyer.getInventory().setStack(0, new ItemStack(Items.EMERALD, 4));
        check(!shop.trade(buyer) && shop.getStack(2).getCount() == 2, "full buyer rollback");
        buyer.getInventory().setStack(0, new ItemStack(Items.EMERALD, 2));
        check(shop.trade(buyer), "payment frees product slot");
        check(!shop.trade(owner), "owner cannot buy own trade");
        check(!shop.canInsert(0, new ItemStack(Items.STONE), Direction.UP) && !shop.canExtract(2, shop.getStack(2), Direction.DOWN), "template and stock automation locked");
        check(shop.canInsert(3, shop.getStack(1), Direction.UP), "stock automation");
        NbtCompound saved = shop.createNbt(world.getRegistryManager()); com.ic2port.fabric.v121.util.View121.readBlockEntity(shop, saved, world.getRegistryManager());
        check(shop.ownedBy(owner) && shop.getStack(2).getCount() == 1, "shop persistence");
        check(shop.energyNode().accept(512) == 0, "shop does not drain EU");
        var customerScreen = new SpecialScreenHandler1201(1, buyer.getInventory(), shop);
        check(customerScreen.isCustomer() && !customerScreen.getSlot(0).canTakeItems(buyer)
                && !customerScreen.getSlot(1).canInsert(new ItemStack(Items.STONE))
                && !customerScreen.getSlot(2).isEnabled(), "customer templates read-only and stock hidden");
        check(customerScreen.quickMove(buyer, 0).isEmpty(), "customer cannot shift-take templates");

        var safe = place(world, origin.add(2, 0, 0), "personal_safe"); safe.claim(owner); safe.setStack(0, new ItemStack(Items.DIAMOND, 7));
        check(safe.canPlayerUse(owner) && !safe.canPlayerUse(buyer) && safe.getAvailableSlots(Direction.UP).length == 0, "safe authorization and automation");
        com.ic2port.fabric.v121.util.View121.readBlockEntity(safe, safe.createNbt(world.getRegistryManager()), world.getRegistryManager()); check(safe.ownedBy(owner) && safe.getStack(0).getCount() == 7, "safe persistence");
        ItemStack packed = new ItemStack(safe.getCachedState().getBlock());
        com.ic2port.fabric.v121.util.ItemNbt1206.setBlockEntityNbt(packed, ModBlocks1201.SPECIAL_ENTITY, safe.createNbt(world.getRegistryManager()));
        safe.clear();
        check(BlockItem.writeNbtToBlockEntity(world, owner, safe.getPos(), packed)
                && safe.ownedBy(owner) && safe.getStack(0).getCount() == 7, "safe item NBT placement restores owner and contents");

        BlockPos a = origin.add(0, 0, 5), b = a.east(8);
        var source = place(world, a, "teleporter"); var target = place(world, b, "teleporter");
        source.link(b); target.link(a);
        world.setBlockState(b.up(), Blocks.AIR.getDefaultState()); world.setBlockState(b.up(2), Blocks.AIR.getDefaultState());
        //? if <1.21.2 {
        var pig = EntityType.PIG.create(world);
        //? } else {
        /*var pig = EntityType.PIG.create(world, net.minecraft.entity.SpawnReason.COMMAND);*/
        //? }
        pig.setPosition(Vec3d.ofBottomCenter(a.up()));
        check(!source.teleport(pig), "unpowered teleporter"); source.energy.buffer().setStored(100_000);
        world.setBlockState(b.up(), Blocks.STONE.getDefaultState()); check(!source.teleport(pig) && source.energy.buffer().stored() == 100_000, "blocked landing no debit");
        world.setBlockState(b.up(), Blocks.AIR.getDefaultState());
        for (int t = 0; t < 20; t++) SpecialMachineBlockEntity1201.tick(world, a, world.getBlockState(a), source);
        check(source.teleport(pig) && pig.getBlockPos().equals(b.up()), "entity teleported");
        long expectedStored = 100_000L - SpecialMachineBlockEntity1201.teleportCost(8.0, 500);
        check(source.energy.buffer().stored() == expectedStored && !target.teleport(pig), "distance cost and bounce cooldown");
        com.ic2port.fabric.v121.util.View121.readBlockEntity(source, source.createNbt(world.getRegistryManager()), world.getRegistryManager()); check(b.equals(source.target()) && source.energy.buffer().stored() == expectedStored, "teleporter persistence");
        pig.discard();
        var itemEnt = new ItemEntity(world, a.getX() + 0.5, a.getY() + 1.0, a.getZ() + 0.5, new ItemStack(Items.DIAMOND));
        world.spawnEntity(itemEnt);
        check(!source.teleport(itemEnt), "teleporter cooldown blocks immediate second warp");
        itemEnt.discard();

        var terraformer = place(world, origin.add(0, 0, 12), "terraformer");
        String[] programs = {"cultivation", "irrigation", "chilling", "freezing", "desertification", "heating", "flatification", "mushroom"};
        for (String program : programs) {
            BlockPos p = terraformer.getPos().add(-8, program.equals("flatification") ? 1 : -4, -8);
            BlockState input = switch (program) { case "irrigation" -> Blocks.SAND.getDefaultState(); case "chilling", "freezing" -> Blocks.WATER.getDefaultState(); default -> Blocks.DIRT.getDefaultState(); };
            world.getChunk(p); world.setBlockState(p, input); world.setBlockState(p.up(), Blocks.AIR.getDefaultState());
            if (program.equals("mushroom")) world.setBlockState(p.up(2), Blocks.STONE.getDefaultState());
            NbtCompound nbt = terraformer.createNbt(world.getRegistryManager()); nbt.putInt("cursor", program.equals("flatification") ? 5 * 289 : 0); com.ic2port.fabric.v121.util.View121.readBlockEntity(terraformer, nbt, world.getRegistryManager());
            terraformer.setStack(0, new ItemStack(ModItems1201.byId("tfbp_" + program))); terraformer.energy.buffer().setStored(0);
            check(!terraformer.terraform(world) && world.getBlockState(p).equals(input), "terraform requires energy");
            nbt = terraformer.createNbt(world.getRegistryManager()); nbt.putInt("cursor", program.equals("flatification") ? 5 * 289 : 0); com.ic2port.fabric.v121.util.View121.readBlockEntity(terraformer, nbt, world.getRegistryManager());
            terraformer.energy.buffer().setStored(1000);
            check(terraformer.terraform(world) && terraformer.energy.buffer().stored() == 500, "program " + program);
        }

        BlockPos cablePos = origin.add(3, 0, 12); world.setBlockState(cablePos, ModBlocks1201.CABLE.getDefaultState());
        var cable = (CableAppearance1201) world.getBlockEntity(cablePos); cable.color = 0x123456; cable.cover = Blocks.STONE.getDefaultState(); com.ic2port.fabric.v121.util.View121.readBlockEntity(cable, cable.createNbt(world.getRegistryManager()), world.getRegistryManager());
        check(cable.color == 0x123456 && cable.cover.isOf(Blocks.STONE), "cable decoration persistence");
        for (String id : new String[]{"industrial_tnt", "itnt", "nuke", "dynamite", "fluid_dynamite"}) {
            BlockPos p = origin.add(0, 0, 20); world.setBlockState(p, Registries.BLOCK.get(Identifier.of("ic2port", id)).getDefaultState());
            check(world.getBlockState(p).getBlock() instanceof ExplosiveBlock1201, "functional explosive " + id);
            if (id.equals("nuke") && world.getBlockEntity(p) instanceof NukeBlockEntity1201 nukeBe) {
                nukeBe.setStack(NukeBlockEntity1201.EXPLOSIVE_SLOT,
                        new ItemStack(Registries.ITEM.get(Identifier.of("ic2port:industrial_tnt")), 16));
            }
            ((ExplosiveBlock1201) world.getBlockState(p).getBlock()).prime(world, p, false);
            check(world.isAir(p), "explosive priming removes block");
            for (ExplosiveEntity1201 explosive : world.getEntitiesByClass(ExplosiveEntity1201.class, new Box(p).expand(3), e -> true)) {
                check(id.equals("nuke") ? (explosive.isNuke() && explosive.power() > 10.0f)
                        : explosive.power() == (id.contains("dynamite") ? 2.0f : 5.5f), "explosion strength");
                explosive.discard();
            }
        }
        var explosive = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world);
        explosive.configure(5, 17, true); explosive.setPosition(Vec3d.ofCenter(origin.add(0, 0, 25)));
        NbtCompound explosiveNbt = new NbtCompound(); com.ic2port.fabric.v121.util.View121.writeEntity(explosive, explosiveNbt);
        var reloaded = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world); com.ic2port.fabric.v121.util.View121.readEntity(reloaded, explosiveNbt);
        check(reloaded.power() == 5 && reloaded.sticky() && reloaded.getFuse() == 17, "explosive persistence");
        reloaded.tick(); check(reloaded.getFuse() == 16 && com.ic2port.fabric.v121.util.World121.entityPos(reloaded).equals(com.ic2port.fabric.v121.util.World121.entityPos(explosive)), "sticky charge fixed");
        world.setBlockState(reloaded.getBlockPos(), Blocks.DIRT.getDefaultState()); reloaded.configure(2, 1, true); reloaded.tick();
        check(reloaded.isRemoved() && !world.getBlockState(explosive.getBlockPos()).isOf(Blocks.DIRT), "fuse creates world explosion");
        var loot = world.getServer().getReloadableRegistries().getLootTable(net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.LOOT_TABLE, Identifier.of("ic2port", "gameplay/scrap_box")));
        for (int i = 0; i < 30; i++) {
            var result = loot.generateLoot(new LootContextParameterSet.Builder(world)
                    .add(LootContextParameters.ORIGIN, Vec3d.ofCenter(origin))
                    .build(LootContextTypes.CHEST));
            check(result.size() == 1 && !result.get(0).isEmpty(), "weighted scrap loot");
        }
        System.out.println("ic2port selftest: special machines, trades, safe, 8 TFBPs, cables, explosives and scrap loot PASS");
    }
}
