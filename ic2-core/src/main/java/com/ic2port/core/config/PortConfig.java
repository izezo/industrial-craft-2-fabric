package com.ic2port.core.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Validated configuration for the IC2 Experimental port, matching
 * {@code ic2port.ini} / {@code data/general.ini} sections and defaults.
 *
 * <p>Strictly Java 8 compatible so {@code ic2-core} builds cleanly across all
 * target toolchains.</p>
 */
public final class PortConfig {
    private final int networkNodeLimit;
    private final long cableLossPerBlock;
    private final boolean enableCableLoss;
    private final double cableLossFactor;
    private final boolean enableWorldGeneration;
    private final boolean generateTinOre;
    private final boolean generateLeadOre;
    private final boolean generateSilverOre;
    private final boolean generateUraniumOre;
    private final boolean generateRubberTrees;
    private final double rubberTreeChanceFactor;

    private final boolean enableOvervoltageExplosions;
    private final boolean enableCableElectrocution;
    private final boolean enableRadiation;
    private final boolean enableReactorMeltdown;
    private final boolean enableSteamBoilerExplosions;
    private final boolean enableNuke;

    private final double globalEuGenerationFactor;
    private final double solarFactor;
    private final double windFactor;
    private final double waterFactor;
    private final double coalFactor;
    private final double geothermalFactor;
    private final double nuclearFactor;
    private final double rtgFactor;
    private final double semifluidFactor;
    private final double kineticFactor;
    private final double stirlingFactor;

    private final long uuEnergyCost;
    private final int recyclerChanceDenominator;
    private final Set<String> recyclerBlacklist;
    private final float explosionPowerLimit;
    private final float nukeExplosionPowerLimit;
    private final double energyRetainedInStorageBlockDrops;
    private final double chunkLoaderEuPerChunk;
    private final int maxForcedChunksPerPlayer;
    private final int maxForcedChunksPerWorld;
    private final boolean quantumSpeedOnSprint;

    public PortConfig(int networkNodeLimit, long cableLossPerBlock, boolean enableWorldGeneration) {
        this(builder()
                .networkNodeLimit(networkNodeLimit)
                .cableLossPerBlock(cableLossPerBlock)
                .enableWorldGeneration(enableWorldGeneration));
    }

    private PortConfig(Builder builder) {
        if (builder.networkNodeLimit <= 0 || builder.networkNodeLimit > 1_000_000
                || builder.cableLossPerBlock < 0 || builder.cableLossPerBlock > 100_000L) {
            throw new IllegalArgumentException("configuration value outside bounds");
        }
        if (builder.uuEnergyCost <= 0 || builder.uuEnergyCost > 100_000_000L
                || builder.recyclerChanceDenominator <= 0 || builder.recyclerChanceDenominator > 1_000_000) {
            throw new IllegalArgumentException("UU / recycler configuration value outside bounds");
        }
        if (!Float.isFinite(builder.explosionPowerLimit) || builder.explosionPowerLimit < 0.0f || builder.explosionPowerLimit > 500.0f
                || !Float.isFinite(builder.nukeExplosionPowerLimit) || builder.nukeExplosionPowerLimit < 0.0f || builder.nukeExplosionPowerLimit > 500.0f) {
            throw new IllegalArgumentException("explosion power limit must be finite and within [0, 500]");
        }
        this.networkNodeLimit = builder.networkNodeLimit;
        this.cableLossPerBlock = builder.cableLossPerBlock;
        this.enableCableLoss = builder.enableCableLoss;
        this.cableLossFactor = builder.cableLossFactor;
        this.enableWorldGeneration = builder.enableWorldGeneration;
        this.generateTinOre = builder.generateTinOre;
        this.generateLeadOre = builder.generateLeadOre;
        this.generateSilverOre = builder.generateSilverOre;
        this.generateUraniumOre = builder.generateUraniumOre;
        this.generateRubberTrees = builder.generateRubberTrees;
        this.rubberTreeChanceFactor = builder.rubberTreeChanceFactor;
        this.enableOvervoltageExplosions = builder.enableOvervoltageExplosions;
        this.enableCableElectrocution = builder.enableCableElectrocution;
        this.enableRadiation = builder.enableRadiation;
        this.enableReactorMeltdown = builder.enableReactorMeltdown;
        this.enableSteamBoilerExplosions = builder.enableSteamBoilerExplosions;
        this.enableNuke = builder.enableNuke;
        this.globalEuGenerationFactor = builder.globalEuGenerationFactor;
        this.solarFactor = builder.solarFactor;
        this.windFactor = builder.windFactor;
        this.waterFactor = builder.waterFactor;
        this.coalFactor = builder.coalFactor;
        this.geothermalFactor = builder.geothermalFactor;
        this.nuclearFactor = builder.nuclearFactor;
        this.rtgFactor = builder.rtgFactor;
        this.semifluidFactor = builder.semifluidFactor;
        this.kineticFactor = builder.kineticFactor;
        this.stirlingFactor = builder.stirlingFactor;
        this.uuEnergyCost = builder.uuEnergyCost;
        this.recyclerChanceDenominator = builder.recyclerChanceDenominator;
        this.recyclerBlacklist = Collections.unmodifiableSet(new LinkedHashSet<String>(builder.recyclerBlacklist));
        this.explosionPowerLimit = builder.explosionPowerLimit;
        this.nukeExplosionPowerLimit = builder.nukeExplosionPowerLimit;
        this.energyRetainedInStorageBlockDrops = builder.energyRetainedInStorageBlockDrops;
        this.chunkLoaderEuPerChunk = builder.chunkLoaderEuPerChunk;
        this.maxForcedChunksPerPlayer = builder.maxForcedChunksPerPlayer;
        this.maxForcedChunksPerWorld = builder.maxForcedChunksPerWorld;
        this.quantumSpeedOnSprint = builder.quantumSpeedOnSprint;
    }

    public static PortConfig defaults() { return builder().build(); }
    public static Builder builder() { return new Builder(); }

    public Builder toBuilder() {
        return new Builder()
                .networkNodeLimit(networkNodeLimit)
                .cableLossPerBlock(cableLossPerBlock)
                .enableCableLoss(enableCableLoss)
                .cableLossFactor(cableLossFactor)
                .enableWorldGeneration(enableWorldGeneration)
                .generateTinOre(generateTinOre)
                .generateLeadOre(generateLeadOre)
                .generateSilverOre(generateSilverOre)
                .generateUraniumOre(generateUraniumOre)
                .generateRubberTrees(generateRubberTrees)
                .rubberTreeChanceFactor(rubberTreeChanceFactor)
                .enableOvervoltageExplosions(enableOvervoltageExplosions)
                .enableCableElectrocution(enableCableElectrocution)
                .enableRadiation(enableRadiation)
                .enableReactorMeltdown(enableReactorMeltdown)
                .enableSteamBoilerExplosions(enableSteamBoilerExplosions)
                .enableNuke(enableNuke)
                .globalEuGenerationFactor(globalEuGenerationFactor)
                .solarFactor(solarFactor)
                .windFactor(windFactor)
                .waterFactor(waterFactor)
                .coalFactor(coalFactor)
                .geothermalFactor(geothermalFactor)
                .nuclearFactor(nuclearFactor)
                .rtgFactor(rtgFactor)
                .semifluidFactor(semifluidFactor)
                .kineticFactor(kineticFactor)
                .stirlingFactor(stirlingFactor)
                .uuEnergyCost(uuEnergyCost)
                .recyclerChanceDenominator(recyclerChanceDenominator)
                .recyclerBlacklist(recyclerBlacklist)
                .explosionPowerLimit(explosionPowerLimit)
                .nukeExplosionPowerLimit(nukeExplosionPowerLimit)
                .energyRetainedInStorageBlockDrops(energyRetainedInStorageBlockDrops)
                .chunkLoaderEuPerChunk(chunkLoaderEuPerChunk)
                .maxForcedChunksPerPlayer(maxForcedChunksPerPlayer)
                .maxForcedChunksPerWorld(maxForcedChunksPerWorld)
                .quantumSpeedOnSprint(quantumSpeedOnSprint);
    }

    public int networkNodeLimit() { return networkNodeLimit; }
    public long cableLossPerBlock() { return cableLossPerBlock; }
    public boolean enableCableLoss() { return enableCableLoss; }
    public double cableLossFactor() { return cableLossFactor; }
    public boolean enableWorldGeneration() { return enableWorldGeneration; }
    public boolean generateTinOre() { return generateTinOre; }
    public boolean generateLeadOre() { return generateLeadOre; }
    public boolean generateSilverOre() { return generateSilverOre; }
    public boolean generateUraniumOre() { return generateUraniumOre; }
    public boolean generateRubberTrees() { return generateRubberTrees; }
    public double rubberTreeChanceFactor() { return rubberTreeChanceFactor; }

    public boolean enableOvervoltageExplosions() { return enableOvervoltageExplosions; }
    public boolean enableCableElectrocution() { return enableCableElectrocution; }
    public boolean enableRadiation() { return enableRadiation; }
    public boolean enableReactorMeltdown() { return enableReactorMeltdown; }
    public boolean enableSteamBoilerExplosions() { return enableSteamBoilerExplosions; }
    public boolean enableNuke() { return enableNuke; }

    public double globalEuGenerationFactor() { return globalEuGenerationFactor; }
    public double solarFactor() { return solarFactor; }
    public double windFactor() { return windFactor; }
    public double waterFactor() { return waterFactor; }
    public double coalFactor() { return coalFactor; }
    public double geothermalFactor() { return geothermalFactor; }
    public double nuclearFactor() { return nuclearFactor; }
    public double rtgFactor() { return rtgFactor; }
    public double semifluidFactor() { return semifluidFactor; }
    public double kineticFactor() { return kineticFactor; }
    public double stirlingFactor() { return stirlingFactor; }

    public long uuEnergyCost() { return uuEnergyCost; }
    public int recyclerChanceDenominator() { return recyclerChanceDenominator; }
    public Set<String> recyclerBlacklist() { return recyclerBlacklist; }
    public float explosionPowerLimit() { return explosionPowerLimit; }
    public float nukeExplosionPowerLimit() { return nukeExplosionPowerLimit; }
    public double energyRetainedInStorageBlockDrops() { return energyRetainedInStorageBlockDrops; }
    public double chunkLoaderEuPerChunk() { return chunkLoaderEuPerChunk; }
    public int maxForcedChunksPerPlayer() { return maxForcedChunksPerPlayer; }
    public int maxForcedChunksPerWorld() { return maxForcedChunksPerWorld; }
    public boolean quantumSpeedOnSprint() { return quantumSpeedOnSprint; }

    public boolean isRecyclerBlacklisted(String itemId) {
        if (itemId == null) return true;
        return recyclerBlacklist.contains(itemId);
    }

    public static PortConfig parseIni(List<String> lines) {
        Builder b = builder();
        if (lines == null) return b.build();
        String section = "";
        for (String raw : lines) {
            if (raw == null) continue;
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith(";") || line.startsWith("#")) continue;
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.substring(1, line.length() - 1).trim().toLowerCase(Locale.ROOT)
                        .replaceAll("\\s+", "");
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) continue;
            String key = line.substring(0, eq).trim();
            String val = stripInlineComment(line.substring(eq + 1).trim()).trim();
            applyEntry(b, section, key, val);
        }
        return b.build();
    }

    private static void applyEntry(Builder b, String section, String key, String val) {
        if ("worldgen".equals(section)) {
            if ("enableWorldGeneration".equals(key)) b.enableWorldGeneration(parseBool(val, b.enableWorldGeneration));
            else if ("generateTinOre".equals(key)) b.generateTinOre(parseBool(val, b.generateTinOre));
            else if ("generateLeadOre".equals(key)) b.generateLeadOre(parseBool(val, b.generateLeadOre));
            else if ("generateSilverOre".equals(key)) b.generateSilverOre(parseBool(val, b.generateSilverOre));
            else if ("generateUraniumOre".equals(key)) b.generateUraniumOre(parseBool(val, b.generateUraniumOre));
            else if ("generateRubberTrees".equals(key)) b.generateRubberTrees(parseBool(val, b.generateRubberTrees));
            else if ("rubberTreeChanceFactor".equals(key)) b.rubberTreeChanceFactor(clampDouble(parseDouble(val, b.rubberTreeChanceFactor), 0.0, 10.0));
        } else if ("network".equals(section)) {
            if ("networkNodeLimit".equals(key)) b.networkNodeLimit(Math.max(1, Math.min(1_000_000, parseInt(val, b.networkNodeLimit))));
            else if ("cableLossPerBlock".equals(key)) b.cableLossPerBlock(Math.max(0L, Math.min(100_000L, parseLong(val, b.cableLossPerBlock))));
            else if ("enableCableLoss".equals(key)) b.enableCableLoss(parseBool(val, b.enableCableLoss));
            else if ("cableLossFactor".equals(key)) b.cableLossFactor(clampDouble(parseDouble(val, b.cableLossFactor), 0.0, 100.0));
        } else if ("protection".equals(section)) {
            if ("reactorExplosionPowerLimit".equals(key)) b.explosionPowerLimit(Math.max(0.0f, Math.min(500.0f, parseFloat(val, b.explosionPowerLimit))));
            else if ("nukeExplosionPowerLimit".equals(key)) b.nukeExplosionPowerLimit(Math.max(0.0f, Math.min(500.0f, parseFloat(val, b.nukeExplosionPowerLimit))));
            else if ("enableNuke".equals(key)) b.enableNuke(parseBool(val, b.enableNuke));
            else if ("enableRadiation".equals(key)) b.enableRadiation(parseBool(val, b.enableRadiation));
            else if ("enableReactorMeltdown".equals(key)) b.enableReactorMeltdown(parseBool(val, b.enableReactorMeltdown));
            else if ("enableSteamBoilerExplosions".equals(key)) b.enableSteamBoilerExplosions(parseBool(val, b.enableSteamBoilerExplosions));
        } else if ("balance".equals(section)) {
            if ("uuEnergyCost".equals(key)) b.uuEnergyCost(Math.max(1L, Math.min(100_000_000L, parseLong(val, b.uuEnergyCost))));
            else if ("uuEnergyFactor".equals(key)) b.uuEnergyCost(Math.max(1L, Math.min(100_000_000L, Math.round(1_000_000.0 * clampDouble(parseDouble(val, 1.0), 0.001, 100.0)))));
            else if ("recyclerChanceDenominator".equals(key)) b.recyclerChanceDenominator(Math.max(1, Math.min(1_000_000, parseInt(val, b.recyclerChanceDenominator))));
            else if ("recyclerBlacklist".equals(key)) b.recyclerBlacklist(parseCsv(val));
            else if ("energyRetainedInStorageBlockDrops".equals(key)) b.energyRetainedInStorageBlockDrops(clampDouble(parseDouble(val, b.energyRetainedInStorageBlockDrops), 0.0, 1.0));
            else if ("euPerChunk".equals(key)) b.chunkLoaderEuPerChunk(clampDouble(parseDouble(val, b.chunkLoaderEuPerChunk), 0.0, 100_000.0));
            else if ("maxForcedChunksPerPlayer".equals(key)) b.maxForcedChunksPerPlayer(Math.max(0, Math.min(1000, parseInt(val, b.maxForcedChunksPerPlayer))));
            else if ("maxForcedChunksPerWorld".equals(key)) b.maxForcedChunksPerWorld(Math.max(0, Math.min(10_000, parseInt(val, b.maxForcedChunksPerWorld))));
        } else if ("balance/energy/generator".equals(section)) {
            if ("globalEuGenerationFactor".equals(key)) b.globalEuGenerationFactor(clampDouble(parseDouble(val, b.globalEuGenerationFactor), 0.0, 100.0));
            else if ("generator".equals(key)) b.coalFactor(clampDouble(parseDouble(val, b.coalFactor), 0.0, 100.0));
            else if ("geothermal".equals(key)) b.geothermalFactor(clampDouble(parseDouble(val, b.geothermalFactor), 0.0, 100.0));
            else if ("water".equals(key)) b.waterFactor(clampDouble(parseDouble(val, b.waterFactor), 0.0, 100.0));
            else if ("solar".equals(key)) b.solarFactor(clampDouble(parseDouble(val, b.solarFactor), 0.0, 100.0));
            else if ("wind".equals(key)) b.windFactor(clampDouble(parseDouble(val, b.windFactor), 0.0, 100.0));
            else if ("nuclear".equals(key)) b.nuclearFactor(clampDouble(parseDouble(val, b.nuclearFactor), 0.0, 100.0));
            else if ("radioisotope".equals(key)) b.rtgFactor(clampDouble(parseDouble(val, b.rtgFactor), 0.0, 100.0));
            else if ("semiFluidBiogas".equals(key) || "semifluid".equals(key)) b.semifluidFactor(clampDouble(parseDouble(val, b.semifluidFactor), 0.0, 100.0));
            else if ("Kinetic".equals(key) || "kinetic".equals(key)) b.kineticFactor(clampDouble(parseDouble(val, b.kineticFactor), 0.0, 100.0));
            else if ("Stirling".equals(key) || "stirling".equals(key)) b.stirlingFactor(clampDouble(parseDouble(val, b.stirlingFactor), 0.0, 100.0));
        } else if ("misc".equals(section)) {
            if ("enableEnetExplosions".equals(key) || "enableOvervoltageExplosions".equals(key)) {
                b.enableOvervoltageExplosions(parseBool(val, b.enableOvervoltageExplosions));
            } else if ("enableCableElectrocution".equals(key)) {
                b.enableCableElectrocution(parseBool(val, b.enableCableElectrocution));
            } else if ("quantumSpeedOnSprint".equals(key)) {
                b.quantumSpeedOnSprint(parseBool(val, b.quantumSpeedOnSprint));
            }
        }
    }

    public List<String> toIni() {
        List<String> out = new ArrayList<String>();
        out.add("; IC2 Port configuration (IC2 Experimental 2.8.222-ex112 defaults)");
        out.add("");
        out.add("[worldgen]");
        out.add("enableWorldGeneration = " + enableWorldGeneration);
        out.add("generateTinOre = " + generateTinOre);
        out.add("generateLeadOre = " + generateLeadOre);
        out.add("generateSilverOre = " + generateSilverOre);
        out.add("generateUraniumOre = " + generateUraniumOre);
        out.add("generateRubberTrees = " + generateRubberTrees);
        out.add("rubberTreeChanceFactor = " + rubberTreeChanceFactor);
        out.add("");
        out.add("[network]");
        out.add("networkNodeLimit = " + networkNodeLimit);
        out.add("enableCableLoss = " + enableCableLoss);
        out.add("cableLossFactor = " + cableLossFactor);
        out.add("cableLossPerBlock = " + cableLossPerBlock);
        out.add("");
        out.add("[protection]");
        out.add("enableNuke = " + enableNuke);
        out.add("enableRadiation = " + enableRadiation);
        out.add("enableReactorMeltdown = " + enableReactorMeltdown);
        out.add("enableSteamBoilerExplosions = " + enableSteamBoilerExplosions);
        out.add("reactorExplosionPowerLimit = " + explosionPowerLimit);
        out.add("nukeExplosionPowerLimit = " + nukeExplosionPowerLimit);
        out.add("");
        out.add("[balance]");
        out.add("uuEnergyCost = " + uuEnergyCost);
        out.add("recyclerChanceDenominator = " + recyclerChanceDenominator);
        out.add("recyclerBlacklist = " + joinCsv(recyclerBlacklist));
        out.add("energyRetainedInStorageBlockDrops = " + energyRetainedInStorageBlockDrops);
        out.add("euPerChunk = " + chunkLoaderEuPerChunk);
        out.add("maxForcedChunksPerPlayer = " + maxForcedChunksPerPlayer);
        out.add("maxForcedChunksPerWorld = " + maxForcedChunksPerWorld);
        out.add("");
        out.add("[balance / energy / generator]");
        out.add("globalEuGenerationFactor = " + globalEuGenerationFactor);
        out.add("generator = " + coalFactor);
        out.add("geothermal = " + geothermalFactor);
        out.add("water = " + waterFactor);
        out.add("solar = " + solarFactor);
        out.add("wind = " + windFactor);
        out.add("nuclear = " + nuclearFactor);
        out.add("radioisotope = " + rtgFactor);
        out.add("semifluid = " + semifluidFactor);
        out.add("kinetic = " + kineticFactor);
        out.add("stirling = " + stirlingFactor);
        out.add("");
        out.add("[misc]");
        out.add("enableOvervoltageExplosions = " + enableOvervoltageExplosions);
        out.add("enableCableElectrocution = " + enableCableElectrocution);
        out.add("quantumSpeedOnSprint = " + quantumSpeedOnSprint);
        return out;
    }

    private static Set<String> parseCsv(String val) {
        Set<String> set = new LinkedHashSet<String>();
        if (val == null || val.trim().isEmpty()) return set;
        String[] parts = val.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) set.add(normalizeBlacklistEntry(trimmed));
        }
        return set;
    }

    private static String stripInlineComment(String raw) {
        String s = raw == null ? "" : raw;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c == '#' || c == ';') && (i == 0 || Character.isWhitespace(s.charAt(i - 1)))) {
                return s.substring(0, i);
            }
        }
        return s;
    }

    private static String normalizeBlacklistEntry(String entry) {
        if ("IC2:scaffold".equals(entry) || "IC2:scaffold_wood".equals(entry)) return "ic2port:scaffold_wood";
        if ("IC2:scaffold_iron".equals(entry)) return "ic2port:scaffold_iron";
        if (entry.startsWith("IC2:")) return "ic2port:" + entry.substring(4);
        return entry;
    }

    private static String joinCsv(Set<String> set) {
        StringBuilder sb = new StringBuilder();
        for (String item : set) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(item);
        }
        return sb.toString();
    }

    private static boolean parseBool(String v, boolean fallback) {
        if ("true".equalsIgnoreCase(v)) return true;
        if ("false".equalsIgnoreCase(v)) return false;
        return fallback;
    }

    private static int parseInt(String v, int fallback) {
        try { return Integer.parseInt(v); } catch (NumberFormatException e) { return fallback; }
    }

    private static long parseLong(String v, long fallback) {
        try { return Long.parseLong(v); } catch (NumberFormatException e) { return fallback; }
    }

    private static float parseFloat(String v, float fallback) {
        try {
            float parsed = Float.parseFloat(v);
            return Float.isFinite(parsed) ? parsed : fallback;
        } catch (NumberFormatException e) { return fallback; }
    }

    private static double clampDouble(double v, double lo, double hi) {
        return Double.isFinite(v) ? Math.max(lo, Math.min(hi, v)) : lo;
    }

    private static double parseDouble(String v, double fallback) {
        try {
            double parsed = Double.parseDouble(v);
            return Double.isFinite(parsed) ? parsed : fallback;
        } catch (NumberFormatException e) { return fallback; }
    }

    public static final class Builder {
        private int networkNodeLimit = 4096;
        private long cableLossPerBlock = 0;
        private boolean enableCableLoss = true;
        private double cableLossFactor = 1.0;
        private boolean enableWorldGeneration = true;
        private boolean generateTinOre = true;
        private boolean generateLeadOre = true;
        private boolean generateSilverOre = true;
        private boolean generateUraniumOre = true;
        private boolean generateRubberTrees = true;
        private double rubberTreeChanceFactor = 1.0;

        private boolean enableOvervoltageExplosions = true;
        private boolean enableCableElectrocution = true;
        private boolean enableRadiation = true;
        private boolean enableReactorMeltdown = true;
        private boolean enableSteamBoilerExplosions = true;
        private boolean enableNuke = true;

        private double globalEuGenerationFactor = 1.0;
        private double solarFactor = 1.0;
        private double windFactor = 1.0;
        private double waterFactor = 1.0;
        private double coalFactor = 1.0;
        private double geothermalFactor = 1.0;
        private double nuclearFactor = 1.0;
        private double rtgFactor = 1.0;
        private double semifluidFactor = 1.0;
        private double kineticFactor = 1.0;
        private double stirlingFactor = 1.0;

        private long uuEnergyCost = 1_000_000L;
        private int recyclerChanceDenominator = 8;
        private Set<String> recyclerBlacklist = defaultBlacklist();
        private float explosionPowerLimit = 45.0f;
        private float nukeExplosionPowerLimit = 60.0f;
        private double energyRetainedInStorageBlockDrops = 0.8;
        private double chunkLoaderEuPerChunk = 1.0;
        private int maxForcedChunksPerPlayer = 25;
        private int maxForcedChunksPerWorld = 100;
        private boolean quantumSpeedOnSprint = true;

        private static Set<String> defaultBlacklist() {
            Set<String> defaults = new LinkedHashSet<String>();
            defaults.add("minecraft:glass_pane");
            defaults.add("minecraft:stick");
            defaults.add("minecraft:snowball");
            defaults.add("minecraft:snow_block");
            defaults.add("minecraft:snow");
            defaults.add("ic2port:scaffold_wood");
            defaults.add("ic2port:scaffold_iron");
            return defaults;
        }

        public Builder networkNodeLimit(int v) { this.networkNodeLimit = v; return this; }
        public Builder cableLossPerBlock(long v) { this.cableLossPerBlock = v; return this; }
        public Builder enableCableLoss(boolean v) { this.enableCableLoss = v; return this; }
        public Builder cableLossFactor(double v) { this.cableLossFactor = Double.isFinite(v) ? Math.max(0.0, Math.min(100.0, v)) : 1.0; return this; }
        public Builder enableWorldGeneration(boolean v) { this.enableWorldGeneration = v; return this; }
        public Builder generateTinOre(boolean v) { this.generateTinOre = v; return this; }
        public Builder generateLeadOre(boolean v) { this.generateLeadOre = v; return this; }
        public Builder generateSilverOre(boolean v) { this.generateSilverOre = v; return this; }
        public Builder generateUraniumOre(boolean v) { this.generateUraniumOre = v; return this; }
        public Builder generateRubberTrees(boolean v) { this.generateRubberTrees = v; return this; }
        public Builder rubberTreeChanceFactor(double v) { this.rubberTreeChanceFactor = Double.isFinite(v) ? Math.max(0.0, Math.min(10.0, v)) : 1.0; return this; }
        public Builder enableOvervoltageExplosions(boolean v) { this.enableOvervoltageExplosions = v; return this; }
        public Builder enableCableElectrocution(boolean v) { this.enableCableElectrocution = v; return this; }
        public Builder enableRadiation(boolean v) { this.enableRadiation = v; return this; }
        public Builder enableReactorMeltdown(boolean v) { this.enableReactorMeltdown = v; return this; }
        public Builder enableSteamBoilerExplosions(boolean v) { this.enableSteamBoilerExplosions = v; return this; }
        public Builder enableNuke(boolean v) { this.enableNuke = v; return this; }
        public Builder globalEuGenerationFactor(double v) { this.globalEuGenerationFactor = Double.isFinite(v) ? Math.max(0.0, Math.min(100.0, v)) : 1.0; return this; }
        public Builder solarFactor(double v) { this.solarFactor = Double.isFinite(v) ? Math.max(0.0, Math.min(100.0, v)) : 1.0; return this; }
        public Builder windFactor(double v) { this.windFactor = Double.isFinite(v) ? Math.max(0.0, Math.min(100.0, v)) : 1.0; return this; }
        public Builder waterFactor(double v) { this.waterFactor = Double.isFinite(v) ? Math.max(0.0, Math.min(100.0, v)) : 1.0; return this; }
        public Builder coalFactor(double v) { this.coalFactor = Double.isFinite(v) ? Math.max(0.0, Math.min(100.0, v)) : 1.0; return this; }
        public Builder geothermalFactor(double v) { this.geothermalFactor = Double.isFinite(v) ? Math.max(0.0, Math.min(100.0, v)) : 1.0; return this; }
        public Builder nuclearFactor(double v) { this.nuclearFactor = Double.isFinite(v) ? Math.max(0.0, Math.min(100.0, v)) : 1.0; return this; }
        public Builder rtgFactor(double v) { this.rtgFactor = Double.isFinite(v) ? Math.max(0.0, Math.min(100.0, v)) : 1.0; return this; }
        public Builder semifluidFactor(double v) { this.semifluidFactor = Double.isFinite(v) ? Math.max(0.0, Math.min(100.0, v)) : 1.0; return this; }
        public Builder kineticFactor(double v) { this.kineticFactor = Double.isFinite(v) ? Math.max(0.0, Math.min(100.0, v)) : 1.0; return this; }
        public Builder stirlingFactor(double v) { this.stirlingFactor = Double.isFinite(v) ? Math.max(0.0, Math.min(100.0, v)) : 1.0; return this; }
        public Builder uuEnergyCost(long v) { this.uuEnergyCost = v; return this; }
        public Builder recyclerChanceDenominator(int v) { this.recyclerChanceDenominator = v; return this; }
        public Builder recyclerBlacklist(Set<String> v) {
            this.recyclerBlacklist = new LinkedHashSet<String>(v);
            return this;
        }
        public Builder explosionPowerLimit(float v) { this.explosionPowerLimit = v; return this; }
        public Builder nukeExplosionPowerLimit(float v) { this.nukeExplosionPowerLimit = v; return this; }
        public Builder energyRetainedInStorageBlockDrops(double v) {
            this.energyRetainedInStorageBlockDrops = Double.isFinite(v) ? Math.max(0.0, Math.min(1.0, v)) : 0.8;
            return this;
        }
        public Builder chunkLoaderEuPerChunk(double v) { this.chunkLoaderEuPerChunk = Double.isFinite(v) ? Math.max(0.0, Math.min(100_000.0, v)) : 1.0; return this; }
        public Builder maxForcedChunksPerPlayer(int v) { this.maxForcedChunksPerPlayer = Math.max(0, Math.min(1000, v)); return this; }
        public Builder maxForcedChunksPerWorld(int v) { this.maxForcedChunksPerWorld = Math.max(0, Math.min(10_000, v)); return this; }
        public Builder quantumSpeedOnSprint(boolean v) { this.quantumSpeedOnSprint = v; return this; }

        public PortConfig build() { return new PortConfig(this); }
    }
}
