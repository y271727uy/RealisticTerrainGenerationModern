package rtgm.y271727uy.worldgen.feature.tree;

import static rtgm.y271727uy.worldgen.feature.tree.RTG3DBranch.unit;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** The outward-forking jacaranda crown used for small meadow oaks. */
final class JacarandaTree extends TropicalCanopyTree {
    private static final Direction[] LEAF_ORDER = {
            Direction.UP, Direction.EAST, Direction.NORTH, Direction.WEST, Direction.SOUTH, Direction.DOWN
    };

    @Override public float estimatedSize() { return crownSize * crownSize / 10f; }
    @Override public int furthestLikelyExtension() { return (int) (2f + crownSize * 1.2f); }

    @Override void growCrown(FeatureWorld world, Random random, BlockPos start, SkylightTracker light) {
        grow(world, random, new Vec3(0, 1, 0), start, start, crownSize - 1, 1, light);
    }

    private void grow(FeatureWorld world, Random random, Vec3 heading, BlockPos start, BlockPos base, float length,
                      int level, SkylightTracker light) {
        if (level > 10) return;
        if (length <= 3) {
            if (!branch(world, start, light)) return;
            leafCluster(world, start, light);
            var basis = Basis.create(heading, random);
            for (double angle = 0; angle < 7; angle += Math.PI * 2 / 4) {
                var tip = new RTG3DBranch(tilt(heading, basis.atAngle(angle), 0.5), length + (float) jigger(random, 0.2), start);
                for (int i = 1; i < 6 && tip.remaining() > 0; i++)
                    if (!leaf(world, tip.movedOrthogonally(), light)) break;
            }
            return;
        }
        var fromBase = new Vec3(start.getX() - base.getX(), start.getY() - base.getY(), start.getZ() - base.getZ());
        if (fromBase.lengthSqr() > 0.01) fromBase = unit(fromBase);
        var basis = Basis.create(heading, random);
        for (double angle = 0; angle < 7; angle += Math.PI * 2 / 3) {
            var direction = tilt(heading, basis.atAngle(angle), angle == 0 ? 0.95 : 0.5);
            if (fromBase.dot(unit(direction)) < -0.2) continue;
            var stem = new RTG3DBranch(direction, length + (float) jigger(random, 0.2), start);
            float target = stem.remaining() - 2.3f + (float) jigger(random, 0.7);
            if (level == 1) target += 1;
            boolean blocked = false;
            while (stem.remaining() > target && !blocked) {
                blocked = !branch(world, stem.location(), light);
                if (level == 1) stem.movedOrthogonally();
                else {
                    stem.moved();
                    if (!blocked) leafCluster(world, stem.location(), light);
                }
            }
            if (!blocked) grow(world, random, stem.direction(), stem.location(), base, stem.remaining(), level + 1, light);
        }
    }

    private void leafCluster(FeatureWorld world, BlockPos pos, SkylightTracker light) {
        for (var direction : LEAF_ORDER) leaf(world, pos.relative(direction), light);
    }

    private static Vec3 tilt(Vec3 forward, Vec3 sideways, double fraction) {
        double along = Math.sqrt(fraction);
        return forward.scale(along).add(sideways.scale(Math.sqrt(1 - along * along)));
    }

    private record Basis(Vec3 first, Vec3 second) {
        static Basis create(Vec3 direction, Random random) {
            var normal = unit(direction);
            Vec3 first;
            do { first = randomUnit(random); } while (Math.abs(first.dot(normal)) < 0.001);
            first = perpendicular(normal, first);
            Vec3 second;
            do { second = perpendicular(normal, randomUnit(random)); } while (Math.abs(second.dot(first)) < 0.001);
            first = unit(first);
            return new Basis(first, perpendicular(first, second));
        }

        private static Vec3 randomUnit(Random random) {
            return unit(new Vec3(0.5 - random.nextDouble(), 0.5 - random.nextDouble(), 0.5 - random.nextDouble()));
        }

        private static Vec3 perpendicular(Vec3 normal, Vec3 vector) {
            var axis = unit(normal);
            return unit(vector.subtract(axis.scale(axis.dot(vector))));
        }

        Vec3 atAngle(double angle) {
            return first.scale(Math.cos(angle)).add(second.scale(Math.sin(angle)));
        }
    }
}
