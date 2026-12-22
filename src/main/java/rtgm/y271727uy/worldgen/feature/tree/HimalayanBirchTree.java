package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** The rounded crown of RTGC's TreeRTGBetulaUtilis. */
final class HimalayanBirchTree extends TreeRTG {
    @Override public float estimatedSize() { return 9f / 16f; }
    @Override public int furthestLikelyExtension() { return 3; }

    @Override public boolean generate(FeatureWorld world, Random random, BlockPos base) {
        if (!isGroundValid(world, base) || base.getY() + trunkSize + crownSize + 4 >= world.maxY()) return false;
        var light = new SkylightTracker(furthestLikelyExtension(), base, world);
        for (int i = 0; i < trunkSize; i++) placeTrunkBlock(world, base.above(i), generateFlag, light);
        var center = base.above(trunkSize);
        int small = crownSize / 4;
        int large = crownSize - small;
        for (int i = 0; i < 2 + Math.max(0, small - 3); i++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (Math.abs(x) + Math.abs(z) < 2 || (i >= 2 && random.nextInt(small) < i - 2))
                        leaf(world, center.offset(x, 0, z), light);
                }
            }
            placeLogBlock(world, center, logBlock, generateFlag, light);
            center = center.above();
        }
        for (int i = 0; i < large; i++) {
            int cap = Math.max(i, large - 3 * (large - i));
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    if (Math.abs(x) + Math.abs(z) != 4 && ((Math.abs(x) < 2 && Math.abs(z) < 2) || random.nextInt(large) < cap))
                        leaf(world, center.offset(x, 0, z), light);
                }
            }
            placeLogBlock(world, center, logBlock, generateFlag, light);
            center = center.above();
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (Math.abs(x) + Math.abs(z) < 2 || random.nextInt(4) != 0) leaf(world, center.offset(x, 0, z), light);
            }
        }
        leaf(world, center, light);
        var tip = center.above();
        leaf(world, tip, light);
        for (var pos : new BlockPos[]{tip.east(), tip.west(), tip.south(), tip.north()})
            if (random.nextInt(2) != 0) leaf(world, pos, light);
        light.checkLighting(world);
        return true;
    }

    private void leaf(FeatureWorld world, BlockPos pos, SkylightTracker light) {
        placeLeavesBlock(world, pos, leavesBlock, generateFlag, light);
    }
}
