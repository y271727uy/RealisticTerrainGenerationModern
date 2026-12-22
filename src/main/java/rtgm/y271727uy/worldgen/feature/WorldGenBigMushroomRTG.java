package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The 1.12 huge-mushroom generator used by the roofed forest. */
public final class WorldGenBigMushroomRTG {
    private WorldGenBigMushroomRTG() {}

    public static boolean generate(FeatureWorld world, Random random, BlockPos origin) {
        boolean brown = random.nextBoolean();
        int height = 4 + random.nextInt(3);
        if (random.nextInt(12) == 0) height *= 2;

        int bottom = origin.getY();
        int top = bottom + height;
        if (bottom <= world.minY() || top + 1 >= world.maxY()) return false;
        for (int dy = 0; dy <= height + 1; dy++) {
            int radius = dy <= 3 ? 0 : 3;
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                BlockPos pos = origin.offset(x, dy, z);
                BlockState state = world.getBlockState(pos);
                if (!world.loaded(pos) || (!state.isAir() && !state.is(BlockTags.LEAVES))) return false;
            }
        }
        BlockState ground = world.getBlockState(origin.below());
        if (!ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.DIRT) && !ground.is(Blocks.COARSE_DIRT)
                && !ground.is(Blocks.PODZOL) && !ground.is(Blocks.MYCELIUM)) return false;

        BlockState cap = (brown ? Blocks.BROWN_MUSHROOM_BLOCK : Blocks.RED_MUSHROOM_BLOCK).defaultBlockState();
        for (int y = brown ? top : top - 3; y <= top; y++) {
            int radius = brown ? 3 : y == top ? 1 : 2;
            boolean rounded = brown || y < top;
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                int absX = Math.abs(x), absZ = Math.abs(z);
                if (rounded && absX == radius && absZ == radius) continue;
                boolean hasXFace = absX == radius || (rounded && absX == radius - 1 && absZ == radius);
                boolean hasZFace = absZ == radius || (rounded && absZ == radius - 1 && absX == radius);
                // Lower red cap layers have an open center.
                if (y < top && !hasXFace && !hasZFace) continue;
                BlockPos pos = origin.offset(x, y - bottom, z);
                if (world.opaque(world.getBlockState(pos), pos)) continue;
                world.setBlockState(pos, cap.setValue(HugeMushroomBlock.UP, true)
                        .setValue(HugeMushroomBlock.DOWN, false)
                        .setValue(HugeMushroomBlock.WEST, hasXFace && x < 0)
                        .setValue(HugeMushroomBlock.EAST, hasXFace && x > 0)
                        .setValue(HugeMushroomBlock.NORTH, hasZFace && z < 0)
                        .setValue(HugeMushroomBlock.SOUTH, hasZFace && z > 0), 2);
            }
        }
        BlockState stem = Blocks.MUSHROOM_STEM.defaultBlockState()
                .setValue(HugeMushroomBlock.UP, false).setValue(HugeMushroomBlock.DOWN, false);
        for (int dy = 0; dy < height; dy++) {
            BlockPos pos = origin.above(dy);
            if (!world.opaque(world.getBlockState(pos), pos)) world.setBlockState(pos, stem, 2);
        }
        return true;
    }
}
