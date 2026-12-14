package com.ic2port.core.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Stable per-chunk vein origins. Adapters decide how each vein is placed. */
public final class OreGenerationPlan {
    public static final class Vein {
        private final int x;
        private final int y;
        private final int z;
        private final int size;

        private Vein(int x, int y, int z, int size) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.size = size;
        }

        public int x() { return x; }
        public int y() { return y; }
        public int z() { return z; }
        public int size() { return size; }
    }

    private OreGenerationPlan() { }

    /**
     * Creates a deterministic plan from world seed and chunk coordinates. The
     * random stream is isolated per chunk, so generation order cannot affect it.
     */
    public static List<Vein> forChunk(OreGenerationSpec spec, long worldSeed, int chunkX, int chunkZ) {
        if (spec == null) throw new NullPointerException("spec is required");
        long seed = worldSeed;
        seed ^= (long) chunkX * 341873128712L;
        seed ^= (long) chunkZ * 132897987541L;
        seed ^= (long) spec.oreId().hashCode() * 0x9E3779B97F4A7C15L;
        Random random = new Random(seed);
        List<Vein> veins = new ArrayList<Vein>(spec.veinsPerChunk());
        int height = spec.maxY() - spec.minY() + 1;
        for (int i = 0; i < spec.veinsPerChunk(); i++) {
            veins.add(new Vein(random.nextInt(16), spec.minY() + random.nextInt(height),
                    random.nextInt(16), spec.veinSize()));
        }
        return Collections.unmodifiableList(veins);
    }
}
