package rtgm.y271727uy.worldgen.feature;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;

/** Ground plants of DecoCollectionJungle. */
public final class JungleDecoration {
    private static final WorldGenFlowersRTG TULIPS = new WorldGenFlowersRTG(List.of(Blocks.ORANGE_TULIP.defaultBlockState()));

    private JungleDecoration() {}

    public static void flowers(FeatureWorld world, Random random, ChunkPos chunk) {
        for (int i = 0; i < 32; i++) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            int y = 1 + random.nextInt(120);
            if (random.nextInt(4) == 0) TULIPS.generate(world, random, new BlockPos(x, y, z));
        }
    }

    public static void cacti(FeatureWorld world, Random random, ChunkPos chunk) { cacti(world, random, chunk, 120); }

    public static void cacti(FeatureWorld world, Random random, ChunkPos chunk, int maxY) {
        for (int i = 0; i < 8; i++) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int y = random.nextInt(maxY);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            WorldGenJungleCacti.generate(world, random, new BlockPos(x, y, z), random.nextInt(7));
        }
    }
}
