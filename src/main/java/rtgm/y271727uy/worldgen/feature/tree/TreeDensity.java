package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Preserve RTGC's expected density, including fractional batches approved for the modern port. */
public final class TreeDensity {
    private TreeDensity() {}

    static int attempts(int loops, FeatureWorld world, Random random) {
        return attempts(loops, world.treeDensityMultiplier(), 1, random);
    }

    static float area(float attempts, FeatureWorld world) {
        return (float) (attempts * 0.4f * world.treeDensityMultiplier());
    }

    public static int attempts(int loops, double global, double biome, Random random) {
        double expected = loops * 0.4f * Math.min(Math.max(0, global * biome), 5.0);
        int whole = (int) expected;
        double fraction = expected - whole;
        return whole + (fraction > 0 && random.nextFloat() < fraction ? 1 : 0);
    }
}
