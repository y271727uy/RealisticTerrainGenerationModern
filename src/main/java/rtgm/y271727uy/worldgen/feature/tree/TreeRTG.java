package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Shared placement, sizing and foliage rules for migrated RTG trees. */
public abstract class TreeRTG {
    protected BlockState logBlock = Blocks.OAK_LOG.defaultBlockState();
    protected BlockState leavesBlock = Blocks.OAK_LEAVES.defaultBlockState();
    protected BlockState branchBlock = logBlock;
    protected int trunkSize = 2, crownSize = 4, generateFlag = 19;
    protected int minTrunkSize, maxTrunkSize, minCrownSize, maxCrownSize;
    protected boolean noLeaves;

    public abstract boolean generate(FeatureWorld world, Random random, BlockPos pos);
    public abstract int furthestLikelyExtension();
    public void setLogBlock(BlockState block) { logBlock = block; branchBlock = block; }
    public void setLeavesBlock(BlockState block) { leavesBlock = block; }
    public void setTrunkSize(int value) { trunkSize = value; }
    public void setCrownSize(int value) { crownSize = value; }
    public void setNoLeaves(boolean value) { noLeaves = value; }
    public void setBranchBlock(BlockState state) { branchBlock = state; }
    public int getTrunkSize() { return trunkSize; }
    public int getCrownSize() { return crownSize; }
    public float estimatedSize() { return 1f; }
    private Function<Random, BlockState> leafChoice = random -> leavesBlock;
    public void setLeafChoice(Function<Random, BlockState> choice) { leafChoice = choice; }
    protected BlockState getLeaves(Random random) { return leafChoice.apply(random); }
    protected boolean placeLogBlock(FeatureWorld world, BlockPos pos, BlockState log, int flags, SkylightTracker tracker) {
        return canReplace(world.getBlockState(pos)) && tracker.testPlace(world, pos, log, flags);
    }
    protected boolean placeTrunkBlock(FeatureWorld world, BlockPos pos, int flags, SkylightTracker tracker) {
        return canReplace(world.getBlockState(pos)) && tracker.testTrunk(world, pos, logBlock, flags);
    }

    protected boolean canReplace(BlockState state) {
        return state.isAir() || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)
                || state.is(BlockTags.SAPLINGS) || FeatureWorld.soil(state) || FeatureWorld.plant(state)
                || state.is(Blocks.VINE) || state.is(Blocks.WATER) || state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK);
    }
    protected BlockState getTrunkLog(FeatureWorld world) {
        return world.barkCoveredLogs() ? getTrunkLog(logBlock) : logBlock;
    }

    public BlockState getTrunkLog(BlockState log) {
        if (log.is(Blocks.OAK_LOG)) return Blocks.OAK_WOOD.defaultBlockState();
        if (log.is(Blocks.SPRUCE_LOG)) return Blocks.SPRUCE_WOOD.defaultBlockState();
        if (log.is(Blocks.BIRCH_LOG)) return Blocks.BIRCH_WOOD.defaultBlockState();
        if (log.is(Blocks.JUNGLE_LOG)) return Blocks.JUNGLE_WOOD.defaultBlockState();
        if (log.is(Blocks.ACACIA_LOG)) return Blocks.ACACIA_WOOD.defaultBlockState();
        if (log.is(Blocks.DARK_OAK_LOG)) return Blocks.DARK_OAK_WOOD.defaultBlockState();
        if (log.is(Blocks.CHERRY_LOG)) return Blocks.CHERRY_WOOD.defaultBlockState();
        if (log.is(Blocks.MANGROVE_LOG)) return Blocks.MANGROVE_WOOD.defaultBlockState();
        return log;
    }

    protected boolean isGroundValid(FeatureWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos.below());
        return FeatureWorld.soil(state) || (state.is(Blocks.RED_SAND) && world.treesOnSand());
    }

    protected BlockPos dropToGround(FeatureWorld world, BlockPos pos) {
        while (pos.getY() - 1 > 50) {
            var below = pos.below();
            var state = world.getBlockState(below);
            if (state.is(Blocks.WATER) || (world.opacity(state, below) >= 15 && !state.is(BlockTags.LOGS))) break;
            pos = below;
        }
        return pos;
    }
    protected boolean isGroundValid(FeatureWorld world, java.util.ArrayList<BlockPos> positions) {
        if (positions.isEmpty()) throw new IllegalArgumentException("No trunks to check");
        for (BlockPos pos : positions) if (isGroundValid(world, pos)) return true;
        return false;
    }

    protected boolean placeLeavesBlock(FeatureWorld world, BlockPos pos, BlockState leaves, int flags, SkylightTracker tracker) {
        if (world.getBlockState(pos).isAir()) return tracker.testPlace(world, pos, leaves, flags);
        BlockState current = world.getBlockState(pos);
        return current == leaves || current == logBlock || current == branchBlock;
    }

    protected boolean placeLeavesBlock(FeatureWorld world, BlockPos pos, Random random, SkylightTracker tracker) {
        return placeLeavesBlock(world, pos, getLeaves(random), 19, tracker);
    }

    protected void setBlockAndNotifyAdequately(FeatureWorld world, BlockPos pos, BlockState state) {
        world.setBlockState(pos, state, 2);
    }

    protected static BlockState undecayed(BlockState state) {
        return state.setValue(LeavesBlock.DISTANCE, 6);
    }

    protected static BlockPos add(BlockPos pos, double x, double y, double z) {
        return BlockPos.containing(pos.getX() + x, pos.getY() + y, pos.getZ() + z);
    }

    protected float lowestVariableTrunkProportion = 0.25f, trunkProportionVariability = 0.25f;
    protected int trunkReserve = 0, absoluteMinimumTrunk = 4, crownLimit = 256, crownLimitVariability = 0;
    public void buildTrunk(FeatureWorld world, Random rand, int x, int y, int z, SkylightTracker lightTracker) {

        int h = (int) Math.floor(this.trunkSize / 4f);
        h = h - 2 + rand.nextInt(4);
        if (h <= 0) return;
        for (int i = -1; i < h; i++) {
            this.placeTrunkBlock(world, new BlockPos(x, y + i, z), this.generateFlag, lightTracker);
        }
    }
    public void buildBranch(FeatureWorld world, Random rand, int x, int y, int z, int dX, int dZ, int logLength, int leaveSize, SkylightTracker lightTracker) {

    }
    public void buildLeaves(FeatureWorld world, int x, int y, int z, SkylightTracker lightTracker) {

    }
    public void setTreeSize(int actualHeight, Random random) {
		float proportionTrunk  = lowestVariableTrunkProportion + random.nextFloat()*trunkProportionVariability;
		int trunkHeight = (int)(proportionTrunk*(actualHeight-trunkReserve))+trunkReserve;
		if (trunkHeight < absoluteMinimumTrunk) trunkHeight = absoluteMinimumTrunk;
	    
		setTrunkSize(trunkHeight);
		setCrownSize(actualHeight-trunkHeight);
		if (crownSize <= crownLimit) return;
		
		int effectiveLimit = crownLimit + random.nextInt(crownLimitVariability +1);
		if (crownSize <= effectiveLimit) {
			int extra = crownSize - effectiveLimit;
			crownSize -= extra;
			trunkSize += extra;
		}
    }
}
