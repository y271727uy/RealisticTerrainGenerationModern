package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** RTGC Austrian pine, with longer branches toward the bottom of the crown. */
public final class TreeRTGPinusNigra extends TreeRTG {
    @Override public int furthestLikelyExtension() { return 5; }

    @Override
    public boolean generate(FeatureWorld world, Random random, BlockPos pos) {
        if (!isGroundValid(world, pos)) return false;
        var tracker = new SkylightTracker(furthestLikelyExtension(), pos, world);
        var bark = getTrunkLog(world);
        for (int y = 0; y <= trunkSize; y++) {
            placeTrunkBlock(world, pos.above(y), generateFlag, tracker);
        }
        growLeaves(world, random, pos.above(trunkSize), tracker);
        for (BlockPos root : new BlockPos[]{pos, pos.east(), pos.south(), pos.west(), pos.north()}) {
            for (int y = random.nextInt(3); y > -3; y--) {
                BlockPos block = root.offset(0, y, 0);
                if (world.getBlockState(block) == Blocks.DIRT.defaultBlockState()) break;
                placeTrunkBlock(world, block, generateFlag, tracker);
            }
        }
        int heading = 0;
        float length = 1f;
        for (int y = trunkSize; y >= trunkSize - crownSize; y--) {
            length += 0.25f;
            heading += random.nextInt(180) + 90;
            if (heading > 360) heading -= 360;
            double radians = heading * Math.PI / 180f;
            float dx = (float) Math.cos(radians);
            float dz = (float) Math.sin(radians);
            int step = 0;
            for (; step <= length; step++) {
                placeLogBlock(world, pos.offset((int) (step * dx), y, (int) (step * dz)),
                        bark, generateFlag, tracker);
            }
            growLeaves(world, random, pos.offset(0, y, 0), tracker);
            growLeaves(world, random, pos.offset((int) (step * dx), y, (int) (step * dz)), tracker);
        }
        return true;
    }

    private void growLeaves(FeatureWorld world, Random random, BlockPos center, SkylightTracker tracker) {
        if (noLeaves) return;
        for (int x = -2; x <= 2; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -2; z <= 2; z++) {
                    int distance = x * x + y * y + z * z;
                    if (distance <= 4 && (distance < 2 || random.nextBoolean())) {
                        placeLeavesBlock(world, center.offset(x, y, z), leavesBlock, generateFlag, tracker);
                    }
                }
            }
        }
    }
}
