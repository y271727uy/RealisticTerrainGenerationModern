package rtgm.y271727uy.worldgen.surface;

import java.util.Random;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.noise.SimplexNoise;

/** RTGC island cliffs, whose beach ends at a configurable height. */
public class SurfaceIslandMountainStone extends SurfaceBase {

    private final int beach;
    private final BlockState beachBlock;
    private final float min;

    private final float sCliff;
    private final float sHeight;
    private final float sStrength;
    private final float cCliff;

    public SurfaceIslandMountainStone(final BlockState top, final BlockState fill,
                                      final int beachHeight, final BlockState genBeachBlock, final float minCliff) {
        this(top, fill, beachHeight, genBeachBlock, minCliff, 1.5f, 60f, 65f, 1.5f);
    }

    public SurfaceIslandMountainStone(final BlockState top, final BlockState fill,
                                      final int beachHeight, final BlockState genBeachBlock, final float minCliff,
                                      final float stoneCliff, final float stoneHeight, final float stoneStrength,
                                      final float clayCliff) {

        super(top, fill);

        this.beach = beachHeight;
        this.beachBlock = genBeachBlock;
        this.min = minCliff;

        this.sCliff = stoneCliff;
        this.sHeight = stoneHeight;
        this.sStrength = stoneStrength;
        this.cCliff = clayCliff;
    }

    @Override
    public void paintTerrain(final SurfaceColumn primer, final int i, final int j, final int x, final int z,
                             int depth, final SurfaceContext rtgWorld, final float[] noise, final float river,
                             final Biome[] base) {

        final Random rand = rtgWorld.rand();
        final SimplexNoise simplex = rtgWorld.simplexInstance(0);
        final BlockState clay = Blocks.CYAN_TERRACOTTA.defaultBlockState();

        final float c = SurfaceCliff.calcCliff(x, z, noise, river);
        int cliff = 0;
        boolean gravel = false;

        for (int k = primer.maxY() - 1; k >= primer.minY(); k--) {
            final Block b = primer.getBlockState(x, k, z).getBlock();

            if (b == Blocks.AIR) {
                depth = -1;
            } else if (b == Blocks.STONE) {
                depth++;

                if (depth == 0) {
                    if (k < beach) {
                        gravel = true;
                    }

                    final float p = simplex.noise3f(i / 8f, j / 8f, k / 8f) * 0.5f;
                    if (c > min && c > sCliff - ((k - sHeight) / sStrength) + p) {
                        cliff = 1;
                    }
                    if (c > cCliff) {
                        cliff = 2;
                    }

                    if (cliff == 1) {
                        primer.setBlockState(x, k, z, rand.nextInt(3) == 0 ? hcCobble() : hcStone());
                    } else if (cliff == 2) {
                        primer.setBlockState(x, k, z, clay);
                    } else if (k < beach) {
                        primer.setBlockState(x, k, z, beachBlock);
                        gravel = true;
                    } else {
                        primer.setBlockState(x, k, z, topBlock);
                    }
                } else if (depth < 6) {
                    if (cliff == 1) {
                        primer.setBlockState(x, k, z, hcStone());
                    } else if (cliff == 2) {
                        primer.setBlockState(x, k, z, clay);
                    } else if (gravel) {
                        primer.setBlockState(x, k, z, beachBlock);
                    } else {
                        primer.setBlockState(x, k, z, fillerBlock);
                    }
                }
            }
        }
    }
}
