package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.feature.tree.AridTrees;

/** Building blocks shared by the desert, mesa and savanna variants. */
public final class AridDecoration {
    private AridDecoration() {}

    public static void oasis(FeatureWorld world, Random random, ChunkPos chunk, boolean village, float river) {
        // DecoHelperThisOrThat calls the chosen child directly, without checking its minRiver.
        if (random.nextInt(4) != 0) {
            ShrubDecoration.decorate(world, random, chunk, village, 1, 65, 1,
                    Blocks.ACACIA_LOG.defaultBlockState(), Blocks.ACACIA_LEAVES.defaultBlockState(), true);
        } else {
            AridTrees.oasis(world, random, chunk, village);
        }
        if (river < 0.7f) return;

        cacti(world, random, chunk, 12, 80, 1, Blocks.SAND.defaultBlockState());
        for (int i = 0; i < 3; i++) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int y = random.nextInt(68);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            WorldGenReedRTG.generate(world, random, new BlockPos(x, y, z));
        }
    }

    public static void cacti(FeatureWorld world, Random random, ChunkPos chunk, int attempts, int maxY,
                              int chance, BlockState soil) {
        for (int i = 0; i < attempts; i++) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            int y = world.firstAirY(x, z);
            if (y > maxY || random.nextInt(chance) != 0) continue;

            // WorldGenCacti offsets only Y, in contrast to the ten positions of WorldGenJungleCacti.
            BlockPos pos = new BlockPos(x, y + random.nextInt(4) - random.nextInt(4), z);
            CactusColumn.generate(world, random, pos, soil, soil, 0);
        }
    }
}
