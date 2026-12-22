package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** The two RTGC flat-top acacias, whose lower foliage layers have different radii. */
public final class TreeRTGAcaciaAbyssinica extends TreeRTG {
    private final int lowerRadius;

    public TreeRTGAcaciaAbyssinica(boolean mega) {
        TreeMaterials.ACACIA.applyTo(this);
        trunkSize = 12;
        lowestVariableTrunkProportion = 0.5f;
        trunkProportionVariability = 0.2f;
        lowerRadius = mega ? 4 : 3;
    }

    @Override public int furthestLikelyExtension() { return crownSize + 2; }

    @Override
    public float estimatedSize() {
        int extent = furthestLikelyExtension();
        return (float) (extent * extent) / 16f;
    }

    @Override
    public boolean generate(FeatureWorld world, Random random, BlockPos pos) {
        if (!isGroundValid(world, pos)) return false;
        SkylightTracker tracker = new SkylightTracker(furthestLikelyExtension(), pos, world);
        int height = trunkSize + crownSize;
        for (int y = 0; y < height; y++) {
            placeTrunkBlock(world, pos.above(y), generateFlag, tracker);
        }
        growFoliage(world, pos.above(height), tracker);

        int heading = random.nextInt(360);
        int halfCrown = crownSize / 2;
        int branches = 1 + halfCrown + random.nextInt(crownSize - halfCrown);
        for (int branch = 0; branch < branches; branch++) {
            int y = trunkSize + random.nextInt(crownSize);
            heading += 100 + random.nextInt(72);
            double radians = heading * Math.PI / 180f;
            float dx = (float) Math.cos(radians) * 2f;
            float dz = (float) Math.sin(radians) * 2f;
            float scale = 1f;
            while (y < height) {
                placeLogBlock(world, pos.offset((int) (dx * scale), y, (int) (dz * scale)),
                        logBlock, generateFlag, tracker);
                y++;
                scale += 0.5f;
            }
            growFoliage(world, pos.offset((int) (dx * scale), y, (int) (dz * scale)), tracker);
        }
        return true;
    }

    private void growFoliage(FeatureWorld world, BlockPos pos, SkylightTracker tracker) {
        if (!noLeaves) {
            foliageLayer(world, pos.above(), 2, tracker);
            foliageLayer(world, pos, lowerRadius, tracker);
        }
        placeLogBlock(world, pos, logBlock, generateFlag, tracker);
    }

    private void foliageLayer(FeatureWorld world, BlockPos center, int radius, SkylightTracker tracker) {
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            if (Math.abs(x) + Math.abs(z) < radius + 2) {
                placeLeavesBlock(world, center.offset(x, 0, z), leavesBlock, generateFlag, tracker);
            }
        }
    }
}
