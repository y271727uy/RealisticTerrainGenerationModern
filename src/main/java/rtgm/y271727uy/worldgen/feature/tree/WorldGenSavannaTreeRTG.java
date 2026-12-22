package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** The 1.12 savanna tree used as the fallback of DecoVariableAcacia. */
public final class WorldGenSavannaTreeRTG {
    private static final Direction[] HEADINGS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private WorldGenSavannaTreeRTG() {}

    public static boolean generate(FeatureWorld world, Random random, BlockPos origin) {
        int height = 5 + random.nextInt(3) + random.nextInt(3);
        if (!VanillaTreePlacement.hasSmallTreeSpace(world, origin, height)) return false;
        var ground = origin.below();
        BlockState soil = world.getBlockState(ground);
        if (!soil.is(Blocks.GRASS_BLOCK) && !VanillaTreePlacement.dirt(soil)) return false;
        VanillaTreePlacement.prepareSoil(world, ground);

        Direction mainDirection = HEADINGS[random.nextInt(4)];
        int bendHeight = height - random.nextInt(4) - 1;
        int bendSteps = 3 - random.nextInt(3);
        BlockPos column = origin;
        int highestLog = 0;
        for (int y = 0; y < height; y++) {
            if (y >= bendHeight && bendSteps > 0) {
                column = column.relative(mainDirection);
                bendSteps--;
            }
            BlockPos log = column.above(y);
            if (placeLog(world, log)) highestLog = log.getY();
        }
        BlockPos crown = column.atY(highestLog);
        foliage(world, crown, 3);
        BlockPos cap = crown.above();
        foliage(world, cap, 1);
        placeLeaves(world, cap.east(2));
        placeLeaves(world, cap.west(2));
        placeLeaves(world, cap.south(2));
        placeLeaves(world, cap.north(2));

        Direction secondDirection = HEADINGS[random.nextInt(4)];
        if (secondDirection != mainDirection) {
            int branchY = bendHeight - random.nextInt(2) - 1;
            int steps = 1 + random.nextInt(3);
            BlockPos branch = origin;
            int branchTop = 0;
            for (int y = branchY; y < height && steps > 0; y++, steps--) {
                if (y < 1) continue;
                branch = branch.relative(secondDirection);
                BlockPos log = branch.above(y);
                if (placeLog(world, log)) branchTop = log.getY();
            }
            if (branchTop > 0) {
                BlockPos secondCrown = branch.atY(branchTop);
                foliage(world, secondCrown, 2);
                foliage(world, secondCrown.above(), 1);
            }
        }
        return true;
    }

    private static boolean placeLog(FeatureWorld world, BlockPos pos) {
        if (!isAirOrLeaves(world.getBlockState(pos))) return false;
        world.setBlockState(pos, Blocks.ACACIA_LOG.defaultBlockState(), 2);
        return true;
    }

    private static void foliage(FeatureWorld world, BlockPos pos, int radius) {
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            if (radius == 1 || Math.abs(x) != radius || Math.abs(z) != radius) {
                placeLeaves(world, pos.offset(x, 0, z));
            }
        }
    }

    private static void placeLeaves(FeatureWorld world, BlockPos pos) {
        if (isAirOrLeaves(world.getBlockState(pos))) world.setBlockState(pos, Blocks.ACACIA_LEAVES.defaultBlockState(), 2);
    }

    private static boolean isAirOrLeaves(BlockState state) {
        return state.isAir() || state.is(BlockTags.LEAVES);
    }
}
