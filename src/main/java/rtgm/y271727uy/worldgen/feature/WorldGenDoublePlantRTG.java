package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** The 1.12 WorldGenDoublePlant scatter used by RTGC's double-plant decoration. */
public final class WorldGenDoublePlantRTG {
    private WorldGenDoublePlantRTG() {}

    public static boolean generate(FeatureWorld world, Random random, BlockPos origin, BlockState plant) {
        BlockState lower = plant.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER);
        BlockState upper = plant.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER);
        boolean placed = false;
        for (int attempt = 0; attempt < 64; attempt++) {
            BlockPos pos = origin.offset(random.nextInt(8) - random.nextInt(8),
                    random.nextInt(4) - random.nextInt(4), random.nextInt(8) - random.nextInt(8));
            if (pos.getY() <= world.minY() || pos.getY() >= world.maxY() - 1 || !world.loaded(pos)) continue;
            BlockPos above = pos.above();
            if (!world.getBlockState(pos).isAir() || !world.getBlockState(above).isAir()
                    || !world.doublePlantCanStay(lower, pos)) continue;
            if (world.setBlockState(pos, lower, 2)) {
                if (world.setBlockState(above, upper, 2)) {
                    placed = true;
                } else {
                    world.setBlockState(pos, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        return placed;
    }
}
