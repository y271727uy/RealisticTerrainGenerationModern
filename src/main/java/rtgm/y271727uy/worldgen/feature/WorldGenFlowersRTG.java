package rtgm.y271727uy.worldgen.feature;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Legacy single-flower placement with an explicit, reproducible palette order. */
public final class WorldGenFlowersRTG {
    private final List<BlockState> flowers;
    public WorldGenFlowersRTG(List<BlockState> flowers) { this.flowers = List.copyOf(flowers); }

    public boolean generate(FeatureWorld world, Random random, BlockPos pos) {
        if (flowers.isEmpty()) return false;
        BlockState flower = flowers.get(random.nextInt(flowers.size()));
        if (world.getBlockState(pos).isAir() && pos.getY() < world.maxY() - 1 && world.flowerCanStay(flower, pos)) {
            world.setBlockState(pos, flower, 2);
            return true;
        }
        return false;
    }
}
