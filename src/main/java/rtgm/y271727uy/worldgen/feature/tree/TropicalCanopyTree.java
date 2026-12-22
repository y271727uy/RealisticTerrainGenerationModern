package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

abstract class TropicalCanopyTree extends TreeRTG {
    @Override public boolean generate(FeatureWorld world, Random random, BlockPos pos) {
        pos = dropToGround(world, pos);
        if (!isGroundValid(world, pos) || pos.getY() + trunkSize + crownSize + 2 >= world.maxY()) return false;
        var light = new SkylightTracker(furthestLikelyExtension(), pos, world);
        for (int i = 0; i < trunkSize; i++) placeTrunkBlock(world, pos.above(i), generateFlag, light);
        growCrown(world, random, pos.above(trunkSize - 1), light);
        return true;
    }

    abstract void growCrown(FeatureWorld world, Random random, BlockPos start, SkylightTracker light);

    static double jigger(Random random, double range) { return range - random.nextDouble() * 2 * range; }

    boolean branch(FeatureWorld world, BlockPos pos, SkylightTracker light) {
        return placeLogBlock(world, pos, branchBlock, generateFlag, light);
    }

    boolean leaf(FeatureWorld world, BlockPos pos, SkylightTracker light) {
        return placeLeavesBlock(world, pos, leavesBlock, generateFlag, light);
    }
}
