package com.ic2port.core.catalog;

import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.MachineSpec;
import com.ic2port.core.recipe.MachineRecipe;

import java.io.PrintWriter;
import java.util.LinkedHashSet;
import java.util.Set;

/** Dumps every core recipe book as CSV, for data/reference/machine-recipes.csv. */
public final class RecipeDump {
    public static void main(String[] args) throws Exception {
        PrintWriter out = args.length > 0 ? new PrintWriter(args[0], "UTF-8")
                : new PrintWriter(System.out);
        out.println("machine,input,input_count,output,output_count,energy_eu,duration_ticks,status,source");
        Set<String> seen = new LinkedHashSet<String>();
        for (MachineSpec spec : MachineCatalog.all()) {
            for (MachineRecipe recipe : spec.recipes().all()) {
                String key = spec.id() + "|" + recipe.input();
                if (!seen.add(key)) continue;
                out.println(String.join(",",
                        spec.id(), recipe.input(), String.valueOf(recipe.inputCount()),
                        recipe.output(), String.valueOf(recipe.outputCount()),
                        String.valueOf(recipe.energyCost()), String.valueOf(recipe.duration()),
                        "implemented", "local-port-baseline"));
            }
        }
        out.flush();
        if (args.length > 0) out.close();
    }
}
