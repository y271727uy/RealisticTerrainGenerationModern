package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The 1.12 small mushroom and pumpkin scatter rules. */
public final class MushroomPumpkinDecoration {
    private static final Direction[] PUMPKIN_FACING = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private MushroomPumpkinDecoration() {}

    public static void decorate(FeatureWorld world, Random random, ChunkPos chunk) {
        // Both entries set randomFloat, which the actual source generator never reads.
        mushrooms(world, random, chunk);
        pumpkins(world, random, chunk);
    }

    public static void pumpkins(FeatureWorld world, Random random, ChunkPos chunk) {
        random.nextInt(1);
        BlockPos pumpkinOrigin = origin(world, random, chunk);
        for (int attempt = 0; attempt < 64; attempt++) {
            BlockPos pos = scatter(random, pumpkinOrigin);
            if (airWithinBounds(world, pos) && world.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)) {
                world.setBlockState(pos, Blocks.CARVED_PUMPKIN.defaultBlockState()
                        .setValue(CarvedPumpkinBlock.FACING, PUMPKIN_FACING[random.nextInt(4)]), 2);
            }
        }
    }

    public static void mushrooms(FeatureWorld world, Random random, ChunkPos chunk) {
        random.nextInt(1);
        BlockPos mushroomOrigin = origin(world, random, chunk);
        BlockState mushroom = (random.nextBoolean() ? Blocks.BROWN_MUSHROOM : Blocks.RED_MUSHROOM).defaultBlockState();
        for (int attempt = 0; attempt < 64; attempt++) {
            BlockPos pos = scatter(random, mushroomOrigin);
            if (!airWithinBounds(world, pos)) continue;
            BlockPos below = pos.below();
            BlockState soil = world.getBlockState(below);
            if (soil.is(Blocks.MYCELIUM) || soil.is(Blocks.PODZOL)
                    || (world.opaque(soil, below) && world.decorationLight(pos) < 13)) {
                world.setBlockState(pos, mushroom, 2);
            }
        }
    }

    private static BlockPos origin(FeatureWorld world, Random random, ChunkPos chunk) {
        return new BlockPos(chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16), random.nextInt(90),
                chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16));
    }

    static BlockPos scatter(Random random, BlockPos origin) {
        return origin.offset(random.nextInt(8) - random.nextInt(8),
                random.nextInt(4) - random.nextInt(4), random.nextInt(8) - random.nextInt(8));
    }

    private static boolean airWithinBounds(FeatureWorld world, BlockPos pos) {
        return pos.getY() > world.minY() && pos.getY() < world.maxY() && world.getBlockState(pos).isAir();
    }
}
