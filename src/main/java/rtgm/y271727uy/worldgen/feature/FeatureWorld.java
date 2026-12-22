package rtgm.y271727uy.worldgen.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Block access shared by ported generators and independent geometry tests. */
public interface FeatureWorld {
    BlockState getBlockState(BlockPos pos);
    boolean setBlockState(BlockPos pos, BlockState state, int flags);
    int surfaceY(int x, int z);
    default int firstAirY(int x, int z) { return surfaceY(x, z) + 1; }
    /** Live height above the highest motion-blocking block, including leaves. */
    default int canopyHeight(int x, int z) { return firstAirY(x, z); }
    /**
     * Where the 16 blocks wide area for new plants starts, counted from the chunk's corner. RTGC used 8, the middle of the
     * four chunks 1.12 had loaded. Modern chunks may write one chunk to every side, so 0 leaves 16 blocks for large crowns.
     */
    default int scatterOffset() { return 0; }
    default int minY() { return -64; }
    default int maxY() { return 320; }
    default boolean loaded(BlockPos pos) { return true; }
    default void checkLight(BlockPos pos) {}
    default boolean smallTree(java.util.Random random, BlockPos pos, BlockState log, BlockState leaves) {
        return false;
    }
    default boolean flowerCanStay(BlockState state, BlockPos pos) {
        BlockState ground = getBlockState(pos.below());
        return soil(ground) && decorationLight(pos) >= 8;
    }
    default boolean doublePlantCanStay(BlockState state, BlockPos pos) {
        return soil(getBlockState(pos.below()));
    }
    default int opacity(BlockState state, BlockPos pos) {
        if (state.isAir() || plant(state) || state.is(Blocks.VINE)) return 0;
        if (state.is(BlockTags.LEAVES)) return 1;
        if (state.is(Blocks.WATER)) return 3;
        return 255;
    }
    default boolean opaque(BlockState state, BlockPos pos) { return opacity(state, pos) == 255; }

    default int skyLightBeforeLighting(BlockPos pos) {
        int light = 15;
        for (int y = pos.getY() + 1; y < maxY() && light > 0; y++) {
            BlockPos above = pos.atY(y);
            light -= Math.min(15, opacity(getBlockState(above), above));
        }
        return Math.max(0, light);
    }

    default int decorationLight(BlockPos pos) { return skyLightBeforeLighting(pos); }

    default boolean treesOnSand() { return true; }
    default double treeDensityMultiplier() { return 1; }
    default boolean shrubsBelowSurface() { return true; }
    default boolean barkCoveredLogs() { return true; }

    static boolean soil(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.FARMLAND);
    }

    static boolean sand(BlockState state) {
        return state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL);
    }

    static boolean plant(BlockState state) {
        return state.getBlock() instanceof BushBlock || state.is(Blocks.SUGAR_CANE);
    }
}
