package com.ic2port.fabric.v26.special;

import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class ScrapBoxItem1201 extends Item {
    public ScrapBoxItem1201() { this(new Properties()); }
    public ScrapBoxItem1201(Properties settings) { super(settings); }
    @Override public net.minecraft.world.InteractionResult use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (world instanceof ServerLevel server) {
            LootTable table = server.getServer().reloadableRegistries().getLootTable(
                    net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                            Identifier.fromNamespaceAndPath("ic2port", "gameplay/scrap_box")));
            var loot = table.getRandomItems(new LootParams.Builder(server)
                    .withParameter(LootContextParams.ORIGIN, com.ic2port.fabric.v26.util.World121.entityPos(player)).create(LootContextParamSets.CHEST));
            for (ItemStack drop : loot) com.ic2port.fabric.v26.util.World121.giveBack(player, drop);
            if (!player.isCreative()) stack.shrink(1);
        }
        return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
    }
}
