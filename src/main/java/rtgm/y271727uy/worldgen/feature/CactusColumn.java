package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The common soil conversion and segment rules of the two RTGC cactus generators. */
final class CactusColumn {
    private CactusColumn() {}

    static void generate(FeatureWorld world, Random random, BlockPos pos, BlockState substrate,
                         BlockState replacement, int extraHeight) {
        if (!world.getBlockState(pos).isAir()) return;
        BlockState ground = world.getBlockState(pos.below());
        boolean convert = ground == Blocks.GRASS_BLOCK.defaultBlockState() || ground == Blocks.DIRT.defaultBlockState();
        if (ground != substrate && !convert) return;
        int height = 1 + random.nextInt(random.nextInt(3) + 1) + extraHeight;
        if (convert) world.setBlockState(pos.below(), replacement, 2);
        for (int y = 0; y < height && pos.getY() + y < world.maxY(); y++) {
            BlockPos segment = pos.above(y);
            if (canStay(world, segment)) world.setBlockState(segment, Blocks.CACTUS.defaultBlockState(), 2);
        }
    }

    private static boolean canStay(FeatureWorld world, BlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockState adjacent = world.getBlockState(pos.relative(direction));
            if (adjacent.isSolid() || adjacent.getFluidState().is(FluidTags.LAVA)) return false;
        }
        BlockState below = world.getBlockState(pos.below());
        return below.is(Blocks.CACTUS) || ((below.is(Blocks.SAND) || below.is(Blocks.RED_SAND))
                && !world.getBlockState(pos.above()).liquid());
    }
}
