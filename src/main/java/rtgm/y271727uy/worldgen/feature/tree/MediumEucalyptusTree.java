package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Forking RTGC eucalyptus crown with small leaf sprays on the branch tips. */
class MediumEucalyptusTree extends TropicalCanopyTree {
    MediumEucalyptusTree() {
        lowestVariableTrunkProportion = 0.35f;
        trunkProportionVariability = 0.15f;
    }

    @Override public float estimatedSize() {
        float length = crownSize / 3f + 1f;
        return length * length / 10f;
    }

    @Override public int furthestLikelyExtension() { return (int) (2f + (crownSize / 3f + 1f)); }

    @Override void growCrown(FeatureWorld world, Random random, BlockPos start, SkylightTracker light) {
        int arms = 2 + random.nextInt(3) / 2;
        double heading = random.nextDouble() * 2 * Math.PI;
        for (int i = 0; i < arms; i++) {
            double tilt = 1.1 + jigger(random, 0.15);
            growBranch(world, random, new RTG3DBranch(heading + jigger(random, 0.2), tilt, crownSize, start), light);
            heading += Math.PI * 2 / arms;
        }
    }

    final void growBranch(FeatureWorld world, Random random, RTG3DBranch stem, SkylightTracker light) {
        if (3 + random.nextDouble() * 2 < stem.remaining()) {
            double split = stem.remaining() - stem.remaining() * 0.35 + jigger(random, 0.5);
            var cover = new RTG3DBranch(stem);
            while (stem.remaining() > split) {
                if (!branch(world, stem.moved(), light)) return;
                while (cover.remaining() > 0 && cover.remaining() > stem.remaining())
                    leaf(world, cover.movedOrthogonally(), light);
            }
            var left = fork(random, stem, -1.4);
            var right = fork(random, stem, 1.4);
            boolean leftFirst = random.nextFloat() > 0.5f;
            growBranch(world, random, leftFirst ? left : right, light);
            growBranch(world, random, leftFirst ? right : left, light);
            return;
        }
        while (stem.remaining() > 3) {
            if (!branch(world, stem.moved(), light)) return;
        }
        int sprays = 3 - random.nextInt(4) / 3;
        double heading = random.nextDouble() * 2 * Math.PI;
        for (int i = 0; i < sprays; i++) {
            var tip = new RTGTreeBranch(heading + jigger(random, 0.2), (float) (0.5 + jigger(random, 0.5)),
                    2, 0, stem.location());
            leafSpray(world, tip, light);
            heading += Math.PI * 2 / sprays;
        }
    }

    private RTG3DBranch fork(Random random, RTG3DBranch stem, double turn) {
        double heading = stem.horizontal + turn + jigger(random, 0.2);
        double tilt = stem.vertical + jigger(random, 0.05);
        double length = stem.remaining() + jigger(random, 0.4);
        if (random.nextDouble() < 0.1) length -= 3 + jigger(random, 1);
        return new RTG3DBranch(heading, tilt, (float) length, stem.location());
    }

    private void leafSpray(FeatureWorld world, RTGTreeBranch tip, SkylightTracker light) {
        for (int i = 0; i < 3 && tip.notDone(); i++)
            if (!leaf(world, tip.movedOrthogonally(), light)) return;
        var pos = tip.location();
        leaf(world, pos.above(), light);
        leaf(world, pos.east(), light);
        leaf(world, pos.north(), light);
        leaf(world, pos.west(), light);
        leaf(world, pos.south(), light);
    }
}
