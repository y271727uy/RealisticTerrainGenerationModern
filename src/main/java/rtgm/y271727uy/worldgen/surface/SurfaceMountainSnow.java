package rtgm.y271727uy.worldgen.surface;

import java.util.Random;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;

import net.minecraft.world.level.biome.Biome;

import rtgm.y271727uy.worldgen.noise.SimplexNoise;

/**
 * RWG {@code rwg/surface/SurfaceMountainSnow.java} 的逐行移植（RWG 里 12 处）。
 *
 * <p>在 {@link SurfaceMountainStone} 的两条崖壁规则之上多了第三条：
 * {@code k > 110 + p*4 && c < iCliff + ((k - iHeight) / iStrength) + p} ⇒ **雪**
 * （cliff = 3）。这条只在高处生效，形成雪线以上的裸雪坡。
 *
 * <p>RWG 的普通分支写死草和泥土；这里用 topBlock / fillerBlock。旧群系传入的就是草和泥土，结果不变，
 * 现代雪山群系才能用上自己的雪块和浮冰。河滩下层仍是 RWG 的沙砾。
 *
 * <p>管线适配：悬崖判定改用 {@code SurfaceCliff.calcCliff(x, z, noise, river)}，同 {@link SurfaceGrassland}。
 */
public class SurfaceMountainSnow extends SurfaceBase {

    private final boolean beach;
    private final BlockState beachBlock;
    private final float min;

    private final float sCliff;
    private final float sHeight;
    private final float sStrength;
    private final float iCliff;
    private final float iHeight;
    private final float iStrength;
    private final float cCliff;

    public SurfaceMountainSnow(
                               final BlockState top, final BlockState fill,
                               final boolean genBeach, final BlockState genBeachBlock, final float minCliff) {
        this(top, fill, genBeach, genBeachBlock, minCliff, 1.5f, 60f, 65f, 0.3f, 100f, 50f, 1.5f);
    }

    public SurfaceMountainSnow(
                               final BlockState top, final BlockState fill,
                               final boolean genBeach, final BlockState genBeachBlock, final float minCliff,
                               final float stoneCliff, final float stoneHeight, final float stoneStrength,
                               final float snowCliff, final float snowHeight, final float snowStrength,
                               final float clayCliff) {

        super(top, fill);

        this.beach = genBeach;
        this.beachBlock = genBeachBlock;
        this.min = minCliff;

        this.sCliff = stoneCliff;
        this.sHeight = stoneHeight;
        this.sStrength = stoneStrength;
        this.iCliff = snowCliff;
        this.iHeight = snowHeight;
        this.iStrength = snowStrength;
        this.cCliff = clayCliff;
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
                    if (k < 63 && beach) {
                        gravel = true;
                    }

                    final float p = simplex.noise3f(i / 8f, j / 8f, k / 8f) * 0.5f;
                    if (c > min && c > sCliff - ((k - sHeight) / sStrength) + p) {
                        cliff = 1;
                    }
                    if (c > cCliff) {
                        cliff = 2;
                    }
                    if (k > 110 + (p * 4) && c < iCliff + ((k - iHeight) / iStrength) + p) {
                        cliff = 3;
                    }

                    if (cliff == 1) {
                        primer.setBlockState(x, k, z, rand.nextInt(3) == 0 ? hcCobble() : hcStone());
                    } else if (cliff == 2) {
                        primer.setBlockState(x, k, z, clay);
                    } else if (cliff == 3) {
                        primer.setBlockState(x, k, z, snow);
                    } else if (k < 63) {
                        if (beach) {
                            primer.setBlockState(x, k, z, beachBlock);
                            gravel = true;
                        } else if (k < 62) {
                            primer.setBlockState(x, k, z, fillerBlock);
                        } else {
                            primer.setBlockState(x, k, z, topBlock);
                        }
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
                        // RWG 此处是 Blocks.gravel（不是 beachBlock）
                        primer.setBlockState(x, k, z, gravelBlock);
                    } else {
                        primer.setBlockState(x, k, z, fillerBlock);
                    }
                }
            }
        }
    }
}
