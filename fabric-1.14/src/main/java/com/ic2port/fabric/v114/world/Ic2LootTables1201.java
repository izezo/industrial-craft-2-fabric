package com.ic2port.fabric.v114.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.loot.v1.FabricLootPoolBuilder;
import net.fabricmc.fabric.api.loot.v1.event.LootTableLoadingCallback;
import net.minecraft.item.Item;
import net.minecraft.loot.ConstantLootTableRange;
import net.minecraft.loot.UniformLootTableRange;
import net.minecraft.loot.entry.EmptyEntry;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.entry.LeafEntry;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Injects IC2 chest loot pools via Fabric API 1.16.5 LootTableLoadingCallback. */
public final class Ic2LootTables1201 {
    private static final Logger LOGGER = LogManager.getLogger("ic2port");
    private static final Map<Identifier, JsonArray> POOLS_BY_TABLE = new LinkedHashMap<>();

    private Ic2LootTables1201() { }

    public static void initialize() {
        loadSpec();
        LootTableLoadingCallback.EVENT.register((resourceManager, manager, id, supplier, setter) -> {
            JsonArray pools = POOLS_BY_TABLE.get(id);
            if (pools == null) return;
            for (JsonElement el : pools) {
                JsonObject poolObj = el.getAsJsonObject();
                int minRolls = poolObj.get("minRolls").getAsInt();
                int maxRolls = poolObj.get("maxRolls").getAsInt();
                FabricLootPoolBuilder pool = FabricLootPoolBuilder.builder()
                        .withRolls(minRolls == maxRolls
                                ? ConstantLootTableRange.create(minRolls)
                                : UniformLootTableRange.between(minRolls, maxRolls));
                for (JsonElement eEl : poolObj.getAsJsonArray("entries")) {
                    JsonObject entry = eEl.getAsJsonObject();
                    String type = entry.get("type").getAsString();
                    int weight = entry.get("weight").getAsInt();
                    if ("empty".equals(type)) {
                        pool.withEntry(EmptyEntry.Serializer().setWeight(weight));
                        continue;
                    }
                    Identifier itemId = Identifier.tryParse(entry.get("item").getAsString());
                    if (itemId == null || !com.ic2port.fabric.v114.util.Reg119.containsId(Registry.ITEM, itemId)) continue;
                    Item item = Registry.ITEM.get(itemId);
                    int minC = entry.get("minCount").getAsInt();
                    int maxC = entry.get("maxCount").getAsInt();
                    LeafEntry.Builder<?> itemEntry = ItemEntry.builder(item).setWeight(weight);
                    if (minC > 1 || maxC > 1) {
                        itemEntry.withFunction(SetCountLootFunction.builder(minC == maxC
                                ? ConstantLootTableRange.create(minC)
                                : UniformLootTableRange.between(minC, maxC)));
                    }
                    pool.withEntry(itemEntry);
                }
                supplier.withPool(pool.build());
            }
        });
        LOGGER.info("ic2port loot: registered {} chest loot table targets", POOLS_BY_TABLE.size());
    }

    private static void loadSpec() {
        POOLS_BY_TABLE.clear();
        try (java.io.InputStream stream = Ic2LootTables1201.class.getResourceAsStream("/data/ic2port/ic2_chest_loot.json")) {
            if (stream == null) {
                LOGGER.warn("ic2port loot: missing data/ic2port/ic2_chest_loot.json");
                return;
            }
            JsonObject root = new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject tables = root.getAsJsonObject("tables");
            for (Map.Entry<String, JsonElement> e : tables.entrySet()) {
                Identifier id = Identifier.tryParse(e.getKey());
                if (id != null && e.getValue().isJsonArray()) {
                    POOLS_BY_TABLE.put(id, e.getValue().getAsJsonArray());
                }
            }
        } catch (Exception ex) {
            LOGGER.error("ic2port loot: failed to parse ic2_chest_loot.json", ex);
        }
    }

    public static int registeredTableCount() {
        return POOLS_BY_TABLE.size();
    }

    public static boolean hasPoolFor(Identifier id) {
        return id != null && POOLS_BY_TABLE.containsKey(id);
    }

    public static Set<Identifier> referencedItemIds() {
        Set<Identifier> items = new LinkedHashSet<>();
        for (JsonArray pools : POOLS_BY_TABLE.values()) {
            for (JsonElement el : pools) {
                for (JsonElement eEl : el.getAsJsonObject().getAsJsonArray("entries")) {
                    JsonObject entry = eEl.getAsJsonObject();
                    if (!"item".equals(entry.get("type").getAsString())) continue;
                    Identifier id = Identifier.tryParse(entry.get("item").getAsString());
                    if (id != null) items.add(id);
                }
            }
        }
        return items;
    }
}
