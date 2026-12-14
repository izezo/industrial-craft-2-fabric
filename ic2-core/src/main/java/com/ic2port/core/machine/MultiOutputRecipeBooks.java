package com.ic2port.core.machine;

import com.ic2port.core.recipe.MachineOutput;
import com.ic2port.core.recipe.MultiOutputRecipe;
import com.ic2port.core.recipe.MultiOutputRecipeBook;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Multi-output recipe books loaded from IC2 Experimental 2.8.222-ex112 TSV tables
 * (Ore Washing Plant, Thermal Centrifuge, Blast Furnace).
 */
public final class MultiOutputRecipeBooks {
    private static final Map<String, MultiOutputRecipeBook> BOOKS =
            new LinkedHashMap<String, MultiOutputRecipeBook>();

    static {
        register("ore_washer", load("ore_washer"));
        register("thermal_centrifuge", load("thermal_centrifuge"));
        register("blast_furnace", load("blast_furnace"));
    }

    private MultiOutputRecipeBooks() { }

    private static void register(String id, MultiOutputRecipeBook book) {
        BOOKS.put(id, book);
    }

    public static MultiOutputRecipeBook book(String id) { return BOOKS.get(id); }
    public static List<String> ids() {
        return Collections.unmodifiableList(new ArrayList<String>(BOOKS.keySet()));
    }

    private static MultiOutputRecipeBook load(String name) {
        String resourcePath = "/ic2port/recipes/" + name + ".tsv";
        List<MultiOutputRecipe> list = new ArrayList<MultiOutputRecipe>();
        Set<String> seen = new HashSet<String>();
        InputStream stream = MultiOutputRecipeBooks.class.getResourceAsStream(resourcePath);
        if (stream != null) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            try {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    String[] parts = line.split("\t");
                    if (parts.length < 5) continue;
                    String inId = parts[0];
                    int inCnt = Integer.parseInt(parts[1]);
                    String[] outSpecs = parts[2].split(",");
                    List<MachineOutput> outputs = new ArrayList<MachineOutput>();
                    for (String spec : outSpecs) {
                        int star = spec.indexOf('*');
                        String oid = star >= 0 ? spec.substring(0, star) : spec;
                        int ocnt = star >= 0 ? Integer.parseInt(spec.substring(star + 1)) : 1;
                        outputs.add(new MachineOutput(oid, ocnt));
                    }
                    long energy = Long.parseLong(parts[3]);
                    int duration = Integer.parseInt(parts[4]);
                    int heat = parts.length > 5 ? Integer.parseInt(parts[5]) : 0;
                    int hardness = parts.length > 6 ? Integer.parseInt(parts[6]) : 0;
                    int fluid = parts.length > 7 ? Integer.parseInt(parts[7]) : 0;
                    String key = inId + ":" + inCnt;
                    if (seen.add(key)) {
                        list.add(new MultiOutputRecipe(inId, inCnt, outputs, energy, duration, heat, hardness, fluid));
                    }
                }
            } catch (IOException ex) {
                throw new IllegalStateException("Failed to read " + resourcePath, ex);
            } finally {
                try { reader.close(); } catch (IOException ignored) { }
            }
        }
        return new MultiOutputRecipeBook(list);
    }
}
