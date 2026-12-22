package rtgm.y271727uy.worldgen.feature.tree;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Block rules of the 1.12 vanilla tree base class. */
final class VanillaTreePlacement {
    private VanillaTreePlacement() {}

    static boolean dirt(BlockState state) {
        return state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL);
    }

    static boolean replaceable(BlockState state) {
        return state.isAir() || state.is(BlockTags.LEAVES) || state.is(Blocks.GRASS_BLOCK) || dirt(state)
                || state.is(BlockTags.LOGS) || state.is(BlockTags.SAPLINGS) || state.is(Blocks.VINE);
    }

    static void prepareSoil(FeatureWorld world, BlockPos pos) {
        if (!dirt(world.getBlockState(pos))) world.setBlockState(pos, Blocks.DIRT.defaultBlockState(), 2);
    }

    static boolean hasSmallTreeSpace(FeatureWorld world, BlockPos origin, int height) {
        if (origin.getY() <= world.minY() || origin.getY() + height + 1 >= world.maxY()) return false;
        for (int y = 0; y <= height + 1; y++) {
            int radius = y == 0 ? 0 : y >= height - 1 ? 2 : 1;
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                BlockPos pos = origin.offset(x, y, z);
                if (!world.loaded(pos) || !replaceable(world.getBlockState(pos))) return false;
            }
        }
        return true;
    }
}
