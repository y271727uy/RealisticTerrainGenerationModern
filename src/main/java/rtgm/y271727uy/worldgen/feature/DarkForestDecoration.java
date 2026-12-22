package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Cobwebs and giant mushrooms of the 1.12 roofed forest. */
public final class DarkForestDecoration {
    private DarkForestDecoration() {}

    public static void cobwebs(FeatureWorld world, Random random, ChunkPos chunk) {
        BlockState log = Blocks.DARK_OAK_LOG.defaultBlockState();
        for (int i = 0; i < 24; i++) {
            random.nextInt(1);
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int y = 63 + random.nextInt(14);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            BlockPos pos = new BlockPos(x, y, z);
            if (!world.getBlockState(pos).isAir()) continue;
            int adjacent = 0;
            for (Direction direction : Direction.values()) {
                if (world.getBlockState(pos.relative(direction)) == log) adjacent++;
            }
            if (adjacent >= 2) world.setBlockState(pos, Blocks.COBWEB.defaultBlockState(), 2);
        }
    }

    public static void bigMushrooms(FeatureWorld world, Random random, ChunkPos chunk) {
        // The legacy DecoWorldGen loops through its upper bound inclusively.
        for (int i = 0; i < 2; i++) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            int y = world.firstAirY(x, z);
            if (y >= 63 && y <= 100 && random.nextInt(8) == 0) {
                WorldGenBigMushroomRTG.generate(world, random, new BlockPos(x, y, z));
            }
        }
    }
}
