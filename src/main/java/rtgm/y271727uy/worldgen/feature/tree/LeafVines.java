package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** RTGC's DecoLeafVines and WorldGenVinesRTG: climb from the first foliage beside air and trail vines on the way. */
final class LeafVines {
    private static final int START_Y = 65, MAX_Y = 200;
    private static final Direction[] SEARCH = {Direction.EAST, Direction.NORTH, Direction.WEST, Direction.SOUTH};
    private static final Direction[] FACES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private LeafVines() {}

    static void decorate(DecorationContext context, int loops) {
        for (int i = 0; i < loops; i++) {
            // This pass has no eight-block population offset.
            int x = context.chunk().getMinBlockX() + context.random().nextInt(16);
            int z = context.chunk().getMinBlockZ() + context.random().nextInt(16);
            var start = findFoliage(context.world(), x, z);
            if (start != null) climb(context.world(), context.random(), start);
        }
    }

    private static BlockPos findFoliage(FeatureWorld world, int x, int z) {
        for (int y = START_Y; y < MAX_Y; y++) {
            var pos = new BlockPos(x, y, z);
            if (!world.getBlockState(pos).isAir()) continue;
            for (var side : SEARCH) if (supports(world, pos.relative(side))) return pos;
        }
        return null;
    }

    static void climb(FeatureWorld world, Random random, BlockPos pos) {
        for (; pos.getY() < MAX_Y; pos = pos.above()) {
            if (!world.loaded(pos)) return;
            if (!world.getBlockState(pos).isAir()) {
                pos = pos.offset(random.nextInt(4) - random.nextInt(4), 0, random.nextInt(4) - random.nextInt(4));
                continue;
            }
            var above = world.getBlockState(pos.above());
            if (!above.isAir() && !above.is(Blocks.VINE) && !supports(world, pos.above())) continue;
            for (var face : FACES) {
                if (!supports(world, pos.relative(face.getOpposite()))) continue;
                trail(world, random, pos, face.getOpposite());
                break;
            }
        }
    }

    private static void trail(FeatureWorld world, Random random, BlockPos pos, Direction support) {
        BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(support), true);
        world.setBlockState(pos, vine, 2);
        int length = random.nextInt(4) + 1;
        for (pos = pos.below(); world.getBlockState(pos).isAir() && length > 0; length--, pos = pos.below())
            world.setBlockState(pos, vine, 2);
    }

    private static boolean supports(FeatureWorld world, BlockPos pos) {
        if (!world.loaded(pos)) return false;
        var state = world.getBlockState(pos);
        return state.is(BlockTags.LEAVES) || (!state.isAir() && world.opaque(state, pos));
    }
}
