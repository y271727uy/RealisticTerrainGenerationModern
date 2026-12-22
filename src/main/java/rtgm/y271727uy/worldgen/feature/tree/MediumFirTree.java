package rtgm.y271727uy.worldgen.feature.tree;

import java.util.ArrayList;
import java.util.Random;
import net.minecraft.core.BlockPos;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Alternating whorls of three or four branches from RTGC's TreeBOPMediumFir. */
final class MediumFirTree extends TreeRTG {
    private float widening = 0.25f;

    MediumFirTree() {}

    MediumFirTree(float widening) { this.widening = widening; }


    @Override public float estimatedSize() {
        int length = crownSize / 4 + 1;
        return length * length / 10f;
    }

    @Override public int furthestLikelyExtension() { return crownSize / 4 + 3; }

    @Override public boolean generate(FeatureWorld world, Random random, BlockPos base) {
        double fourBranchiness = 0.5 + 0.4 * random.nextDouble();
        base = dropToGround(world, base);
        if (!isGroundValid(world, base) || base.getY() + trunkSize + crownSize >= world.maxY()) return false;
        var light = new SkylightTracker(furthestLikelyExtension(), base, world);
        for (int i = 0; i < trunkSize; i++)
            if (!placeTrunkBlock(world, base.above(i), generateFlag, light)) return false;
        var tip = base.above(trunkSize + crownSize);
        leaf(world, tip, light);
        var layer = tip.below();
        for (var pos : new BlockPos[]{layer.east(), layer.west(), layer.south(), layer.north(), layer}) leaf(world, pos, light);
        boolean first = true;
        while (layer.getY() >= base.getY() + trunkSize + 2) {
            if (first) {
                placeLeavesBlock(world, layer, logBlock, generateFlag, light);
                first = false;
            } else {
                placeLogBlock(world, layer, logBlock, generateFlag, light);
            }
            placeLogBlock(world, layer.below(), logBlock, generateFlag, light);
            layer = layer.below(2);
            int arms = random.nextDouble() > fourBranchiness ? 3 : 4;
            float length = (tip.getY() - layer.getY()) * widening;
            double heading = random.nextDouble() * 2 * Math.PI;
            for (int i = 0; i < arms; i++) {
                if (i > 0) heading += Math.PI * 2 / arms + 0.1 + random.nextDouble() * 0.2;
                branch(world, random, layer, heading, length - 0.2f + random.nextFloat() * 0.4f, arms, light);
            }
        }
        var lower = layer.below();
        for (var pos : new BlockPos[]{lower.south(), lower.north(), lower.east(), lower.west(), layer}) leaf(world, pos, light);
        light.checkLighting(world);
        return true;
    }

    private record Step(BlockPos pos, float remaining) {}

    private void branch(FeatureWorld world, Random random, BlockPos start, double heading, float length,
                        int arms, SkylightTracker light) {
        if (random.nextDouble() < 0.2) start = start.below();
        var branch = new RTGTreeBranch(heading, 0.2f, length, 0, start);
        var steps = new ArrayList<Step>();
        while (branch.notDone()) steps.add(new Step(branch.movedOrthogonally(), branch.remaining()));
        int logSteps = Math.max(0, steps.size() - 6);
        for (int i = 0; i < steps.size(); i++) {
            var step = steps.get(i);
            boolean woody = i < logSteps;
            if (woody ? !placeLogBlock(world, step.pos(), branchBlock, generateFlag, light) : !leaf(world, step.pos(), light)) return;
            int distance = woody ? 0 : i - logSteps + 1;
            for (double angle : new double[]{heading - Math.PI / arms, heading + Math.PI / arms}) {
                float tilt = woody ? (float) (0.15 + TropicalCanopyTree.jigger(random, 0.15)) : 0f;
                float leafLength = Math.min(step.remaining() - 1 + random.nextFloat(), 6f);
                var leaves = new RTGTreeBranch(angle, tilt, leafLength, 0, step.pos());
                for (int j = distance; j < 6 && leaves.notDone(); j++)
                    if (!leaf(world, leaves.movedOrthogonally(), light)) break;
            }
        }
    }

    private boolean leaf(FeatureWorld world, BlockPos pos, SkylightTracker light) {
        return placeLeavesBlock(world, pos, leavesBlock, generateFlag, light);
    }
}
