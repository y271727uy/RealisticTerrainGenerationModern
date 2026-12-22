package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The 1.12 sugar cane scatter used by DecoReed. */
public final class WorldGenReedRTG {
    private WorldGenReedRTG() {}

    public static void generate(FeatureWorld world, Random random, BlockPos origin) {
        for (int i = 0; i < 20; i++) {
            BlockPos root = origin.offset(random.nextInt(4) - random.nextInt(4), 0,
                    random.nextInt(4) - random.nextInt(4));
            if (!world.getBlockState(root).isAir() || !besideWater(world, root.below())) continue;

            // The source chooses height before checking whether the root has a valid substrate.
            int height = 2 + random.nextInt(random.nextInt(3) + 1);
            BlockState soil = world.getBlockState(root.below());
            if (!soil.is(Blocks.SUGAR_CANE) && !soil.is(Blocks.GRASS_BLOCK) && !soil.is(Blocks.DIRT)
                    && !soil.is(Blocks.COARSE_DIRT) && !soil.is(Blocks.PODZOL)
                    && !soil.is(Blocks.SAND) && !soil.is(Blocks.RED_SAND)) continue;

            for (int dy = 0; dy < height && root.getY() + dy < world.maxY(); dy++) {
                world.setBlockState(root.above(dy), Blocks.SUGAR_CANE.defaultBlockState(), 2);
            }
        }
    }

    private static boolean besideWater(FeatureWorld world, BlockPos soil) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (world.getBlockState(soil.relative(direction)).is(Blocks.WATER)) return true;
        }
        return false;
    }
}
