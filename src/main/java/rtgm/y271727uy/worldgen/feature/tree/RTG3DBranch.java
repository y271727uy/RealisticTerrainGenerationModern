package rtgm.y271727uy.worldgen.feature.tree;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** A branch specified by two angles. RTGC charges full steps and boundary steps differently. */
final class RTG3DBranch {
    final double horizontal, vertical;
    private final double dx, dy, dz, stepLength;
    private double x, y, z;
    private float remaining;

    RTG3DBranch(double horizontal, double vertical, float length, BlockPos start) {
        this(horizontal, vertical, Math.cos(vertical) * Math.cos(horizontal), Math.sin(vertical),
                Math.cos(vertical) * Math.sin(horizontal), length, start);
    }

    RTG3DBranch(Vec3 vector, float length, BlockPos start) {
        this(length, start, unit(vector));
    }

    private RTG3DBranch(float length, BlockPos start, Vec3 unit) {
        this(0, 0, unit.x, unit.y, unit.z, length, start);
    }

    private RTG3DBranch(double horizontal, double vertical, double vx, double vy, double vz,
                        float length, BlockPos start) {
        this.horizontal = horizontal;
        this.vertical = vertical;
        remaining = length;
        double largest = Math.max(Math.max(Math.abs(vx), Math.abs(vy)), Math.abs(vz));
        dx = vx / largest;
        dy = vy / largest;
        dz = vz / largest;
        stepLength = Math.sqrt(dx * dx + dy * dy + dz * dz);
        x = start.getX() + 0.5;
        y = start.getY() + 0.5;
        z = start.getZ() + 0.5;
    }

    RTG3DBranch(RTG3DBranch source) {
        horizontal = source.horizontal;
        vertical = source.vertical;
        remaining = source.remaining;
        dx = source.dx;
        dy = source.dy;
        dz = source.dz;
        stepLength = source.stepLength;
        x = source.x;
        y = source.y;
        z = source.z;
    }

    /** Vec3d.normalize of 1.12, whose square root was rounded to a float; crowns that fork repeatedly depend on it. */
    static Vec3 unit(Vec3 vector) {
        double length = (float) Math.sqrt(vector.lengthSqr());
        return length < 1.0E-4 ? Vec3.ZERO : new Vec3(vector.x / length, vector.y / length, vector.z / length);
    }

    float remaining() { return remaining; }
    Vec3 direction() { return new Vec3(dx, dy, dz); }
    BlockPos location() { return new BlockPos((int) Math.floor(x), (int) y, (int) Math.floor(z)); }

    BlockPos moved() {
        x += dx;
        y += dy;
        z += dz;
        remaining -= 1;
        return location();
    }

    BlockPos movedOrthogonally() {
        double step = Math.min(RTGTreeBranch.nextBoundary(x, dx),
                Math.min(RTGTreeBranch.nextBoundary(y, dy), RTGTreeBranch.nextBoundary(z, dz)));
        x += dx * step;
        y += dy * step;
        z += dz * step;
        remaining -= stepLength * (step + 0.0001);
        return location();
    }
}
