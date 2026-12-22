package rtgm.y271727uy.worldgen.surface;

import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.noise.SimplexNoise;

/** RTGC dune valley painter; low ground is sandstone, as in RTGC rather than RWG. */
public class SurfaceDuneValley extends SurfaceBase {

    private final float valley;
    private final boolean dirt;
    private final boolean mix;

    public SurfaceDuneValley(final BlockState top, final BlockState fill,
                             final float valleySize, final boolean d, final boolean m) {
        super(top, fill);

        this.valley = valleySize;
        this.dirt = d;
        this.mix = m;
    }

    @Override
    public void paintTerrain(final SurfaceColumn primer, final int i, final int j, final int x, final int z,
                             int depth, final SurfaceContext rtgWorld, final float[] noise, final float river,
                             final Biome[] base) {

        final SimplexNoise simplex = rtgWorld.simplexInstance(0);

        final BlockState sand = Blocks.SAND.defaultBlockState();
        final BlockState sandstone = Blocks.SANDSTONE.defaultBlockState();
        final BlockState lowBlock = sandstone;

        // RWG: h = (perlin.noise2(i / valley, j / valley) + 0.25f) * 65f; h = h < 1f ? 1f : h;
        float h = (simplex.noise2f(i / valley, j / valley) + 0.25f) * 65f;
        h = h < 1f ? 1f : h;
        final float m = simplex.noise2f(i / 12f, j / 12f);
        boolean sandFlag = false;

        for (int k = primer.maxY() - 1; k >= primer.minY(); k--) {
            final Block b = primer.getBlockState(x, k, z).getBlock();

            if (b == Blocks.AIR) {
                depth = -1;
            } else if (b == Blocks.STONE) {
                depth++;

                if (depth == 0) {
                    if (k > 90f + simplex.noise2f(i / 24f, j / 24f) * 10f - h || (m < -0.28f && mix)) {
                        primer.setBlockState(x, k, z, sand);
                        sandFlag = true;
                    } else if (dirt && m < 0.22f || k < 62) {
                        primer.setBlockState(x, k, z, lowBlock);
                    } else {
                        primer.setBlockState(x, k, z, topBlock);
                    }
                } else if (depth < 6) {
                    if (sandFlag) {
                        primer.setBlockState(x, k, z, depth < 4 ? sand : sandstone);
                    } else {
                        primer.setBlockState(x, k, z, fillerBlock);
                    }
                }
            }
        }
    }
}
