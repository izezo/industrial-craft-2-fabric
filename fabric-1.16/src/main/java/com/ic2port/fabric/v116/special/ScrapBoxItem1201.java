package com.ic2port.fabric.v116.special;

import net.minecraft.util.Identifier;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.*;
import net.minecraft.world.World;

public final class ScrapBoxItem1201 extends Item {
    public ScrapBoxItem1201() { super(new Settings()); }
    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (world instanceof ServerWorld) { ServerWorld server = (ServerWorld) (world); 
            LootTable table = server.getServer().getLootManager().getTable(new Identifier("ic2port", "gameplay/scrap_box"));
            java.util.List<net.minecraft.item.ItemStack> loot = table.generateLoot(new LootContext.Builder(server)
                    .parameter(LootContextParameters.ORIGIN, player.getPos()).build(LootContextTypes.CHEST));
            for (ItemStack drop : loot) com.ic2port.fabric.v116.util.Misc116.offerOrDrop(player.inventory, drop);
            if (!player.isCreative()) stack.decrement(1);
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}
