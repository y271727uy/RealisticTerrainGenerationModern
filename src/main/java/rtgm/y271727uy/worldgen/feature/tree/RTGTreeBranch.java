package rtgm.y271727uy.worldgen.feature.tree;

import net.minecraft.core.BlockPos;

/** Fractional branch stepping from RTGTreeBranch, BranchVector and FractionalBlockPos. */
final class RTGTreeBranch {
    final float initialLength, initialVertical;
    final double initialHorizontal;
    final int stage;
    private final double dx, dy, dz, horizontalLength;
    private double x, y, z;
    private float remainingLength;

    RTGTreeBranch(double horizontal, float vertical, float length, int stage, BlockPos start) {
        this.initialLength = length;
        this.remainingLength = length;
        this.initialHorizontal = horizontal;
        this.initialVertical = vertical;
        this.stage = stage;
        double trialX = Math.cos(horizontal), trialZ = Math.sin(horizontal);
        double longest = Math.max(Math.max(Math.abs(trialX), Math.abs((double) vertical)), Math.abs(trialZ));
        dx = trialX / longest;
        dy = vertical / longest;
        dz = trialZ / longest;
        horizontalLength = Math.sqrt(dx * dx + dz * dz);
        x = start.getX() + 0.5;
        y = start.getY() + 0.5;
        z = start.getZ() + 0.5;
    }

    RTGTreeBranch(RTGTreeBranch original) {
        initialLength = remainingLength = original.initialLength;
        initialVertical = original.initialVertical;
        initialHorizontal = original.initialHorizontal;
        stage = original.stage;
        dx = original.dx;
        dy = original.dy;
        dz = original.dz;
        horizontalLength = original.horizontalLength;
        x = original.x;
        y = original.y;
        z = original.z;
    }

    BlockPos moved() {
        x += dx;
        y += dy;
        z += dz;
        remainingLength -= horizontalLength;
        return location();
    }

    BlockPos movedOrthogonally() {
        double multiplier = Math.min(Math.min(nextBoundary(y, dy), nextBoundary(z, dz)), nextBoundary(x, dx));
        if (multiplier < 0) throw new IllegalStateException("Negative branch step");
        x += dx * multiplier;
        y += dy * multiplier;
        z += dz * multiplier;
        // The old rounding offset applies only to the budget, not to the movement.
        remainingLength -= Math.abs(multiplier + .0001) * horizontalLength;
        return location();
    }

    static double nextBoundary(double value, double step) {
        if (Math.abs(step) < .00001) return 100000;
        if (step < 0) {
            double gap = Math.floor(value) - value - .000001;
            return (gap > -.00001 ? -1.0 : gap) / step;
        }
        double gap = Math.ceil(value) - value + .000001;
        return (gap < .00001 ? 1.0 : gap) / step;
    }

    BlockPos location() { return new BlockPos((int) Math.floor(x), (int) y, (int) Math.floor(z)); }
    boolean notDone() { return remainingLength > 0; }
    float remaining() { return remainingLength; }
}
