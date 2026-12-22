package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** DecoCollectionIceTrees' packed ice batches, before its separate shrub pass. */
public final class IceSpikes {
    private IceSpikes() {}

    public static void decorate(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village) {
        int x = chunk.getMinBlockX() + 8;
        int z = chunk.getMinBlockZ() + 8;
        float frequency = noise.simplexInstance(9).noise2f(x / 100f, z / 100f) * 6f + 0.8f;
        band(world, random, chunk, village, frequency, -1f, 3f, 1, 8, 18);
        band(world, random, chunk, village, frequency, -3f, -1f, 2, 5, 13);
        band(world, random, chunk, village, frequency, 3f, 5f, 2, 5, 13);
        FixedTreeBatch.generate(world, random, chunk, village, 1, 63, 100, rng -> rng.nextInt(8) == 0,
                (access, rng, pos) -> place(access, rng, pos, 5, 11));
    }

    private static void band(FeatureWorld world, Random random, ChunkPos chunk, boolean village,
                             float noise, float min, float max, int loops, int minCrown, int maxCrown) {
        // The source's 50/50 helper chooses between identical entries.
        random.nextBoolean();
        FixedTreeBatch.generate(world, random, chunk, village, loops, 63, 85,
                rng -> rng.nextInt(2) == 0 && noise >= min && noise <= max,
                (access, rng, pos) -> place(access, rng, pos, minCrown, maxCrown));
    }

    private static void place(FeatureWorld world, Random random, BlockPos pos, int minCrown, int maxCrown) {
        // The fixed trunk size still consumes a draw in DecoTree.
        random.nextInt(1);
        IceSpikeRTG spike = new IceSpikeRTG();
        spike.setCrownSize(minCrown + random.nextInt(maxCrown - minCrown + 1));
        spike.generate(world, random, pos);
    }
}
