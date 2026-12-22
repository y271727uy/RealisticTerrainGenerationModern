package rtgm.y271727uy.worldgen.feature;

import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.core.Direction;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;

import java.util.ArrayList;
import java.util.Random;

public class WorldGenLog {

    private static boolean passable(BlockState state) {
        return state.isAir() || state.is(Blocks.VINE) || FeatureWorld.plant(state);
    }
    private static boolean supported(BlockState state) {
        return FeatureWorld.soil(state) || FeatureWorld.sand(state)
                || state.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)
                || state.is(net.minecraft.tags.BlockTags.TERRACOTTA)
                || state.is(Blocks.COBBLESTONE) || state.is(Blocks.MOSSY_COBBLESTONE);
    }
    private BlockState logBlock;
    private BlockState leavesBlock;
    private int logLength;

    /**
     * @param logBlock
     * @param leavesBlock
     * @param logLength
     */
    public WorldGenLog(BlockState logBlock, BlockState leavesBlock, int logLength) {

        this.logBlock = logBlock;
        this.leavesBlock = leavesBlock;
        this.logLength = logLength;
    }

// TODO: [1.12] Fix fallen log generation to be more efficent; Stop using ArrayLists.
    public boolean generate(FeatureWorld world, Random rand, BlockPos pos) {

        int x = pos.getX(),
            y = pos.getY(),
            z = pos.getZ();

        BlockState g = world.getBlockState(new BlockPos(x, y - 1, z));
        if (!supported(g)) {
            return false;
        }

        int dir = rand.nextInt(2); // The direction of the log (0 = X; 1 = Z)
        BlockState b;
        int air = 0;

        ArrayList<Integer> aX = new ArrayList<Integer>();
        ArrayList<Integer> aY = new ArrayList<Integer>();
        ArrayList<Integer> aZ = new ArrayList<Integer>();
        ArrayList<BlockState> aBlock = new ArrayList<BlockState>();

        MutableBlockPos mpos = new MutableBlockPos(pos.getX(), pos.getY(), pos.getZ());
        for (int i = 0; i < logLength; i++) {
            b = world.getBlockState(mpos.set(x - (dir == 0 ? 1 : 0), y, z - (dir == 1 ? 1 : 0)));

            if (!passable(b)) {
                break;
            }

            x -= dir == 0 ? 1 : 0;
            z -= dir == 1 ? 1 : 0;

            if (airCheck(world, x, y, z) > 0) {
                return false;
            }
        }

        for (int i = 0; i < logLength * 2; i++) {
            b = world.getBlockState(mpos.set(x + (dir == 0 ? 1 : 0), y, z + (dir == 1 ? 1 : 0)));

            if (!passable(b)) {
                break;
            }

            air += airCheck(world, x, y, z);
            if (air > 2) {
                return false;
            }

            /*
             * Before we place the log block, let's make sure that there's an air block immediately above it.
             * This is to ensure that the log doesn't override, for example, a 2-block tall plant,
             * which some mods (like WAILA) have trouble handling.
             *
             * Also, to ensure that we don't have 'broken' logs, if one log block fails the check,
             * then no logs actually get placed.
             */
            if (!world.getBlockState(pos.above()).isAir()) {
                return false;
            }

            // Store the log information instead of placing it straight away.
            aX.add(x);
            aY.add(y);
            aZ.add(z);

            // If we can't rotate the log block for whatever reason, then don't even try placing it and bail.
            // We'd rather generate nothing than something ugly.
            try {
                aBlock.add(logBlock.setValue(RotatedPillarBlock.AXIS, (dir == 0 ? Direction.Axis.X : Direction.Axis.Z)));
            }
            catch (Exception e) {
                //aBlock.add(logBlock);
                //Logger.error(e.getMessage());
                return false;
            }

            x += dir == 0 ? 1 : 0;
            z += dir == 1 ? 1 : 0;
        }

        for (int i = 0; i < aBlock.size(); i++) {
            world.setBlockState(mpos.set(aX.get(i), aY.get(i), aZ.get(i)), aBlock.get(i), 2);
        }

        return true;
    }

    private int airCheck(FeatureWorld world, int x, int y, int z) {

        BlockState b = world.getBlockState(new BlockPos(x, y - 1, z));
        if (passable(b) || b.is(Blocks.WATER)) {
            b = world.getBlockState(new BlockPos(x, y - 2, z));
            if (passable(b) || b.is(Blocks.WATER)) {
                return 99;
            }
            return 1;
        }

        return 0;
    }

    public BlockState getLogBlock() {

        return logBlock;
    }

    public WorldGenLog setLogBlock(BlockState logBlock) {

        this.logBlock = logBlock;
        return this;
    }

    public BlockState getLeavesBlock() {

        return leavesBlock;
    }

    public WorldGenLog setLeavesBlock(BlockState leavesBlock) {

        this.leavesBlock = leavesBlock;
        return this;
    }
}
