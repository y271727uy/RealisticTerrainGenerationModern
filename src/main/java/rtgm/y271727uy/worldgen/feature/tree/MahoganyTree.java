package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Flat, spreading crown of RTGC's TreeBOPTropicalRainforest. */
final class MahoganyTree extends TropicalCanopyTree {
    @Override public float estimatedSize() { return crownSize * crownSize / 10f; }
    @Override public int furthestLikelyExtension() { return (int) (2f + crownSize * 1.5f); }

    @Override void growCrown(FeatureWorld world, Random random, BlockPos start, SkylightTracker light) {
        whorl(world, random, start, random.nextDouble() * 2 * Math.PI, crownSize, 3, crownSize * 1.5f, light);
    }

    private void whorl(FeatureWorld world, Random random, BlockPos start, double heading, float length,
                       int arms, float sideLength, SkylightTracker light) {
        double pitch = 1.2 + jigger(random, 0.15);
        var leader = new RTG3DBranch(heading + jigger(random, 0.2), pitch, length, start);
        while (leader.remaining() > 0 && leader.location().getY() - start.getY() < 2)
            branch(world, leader.movedOrthogonally(), light);

        if (leader.remaining() > 2) {
            double back = leader.horizontal - Math.PI + jigger(random, 0.5);
            int forks = 2 + (1 + random.nextInt(2)) / 2;
            whorl(world, random, leader.location(), back, leader.remaining(), forks,
                    leader.remaining() * 1.5f + 1, light);
        } else {
            while (leader.remaining() > 1.5) branch(world, leader.movedOrthogonally(), light);
            leafTop(world, leader.location(), light);
        }
        for (int i = 0; i < arms; i++) {
            heading += Math.PI * 2 / arms;
            double tilt = 0.1 + jigger(random, 0.25);
            sideBranch(world, random, new RTG3DBranch(heading + jigger(random, 0.2), tilt, sideLength, start), light);
        }
    }

    private void sideBranch(FeatureWorld world, Random random, RTG3DBranch stem, SkylightTracker light) {
        float split = (float) (stem.remaining() - 3.5 + jigger(random, 0.5));
        var foliage = new RTG3DBranch(stem);
        while (stem.remaining() > split && stem.remaining() > 2) branch(world, stem.moved(), light);
        while (foliage.remaining() > stem.remaining()) leaf(world, foliage.movedOrthogonally(), light);
        if (stem.remaining() > 3 + jigger(random, 0.5)) {
            var left = fork(random, stem, -Math.PI / 3);
            sideBranch(world, random, left, light);
            // The second shoot starts at the advanced left fork in the reference.
            sideBranch(world, random, fork(random, left, Math.PI / 3), light);
            return;
        }
        while (stem.remaining() > 2) branch(world, stem.movedOrthogonally(), light);
        while (foliage.remaining() > stem.remaining()) leaf(world, foliage.movedOrthogonally(), light);
        for (int i = 0; i < 2; i++) {
            // The source samples direction, tilt and length, then paints both caps at the same tip.
            random.nextDouble();
            random.nextDouble();
            random.nextDouble();
            leafTop(world, stem.location(), light);
        }
    }

    private RTG3DBranch fork(Random random, RTG3DBranch parent, double turn) {
        return new RTG3DBranch(parent.horizontal + turn + jigger(random, 0.15),
                parent.vertical + jigger(random, 0.1), parent.remaining() + (float) jigger(random, 2), parent.location());
    }

    private void leafTop(FeatureWorld world, BlockPos tip, SkylightTracker light) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (Math.abs(x) + Math.abs(z) < 5) leaf(world, tip.offset(x, 0, z), light);
            }
        }
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) leaf(world, tip.offset(x, 1, z), light);
    }
}
