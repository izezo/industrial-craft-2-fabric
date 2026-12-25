package com.ic2port.fabric.v121.special;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.*;
import net.minecraft.world.World;

public final class ScrapBoxItem1201 extends Item {
    public ScrapBoxItem1201() { this(new Settings()); }
    public ScrapBoxItem1201(Settings settings) { super(settings); }
    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (world instanceof ServerWorld server) {
            LootTable table = server.getServer().getReloadableRegistries().getLootTable(
                    net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.LOOT_TABLE,
                            Identifier.of("ic2port", "gameplay/scrap_box")));
            var loot = table.generateLoot(new LootContextParameterSet.Builder(server)
                    .add(LootContextParameters.ORIGIN, com.ic2port.fabric.v121.util.World121.entityPos(player)).build(LootContextTypes.CHEST));
            for (ItemStack drop : loot) player.getInventory().offerOrDrop(drop);
            if (!player.isCreative()) stack.decrement(1);
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}
