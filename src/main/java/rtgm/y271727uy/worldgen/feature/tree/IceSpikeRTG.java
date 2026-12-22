package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** The branching packed ice formation from RTGC's IceSpikeRTG. */
public final class IceSpikeRTG extends TreeRTG {
    private static final float TAPER = 0.15f;

    public IceSpikeRTG() {
        setLogBlock(Blocks.PACKED_ICE.defaultBlockState());
        trunkSize = 1;
        crownSize = 13;
    }

    @Override
    public int furthestLikelyExtension() {
        return 5;
    }

    @Override
    protected boolean isGroundValid(FeatureWorld world, BlockPos pos) {
        BlockState ground = world.getBlockState(pos.below());
        return ground.is(Blocks.SNOW_BLOCK) || (ground.is(Blocks.RED_SAND) && world.treesOnSand())
                || FeatureWorld.soil(ground);
    }

    @Override
    public boolean generate(FeatureWorld world, Random random, BlockPos pos) {
        if (!isGroundValid(world, pos)) return false;
        SkylightTracker light = new SkylightTracker(furthestLikelyExtension(), pos, world);
        for (int i = 0; i < trunkSize; i++) {
            if (!placeTrunkBlock(world, pos.above(i), generateFlag, light)) return false;
        }
        int lastDirection = -1;
        int branchWait = 0;
        for (int i = 0; i < crownSize; i++) {
            BlockPos layer = pos.above(trunkSize + i);
            if (random.nextInt(4) < 3 && i < crownSize - 2) {
                int length = (int) ((crownSize - i) * TAPER + 0.9);
                if (length > 0 && branchWait <= 0) {
                    int direction = random.nextInt(8);
                    if (direction == lastDirection) direction++;
                    branch(world, layer, direction, length, light);
                    branch(world, layer, direction + 2, length, light);
                    branch(world, layer, direction + 5, length, light);
                    lastDirection = direction;
                    branchWait = 2;
                } else {
                    branchWait--;
                }
            }
            placeLogBlock(world, layer, logBlock, generateFlag, light);
            if (i < crownSize - 2) {
                // The source still samples four leaf positions with foliage disabled.
                for (int side = 0; side < 4; side++) random.nextBoolean();
            }
        }
        return true;
    }

    private void branch(FeatureWorld world, BlockPos pos, int direction, int length, SkylightTracker light) {
        int dx = directionComponent(direction);
        int dz = directionComponent(direction + 2);
        for (int i = 1; i <= length; i++) {
            placeLogBlock(world, pos.offset(dx * i, i, dz * i), logBlock, generateFlag, light);
        }
    }

    private static int directionComponent(int direction) {
        direction %= 8;
        if (direction == 0 || direction == 4) return 0;
        return direction < 5 ? 1 : -1;
    }
}
