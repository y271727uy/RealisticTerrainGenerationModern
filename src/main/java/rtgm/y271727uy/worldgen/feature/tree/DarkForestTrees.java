package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Fixed-size DecoTree batches from the two legacy roofed-forest profiles. */
public final class DarkForestTrees {
    private static final int ROOFED_FOREST_OBSTRUCTION = 6;

    private DarkForestTrees() {}

    public static void forest(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        TreeRTG ceiba = new TreeRTGCeibaPentandra();
        batch(world, random, chunk, village, ceiba, 4, 110, 2, 3, 5, 8, true);

        // DecoHelperRandomSplit continues through every entry after the selected one.
        int choice = random.nextInt(24);
        if (choice < 11) {
            batch(world, random, chunk, village, new TreeRTGRhizophoraMucronata(5f, ROOFED_FOREST_OBSTRUCTION),
                    6, 110, 2, 3, 5, 8, true);
        }
        if (choice < 22) batch(world, random, chunk, village, ceiba, 4, 110, 2, 3, 5, 8, true);
        batch(world, random, chunk, village, new TreeRTGAcaciaBucheri(ROOFED_FOREST_OBSTRUCTION),
                3, 230, 3, 6, 3, 8, true);
    }

    public static void mountains(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village) {
        float distribution = noise.simplexInstance(9).noise2f((chunk.getMinBlockX() + 8) / 80f,
                (chunk.getMinBlockZ() + 8) / 80f) * 60f - 15f;
        batch(world, random, chunk, village, new TreeRTGRhizophoraMucronata(13f, 4),
                6, 120, 3, 4, 7, 12, distribution > 0f);
    }

    private static void batch(FeatureWorld world, Random random, ChunkPos chunk, boolean village, TreeRTG tree,
                              int loops, int maxY, int minTrunk, int maxTrunk, int minCrown, int maxCrown,
                              boolean distributionAllows) {
        tree.setLogBlock(Blocks.DARK_OAK_LOG.defaultBlockState());
        tree.setLeavesBlock(Blocks.DARK_OAK_LEAVES.defaultBlockState());
        FixedTreeBatch.generate(world, random, chunk, village, loops, 63, maxY,
                rng -> distributionAllows && rng.nextInt(1) == 0,
                (access, rng, pos) -> {
                    tree.setTrunkSize(minTrunk + rng.nextInt(maxTrunk - minTrunk + 1));
                    tree.setCrownSize(minCrown + rng.nextInt(maxCrown - minCrown + 1));
                    tree.generate(access, rng, pos);
                });
    }
}
