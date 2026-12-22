package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.world.level.ChunkPos;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Austrian pine batches of the three mapped Extreme Hills variants. */
public final class WindsweptTrees {
    private WindsweptTrees() {}

    public static float density(TerrainNoise noise, ChunkPos chunk) {
        int x = chunk.getMinBlockX() + 8;
        int z = chunk.getMinBlockZ() + 8;
        return noise.simplexInstance(9).noise2f(x / 100f, z / 100f) * 6f + 0.8f;
    }

    public static void batch(FeatureWorld world, Random random, ChunkPos chunk, boolean village, int loops,
                              int chance, int maxY, int minTrunk, int maxTrunk, int minCrown, int maxCrown) {
        var materials = random.nextBoolean() ? TreeMaterials.OAK : TreeMaterials.SPRUCE;
        if (loops < 1) return;
        var pine = new TreeRTGPinusNigra();
        materials.applyTo(pine);
        FixedTreeBatch.generate(world, random, chunk, village, loops, 63, maxY, rng -> rng.nextInt(chance) == 0,
                (access, rng, pos) -> {
                    pine.setTrunkSize(minTrunk + rng.nextInt(maxTrunk - minTrunk + 1));
                    pine.setCrownSize(minCrown + rng.nextInt(maxCrown - minCrown + 1));
                    pine.generate(access, rng, pos);
                });
    }
}
