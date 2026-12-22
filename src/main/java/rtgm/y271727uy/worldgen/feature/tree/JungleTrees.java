package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.world.level.ChunkPos;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** The two enabled tree decorations of DecoCollectionJungle. */
public final class JungleTrees {
    private JungleTrees() {}

    public static void decorate(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        if (random.nextInt(3) != 0) {
            FixedTreeBatch.generate(world, random, chunk, village, 3, 63, 160,
                    rng -> rng.nextInt(3) == 0, WorldGenMegaJungleRTG::generate);
        } else {
            // The source gives DecoTree a separate Rhizophora with default oak states and zero size ranges.
            TreeRTG mangrove = new TreeRTGRhizophoraMucronata(13f, 4, 4, 0.2f);
            FixedTreeBatch.generate(world, random, chunk, village, 3, 63, 160, rng -> rng.nextInt(3) == 0, (access, rng, pos) -> {
                mangrove.setTrunkSize(rng.nextInt(1));
                mangrove.setCrownSize(rng.nextInt(1));
                mangrove.generate(access, rng, pos);
            });
        }

        TreeRTG palm = new TreeRTGCocosNucifera();
        FixedTreeBatch.generate(world, random, chunk, village, 1, 63, 160, rng -> rng.nextInt(4) == 0, (access, rng, pos) -> {
            palm.setTrunkSize(7 + rng.nextInt(3));
            palm.setCrownSize(6 + rng.nextInt(3));
            palm.generate(access, rng, pos);
        });
    }
}
