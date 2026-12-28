package com.ic2port.fabric.v114.special;

import net.minecraft.util.Identifier;
import com.ic2port.fabric.v114.ModItems1201;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import com.ic2port.fabric.v114.ModBlocks1201;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import java.util.UUID;

/** Real registry/world regressions for the special-content slice. */
public final class SpecialSelfTest1201 {
    private static void check(boolean value, String label) { if (!value) throw new IllegalStateException("special: " + label); }
    private static SpecialMachineBlockEntity1201 place(ServerWorld world, BlockPos pos, String id) {
        world.getChunk(pos); world.setBlockState(pos, Blocks.AIR.getDefaultState());
        world.setBlockState(pos, Reg119.BLOCK.get(new Identifier("ic2port", id)).getDefaultState());
        check(world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201, id + " entity");
        return (SpecialMachineBlockEntity1201) world.getBlockEntity(pos);
    }
    public static void run(ServerWorld world, BlockPos origin) {
        PlayerEntity owner = new PlayerEntity(world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "shop_owner")/*? >=1.19 <=1.19.2 {*//*, null*//*?}*/) {
            public boolean isSpectator() { return false; } public boolean isCreative() { return false; }
        };
        PlayerEntity buyer = new PlayerEntity(world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "shop_buyer")/*? >=1.19 <=1.19.2 {*//*, null*//*?}*/) {
            public boolean isSpectator() { return false; } public boolean isCreative() { return false; }
        };
        com.ic2port.fabric.v114.util.Misc116.setPos(owner, com.ic2port.fabric.v114.util.Misc116.ofCenter(origin)); com.ic2port.fabric.v114.util.Misc116.setPos(buyer, com.ic2port.fabric.v114.util.Misc116.ofCenter(origin));
        SpecialMachineBlockEntity1201 shop = place(world, origin, "trade_o_mat"); shop.claim(owner);
        shop.setInvStack(0, new ItemStack(Items.EMERALD, 2)); shop.setInvStack(1, new ItemStack(Items.DIAMOND)); shop.setInvStack(2, new ItemStack(Items.DIAMOND, 3));
        buyer.inventory.setInvStack(0, new ItemStack(Items.EMERALD, 4));
        check(shop.trade(buyer), "trade success");
        check(buyer.inventory.countInInv(Items.EMERALD) == 2 && buyer.inventory.countInInv(Items.DIAMOND) == 1
                && shop.getInvStack(2).getCount() == 2 && shop.getInvStack(14).getCount() == 2, "trade conservation");
        check(shop.getInvStack(0).getCount() == 2 && shop.getInvStack(1).getCount() == 1, "templates preserved");
        buyer.inventory.clear(); check(!shop.trade(buyer) && shop.getInvStack(2).getCount() == 2, "no payment rollback");
        buyer.inventory.setInvStack(0, new ItemStack(Items.EMERALD, 4));
        for (int i = 14; i < 27; i++) shop.setInvStack(i, new ItemStack(Items.COBBLESTONE, 64));
        check(!shop.trade(buyer) && buyer.inventory.countInInv(Items.EMERALD) == 4, "full proceeds rollback");
        for (int i = 14; i < 27; i++) shop.setInvStack(i, ItemStack.EMPTY);
        for (int i = 0; i < 36; i++) buyer.inventory.setInvStack(i, new ItemStack(Items.COBBLESTONE, 64));
        buyer.inventory.setInvStack(0, new ItemStack(Items.EMERALD, 4));
        check(!shop.trade(buyer) && shop.getInvStack(2).getCount() == 2, "full buyer rollback");
        buyer.inventory.setInvStack(0, new ItemStack(Items.EMERALD, 2));
        check(shop.trade(buyer), "payment frees product slot");
        check(!shop.trade(owner), "owner cannot buy own trade");
        check(!shop.canInsertInvStack(0, new ItemStack(Items.STONE), Direction.UP) && !shop.canExtractInvStack(2, shop.getInvStack(2), Direction.DOWN), "template and stock automation locked");
        check(shop.canInsertInvStack(3, shop.getInvStack(1), Direction.UP), "stock automation");
        CompoundTag saved = shop.toTag(new CompoundTag()); com.ic2port.fabric.v114.util.Misc116.readBe(shop, saved);
        check(shop.ownedBy(owner) && shop.getInvStack(2).getCount() == 1, "shop persistence");
        check(shop.energyNode().accept(512) == 0, "shop does not drain EU");
        com.ic2port.fabric.v114.special.SpecialScreenHandler1201 customerScreen = new SpecialScreenHandler1201(1, buyer.inventory, shop);
        check(customerScreen.isCustomer() && !customerScreen.getSlot(0).canTakeItems(buyer)
                && !customerScreen.getSlot(1).canInsert(new ItemStack(Items.STONE))
                && !com.ic2port.fabric.v114.util.Misc116.slotEnabled(customerScreen.getSlot(2)), "customer templates read-only and stock hidden");
        check(customerScreen.transferSlot(buyer, 0).isEmpty(), "customer cannot shift-take templates");

        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 safe = place(world, origin.add(2, 0, 0), "personal_safe"); safe.claim(owner); safe.setInvStack(0, new ItemStack(Items.DIAMOND, 7));
        check(safe.canPlayerUseInv(owner) && !safe.canPlayerUseInv(buyer) && safe.getInvAvailableSlots(Direction.UP).length == 0, "safe authorization and automation");
        com.ic2port.fabric.v114.util.Misc116.readBe(safe, safe.toTag(new CompoundTag())); check(safe.ownedBy(owner) && safe.getInvStack(0).getCount() == 7, "safe persistence");
        ItemStack packed = new ItemStack(safe.getCachedState().getBlock());
        com.ic2port.fabric.v114.util.Misc116.setBlockEntityNbt(packed, ModBlocks1201.SPECIAL_ENTITY, safe.toTag(new CompoundTag()));
        safe.clear();
        check(BlockItem.writeTagToBlockEntity(world, owner, safe.getPos(), packed)
                && safe.ownedBy(owner) && safe.getInvStack(0).getCount() == 7, "safe item NBT placement restores owner and contents");

        BlockPos a = origin.add(0, 0, 5), b = a.east(8);
        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 source = place(world, a, "teleporter"); com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 target = place(world, b, "teleporter");
        source.link(b); target.link(a);
        world.setBlockState(b.up(), Blocks.AIR.getDefaultState()); world.setBlockState(b.up(2), Blocks.AIR.getDefaultState());
        net.minecraft.entity.passive.PigEntity pig = EntityType.PIG.create(world); com.ic2port.fabric.v114.util.Misc116.setPos(pig, com.ic2port.fabric.v114.util.Misc116.ofBottomCenter(a.up()));
        check(!source.teleport(pig), "unpowered teleporter"); source.energy.buffer().setStored(100_000);
        world.setBlockState(b.up(), Blocks.STONE.getDefaultState()); check(!source.teleport(pig) && source.energy.buffer().stored() == 100_000, "blocked landing no debit");
        world.setBlockState(b.up(), Blocks.AIR.getDefaultState());
        for (int t = 0; t < 20; t++) SpecialMachineBlockEntity1201.tick(world, a, world.getBlockState(a), source);
        check(source.teleport(pig) && pig.getBlockPos().equals(b.up()), "entity teleported");
        long expectedStored = 100_000L - SpecialMachineBlockEntity1201.teleportCost(8.0, 500);
        check(source.energy.buffer().stored() == expectedStored && !target.teleport(pig), "distance cost and bounce cooldown");
        com.ic2port.fabric.v114.util.Misc116.readBe(source, source.toTag(new CompoundTag())); check(b.equals(source.target()) && source.energy.buffer().stored() == expectedStored, "teleporter persistence");
        pig.remove();
        net.minecraft.entity.ItemEntity itemEnt = new ItemEntity(world, a.getX() + 0.5, a.getY() + 1.0, a.getZ() + 0.5, new ItemStack(Items.DIAMOND));
        world.spawnEntity(itemEnt);
        check(!source.teleport(itemEnt), "teleporter cooldown blocks immediate second warp");
        itemEnt.remove();

        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 terraformer = place(world, origin.add(0, 0, 12), "terraformer");
        String[] programs = {"cultivation", "irrigation", "chilling", "freezing", "desertification", "heating", "flatification", "mushroom"};
        for (String program : programs) {
            BlockPos p = terraformer.getPos().add(-8, program.equals("flatification") ? 1 : -4, -8);
            BlockState input = ((java.util.function.Supplier<net.minecraft.block.BlockState>) (() -> { switch (program) {
            case "irrigation":
                return Blocks.SAND.getDefaultState();
            case "chilling":
            case "freezing":
                return Blocks.WATER.getDefaultState();
            default:
                return Blocks.DIRT.getDefaultState();
        } })).get();
            world.getChunk(p); world.setBlockState(p, input); world.setBlockState(p.up(), Blocks.AIR.getDefaultState());
            if (program.equals("mushroom")) world.setBlockState(p.up(2), Blocks.STONE.getDefaultState());
            CompoundTag nbt = terraformer.toTag(new CompoundTag()); nbt.putInt("cursor", program.equals("flatification") ? 5 * 289 : 0); com.ic2port.fabric.v114.util.Misc116.readBe(terraformer, nbt);
            terraformer.setInvStack(0, new ItemStack(ModItems1201.byId("tfbp_" + program))); terraformer.energy.buffer().setStored(0);
            check(!terraformer.terraform(world) && world.getBlockState(p).equals(input), "terraform requires energy");
            nbt = terraformer.toTag(new CompoundTag()); nbt.putInt("cursor", program.equals("flatification") ? 5 * 289 : 0); com.ic2port.fabric.v114.util.Misc116.readBe(terraformer, nbt);
            terraformer.energy.buffer().setStored(1000);
            check(terraformer.terraform(world) && terraformer.energy.buffer().stored() == 500, "program " + program);
        }

        BlockPos cablePos = origin.add(3, 0, 12); world.setBlockState(cablePos, ModBlocks1201.CABLE.getDefaultState());
        com.ic2port.fabric.v114.special.CableAppearance1201 cable = (CableAppearance1201) world.getBlockEntity(cablePos); cable.color = 0x123456; cable.cover = Blocks.STONE.getDefaultState(); com.ic2port.fabric.v114.util.Misc116.readBe(cable, cable.toTag(new CompoundTag()));
        check(cable.color == 0x123456 && com.ic2port.fabric.v114.util.Misc116.isOf(cable.cover, Blocks.STONE), "cable decoration persistence");
        for (ExplosiveEntity1201 stale : world.getEntities(ExplosiveEntity1201.class, new Box(origin.add(0, 0, 20)).expand(3), e -> true)) {
            stale.remove();
        }
        for (String id : new String[]{"industrial_tnt", "itnt", "nuke", "dynamite", "fluid_dynamite"}) {
            BlockPos p = origin.add(0, 0, 20); world.setBlockState(p, Reg119.BLOCK.get(new Identifier("ic2port", id)).getDefaultState());
            check(world.getBlockState(p).getBlock() instanceof ExplosiveBlock1201, "functional explosive " + id);
            if (id.equals("nuke") && world.getBlockEntity(p) instanceof NukeBlockEntity1201) { NukeBlockEntity1201 nukeBe = (NukeBlockEntity1201) (world.getBlockEntity(p)); 
                nukeBe.setInvStack(NukeBlockEntity1201.EXPLOSIVE_SLOT,
                        new ItemStack(Reg119.ITEM.get(new Identifier("ic2port:industrial_tnt")), 16));
            }
            ((ExplosiveBlock1201) world.getBlockState(p).getBlock()).prime(world, p, false);
            check(world.isAir(p), "explosive priming removes block");
            for (ExplosiveEntity1201 explosive : world.getEntities(ExplosiveEntity1201.class, new Box(p).expand(3), e -> !e.removed)) {
                check(id.equals("nuke") ? (explosive.isNuke() && explosive.power() > 10.0f)
                        : explosive.power() == (id.contains("dynamite") ? 2.0f : 5.5f),
                        "explosion strength " + id + " isNuke=" + explosive.isNuke() + " power=" + explosive.power());
                explosive.remove();
            }
        }
        com.ic2port.fabric.v114.special.ExplosiveEntity1201 explosive = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world);
        explosive.configure(5, 17, true); com.ic2port.fabric.v114.util.Misc116.setPos(explosive, com.ic2port.fabric.v114.util.Misc116.ofCenter(origin.add(0, 0, 25)));
        CompoundTag explosiveNbt = new CompoundTag(); explosive.toTag(explosiveNbt);
        com.ic2port.fabric.v114.special.ExplosiveEntity1201 reloaded = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world); reloaded.fromTag(explosiveNbt);
        check(reloaded.power() == 5 && reloaded.sticky() && reloaded.getFuseTimer() == 17, "explosive persistence");
        reloaded.tick(); check(reloaded.getFuseTimer() == 16 && reloaded.getPos().equals(explosive.getPos()), "sticky charge fixed");
        world.setBlockState(reloaded.getBlockPos(), Blocks.DIRT.getDefaultState()); reloaded.configure(2, 1, true); reloaded.tick();
        check(reloaded.removed && !com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(explosive.getBlockPos()), Blocks.DIRT), "fuse creates world explosion");
        net.minecraft.loot.LootTable loot = world.getServer().getLootManager().getSupplier(new Identifier("ic2port", "gameplay/scrap_box"));
        for (int i = 0; i < 30; i++) {
            java.util.List<net.minecraft.item.ItemStack> result = loot.getDrops(new LootContext.Builder(world)
                    .put(LootContextParameters.POSITION, origin)
                    .build(LootContextTypes.CHEST));
            check(result.size() == 1 && !result.get(0).isEmpty(), "weighted scrap loot");
        }
        System.out.println("ic2port selftest: special machines, trades, safe, 8 TFBPs, cables, explosives and scrap loot PASS");
    }
}
