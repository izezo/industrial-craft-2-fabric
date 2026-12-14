package com.ic2port.fabric.v1201;

import com.ic2port.fabric.v1201.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v1201.world.OreGeneration1201;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.recipe.Recipe;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Fabric-only registration layer for the 1.20.1 adapter. */
public final class Ic2PortFabric1201 implements ModInitializer {
    public static final String MOD_ID = "ic2port";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public void onInitialize() {
        com.ic2port.fabric.v1201.config.Ic2Config1201.initialize();
        com.ic2port.fabric.v1201.ModSounds1201.initialize();
        com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.initialize();
        ModBlocks1201.initialize();
        for (net.minecraft.item.Item item : ModItems1201.ALL_ITEMS) {
            if (item instanceof com.ic2port.fabric.v1201.item.FluidCellItem1201) {
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.ITEM.registerForItems(
                        com.ic2port.fabric.v1201.item.FluidCellItem1201::storageFor, item);
            }
        }
        com.ic2port.fabric.v1201.network.Ic2Packets1201.registerServerReceivers();
        net.minecraft.registry.Registry.register(Registries.RECIPE_SERIALIZER, new Identifier(MOD_ID, "condensator_repair"),
                CondensatorRepairRecipe1201.SERIALIZER);
        net.minecraft.registry.Registry.register(Registries.RECIPE_SERIALIZER, new Identifier(MOD_ID, "charge_transfer_shaped"),
                ChargeTransferRecipe1201.SERIALIZER);
        net.minecraft.registry.Registry.register(Registries.RECIPE_SERIALIZER, new Identifier(MOD_ID, "jetpack_attach"),
                JetpackAttachRecipe1201.SERIALIZER);
        registerFuel("fuel_can_full", 4000);
        registerFuel("filled_fuel_can", 4000);
        registerFuel("coke", 3200);
        registerFuel("scrap", 350);
        registerFuel("scrap_box", 3150);
        registerFuel("resin", 400);
        registerFuel("plant_ball", 400);
        registerFuel("coal_ball", 1600);
        registerFuel("scaffold_wood", 300);
        registerFuel("rubber_log", 300);
        registerFuel("rubber_log_dry", 300);
        registerFuel("rubber_log_wet", 300);
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, entity) -> {
            if (entity instanceof com.ic2port.fabric.v1201.special.SpecialMachineBlockEntity1201 machine
                    && (machine.isSafe() || machine.isTrade() || machine.isWirelessTrade())) {
                return machine.ownedBy(player);
            }
            if (entity instanceof com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201 log
                    && "energy_o_mat".equals(log.machineId())) {
                return log.ownedBy(player);
            }
            if (state.getBlock() instanceof com.ic2port.fabric.v1201.energy.CableBlock1201
                    && entity instanceof com.ic2port.fabric.v1201.special.CableAppearance1201 cable
                    && cable.foamed) {
                if (!world.isClient) {
                    cable.foamed = false;
                    cable.cover = null;
                    cable.update();
                }
                return false;
            }
            return true;
        });
        OreGeneration1201.registerFeatures();
        if (com.ic2port.fabric.v1201.config.Ic2Config1201.get().enableWorldGeneration()) {
            OreGeneration1201.initialize();
        }
        com.ic2port.fabric.v1201.world.Ic2LootTables1201.initialize();
        Ic2Advancements1201.initialize();
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register(
                com.ic2port.fabric.v1201.block.Ic2SheetBlock1201::onAllowDamage);
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register(
                com.ic2port.fabric.v1201.item.ElectricArmorItem1201::absorbHit);
        // One EU transfer pass per world tick, after every machine has produced
        // or spent energy. Keeping it here avoids a per-machine cable walk.
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            WorldEnergyNetworks1201.get(world).tickAll();
            com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.tickWorldRadiation(world);
            for (var player : world.getPlayers()) {
                com.ic2port.fabric.v1201.item.ElectricArmorItem1201.tickPlayerArmorServer(player);
            }
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> reportContent(server.getRecipeManager()));
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!handler.player.getCommandTags().contains("ic2port_guide_given")) {
                handler.player.addCommandTag("ic2port_guide_given");
                net.minecraft.item.Item guideItem = ModItems1201.byId("guide_book");
                if (guideItem != null) {
                    net.minecraft.item.ItemStack book = new net.minecraft.item.ItemStack(guideItem);
                    if (!handler.player.getInventory().insertStack(book)) {
                        handler.player.dropItem(book, false);
                    }
                }
            }
        });
        SelfTest1201.install();
    }

    private static void registerFuel(String itemId, int burnTime) {
        net.minecraft.item.Item item = net.minecraft.registry.Registries.ITEM.get(new Identifier(MOD_ID, itemId));
        if (item == net.minecraft.item.Items.AIR) item = ModItems1201.byId(itemId);
        if (item != null && item != net.minecraft.item.Items.AIR) {
            net.fabricmc.fabric.api.registry.FuelRegistry.INSTANCE.add(item, burnTime);
        }
    }

    private static void reportContent(net.minecraft.recipe.RecipeManager recipes) {
        int modRecipes = 0;
        for (Recipe<?> recipe : recipes.values()) {
            if (MOD_ID.equals(recipe.getId().getNamespace())) modRecipes++;
        }
        int blocks = 0;
        for (Identifier id : Registries.BLOCK.getIds()) {
            if (MOD_ID.equals(id.getNamespace())) blocks++;
        }
        int items = 0;
        for (Identifier id : Registries.ITEM.getIds()) {
            if (MOD_ID.equals(id.getNamespace())) items++;
        }
        LOGGER.info("ic2port content: blocks={}, items={}, recipes={}", blocks, items, modRecipes);
    }
}
