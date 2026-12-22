package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;

/** Ellipsoid mask shared by the legacy pond and underground lake generators. */
final class LakeShape {
    static final int WIDTH = 16;
    static final int HEIGHT = 8;
    static final int LIQUID_HEIGHT = 4;

    private LakeShape() {}

    static boolean[] create(Random random) {
        boolean[] mask = new boolean[WIDTH * WIDTH * HEIGHT];
        int ellipsoids = 4 + random.nextInt(4);
        for (int i = 0; i < ellipsoids; i++) {
            double width = random.nextDouble() * 6 + 3;
            double height = random.nextDouble() * 4 + 2;
            double length = random.nextDouble() * 6 + 3;
            double centerX = random.nextDouble() * (WIDTH - width - 2) + 1 + width / 2;
            double centerY = random.nextDouble() * (HEIGHT - height - 4) + 2 + height / 2;
            double centerZ = random.nextDouble() * (WIDTH - length - 2) + 1 + length / 2;
            for (int x = 1; x < WIDTH - 1; x++) {
                for (int z = 1; z < WIDTH - 1; z++) {
                    for (int y = 1; y < HEIGHT - 1; y++) {
                        double dx = (x - centerX) / (width / 2);
                        double dy = (y - centerY) / (height / 2);
                        double dz = (z - centerZ) / (length / 2);
                        if (dx * dx + dy * dy + dz * dz < 1) mask[index(x, z, y)] = true;
                    }
                }
            }
        }
        return mask;
    }

    static int index(int x, int z, int y) { return (x * WIDTH + z) * HEIGHT + y; }

    static boolean boundary(boolean[] mask, int x, int z, int y) {
        return !mask[index(x, z, y)] && (x > 0 && mask[index(x - 1, z, y)]
                || x < WIDTH - 1 && mask[index(x + 1, z, y)]
                || z > 0 && mask[index(x, z - 1, y)]
                || z < WIDTH - 1 && mask[index(x, z + 1, y)]
                || y > 0 && mask[index(x, z, y - 1)]
                || y < HEIGHT - 1 && mask[index(x, z, y + 1)]);
    }

    static void lineLavaBasin(FeatureWorld world, Random random, BlockPos origin, boolean[] mask) {
        var pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < WIDTH; z++) {
                for (int y = 0; y < HEIGHT; y++) {
                    if (!boundary(mask, x, z, y) || (y >= LIQUID_HEIGHT && random.nextInt(2) == 0)) continue;
                    pos.setWithOffset(origin, x, y, z);
                    var state = world.getBlockState(pos);
                    if (state.blocksMotion() && !state.hasBlockEntity() && !state.is(BlockTags.LAVA_POOL_STONE_CANNOT_REPLACE)
                            && !state.is(BlockTags.FEATURES_CANNOT_REPLACE))
                        world.setBlockState(pos, Blocks.STONE.defaultBlockState(), 2);
                }
            }
        }
    }
}
