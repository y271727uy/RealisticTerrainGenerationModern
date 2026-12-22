package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Bucher acacia shape, also used with dark oak in RTGC's roofed forest. */
public final class TreeRTGAcaciaBucheri extends TreeRTG {
    private final int obstruction;

    public TreeRTGAcaciaBucheri(int obstruction) {
        setLogBlock(Blocks.ACACIA_LOG.defaultBlockState());
        setLeavesBlock(Blocks.ACACIA_LEAVES.defaultBlockState());
        trunkSize = 10;
        lowestVariableTrunkProportion = 0.45f;
        trunkProportionVariability = 0.2f;
        this.obstruction = obstruction;
    }

    @Override public int furthestLikelyExtension() { return crownSize + 1; }

    @Override
    public float estimatedSize() {
        int extent = furthestLikelyExtension();
        return (float) (extent * extent) / 32f;
    }

    @Override
    public boolean generate(FeatureWorld world, Random random, BlockPos pos) {
        if (!isGroundValid(world, pos)) return false;

        SkylightTracker tracker = new SkylightTracker(furthestLikelyExtension(), pos, world, obstruction);
        int height = trunkSize + crownSize;
        for (int i = 0; i < height; i++) {
            placeTrunkBlock(world, pos.above(i), generateFlag, tracker);
        }
        growFoliage(world, pos.above(height), tracker);
        int heading = random.nextInt(360);
        int branches = 2 + random.nextInt(2);
        for (int i = 0; i < branches; i++) {
            int y = trunkSize + random.nextInt(3);
            double radians = heading * Math.PI / 180f;
            float dx = (float) Math.cos(radians) * 2f;
            float dz = (float) Math.sin(radians) * 2f;
            float scale = 1f;
            while (y < height - 1) {
                placeLogBlock(world, pos.offset((int) (dx * scale), y, (int) (dz * scale)),
                        logBlock, generateFlag, tracker);
                y++;
                scale += 0.5f;
            }
            heading += 50 + random.nextInt(172);
            growFoliage(world, pos.offset((int) (dx * scale), y, (int) (dz * scale)), tracker);
        }
        return true;
    }

    private void growFoliage(FeatureWorld world, BlockPos pos, SkylightTracker tracker) {
        if (!noLeaves) {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                placeLeavesBlock(world, pos.offset(x, 1, z), leavesBlock, generateFlag, tracker);
            }
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) + Math.abs(z) < 4) {
                    placeLeavesBlock(world, pos.offset(x, 0, z), leavesBlock, generateFlag, tracker);
                }
            }
        }
        placeLogBlock(world, pos, logBlock, generateFlag, tracker);
    }
}
