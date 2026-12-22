package rtgm.y271727uy.worldgen.feature;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.biome.DecorationContext;

/** WhichOnesPink's DecoBoulder entries for the migrated biome collections. */
public final class BoulderDecoration {
    private static final List<Block> GROUND = List.of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE,
            Blocks.GRAVEL, Blocks.CLAY, Blocks.SAND, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.RED_SAND,
            Blocks.GRANITE, Blocks.POLISHED_GRANITE, Blocks.DIORITE, Blocks.POLISHED_DIORITE,
            Blocks.ANDESITE, Blocks.POLISHED_ANDESITE);

    private BoulderDecoration() {}

    public static void boulders(DecorationContext context, Block stone, int attempts, int chance, int maxY) {
        decorate(context.world(), context.random(), context.chunk(), context.village(), attempts, chance, maxY, true, stone);
    }

    public static void taiga(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        decorate(world, random, chunk, village, 2, 20);
    }

    public static void oldGrowthPine(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        decorate(world, random, chunk, village, 3, 16);
    }

    public static void darkForest(FeatureWorld world, Random random, ChunkPos chunk, boolean village, int chance) {
        decorate(world, random, chunk, village, 2, chance, 80, true);
    }

    public static void jungle(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        decorate(world, random, chunk, village, 2, 16, 95, true);
    }

    public static void windswept(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        decorate(world, random, chunk, village, 2, 12, 90, true);
    }

    public static void snowyBeach(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        var blob = new WorldGenBlob(Blocks.COBBLESTONE.defaultBlockState(), 0,
                List.of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.GRAVEL, Blocks.CLAY, Blocks.SAND), true);
        decorate(world, random, chunk, village, 3, 16, 60, 95, true, blob);
    }

    public static void badlands(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        decorate(world, random, chunk, village, 2, 10, 83, true, Blocks.COBBLESTONE);
    }

    public static void savanna(FeatureWorld world, Random random, ChunkPos chunk, boolean village, boolean plateau) {
        if (plateau) {
            // The plateau sets minY=110 on its first (maxY=80) entry.
            decorate(world, random, chunk, village, 2, 24, 110, 80, true, Blocks.COBBLESTONE);
            decorate(world, random, chunk, village, 2, 24, 60, 255, true, Blocks.COBBLESTONE);
        } else {
            decorate(world, random, chunk, village, 2, 32, 95, true, Blocks.COBBLESTONE);
        }
    }

    private static void decorate(FeatureWorld world, Random random, ChunkPos chunk, boolean village,
                                 int attempts, int chance) {
        decorate(world, random, chunk, village, attempts, chance, 95, false);
    }

    private static void decorate(FeatureWorld world, Random random, ChunkPos chunk, boolean village,
                                 int attempts, int chance, int maxY, boolean firstAir) {
        decorate(world, random, chunk, village, attempts, chance, maxY, firstAir, Blocks.MOSSY_COBBLESTONE);
    }

    private static void decorate(FeatureWorld world, Random random, ChunkPos chunk, boolean village,
                                 int attempts, int chance, int maxY, boolean firstAir, Block stone) {
        decorate(world, random, chunk, village, attempts, chance, 60, maxY, firstAir, stone);
    }

    private static void decorate(FeatureWorld world, Random random, ChunkPos chunk, boolean village,
                                 int attempts, int chance, int minY, int maxY, boolean firstAir, Block stone) {
        decorate(world, random, chunk, village, attempts, chance, minY, maxY, firstAir,
                new WorldGenBlob(stone.defaultBlockState(), 0, GROUND, true));
    }

    private static void decorate(FeatureWorld world, Random random, ChunkPos chunk, boolean village,
                                 int attempts, int chance, int minY, int maxY, boolean firstAir, WorldGenBlob blob) {
        for (int i = 0; i < attempts; i++) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            int y = firstAir ? world.firstAirY(x, z) : world.surfaceY(x, z);
            if (y < minY || y > maxY || random.nextInt(chance) != 0) continue;
            BlockPos pos = new BlockPos(x, y, z);
            // Keep BlockUtil's empty-material ALL_IGNORE_REPLACEABLE behavior: the ring must be air.
            if (village && !clearAround(world, pos)) continue;
            blob.generate(world, random, pos);
        }
    }

    private static boolean clearAround(FeatureWorld world, BlockPos pos) {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            if ((x != 0 || z != 0) && !world.getBlockState(pos.offset(x, 0, z)).isAir()) return false;
        }
        return true;
    }
}
