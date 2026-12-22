package rtgm.y271727uy.worldgen.surface;

import java.util.Random;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;

import net.minecraft.world.level.biome.Biome;

import rtgm.y271727uy.worldgen.noise.SimplexNoise;

/**
 * RWG {@code rwg/surface/SurfaceTundra.java} 的逐行移植（RWG 里 3 处）。
 *
 * <p>苔原地表：三条崖壁规则（石/圆石、染色粘土、**雪**）之外，普通分支还有一层
 * "斑块"判定 —— {@code noise2(i/50, j/50) + p * 0.6f > 0.24f} 时顶层是**泥土**，
 * 否则低于水线是砂砾、高于水线是草。
 *
 * <h2>记录在案的适配</h2>
 * <ul>
 *   <li>崖壁判定 → {@code SurfaceCliff.calcCliff(x, z, noise, river)}。</li>
 *   <li>RWG 写死草和泥土；这里用 topBlock / fillerBlock。旧群系传入的就是草和泥土，结果不变，
 *       现代雪山群系才能用上自己的雪块。</li>
 *   <li>元数据 9（青色染色粘土）→ {@code Blocks.CYAN_TERRACOTTA.defaultBlockState()}。</li>
 *   <li>RWG 给泥土写 {@code metadata = 2}。1.12.2 的 {@code dirt} 只有 meta 0，
 *       该写入无效果，故省略。</li>
 * </ul>
 */
public class SurfaceTundra extends SurfaceBase {

    public SurfaceTundra( final BlockState top, final BlockState fill) {
        super(top, fill);
    }

    @Override
    public void paintTerrain(final SurfaceColumn primer, final int i, final int j, final int x, final int z,
                             int depth, final SurfaceContext rtgWorld, final float[] noise, final float river,
                             final Biome[] base) {

        final Random rand = rtgWorld.rand();
        final SimplexNoise simplex = rtgWorld.simplexInstance(0);

        final BlockState clay = Blocks.CYAN_TERRACOTTA.defaultBlockState();
        final BlockState snow = Blocks.SNOW_BLOCK.defaultBlockState();
        final BlockState gravelBlock = Blocks.GRAVEL.defaultBlockState();

        final float p = simplex.noise2f(i / 8f, j / 8f) * 0.5f;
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
                    if (k < 63) {
                        gravel = true;
                    }

                    if (c > 0.45f && c > 1.5f - ((k - 60f) / 65f) + p) {
                        cliff = 1;
                    }
                    if (c > 1.5f) {
                        cliff = 2;
                    }
                    if (k > 110 + (p * 4) && c < 0.3f + ((k - 100f) / 50f) + p) {
                        cliff = 3;
                    }

                    if (cliff == 1) {
                        primer.setBlockState(x, k, z, rand.nextInt(3) == 0 ? hcCobble() : hcStone());
                    } else if (cliff == 2) {
                        primer.setBlockState(x, k, z, clay);
                    } else if (cliff == 3) {
                        primer.setBlockState(x, k, z, snow);
                    } else if (simplex.noise2f(i / 50f, j / 50f) + p * 0.6f > 0.24f) {
                        primer.setBlockState(x, k, z, fillerBlock);
                    } else if (k < 63) {
                        primer.setBlockState(x, k, z, gravelBlock);
                        gravel = true;
                    } else {
                        primer.setBlockState(x, k, z, topBlock);
                    }
                } else if (depth < 6) {
                    if (cliff == 1) {
                        primer.setBlockState(x, k, z, hcStone());
                    } else if (cliff == 2) {
                        primer.setBlockState(x, k, z, clay);
                    } else if (cliff == 3) {
                        primer.setBlockState(x, k, z, snow);
                    } else if (gravel) {
                        primer.setBlockState(x, k, z, gravelBlock);
                    } else {
                        primer.setBlockState(x, k, z, fillerBlock);
                    }
                }
            }
        }
    }
}
