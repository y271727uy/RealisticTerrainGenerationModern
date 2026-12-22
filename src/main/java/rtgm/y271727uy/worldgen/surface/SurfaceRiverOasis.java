package rtgm.y271727uy.worldgen.surface;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.biome.Biome;

/** RTGC desert river overlay using the upstream default sea level and cutoff settings. */
public class SurfaceRiverOasis extends SurfaceBase {

    public SurfaceRiverOasis() {
        super(Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState());
    }

    @Override
    public void paintTerrain(SurfaceColumn primer, int i, int j, int x, int z, int depth, SurfaceContext rtgWorld, float[] noise, float river, Biome[] base) {

        final float cutOffScale     = 350.0f;
        final float cutOffAmplitude = 0.5f;
        BlockState blockState;
        int highestY;

        for (highestY = primer.maxY() - 1; highestY > primer.minY(); highestY--) {
            blockState = primer.getBlockState(x, highestY, z);
            if (blockState.getBlock() != Blocks.AIR) {
                break;
            }
        }

        float amplitude = 0.05f;
        float noiseValue = rtgWorld.simplexInstance(0).noise2f(i / 8f, j / 8f) * amplitude / 1f + rtgWorld.simplexInstance(1).noise2f(i / 3f, j / 3f) * amplitude / 2f;

        // Large scale noise cut-off
        float noiseNeg = rtgWorld.simplexInstance(2).noise2f(i / cutOffScale, j / cutOffScale) * cutOffAmplitude;
        noiseValue -= noiseNeg;

        // Height cut-off
        if (highestY > 62) {
            noiseValue -= (highestY - 62) * (1 / 12f);
        }

        if (river > 0.70 && river + noiseValue > 0.85) {
            for (int k = primer.maxY() - 1; k >= primer.minY(); k--) {
                blockState = primer.getBlockState(x, k, z);
                if (blockState.getBlock() == Blocks.AIR) {
                    depth = -1;
                }
                else if (!blockState.is(Blocks.WATER)) {
                    depth++;

                    if (depth == 0 && k > 61) {
                        primer.setBlockState(x, k, z, Blocks.GRASS_BLOCK.defaultBlockState());
                    }
                    else if (depth < 4) {
                        primer.setBlockState(x, k, z, Blocks.DIRT.defaultBlockState());
                    }
                    else if (depth > 4) {
                        return;
                    }
                }
            }
        }
    }
}
