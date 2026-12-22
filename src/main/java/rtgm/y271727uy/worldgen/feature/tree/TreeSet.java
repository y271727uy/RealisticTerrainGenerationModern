package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Placement loop shared by RTGC's weighted DecoTreeSet entries. */
final class TreeSet {
    static void decorate(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village,
                         float average, BiConsumer<BlockPos, TreeDensityLimiter> attempt) {
        decorate(world, noise, random, chunk, village, 2.5f, average, false, attempt);
    }

    static void decorate(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village,
                         float amplitude, float average, boolean fractional, BiConsumer<BlockPos, TreeDensityLimiter> attempt) {
        int originX = chunk.getMinBlockX() + 8;
        int originZ = chunk.getMinBlockZ() + 8;
        float frequency = noise.simplexInstance(9).noise2f(originX / 837f, originZ / 837f) * amplitude + average;
        var budget = new TreeDensityLimiter(TreeDensity.area(fractional ? frequency : (int) frequency, world));
        while (budget.notDone()) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            var pos = new BlockPos(x, world.canopyHeight(x, z), z);
            if (village) {
                // DecoTreeSet checks its unraised population column before selecting the species.
                var column = pos.atY(0);
                if (world.getBlockState(column.below()).is(Blocks.FARMLAND) || !WoodlandTrees.clearArea(world, column)) return;
            }
            attempt.accept(pos, budget);
        }
    }

    private TreeSet() {}
}
