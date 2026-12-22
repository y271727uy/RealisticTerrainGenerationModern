package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.world.level.ChunkPos;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Fixed tree batches used by the desert river and wooded mesa collections. */
public final class AridTrees {
    private AridTrees() {}

    public static void oasis(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        var acacia = new TreeRTGAcaciaBucheri(4);
        FixedTreeBatch.generate(world, random, chunk, village, 1, 63, 65, rng -> true, (access, rng, pos) -> {
            acacia.setTrunkSize(2 + rng.nextInt(3));
            acacia.setCrownSize(3 + rng.nextInt(4));
            acacia.generate(access, rng, pos);
        });
    }

    public static void woodedBadlands(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk,
                                     boolean village) {
        float distribution = noise.simplexInstance(9).noise2f((chunk.getMinBlockX() + 8) / 24f,
                (chunk.getMinBlockZ() + 8) / 24f);
        FixedTreeBatch.generate(world, random, chunk, village, 24, 74, 230,
                rng -> distribution > 0f && rng.nextInt(1) == 0, WorldGenOakRTG::generate);
    }
}
