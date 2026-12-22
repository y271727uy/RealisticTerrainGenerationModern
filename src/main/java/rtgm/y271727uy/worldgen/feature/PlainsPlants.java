package rtgm.y271727uy.worldgen.feature;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Plains crop and flower defaults from the source biome's decoration list. */
public final class PlainsPlants {
    private PlainsPlants() {}
    public static final List<BlockState> FLOWERS = List.of(Blocks.POPPY.defaultBlockState(), Blocks.BLUE_ORCHID.defaultBlockState(),
            Blocks.ALLIUM.defaultBlockState(), Blocks.AZURE_BLUET.defaultBlockState(), Blocks.RED_TULIP.defaultBlockState(),
            Blocks.ORANGE_TULIP.defaultBlockState(), Blocks.WHITE_TULIP.defaultBlockState(), Blocks.PINK_TULIP.defaultBlockState(),
            Blocks.OXEYE_DAISY.defaultBlockState(), Blocks.DANDELION.defaultBlockState());

    public static void crops(FeatureWorld world, Random random, ChunkPos chunk) {
        if (random.nextInt(50) != 0) return;
        WorldGenCrops crop = new WorldGenCrops(3, 4, 4, 2, false);
        for (int i = 0; i < 2; i++) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            int y = world.surfaceY(x, z);
            if (y >= 63 && y <= 255) crop.generate(world, random, new BlockPos(x, y, z));
        }
    }

    public static void flowers(FeatureWorld world, Random random, ChunkPos chunk) {
        flowers(world, random, chunk, FLOWERS, 1);
    }

    public static void flowers(FeatureWorld world, Random random, ChunkPos chunk, List<BlockState> palette, int strength) {
        WorldGenFlowersRTG flowers = new WorldGenFlowersRTG(palette);
        for (int i = 0; i < strength * 16; i++) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            int y = 1 + random.nextInt(128);
            random.nextInt(1); // The source's default chance check still consumes randomness.
            flowers.generate(world, random, new BlockPos(x, y, z));
        }
    }
}
