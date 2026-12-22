package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Asiatic mangrove shape from RTGC. */
public final class TreeRTGRhizophoraMucronata extends RootedCanopyTree {
    private final int obstruction;
    private final int minBranches;
    private final float slopeVariation;

    public TreeRTGRhizophoraMucronata(float branchLength, int obstruction) {
        this(branchLength, obstruction, 3, 0.1f);
    }

    TreeRTGRhizophoraMucronata(float branchLength, int obstruction, int minBranches, float slopeVariation) {
        super(branchLength, 1.2f, 2f);
        this.obstruction = obstruction;
        this.minBranches = minBranches;
        this.slopeVariation = slopeVariation;
    }

    @Override
    public boolean generate(FeatureWorld world, Random random, BlockPos pos) {
        if (!isGroundValid(world, pos)) return false;

        SkylightTracker tracker = new SkylightTracker(furthestLikelyExtension(), pos, world, obstruction);
        int branches = minBranches + random.nextInt(2);
        for (int i = 0; i < crownSize; i++) {
            placeTrunkBlock(world, pos.above(i), generateFlag, tracker);
        }
        buildRootsAndCrown(world, random, pos, branches, slopeVariation, tracker);
        return true;
    }
}
