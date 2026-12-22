package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** The source DecoTree collects candidates before consuming any tree geometry draws. */
final class FixedTreeBatch {
    private FixedTreeBatch() {}

    static void generate(FeatureWorld world, Random random, ChunkPos chunk, boolean village,
                         int loops, int minY, int maxY, Predicate<Random> condition, Generator generator) {
        int attempts = TreeDensity.attempts(loops, world, random);
        if (attempts == 0 || village) return;
        BlockPos[] positions = new BlockPos[attempts];
        int count = 0;
        for (int i = 0; i < attempts * 2 && count < attempts; i++) {
            int x = chunk.getMinBlockX() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + random.nextInt(16);
            int y = world.firstAirY(x, z);
            if (y < minY || y > maxY || !condition.test(random)) continue;
            positions[count++] = new BlockPos(x, y, z);
        }
        for (int i = 0; i < count; i++) generator.generate(world, random, positions[i]);
    }

    @FunctionalInterface
    interface Generator {
        void generate(FeatureWorld world, Random random, BlockPos pos);
    }
}
