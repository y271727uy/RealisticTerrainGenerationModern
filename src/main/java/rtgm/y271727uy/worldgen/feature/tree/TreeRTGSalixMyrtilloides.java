package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** RTGC swamp willow with a five-column base and curtains of leaves. */
public final class TreeRTGSalixMyrtilloides extends TreeRTG {
    private static final int HEIGHT = 13;
    private static final int BRANCH_LENGTH = 6;

    public TreeRTGSalixMyrtilloides() {
        branchBlock = Blocks.OAK_WOOD.defaultBlockState();
    }

    @Override public int furthestLikelyExtension() { return 5; }

    @Override
    public boolean generate(FeatureWorld world, Random random, BlockPos pos) {
        if (pos.getY() < 62 || !isGroundValid(world, pos)) return false;
        SkylightTracker tracker = new SkylightTracker(furthestLikelyExtension(), pos, world);
        for (int y = 0; y < HEIGHT; y++) {
            placeTrunkBlock(world, pos.above(y), generateFlag, tracker);
        }
        var bark = getTrunkLog(world);
        for (BlockPos root : new BlockPos[]{pos, pos.east(), pos.south(), pos.west(), pos.north()}) {
            for (int y = random.nextInt(3); y > -3; y--) {
                placeLogBlock(world, root.offset(0, y, 0), bark, generateFlag, tracker);
            }
        }
        growLeaves(world, random, pos.above(HEIGHT), 3, 2, tracker);

        int heading = random.nextInt(60);
        for (int branch = 0; branch < 6; branch++) {
            float y = HEIGHT - random.nextFloat() * 5 - 2f;
            heading += 60;
            double radians = heading * Math.PI / 180f;
            float dx = (float) Math.cos(radians);
            float dz = (float) Math.sin(radians);
            for (int step = 1; step <= BRANCH_LENGTH; step++) {
                y += 0.5f;
                placeLogBlock(world, pos.offset((int) (step * dx), (int) y, (int) (step * dz)),
                        branchBlock, generateFlag, tracker);
            }
            growLeaves(world, random, pos.offset((int) (BRANCH_LENGTH * dx), (int) y,
                    (int) (BRANCH_LENGTH * dz)), 2, 1, tracker);
        }
        return true;
    }

    private void growLeaves(FeatureWorld world, Random random, BlockPos center, int radius,
                            int randomEdgeWidth, SkylightTracker tracker) {
        int squaredRadius = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    int distance = x * x + y * y + z * z;
                    if (distance > squaredRadius || (distance >= squaredRadius - randomEdgeWidth && !random.nextBoolean())
                            || noLeaves) continue;
                    BlockPos leaf = center.offset(x, y, z);
                    placeLeavesBlock(world, leaf, leavesBlock, generateFlag, tracker);
                    if (y < -(radius - 2) && random.nextInt(3) != 0) {
                        int length = 6 - Math.abs(x) - Math.abs(y) - Math.abs(z) - random.nextInt(3);
                        for (int i = 1; i < length; i++) {
                            placeLeavesBlock(world, leaf.below(i), leavesBlock, generateFlag, tracker);
                        }
                    }
                }
            }
        }
    }
}
