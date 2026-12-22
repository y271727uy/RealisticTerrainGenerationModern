package rtgm.y271727uy.worldgen.surface;

import java.util.Random;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.biome.Biome;

import rtgm.y271727uy.worldgen.noise.SimplexNoise;

/**
 * RWG {@code rwg/surface/SurfaceGrasslandMix1.java} 的逐行移植。
 *
 * <p>与 {@link SurfaceGrassland} 的差别只有一处：非悬崖时顶层方块由
 * {@code perlin.noise2(i / width, j / width) > height} 决定用 {@code mixBlock} 还是 {@code topBlock}
 * —— 即**用噪声把另一种方块混进来**。RWG 用它做"草地与砂/石的自然交错"，
 * 这正是让地表交界不生硬的那类处理。
 *
 * <p>管线适配同 {@link SurfaceGrassland}（悬崖判定改用 {@code SurfaceCliff.calcCliff}）。
 */
public class SurfaceGrasslandMix1 extends SurfaceBase {

    private final BlockState mixBlock;
    private final BlockState cliffBlock1;
    private final BlockState cliffBlock2;
    private final float width;
    private final float height;

    public SurfaceGrasslandMix1(
                                final BlockState top, final BlockState filler, final BlockState mix,
                                final BlockState cliff1, final BlockState cliff2,
                                final float mixWidth, final float mixHeight) {

        super(top, filler);

        this.mixBlock = mix;
        this.cliffBlock1 = cliff1;
        this.cliffBlock2 = cliff2;

        this.width = mixWidth;
        this.height = mixHeight;
    }

    @Override
    public void paintTerrain(final SurfaceColumn primer, final int i, final int j, final int x, final int z,
                             int depth, final SurfaceContext rtgWorld, final float[] noise, final float river,
                             final Biome[] base) {

        final Random rand = rtgWorld.rand();
        final SimplexNoise simplex = rtgWorld.simplexInstance(0);
        final float c = SurfaceCliff.calcCliff(x, z, noise, river);
        final boolean cliff = c > 1.4f;

        for (int k = primer.maxY() - 1; k >= primer.minY(); k--) {
            final Block b = primer.getBlockState(x, k, z).getBlock();

            if (b == Blocks.AIR) {
                depth = -1;
            } else if (b == Blocks.STONE) {
                depth++;

                if (cliff) {
                    if (depth > -1 && depth < 2) {
                        primer.setBlockState(x, k, z, rand.nextInt(3) == 0 ? cliffBlock2 : cliffBlock1);
                    } else if (depth < 10) {
                        primer.setBlockState(x, k, z, cliffBlock1);
                    }
                } else {
                    if (depth == 0 && k > 61) {
                        // RWG: perlin.noise2(i / width, j / width) > height
                        if (simplex.noise2f(i / width, j / width) > height) {
                            primer.setBlockState(x, k, z, mixBlock);
                        } else {
                            primer.setBlockState(x, k, z, topBlock);
                        }
                    } else if (depth < 4) {
                        primer.setBlockState(x, k, z, fillerBlock);
                    }
                }
            }
        }
    }
}
