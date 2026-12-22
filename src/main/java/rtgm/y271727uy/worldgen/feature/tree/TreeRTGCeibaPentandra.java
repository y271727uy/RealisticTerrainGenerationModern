package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** White silk-cotton shape from RTGC. */
public final class TreeRTGCeibaPentandra extends RootedCanopyTree {
    public TreeRTGCeibaPentandra() {
        super(5f, 1.3f, 1.7f);
    }

    @Override
    public boolean generate(FeatureWorld world, Random random, BlockPos pos) {
        pos = dropThroughCanopy(world, pos);
        if (!isGroundValid(world, pos)) return false;

        SkylightTracker tracker = new SkylightTracker(furthestLikelyExtension(), pos, world);
        for (int i = trunkSize; i < crownSize; i++) {
            if (!placeTrunkBlock(world, pos.above(i), generateFlag, tracker)) return false;
        }
        buildRootsAndCrown(world, random, pos, 3, 0.1f, tracker);
        return true;
    }
}
