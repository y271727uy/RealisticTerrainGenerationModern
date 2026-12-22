package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** RTGC's straight rainforest palm, with permanently attached fronds. */
final class TreeBOPPalm extends TreeRTG {
    TreeBOPPalm(BlockState log, BlockState leaves) {
        setLogBlock(log);
        setLeavesBlock(leaves.setValue(LeavesBlock.PERSISTENT, true));
    }

    @Override public int furthestLikelyExtension() { return 5; }

    @Override public boolean generate(FeatureWorld world, Random random, BlockPos pos) {
        pos = dropToGround(world, pos);
        if (!isGroundValid(world, pos) || pos.getY() + trunkSize + crownSize + 1 >= world.maxY()) return false;
        var tracker = new SkylightTracker(furthestLikelyExtension(), pos, world);
        if (!placeTrunkBlock(world, pos, generateFlag, tracker)) return false;
        for (int i = 1; i < trunkSize + crownSize; i++) {
            pos = pos.above();
            placeTrunkBlock(world, pos, generateFlag, tracker);
        }
        orthogonal(world, pos, 1, tracker);
        diagonal(world, pos, 2, tracker);
        orthogonal(world, pos.below(), 2, tracker);
        pos = pos.above();
        placeLeavesBlock(world, pos, leavesBlock, generateFlag, tracker);
        diagonal(world, pos, 1, tracker);
        orthogonal(world, pos.above(), 2, tracker);
        return true;
    }

    private void orthogonal(FeatureWorld world, BlockPos pos, int distance, SkylightTracker tracker) {
        placeLeavesBlock(world, pos.east(distance), leavesBlock, generateFlag, tracker);
        placeLeavesBlock(world, pos.west(distance), leavesBlock, generateFlag, tracker);
        // The reference visits +Z twice and leaves the north side open.
        placeLeavesBlock(world, pos.south(distance), leavesBlock, generateFlag, tracker);
        placeLeavesBlock(world, pos.south(distance), leavesBlock, generateFlag, tracker);
    }

    private void diagonal(FeatureWorld world, BlockPos pos, int d, SkylightTracker tracker) {
        placeLeavesBlock(world, pos.offset(d, 0, d), leavesBlock, generateFlag, tracker);
        placeLeavesBlock(world, pos.offset(-d, 0, -d), leavesBlock, generateFlag, tracker);
        placeLeavesBlock(world, pos.offset(d, 0, -d), leavesBlock, generateFlag, tracker);
        placeLeavesBlock(world, pos.offset(-d, 0, d), leavesBlock, generateFlag, tracker);
    }
}
