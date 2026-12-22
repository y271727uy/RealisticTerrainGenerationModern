package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** RTGC pochote with a diagonal pair of trunk columns and five long branches. */
public final class TreeRTGCeibaRosea extends RootedCanopyTree {
    private static final float BRANCH_LENGTH = 16f;

    public TreeRTGCeibaRosea() {
        super(BRANCH_LENGTH, 0.8f, 1.6f);
    }

    @Override
    public boolean generate(FeatureWorld world, Random random, BlockPos pos) {
        pos = dropThroughCanopy(world, pos);
        if (pos.getY() < 60 || !isGroundValid(world, pos)) return false;
        var tracker = new SkylightTracker(furthestLikelyExtension(), pos, world);
        var bark = getTrunkLog(world);
        float rotation = random.nextFloat() * 360;
        for (int root = 0; trunkSize > 0 && root < 5; root++) {
            float heading = 120 * root - 25 + random.nextInt(50) + rotation;
            float slope = 1.6f + random.nextFloat() * 0.1f;
            growBranch(world, pos.above(trunkSize), heading, slope, trunkSize * 1.6f, 0.5f, bark, tracker);
        }
        for (int y = trunkSize - 2; y < crownSize + 2; y++) {
            placeTrunkBlock(world, pos.above(y), generateFlag, tracker);
            placeTrunkBlock(world, pos.offset(1, y, 1), generateFlag, tracker);
        }
        for (int branch = 0; branch < 5; branch++) {
            int heading = 80 * branch - 40 + random.nextInt(80);
            float slope = 0.32f + random.nextFloat() * 0.1f;
            growBranch(world, pos.above(crownSize), heading, slope, BRANCH_LENGTH, 0.5f, branchBlock, tracker);
            double radians = heading * Math.PI / 180D;
            int x = (int) (Math.cos(radians) * slope * BRANCH_LENGTH);
            int y = (int) ((1f - slope) * BRANCH_LENGTH);
            int z = (int) (Math.sin(radians) * slope * BRANCH_LENGTH);
            for (int cluster = 0; cluster < 2; cluster++) {
                BlockPos tip = pos.offset(x - 2 + random.nextInt(5), crownSize + y + random.nextInt(2),
                        z - 2 + random.nextInt(5));
                growFoliage(world, random, tip, 4, 0.8f, -2, 1.3f, tracker);
            }
            BlockPos inner = pos.offset((int) (x * 0.8f), crownSize + (int) (y * 0.8f), (int) (z * 0.8f));
            growFoliage(world, random, inner, 3, 0.8f, -1, 1.3f, tracker);
        }
        return true;
    }
}
