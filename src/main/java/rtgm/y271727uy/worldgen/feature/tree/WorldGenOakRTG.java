package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** The no-vines mode of the 1.12 WorldGenTrees used by the wooded mesa. */
public final class WorldGenOakRTG {
    private WorldGenOakRTG() {}

    public static boolean generate(FeatureWorld world, Random random, BlockPos origin) {
        int height = 4 + random.nextInt(3);
        if (!VanillaTreePlacement.hasSmallTreeSpace(world, origin, height)) return false;
        BlockPos ground = origin.below();
        BlockState soil = world.getBlockState(ground);
        if (!VanillaTreePlacement.dirt(soil) && !soil.is(Blocks.GRASS_BLOCK) && !soil.is(Blocks.FARMLAND)) return false;
        VanillaTreePlacement.prepareSoil(world, ground);

        for (int layer = -3; layer <= 0; layer++) {
            int radius = 1 - layer / 2;
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                boolean corner = Math.abs(x) == radius && Math.abs(z) == radius;
                if (corner && (random.nextInt(2) == 0 || layer == 0)) continue;
                BlockPos pos = origin.offset(x, height + layer, z);
                if (canPlace(world.getBlockState(pos))) world.setBlockState(pos, Blocks.OAK_LEAVES.defaultBlockState(), 2);
            }
        }
        for (int y = 0; y < height; y++) {
            BlockPos pos = origin.above(y);
            if (canPlace(world.getBlockState(pos))) world.setBlockState(pos, Blocks.OAK_LOG.defaultBlockState(), 2);
        }
        return true;
    }

    private static boolean canPlace(BlockState state) {
        return state.isAir() || state.is(BlockTags.LEAVES) || state.is(Blocks.VINE) || state.is(Blocks.GRASS)
                || state.is(Blocks.FERN) || state.is(Blocks.DEAD_BUSH) || state.getBlock() instanceof DoublePlantBlock;
    }
}
