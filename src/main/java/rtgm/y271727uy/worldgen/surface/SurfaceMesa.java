package rtgm.y271727uy.worldgen.surface;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;

import net.minecraft.world.level.biome.Biome;

import java.util.Random;

/**
 * RWG {@code rwg/surface/SurfaceMesa.java} 的逐行移植（RWG 里 1 处）。
 *
 * <p>台地地表。与 {@code SurfaceCanyon} 用**同一张**按高度取色的粘土表
 * （同一个固定种子 {@code 2L} 的经典 Perlin 一维噪声，同一组颜色 {1, 8, 0}），
 * 只是高度门控不同（这里是 69 / 77 / 78，峡谷是 62 / 74 / 75）。
 *
 * <p>适配同 {@code SurfaceCanyon}：崖壁判定 → {@code SurfaceCliff.calcCliff}；
 * 元数据 → {@code EnumDyeColor.byMetadata}；{@code blockByte} 在 1.12.2 无效故忽略。
 */
public class SurfaceMesa extends SurfaceStrata {

    public SurfaceMesa(final BlockState top, final BlockState fill, final byte b) {
        super(top, fill);
    }

    @Override
    public void paintTerrain(final SurfaceColumn primer, final int i, final int j, final int x, final int z,
                             int depth, final SurfaceContext rtgWorld, final float[] noise, final float river,
                             final Biome[] base) {

        final Random rand = rtgWorld.rand();
        /*
         * rtgc 有意偏离 RWG（用户要求：带沙的群系不许出现泥土）。
         * RWG 原文在这几处放的是 {@code Blocks.dirt}（造出恶地里的"土色夹层"）；
         * 台地群系的表层是沙（{@code RealisticBiomeVanillaMesa} 传的就是 Blocks.SAND），
         * 故统一改为沙，陶瓦（clayColorForHeight）的层次保持不变。
         */
        final BlockState sand = Blocks.SAND.defaultBlockState();

        final float c = SurfaceCliff.calcCliff(x, z, noise, river);
        final boolean cliff = c > 1.3f;

        for (int k = primer.maxY() - 1; k >= primer.minY(); k--) {
            final Block b = primer.getBlockState(x, k, z).getBlock();

            if (b == Blocks.AIR) {
                depth = -1;
            } else if (b == Blocks.STONE) {
                depth++;

                if (depth > -1 && depth < 12) {
                    if (cliff) {
                        primer.setBlockState(x, k, z, clayColorForHeight(k));
                    } else {
                        if (depth > 4) {
                            primer.setBlockState(x, k, z, clayColorForHeight(k));
                        } else if (k > 77) {
                            if (rand.nextInt(5) == 0) {
                                primer.setBlockState(x, k, z, sand);
                            } else {
                                primer.setBlockState(x, k, z, depth == 0 ? topBlock : fillerBlock);
                            }
                        } else if (k < 69) {
                            primer.setBlockState(x, k, z, sand);
                        } else if (k < 78) {
                            if (depth == 0) {
                                if (k < 72 && rand.nextInt(k - 69 + 1) == 0) {
                                    primer.setBlockState(x, k, z, sand);
                                } else if (rand.nextInt(5) == 0) {
                                    primer.setBlockState(x, k, z, sand);
                                } else {
                                    primer.setBlockState(x, k, z, topBlock);
                                }
                            } else {
                                primer.setBlockState(x, k, z, fillerBlock);
                            }
                        } else {
                            primer.setBlockState(x, k, z, depth == 0 ? topBlock : fillerBlock);
                        }
                    }
                } else if (k > 63) {
                    primer.setBlockState(x, k, z, clayColorForHeight(k));
                }
            }
        }
    }
}
