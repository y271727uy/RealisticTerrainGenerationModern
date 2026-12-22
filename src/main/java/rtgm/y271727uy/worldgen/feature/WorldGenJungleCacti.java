package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

/** Jungle cactus patches, including the red sand placed under cacti on grass and dirt. */
public final class WorldGenJungleCacti {
    private WorldGenJungleCacti() {}

    public static void generate(FeatureWorld world, Random random, BlockPos origin, int extraHeight) {
        for (int i = 0; i < 10; i++) {
            BlockPos pos = origin.offset(random.nextInt(8) - random.nextInt(8),
                    random.nextInt(4) - random.nextInt(4), random.nextInt(8) - random.nextInt(8));
            CactusColumn.generate(world, random, pos, Blocks.SAND.defaultBlockState(), Blocks.RED_SAND.defaultBlockState(), extraHeight);
        }
    }
}
