package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.LakeSettings;
import rtgm.y271727uy.worldgen.TerrainNoise;

final class PondDecoration {
    private PondDecoration() {}

    static void decorate(FeatureWorld world, TerrainNoise noise, ChunkPos chunk, boolean village, LakeSettings settings) {
        if (village) return;
        var random = new Random(DecorationLayout.chunkSeed(noise.seed(), chunk.x, chunk.z));
        var profile = DecorationLayout.populationBiome(noise, chunk);
        if (settings.useWaterLakes() && settings.waterLakeChance() > 0) {
            float multiplier = settings.surfaceWaterByBiome().getOrDefault(profile.biome(), profile.surfaceWaterLakes());
            placeLake(world, random, chunk, settings.waterLakeChance(), multiplier, Blocks.WATER.defaultBlockState());
        }
        if (settings.useLavaLakes() && settings.lavaLakeChance() > 0) {
            float multiplier = settings.surfaceLavaByBiome().getOrDefault(profile.biome(), 0f);
            placeLake(world, random, chunk, settings.lavaLakeChance(), multiplier, Blocks.LAVA.defaultBlockState());
        }
    }

    private static void placeLake(FeatureWorld world, Random random, ChunkPos chunk, int chance, float multiplier, BlockState liquid) {
        long roll = random.nextLong();
        int pondX = chunk.getMinBlockX() + 8 + random.nextInt(16);
        int pondZ = chunk.getMinBlockZ() + 8 + random.nextInt(16);
        // RTGC rounds a multiplier above the chance down to no ponds at all; the most it can mean is every chunk.
        int surfaceChance = multiplier > 0 ? Math.max(1, (int) (chance / (double) multiplier)) : 0;
        if (surfaceChance > 0 && roll % surfaceChance == 0) {
            SurfacePond.place(world, random, new BlockPos(pondX, random.nextInt(256), pondZ), liquid,
                    pos -> bankMaterial(world, pos));
        } else if (roll % chance == 0) {
            UndergroundLake.place(world, random, new BlockPos(pondX, random.nextInt(50) + 4, pondZ), liquid);
        }
    }

    private static BlockState bankMaterial(FeatureWorld world, BlockPos pos) {
        int surface = world.surfaceY(pos.getX(), pos.getZ());
        var top = world.getBlockState(pos.atY(surface));
        if (top.is(Blocks.MYCELIUM) || top.is(Blocks.PODZOL) || top.is(Blocks.COARSE_DIRT)
                || top.is(Blocks.SAND) || top.is(Blocks.RED_SAND) || top.is(Blocks.SNOW_BLOCK)) return top;
        return Blocks.GRASS_BLOCK.defaultBlockState();
    }
}
