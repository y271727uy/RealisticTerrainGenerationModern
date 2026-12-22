package rtgm.y271727uy.worldgen.feature.tree;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** RTGC gray birch. Each layer grows from foliage in the layer below and its two inward neighbours. */
public final class TreeRTGBetulaPopulifolia extends TreeRTG {
    private static final List<Direction> CARDINALS = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);

    @Override public float estimatedSize() {
        float length = crownSize / 3f;
        return length * length / 16f;
    }

    @Override public int furthestLikelyExtension() { return (crownSize + 2) / 3; }

    @Override public boolean generate(FeatureWorld world, Random random, BlockPos base) {
        if (!isGroundValid(world, base) || base.getY() < world.minY()
                || base.getY() + trunkSize + crownSize > world.maxY()) return false;
        var tracker = new SkylightTracker(furthestLikelyExtension(), base, world);
        for (int i = 0; i < trunkSize; i++) placeTrunkBlock(world, base.above(i), generateFlag, tracker);
        var layer = new Crown(world, random, base, tracker);
        for (int i = 0; i < crownSize; i++) layer.grow(i);
        random.nextFloat(); // The reference draws for an unused top leaf.
        tracker.checkLighting(world);
        return true;
    }

    private final class Crown {
        private final FeatureWorld world;
        private final Random random;
        private final BlockPos base;
        private final SkylightTracker tracker;
        private boolean[] current = new boolean[121];
        private boolean[] below;
        private float growth;

        Crown(FeatureWorld world, Random random, BlockPos base, SkylightTracker tracker) {
            this.world = world;
            this.random = random;
            this.base = base;
            this.tracker = tracker;
        }

        private int index(BlockPos pos) {
            return (pos.getX() - base.getX() + 5) * 11 + pos.getZ() - base.getZ() + 5;
        }

        void grow(int height) {
            below = current;
            current = new boolean[121];
            var center = base.above(trunkSize + height);
            current[index(center)] = crownSize - height > 2
                    ? placeTrunkBlock(world, center, generateFlag, tracker)
                    : placeLeavesBlock(world, center, leavesBlock, generateFlag, tracker);
            float fraction = (float) height / crownSize;
            growth = 0.35f - fraction * 0.15f;
            fraction *= 0.9;
            fraction = TerrainBase.bayesianAdjustment(fraction, 1.5f + random.nextFloat());
            float extension = fraction * (1f - fraction) * 5f * 2f + 1f;
            int length = (int) Math.floor(extension);
            boolean left = random.nextFloat() < 0.5f;
            for (var direction : CARDINALS) branch(center, direction, length, extension);
            corners(center, left, 1);
            for (int ring = 2; ring <= length + 1; ring++) {
                float leftStop = extension + random.nextFloat();
                float rightStop = extension + random.nextFloat();
                for (int offset = 1; offset < ring; offset++) {
                    int distance = ring * ring + offset * offset;
                    for (var direction : CARDINALS) {
                        var axis = center.relative(direction, ring);
                        if (rightStop * rightStop > distance) sideLeaf(axis, direction, direction.getClockWise(), offset);
                        if (leftStop * leftStop > distance) sideLeaf(axis, direction, direction.getCounterClockWise(), offset);
                    }
                }
                float cornerStop = left ? rightStop : leftStop;
                if (cornerStop * cornerStop > 2 * ring * ring) corners(center, left, ring);
            }
        }

        private void branch(BlockPos center, Direction direction, int length, float extension) {
            boolean previous = true;
            var pos = center;
            for (int i = 0; i < length; i++) {
                pos = pos.relative(direction);
                previous = axisLeaf(pos, previous ? 0.8f : 0f, 0.2f);
            }
            if (random.nextFloat() + length > extension) axisLeaf(pos.relative(direction), previous ? 0.5f : 0f, 0.5f);
        }

        private boolean axisLeaf(BlockPos pos, float chance, float support) {
            if (below[index(pos)]) chance += support;
            if (chance <= 0 || random.nextFloat() >= chance * 0.9f) return false;
            return current[index(pos)] = placeLeavesBlock(world, pos, leavesBlock, generateFlag, tracker);
        }

        private void corners(BlockPos center, boolean left, int ring) {
            for (var direction : CARDINALS) {
                var side = left ? direction.getCounterClockWise() : direction.getClockWise();
                sideLeaf(center.relative(direction, ring), direction, side, ring);
            }
        }

        private void sideLeaf(BlockPos axis, Direction direction, Direction side, int offset) {
            var pos = axis.relative(side, offset);
            float chance = below[index(pos)] ? growth : 0f;
            if (current[index(pos.relative(direction.getOpposite()))]) chance += growth;
            if (current[index(pos.relative(side.getOpposite()))]) chance += growth;
            if (chance > 0 && random.nextFloat() < Math.min(1f, chance) * 0.9f)
                current[index(pos)] = placeLeavesBlock(world, pos, getLeaves(random), generateFlag, tracker);
        }
    }
}
