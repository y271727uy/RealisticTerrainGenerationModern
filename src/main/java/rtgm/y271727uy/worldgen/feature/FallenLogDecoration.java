package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.feature.tree.TreeMaterials;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;

/** Fixed and variable fallen log entries, using the source's default density multiplier. */
public final class FallenLogDecoration {
    // Previously migrated collections compare top solid Y to 80.
    private static final int DEFAULT_MAX_PLACEMENT_Y = 81;

    private FallenLogDecoration() {}

    public static void taiga(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        fixed(world, random, chunk, village, TreeMaterials.SPRUCE, 32);
    }

    public static void oldGrowth(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        fixed(world, random, chunk, village, TreeMaterials.SPRUCE, 6);
    }

    public static void fixed(FeatureWorld world, Random random, ChunkPos chunk, boolean village,
                      TreeMaterials materials, int chance) {
        fixed(world, random, chunk, village, materials, chance, DEFAULT_MAX_PLACEMENT_Y);
    }

    public static void fixed(FeatureWorld world, Random random, ChunkPos chunk, boolean village,
                      TreeMaterials materials, int chance, int maxPlacementY) {
        fixed(world, random, chunk, village, materials.log(), materials.leaves(), chance, 3, 6, maxPlacementY);
    }

    public static void darkForest(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        fixed(world, random, chunk, village, Blocks.DARK_OAK_LOG.defaultBlockState(),
                Blocks.DARK_OAK_LEAVES.defaultBlockState(), 16, 4, 9, 80);
    }

    public static void swamp(FeatureWorld world, Random random, ChunkPos chunk, boolean village) {
        fixed(world, random, chunk, village, Blocks.DARK_OAK_LOG.defaultBlockState(),
                Blocks.DARK_OAK_LEAVES.defaultBlockState(), 6, 3, 6, 80);
    }

    public static void windswept(FeatureWorld world, Random random, ChunkPos chunk, boolean village, TreeMaterials materials) {
        fixed(world, random, chunk, village, materials.log(), materials.leaves(), 16, 4, 7, 75);
    }

    public static void jungle(FeatureWorld world, Random random, ChunkPos chunk, boolean village, boolean sparse) {
        int minLength = sparse ? 3 : 4;
        int maxLength = sparse ? 6 : 9;
        fixed(world, random, chunk, village, Blocks.JUNGLE_LOG.defaultBlockState(),
                Blocks.JUNGLE_LEAVES.defaultBlockState(), sparse ? 6 : 3, minLength, maxLength, 80);
    }

    /** One attempt per chunk; the length is drawn before the chance. */
    public static void log(DecorationContext context, TreeWood wood, int chance, int min, int max, int maxPlacementY) {
        fixed(context.world(), context.random(), context.chunk(), context.village(), wood.log(), wood.leaves(),
                chance, min, max, maxPlacementY);
    }

    /** As {@link #log}, but first draws one of several woods. */
    public static void randomLog(DecorationContext context, int chance, int min, int max, TreeWood... woods) {
        log(context, woods[context.random().nextInt(woods.length)], chance, min, max, 80);
    }

    private static void fixed(FeatureWorld world, Random random, ChunkPos chunk, boolean village,
                              BlockState log, BlockState leaves, int chance, int min, int max, int maxPlacementY) {
        int length = min + random.nextInt(max - min + 1);
        if (random.nextInt(chance) != 0) return;
        BlockPos pos = candidate(world, random, chunk, village, length, maxPlacementY);
        if (pos != null) new WorldGenLog(log, leaves, length).generate(world, random, pos);
    }

    public static void oakForest(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village) {
        float distribution = noise.simplexInstance(9).noise2f((chunk.getMinBlockX() + 8) / 100f,
                (chunk.getMinBlockZ() + 8) / 100f) * 5f + .8f;
        float chance = Math.min(1f, (distribution + 1f) / 2f);
        int length = 3 + random.nextInt(6);
        if (random.nextFloat() >= chance) return;
        BlockPos pos = candidate(world, random, chunk, village, length, DEFAULT_MAX_PLACEMENT_Y);
        if (pos == null) return;
        float materialNoise = noise.simplexInstance(7).noise2f(pos.getX() / 631f, pos.getZ() / 631f);
        TreeMaterials materials = TreeMaterials.forNoise(materialNoise + random.nextFloat() * 1.4f - .7f);
        generate(world, random, materials, length, pos);
    }

    private static BlockPos candidate(FeatureWorld world, Random random, ChunkPos chunk, boolean village,
                                      int length, int maxPlacementY) {
        int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
        int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
        int y = world.firstAirY(x, z);
        if (y > maxPlacementY) return null;
        BlockPos pos = new BlockPos(x, y, z);
        if (village) {
            for (int dx = -length; dx <= length; dx++) for (int dz = -length; dz <= length; dz++) {
                if (dx == 0 && dz == 0) continue;
                var state = world.getBlockState(pos.offset(dx, 0, dz));
                if (!state.isAir()) return null;
            }
        }
        return pos;
    }

    private static void generate(FeatureWorld world, Random random, TreeMaterials materials, int length, BlockPos pos) {
        new WorldGenLog(materials.log(), materials.leaves(), length).generate(world, random, pos);
    }
}
