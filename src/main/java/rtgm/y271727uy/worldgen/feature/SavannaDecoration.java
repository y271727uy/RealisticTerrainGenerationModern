package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;

/** Double tall grass of the savanna collections and of the 1.12 biome decorator. */
public final class SavannaDecoration {
    private SavannaDecoration() {}

    public static void doubleGrass(FeatureWorld world, Random random, ChunkPos chunk, int attempts, boolean vanilla) {
        for (int i = 0; i < attempts; i++) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z, y;
            if (vanilla) {
                z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
                y = random.nextInt(Math.max(1, world.canopyHeight(x, z) + 32));
            } else {
                y = random.nextInt(128);
                z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            }
            WorldGenDoublePlantRTG.generate(world, random, new BlockPos(x, y, z), Blocks.TALL_GRASS.defaultBlockState());
        }
    }
}
