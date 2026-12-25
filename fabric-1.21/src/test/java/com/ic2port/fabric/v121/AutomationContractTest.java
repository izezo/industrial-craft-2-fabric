package com.ic2port.fabric.v121;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyTransfer;
import com.ic2port.core.energy.GeneratorNode;
import com.ic2port.core.energy.StorageNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.fabric.v121.inventory.SidedAccessPolicy1201;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Plain-JVM contract checks. Minecraft classes are deliberately not touched:
 * running the game registries outside Fabric's loader fails, so this test
 * covers the Minecraft-free policy and energy rules the adapter relies on.
 */
public final class AutomationContractTest {
    private static final int DOWN = 0;
    private static final int UP = 1;
    private static final int NORTH = 2;

    public static void main(String[] args) {
        sidedAutomation();
        upgradeCatalog();
        energyGraph();
        resourceContracts();
        native1201Contracts();
        System.out.println("AutomationContractTest: OK");
    }

    private static Path resolveResourcesDir() {
        Path built = Path.of("build", "resources", "main");
        if (Files.isDirectory(built.resolve("assets"))) return built;
        Path direct = Path.of("src", "main", "resources");
        if (Files.isDirectory(direct.resolve("assets"))) return direct;
        Path sibling = Path.of("..", "fabric-1.20.1", "src", "main", "resources");
        if (Files.isDirectory(sibling.resolve("assets"))) return sibling;
        Path nested = Path.of("fabric-1.20.1", "src", "main", "resources");
        if (Files.isDirectory(nested.resolve("assets"))) return nested;
        throw new AssertionError("Cannot locate fabric resources directory");
    }

    private static Path resolveCoreResourcesDir() {
        Path sibling = Path.of("..", "ic2-core", "src", "main", "resources");
        if (Files.isDirectory(sibling)) return sibling;
        Path nested = Path.of("ic2-core", "src", "main", "resources");
        if (Files.isDirectory(nested)) return nested;
        Path sc = Path.of("..", "..", "..", "ic2-core", "src", "main", "resources");
        if (Files.isDirectory(sc)) return sc;
        throw new AssertionError("Cannot locate ic2-core resources directory");
    }

    private static void resourceContracts() {
        try {
            Path res = resolveResourcesDir();
            Path langDir = res.resolve("assets/ic2port/lang");
            JsonObject en = JsonParser.parseString(
                    Files.readString(langDir.resolve("en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject ru = JsonParser.parseString(
                    Files.readString(langDir.resolve("ru_ru.json"), StandardCharsets.UTF_8)).getAsJsonObject();
            check(en.keySet().equals(ru.keySet()), "en_us.json and ru_ru.json keys must match identically");
            check(en.has("config.ic2port.title"), "config.ic2port.title present in lang files");

            String[] fluidKeys = {
                    "block.ic2port.air", "block.ic2port.biogas", "block.ic2port.biomass",
                    "block.ic2port.construction_foam_fluid", "block.ic2port.coolant", "block.ic2port.creosote",
                    "block.ic2port.cryotheum", "block.ic2port.distilled_water", "block.ic2port.heavy_water",
                    "block.ic2port.hot_coolant", "block.ic2port.hot_water", "block.ic2port.hydrogen",
                    "block.ic2port.methane", "block.ic2port.milk", "block.ic2port.oxygen",
                    "block.ic2port.pahoehoe_lava", "block.ic2port.steam", "block.ic2port.superheated_steam"
            };
            for (String fk : fluidKeys) {
                check(en.has(fk) && ru.has(fk), "fluid translation key present: " + fk);
            }

            Pattern ph = Pattern.compile("%(?:\\d+\\$)?[sd]");
            for (String key : en.keySet()) {
                List<String> enPh = new ArrayList<>();
                Matcher em = ph.matcher(en.get(key).getAsString());
                while (em.find()) enPh.add(em.group());
                List<String> ruPh = new ArrayList<>();
                Matcher rm = ph.matcher(ru.get(key).getAsString());
                while (rm.find()) ruPh.add(rm.group());
                check(enPh.equals(ruPh), "placeholder mismatch for key: " + key);
            }

            Path tagsDir = res.resolve("data/c/tags");
            check(Files.isDirectory(tagsDir), "data/c/tags directory exists");
            int tagFiles = 0;
            try (Stream<Path> walk = Files.walk(tagsDir)) {
                for (Path p : walk.filter(f -> f.toString().endsWith(".json")).toList()) {
                    tagFiles++;
                    JsonObject obj = JsonParser.parseString(
                            Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                    check(obj.has("replace") && !obj.get("replace").getAsBoolean(),
                            "tag has replace=false: " + p);
                    check(obj.has("values") && obj.get("values").isJsonArray(),
                            "tag has values array: " + p);
                    JsonArray vals = obj.getAsJsonArray("values");
                    String fileName = p.getFileName().toString();
                    boolean allowEmptyFluidTag = p.toString().replace('\\', '/').contains("/fluid/")
                            && ("biofuel.json".equals(fileName) || "diesel.json".equals(fileName)
                            || "crude_oil.json".equals(fileName));
                    check(allowEmptyFluidTag || !vals.isEmpty(), "conventional tag is non-empty: " + p);
                }
            }
            check(tagFiles >= 40, "expected >= 40 conventional c: tag files, found " + tagFiles);
        } catch (Exception e) {
            throw new AssertionError("Resource contract check failed", e);
        }
    }

    private static void native1201Contracts() {
        try {
            Path res = resolveResourcesDir();
            Path langDir = res.resolve("assets/ic2port/lang");
            JsonObject en = JsonParser.parseString(
                    Files.readString(langDir.resolve("en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject ru = JsonParser.parseString(
                    Files.readString(langDir.resolve("ru_ru.json"), StandardCharsets.UTF_8)).getAsJsonObject();

            String[] damageIds = {"radiation", "electricity", "mining_laser", "alcohol", "scalding"};
            for (String dmg : damageIds) {
                Path p = res.resolve("data/ic2port/damage_type/" + dmg + ".json");
                check(Files.isRegularFile(p), "missing damage_type JSON: " + dmg);
                JsonObject obj = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                String msgId = obj.get("message_id").getAsString();
                String k1 = "death.attack." + msgId;
                String k2 = k1 + ".player";
                check(en.has(k1) && ru.has(k1) && en.has(k2) && ru.has(k2),
                        "missing death message localizations for " + msgId);
            }

            Path mcTagsDir = res.resolve("data/minecraft/tags");
            check(Files.isDirectory(mcTagsDir), "data/minecraft/tags directory exists");
            int mcTagFiles = 0;
            try (Stream<Path> walk = Files.walk(mcTagsDir)) {
                for (Path p : walk.filter(f -> f.toString().endsWith(".json")).toList()) {
                    mcTagFiles++;
                    JsonObject obj = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                    check(obj.has("replace") && !obj.get("replace").getAsBoolean(), "mc tag replace=false: " + p);
                    check(obj.has("values") && !obj.getAsJsonArray("values").isEmpty(), "mc tag non-empty: " + p);
                }
            }
            check(mcTagFiles >= 18, "expected >= 18 minecraft tag files, found " + mcTagFiles);

            Path recipesDir = res.resolve("data/ic2port/recipe");
            Path advDir = res.resolve("data/ic2port/advancement/recipes");
            check(Files.isDirectory(advDir), "recipe unlock advancements directory exists");
            List<Path> recipeFiles;
            try (Stream<Path> s = Files.list(recipesDir)) {
                recipeFiles = s.filter(p -> p.toString().endsWith(".json")).toList();
            }
            for (Path rf : recipeFiles) {
                String content = Files.readString(rf, StandardCharsets.UTF_8);
                check(!content.contains("ic2port:steam_tank") && !content.contains("ic2port:rubber_wood"),
                        "broken reference ID found in recipe: " + rf.getFileName());
                Path af = advDir.resolve(rf.getFileName());
                check(Files.isRegularFile(af), "missing recipe unlock advancement: " + rf.getFileName());
                JsonObject advObj = JsonParser.parseString(Files.readString(af, StandardCharsets.UTF_8)).getAsJsonObject();
                check(advObj.has("rewards") && advObj.getAsJsonObject("rewards").has("recipes"),
                        "invalid recipe advancement structure: " + af.getFileName());
            }
            check(Files.isRegularFile(recipesDir.resolve("reinforced_stone.json")), "reinforced_stone recipe present");
            for (String mat : List.of("bronze", "diamond", "lapis", "obsidian")) {
                check(Files.isRegularFile(recipesDir.resolve("small_" + mat + "_dust_from_dust.json")),
                        "reverse small dust recipe present for " + mat);
            }

            // Survival BFS reachability across JSON + core TSV recipes
            Map<String, List<Set<String>>> producers = new HashMap<>();
            Map<String, Set<String>> tagMembers = new HashMap<>();
            for (String ns : List.of("c", "ic2port")) {
                Path tagsDirNs = res.resolve("data/" + ns + "/tags/item");
                if (!Files.isDirectory(tagsDirNs)) continue;
                try (Stream<Path> walk = Files.walk(tagsDirNs)) {
                    for (Path p : walk.filter(f -> f.toString().endsWith(".json")).toList()) {
                        String rel = tagsDirNs.relativize(p).toString().replace('\\', '/').replace(".json", "");
                        String tagId = "#" + ns + ":" + rel;
                        JsonObject obj = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                        Set<String> set = tagMembers.computeIfAbsent(tagId, k -> new HashSet<>());
                        obj.getAsJsonArray("values").forEach(el -> set.add(
                                el.isJsonObject() ? el.getAsJsonObject().get("id").getAsString() : el.getAsString()));
                    }
                }
            }
            for (Path rf : recipeFiles) {
                JsonObject obj = JsonParser.parseString(Files.readString(rf, StandardCharsets.UTF_8)).getAsJsonObject();
                if (!obj.has("result")) continue;
                String out = obj.get("result").isJsonObject()
                        ? (obj.getAsJsonObject("result").has("id")
                                ? obj.getAsJsonObject("result").get("id").getAsString()
                                : obj.getAsJsonObject("result").get("item").getAsString())
                        : obj.get("result").getAsString();
                Set<String> reqs = new HashSet<>();
                boolean parsedInputs = false;
                if (obj.has("key")) {
                    parsedInputs = true;
                    for (var entry : obj.getAsJsonObject("key").entrySet()) {
                        extractIng(entry.getValue(), reqs, tagMembers);
                    }
                } else if (obj.has("ingredients")) {
                    parsedInputs = true;
                    for (var el : obj.getAsJsonArray("ingredients")) {
                        extractIng(el, reqs, tagMembers);
                    }
                } else if (obj.has("ingredient")) {
                    parsedInputs = true;
                    extractIng(obj.get("ingredient"), reqs, tagMembers);
                }
                if (parsedInputs) producers.computeIfAbsent(out, k -> new ArrayList<>()).add(reqs);
            }
            Path coreRes = resolveCoreResourcesDir().resolve("ic2port/recipes");
            for (String tsv : List.of("macerator.tsv", "compressor.tsv", "extractor.tsv", "block_cutter.tsv",
                    "electric_furnace.tsv", "metal_former_rolling.tsv", "metal_former_extruding.tsv",
                    "metal_former_cutting.tsv")) {
                Path tp = coreRes.resolve(tsv);
                if (!Files.isRegularFile(tp)) continue;
                for (String line : Files.readAllLines(tp, StandardCharsets.UTF_8)) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                    String[] cols = trimmed.split("\t");
                    if (cols.length >= 3) {
                        producers.computeIfAbsent(cols[2], k -> new ArrayList<>()).add(Set.of(cols[0]));
                    }
                }
            }

            Set<String> have = new HashSet<>(List.of(
                    "ic2port:rubber_log", "ic2port:rubber_log_wet", "ic2port:rubber_leaves",
                    "ic2port:rubber_sapling", "ic2port:resin", "ic2port:sticky_resin",
                    "ic2port:tin_ore", "ic2port:deepslate_tin_ore", "ic2port:raw_tin",
                    "ic2port:lead_ore", "ic2port:deepslate_lead_ore", "ic2port:raw_lead",
                    "ic2port:silver_ore", "ic2port:deepslate_silver_ore", "ic2port:raw_silver",
                    "ic2port:uranium_ore", "ic2port:deepslate_uranium_ore", "ic2port:raw_uranium",
                    "ic2port:copper_ore", "ic2port:iridium_shard", "ic2port:uu_matter",
                    "ic2port:uu_matter_cell", "ic2port:small_uranium_235", "ic2port:uranium_238",
                    "ic2port:tin_ingot", "ic2port:lead_ingot", "ic2port:silver_ingot", "ic2port:uranium_ingot"
            ));
            boolean changed = true;
            while (changed) {
                changed = false;
                for (var entry : producers.entrySet()) {
                    if (have.contains(entry.getKey())) continue;
                    for (Set<String> reqs : entry.getValue()) {
                        boolean ok = true;
                        for (String r : reqs) {
                            if (r.startsWith("ic2port:") && !have.contains(r)) {
                                ok = false;
                                break;
                            }
                        }
                        if (ok) {
                            have.add(entry.getKey());
                            changed = true;
                            break;
                        }
                    }
                }
            }
            for (String critical : List.of("ic2port:reinforced_stone", "ic2port:small_bronze_dust",
                    "ic2port:small_diamond_dust", "ic2port:small_lapis_dust", "ic2port:small_obsidian_dust",
                    "ic2port:macerator", "ic2port:compressor", "ic2port:extractor", "ic2port:block_cutter",
                    "ic2port:nuclear_reactor")) {
                check(have.contains(critical), "survival BFS reachable item: " + critical);
            }
        } catch (Exception e) {
            throw new AssertionError("Native 1.20.1 contract check failed", e);
        }
    }

    private static void extractIng(JsonElement el, Set<String> out, Map<String, Set<String>> tags) {
        if (el.isJsonArray()) {
            // Take first option if alternatives exist
            var arr = el.getAsJsonArray();
            if (!arr.isEmpty()) extractIng(arr.get(0), out, tags);
        } else if (el.isJsonObject()) {
            JsonObject o = el.getAsJsonObject();
            if (o.has("item")) out.add(o.get("item").getAsString());
            else if (o.has("tag")) {
                String t = "#" + o.get("tag").getAsString();
                Set<String> members = tags.get(t);
                if (members != null && !members.isEmpty()) {
                    // Any single member unlocks the tag; ignore vanilla fallback
                    String picked = members.stream().filter(m -> m.startsWith("ic2port:")).findFirst()
                            .orElse(members.iterator().next());
                    out.add(picked);
                }
            }
        }
    }

    private static void sidedAutomation() {
        check(SidedAccessPolicy1201.slotsFor(DOWN).length == 1
                        && SidedAccessPolicy1201.slotsFor(DOWN)[0] == SidedAccessPolicy1201.OUTPUT_SLOT,
                "bottom exposes output only");
        check(SidedAccessPolicy1201.slotsFor(NORTH).length == 2,
                "horizontal side exposes input and output");
        check(SidedAccessPolicy1201.slotsFor(-1).length == 0, "null side exposes nothing");
        check(!SidedAccessPolicy1201.canInsert(NORTH, SidedAccessPolicy1201.OUTPUT_SLOT),
                "output rejects insertion");
        check(!SidedAccessPolicy1201.canInsert(DOWN, SidedAccessPolicy1201.INPUT_SLOT),
                "bottom rejects input");
        check(SidedAccessPolicy1201.canInsert(UP, SidedAccessPolicy1201.INPUT_SLOT),
                "top accepts input");
        check(SidedAccessPolicy1201.canExtract(DOWN, SidedAccessPolicy1201.OUTPUT_SLOT),
                "bottom extracts output");
        check(!SidedAccessPolicy1201.canExtract(NORTH, SidedAccessPolicy1201.INPUT_SLOT),
                "input is not extractable");
    }

    private static void energyGraph() {
        // The adapter and the core share one loss model: a packet crossing a
        // cable run is reduced by the run's per-block loss.
        GeneratorNode generator = new GeneratorNode(VoltageTier.LV, 10, 4_000);
        StorageNode storage = new StorageNode(VoltageTier.LV, 40_000);
        EnergyNetwork network = new EnergyNetwork();
        network.register("generator", generator, EnergyNetwork.Role.PRODUCER);
        network.register("storage", storage, EnergyNetwork.Role.BUFFER);
        network.connect("generator", "storage", EnergyNetwork.Link.cable(CableTypes.COPPER, 10));
        for (int tick = 0; tick < 20; tick++) {
            generator.tick();
            network.tick();
        }
        check(storage.buffer().stored() == 160,
                "twenty ten-EU packets over a ten-block copper run deliver 160 EU");

        generator.restoreAvailable(32);
        check(EnergyTransfer.transfer(generator, storage, 32, 32) == 0,
                "a loss equal to the packet delivers nothing");
        check(generator.available() == 32, "an undeliverable packet is refunded to the source");

        generator.restoreAvailable(32);
        long before = storage.buffer().stored();
        check(EnergyTransfer.transfer(generator, storage, 32, 2) == 30,
                "a two-EU loss leaves thirty EU for the destination");
        check(storage.buffer().stored() == before + 30, "the remainder reaches the sink");
    }

    private static void upgradeCatalog() {
        check(UpgradeCatalog.find("ejector_upgrade") != null,
                "item ejector upgrade is registered");
        check(UpgradeCatalog.find("pulling_upgrade") != null,
                "item pulling upgrade is registered");
        check(UpgradeCatalog.find("redstone_signal_inverter_upgrade") != null,
                "redstone signal inverter upgrade is registered");
        check(UpgradeCatalog.find("advanced_fluid_ejector_upgrade") != null,
                "advanced fluid ejector upgrade is registered");
        check(UpgradeCatalog.find("advanced_fluid_pulling_upgrade") != null,
                "advanced fluid pulling upgrade is registered");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
