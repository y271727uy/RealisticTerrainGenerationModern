package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** DecoDeadBush's vertical descent and the four placements of WorldGenDeadBush. */
public final class DeadBushDecoration {
    private DeadBushDecoration() {}

    public static void decorate(FeatureWorld world, Random random, ChunkPos chunk, int attempts, int maxY, int chance) {
        for (int i = 0; i < attempts; i++) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            int y = random.nextInt(maxY);
            if (random.nextInt(chance) != 0) continue;

            BlockPos origin = new BlockPos(x, y, z);
            while (origin.getY() > world.minY()) {
                BlockState state = world.getBlockState(origin);
                if (!state.isAir() && !state.is(BlockTags.LEAVES)) break;
                origin = origin.below();
            }
            for (int j = 0; j < 4; j++) {
                BlockPos pos = MushroomPumpkinDecoration.scatter(random, origin);
                if (pos.getY() <= world.minY() || pos.getY() >= world.maxY() || !world.getBlockState(pos).isAir()) {
                    continue;
                }
                BlockState ground = world.getBlockState(pos.below());
                if (ground.is(BlockTags.SAND) || ground.is(BlockTags.TERRACOTTA) || ground.is(Blocks.DIRT)
                        || ground.is(Blocks.COARSE_DIRT) || ground.is(Blocks.PODZOL)) {
                    world.setBlockState(pos, Blocks.DEAD_BUSH.defaultBlockState(), 2);
                }
            }
        }
    }
}
