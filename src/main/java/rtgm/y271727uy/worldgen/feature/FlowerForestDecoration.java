package rtgm.y271727uy.worldgen.feature;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.tree.TreeMaterials;
import rtgm.y271727uy.worldgen.feature.tree.WoodlandTrees;

/** Enabled entries from RealisticBiomeVanillaFlowerForest in their source order. */
public final class FlowerForestDecoration {
    private static final List<BlockState> TALL_FLOWERS = List.of(Blocks.SUNFLOWER.defaultBlockState(),
            Blocks.LILAC.defaultBlockState(), Blocks.ROSE_BUSH.defaultBlockState(), Blocks.PEONY.defaultBlockState());

    private FlowerForestDecoration() {}

    public static void decorate(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village) {
        ShrubDecoration.flowerForest(world, random, chunk, village);
        flowers(world, random, chunk);
        WoodlandTrees.flowerForest(world, noise, random, chunk, village);
        FallenLogDecoration.fixed(world, random, chunk, village,
                random.nextBoolean() ? TreeMaterials.OAK : TreeMaterials.SPRUCE, 8, 100);
    }

    public static void flowers(FeatureWorld world, Random random, ChunkPos chunk) {
        WorldGenFlowersRTG single = new WorldGenFlowersRTG(PlainsPlants.FLOWERS);
        for (int i = 0; i < 12 * 16; i++) {
            BlockPos origin = surfaceOrigin(world, random, chunk);
            random.nextInt(1); // The source's default chance check advances the random stream.
            single.generate(world, random, origin);
        }
        for (int i = 0; i < 16; i++) {
            BlockPos origin = surfaceOrigin(world, random, chunk);
            if (random.nextInt(8) != 0) continue;
            BlockState plant = TALL_FLOWERS.get(random.nextInt(TALL_FLOWERS.size()));
            WorldGenDoublePlantRTG.generate(world, random, origin, plant);
        }
    }

    private static BlockPos surfaceOrigin(FeatureWorld world, Random random, ChunkPos chunk) {
        int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
        int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
        return new BlockPos(x, world.firstAirY(x, z), z);
    }
}
