package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Branches and foliage shared by RTGC's Ceiba and Rhizophora shapes. */
abstract class RootedCanopyTree extends TreeRTG {
    private final float branchLength;
    private final float crownWidth;
    private final float rootLengthPerTrunkBlock;

    RootedCanopyTree(float branchLength, float crownWidth, float rootLengthPerTrunkBlock) {
        this.branchLength = branchLength;
        this.crownWidth = crownWidth;
        this.rootLengthPerTrunkBlock = rootLengthPerTrunkBlock;
    }

    @Override public int furthestLikelyExtension() { return 5; }

    protected void buildRootsAndCrown(FeatureWorld world, Random random, BlockPos pos,
                                      int branches, float slopeVariation, SkylightTracker tracker) {
        if (trunkSize > 0) {
            BlockState bark = getTrunkLog(world);
            for (int i = 0; i < 3; i++) {
                int heading = 120 * i - 40 + random.nextInt(80);
                float slope = 1.6f + random.nextFloat() * 0.1f;
                growBranch(world, pos.above(trunkSize), heading, slope, trunkSize * rootLengthPerTrunkBlock,
                        bark, tracker);
            }
        }
        for (int i = 0; i < branches; i++) {
            int heading = 120 * i - 60 + random.nextInt(120);
            float slope = 0.32f + random.nextFloat() * slopeVariation;
            growBranch(world, pos.above(crownSize), heading, slope, branchLength, logBlock, tracker);

            double radians = heading * Math.PI / 180D;
            BlockPos tip = pos.offset((int) (Math.cos(radians) * slope * branchLength),
                    crownSize + (int) ((1f - slope) * branchLength),
                    (int) (Math.sin(radians) * slope * branchLength));
            growFoliage(world, random, tip, 4, crownWidth, -3, 0.6f, tracker);
        }
    }

    protected void growBranch(FeatureWorld world, BlockPos start, double heading, float slope, float length,
                              float horizontalOffset, BlockState block, SkylightTracker tracker) {
        float dy = 1f - slope;
        float horizontal = slope > 1f ? 1f - (slope - 1f) : slope;
        double radians = heading * Math.PI / 180D;
        float dx = (float) Math.cos(radians) * horizontal;
        float dz = (float) Math.sin(radians) * horizontal;
        float x = start.getX() + horizontalOffset, y = start.getY(), z = start.getZ() + horizontalOffset;
        for (float step = 0; step < length; step++) {
            // The source casts the accumulated coordinates, which truncate toward zero.
            placeLogBlock(world, new BlockPos((int) x, (int) y, (int) z), block, generateFlag, tracker);
            x += dx;
            y += dy;
            z += dz;
        }
    }

    private void growBranch(FeatureWorld world, BlockPos start, int heading, float slope, float length,
                            BlockState block, SkylightTracker tracker) {
        growBranch(world, start, heading, slope, length, 0f, block, tracker);
    }

    protected void growFoliage(FeatureWorld world, Random random, BlockPos center, int size, float width,
                               int bottom, float core, SkylightTracker tracker) {
        int radius = (int) ((size - 1f) * width);
        for (int x = -radius; x <= radius; x++) {
            for (int y = bottom; y < size; y++) {
                for (int z = -radius; z <= radius; z++) {
                    float distance = Math.abs(x / width) + Math.abs(y) + Math.abs(z / width);
                    if (distance <= size - 0.5f || (distance <= size && random.nextBoolean())) {
                        BlockPos pos = center.offset(x, y, z);
                        if (distance < core) placeLogBlock(world, pos, logBlock, generateFlag, tracker);
                        if (!noLeaves) placeLeavesBlock(world, pos, leavesBlock, generateFlag, tracker);
                    }
                }
            }
        }
    }

    protected BlockPos dropThroughCanopy(FeatureWorld world, BlockPos pos) {
        BlockPos below = pos.below();
        while (below.getY() > Math.max(50, world.minY())) {
            BlockState state = world.getBlockState(below);
            if (state.is(Blocks.MUD)
                    || (world.opacity(state, below) >= 15 && !state.is(BlockTags.LOGS) && !state.is(Blocks.WATER))) break;
            pos = below;
            below = below.below();
        }
        return pos;
    }

    @Override
    protected boolean isGroundValid(FeatureWorld world, BlockPos pos) {
        return super.isGroundValid(world, pos) || isMangroveMud(world.getBlockState(pos.below()));
    }

    @Override
    protected boolean canReplace(BlockState state) {
        return super.canReplace(state) || isMangroveMud(state);
    }

    private boolean isMangroveMud(BlockState state) {
        return logBlock.is(Blocks.MANGROVE_LOG) && state.is(Blocks.MUD);
    }
}
