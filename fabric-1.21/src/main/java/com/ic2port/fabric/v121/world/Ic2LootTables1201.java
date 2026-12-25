package com.ic2port.fabric.v121.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.item.Item;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.entry.EmptyEntry;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Injects all 26 IC2 chest loot pools (13 classic IC2 Experimental + 13 modern MC 1.20.1 structures). */
public final class Ic2LootTables1201 {
    private static final Logger LOGGER = LoggerFactory.getLogger("ic2port");
    private static final Map<Identifier, JsonArray> POOLS_BY_TABLE = new LinkedHashMap<>();

    private Ic2LootTables1201() { }

    public static void initialize() {
        loadSpec();
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            JsonArray pools = POOLS_BY_TABLE.get(key.getValue());
            if (pools == null) return;
            for (JsonElement el : pools) {
                JsonObject poolObj = el.getAsJsonObject();
                int minRolls = poolObj.get("minRolls").getAsInt();
                int maxRolls = poolObj.get("maxRolls").getAsInt();
                LootPool.Builder pool = LootPool.builder()
                        .rolls(minRolls == maxRolls
                                ? ConstantLootNumberProvider.create(minRolls)
                                : UniformLootNumberProvider.create(minRolls, maxRolls));
                for (JsonElement eEl : poolObj.getAsJsonArray("entries")) {
                    JsonObject entry = eEl.getAsJsonObject();
                    String type = entry.get("type").getAsString();
                    int weight = entry.get("weight").getAsInt();
                    if ("empty".equals(type)) {
                        pool.with(EmptyEntry.builder().weight(weight));
                        continue;
                    }
                    Identifier itemId = Identifier.tryParse(entry.get("item").getAsString());
                    if (itemId == null || !Registries.ITEM.containsId(itemId)) continue;
                    Item item = Registries.ITEM.get(itemId);
                    int minC = entry.get("minCount").getAsInt();
                    int maxC = entry.get("maxCount").getAsInt();
                    var itemEntry = ItemEntry.builder(item).weight(weight);
                    if (minC > 1 || maxC > 1) {
                        itemEntry.apply(SetCountLootFunction.builder(minC == maxC
                                ? ConstantLootNumberProvider.create(minC)
                                : UniformLootNumberProvider.create(minC, maxC)));
                    }
                    pool.with(itemEntry);
                }
                tableBuilder.pool(pool);
            }
        });
        LOGGER.info("ic2port loot: registered {} chest loot table targets", POOLS_BY_TABLE.size());
    }

    private static void loadSpec() {
        POOLS_BY_TABLE.clear();
        loadSpecResource("/data/ic2port/ic2_chest_loot.json", true);
        loadSpecResource("/data/ic2port/ic2_modern_chest_loot.json", false);
    }

    private static void loadSpecResource(String resourcePath, boolean required) {
        try (var stream = Ic2LootTables1201.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                if (required) {
                    LOGGER.warn("ic2port loot: missing {}", resourcePath);
                }
                return;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject tables = root.getAsJsonObject("tables");
            for (Map.Entry<String, JsonElement> e : tables.entrySet()) {
                Identifier id = Identifier.tryParse(e.getKey());
                if (id != null && e.getValue().isJsonArray()) {
                    JsonArray target = POOLS_BY_TABLE.computeIfAbsent(id, k -> new JsonArray());
                    for (JsonElement poolEl : e.getValue().getAsJsonArray()) {
                        target.add(poolEl);
                    }
                }
            }
        } catch (Exception ex) {
            LOGGER.error("ic2port loot: failed to parse {}", resourcePath, ex);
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
