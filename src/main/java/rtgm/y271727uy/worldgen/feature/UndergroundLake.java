package rtgm.y271727uy.worldgen.feature;

import static rtgm.y271727uy.worldgen.feature.LakeShape.HEIGHT;
import static rtgm.y271727uy.worldgen.feature.LakeShape.LIQUID_HEIGHT;
import static rtgm.y271727uy.worldgen.feature.LakeShape.WIDTH;
import static rtgm.y271727uy.worldgen.feature.LakeShape.boundary;
import static rtgm.y271727uy.worldgen.feature.LakeShape.index;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Legacy WorldGenLakes basin at the sampled underground elevation. */
final class UndergroundLake {
    private UndergroundLake() {}

    static boolean place(FeatureWorld world, Random random, BlockPos center, BlockState liquid) {
        var origin = center.offset(-8, 0, -8);
        while (origin.getY() > 5 && world.getBlockState(origin).isAir()) origin = origin.below();
        if (origin.getY() <= 4) return false;
        origin = origin.below(LIQUID_HEIGHT);
        if (origin.getY() < world.minY() || origin.getY() + HEIGHT > world.maxY()) return false;
        boolean[] mask = LakeShape.create(random);
        var pos = new BlockPos.MutableBlockPos();
        boolean lava = liquid.is(Blocks.LAVA);
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < WIDTH; z++) {
                for (int y = 0; y < HEIGHT; y++) {
                    boolean inside = mask[index(x, z, y)];
                    if (!inside && !boundary(mask, x, z, y)) continue;
                    pos.setWithOffset(origin, x, y, z);
                    if (!world.loaded(pos)) return false;
                    var state = world.getBlockState(pos);
                    boolean hasFluid = !state.getFluidState().isEmpty();
                    if (y >= LIQUID_HEIGHT && hasFluid) return false;
                    if (!inside && y < LIQUID_HEIGHT && !state.blocksMotion() && state != liquid) return false;
                    if (inside && (state.hasBlockEntity() || state.is(BlockTags.FEATURES_CANNOT_REPLACE)
                            || (hasFluid && state != liquid))) return false;
                }
            }
        }

        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < WIDTH; z++) {
                for (int y = 0; y < HEIGHT; y++) {
                    if (!mask[index(x, z, y)]) continue;
                    pos.setWithOffset(origin, x, y, z);
                    world.setBlockState(pos, y < LIQUID_HEIGHT ? liquid : Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }

        if (lava) LakeShape.lineLavaBasin(world, random, origin, mask);
        return true;
    }
}
