package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.feature.tree.RainforestTrees;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;

/** Enabled DecoShrub entries, instantiated per pass instead of sharing mutable deco state. */
public final class ShrubDecoration {
    private ShrubDecoration() {}

    public static void shrubs(DecorationContext context, TreeWood wood, int loops, int maxY, int chance) {
        decorate(context.world(), context.random(), context.chunk(), context.village(), loops, maxY, chance,
                wood.log(), wood.leaves(), true);
    }

    /** Oak shrubs of which every fifth leaf flowers. */
    public static void floweringShrubs(DecorationContext context, int loops) {
        decorate(context.world(), context.random(), context.chunk(), context.village(), loops, 255, 1,
                TreeWood.OAK.log(), TreeWood.OAK.leaves(), true, RainforestTrees::floweringOak);
    }

    public static void plains(FeatureWorld world, Random random, ChunkPos chunk, boolean hasVillage) {
        decorate(world, random, chunk, hasVillage, 1, 110, 36,
                Blocks.OAK_LOG.defaultBlockState(), Blocks.OAK_LEAVES.defaultBlockState());
    }

    public static void taiga(FeatureWorld world, Random random, ChunkPos chunk, boolean hasVillage, int loops) {
        decorate(world, random, chunk, hasVillage, loops, 100, 6,
                Blocks.SPRUCE_LOG.defaultBlockState(), Blocks.SPRUCE_LEAVES.defaultBlockState());
    }

    public static void oldGrowthPine(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        decorate(world, random, chunk, village, 1, 100, 10,
                Blocks.OAK_LOG.defaultBlockState(), Blocks.OAK_LEAVES.defaultBlockState());
    }

    public static void decorate(FeatureWorld world, Random random, ChunkPos chunk, boolean hasVillage,
                                  int loops, int maxY, int chance, BlockState log, BlockState leaves) {
        decorate(world, random, chunk, hasVillage, loops, maxY, chance, log, leaves, false);
    }

    public static void flowerForest(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        decorate(world, random, chunk, village, 3, 110, 3,
                Blocks.OAK_LOG.defaultBlockState(), Blocks.OAK_LEAVES.defaultBlockState(), true);
    }

    public static void decorate(FeatureWorld world, Random random, ChunkPos chunk, boolean hasVillage,
                                 int loops, int maxY, int chance, BlockState log, BlockState leaves, boolean firstAir) {
        decorate(world, random, chunk, hasVillage, loops, maxY, chance, log, leaves, firstAir, unused -> leaves);
    }

    public static void decorate(FeatureWorld world, Random random, ChunkPos chunk, boolean hasVillage,
                         int loops, int maxY, int chance, BlockState log, BlockState leaves, boolean firstAir,
                         Function<Random, BlockState> leafChoice) {
        if (hasVillage) return;
        // Preserve the source's initial size draw, followed by the configured range draw.
        random.nextInt(4);
        int size = 3 + random.nextInt(2);
        WorldGenShrubRTG shrub = new WorldGenShrubRTG(size, log, leaves, false, leafChoice);
        for (int i = 0; i < loops; i++) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            int y = firstAir ? world.firstAirY(x, z) : world.surfaceY(x, z);
            if (y < 1 || y > maxY) continue;
            if (random.nextInt(chance) == 0) shrub.generate(world, random, new BlockPos(x, y, z));
        }
    }
}
