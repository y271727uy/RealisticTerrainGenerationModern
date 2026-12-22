package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;
import rtgm.y271727uy.worldgen.feature.WorldGenShrubRTG;

/** Native swamp additions and the BOP mangrove collection adapted to vanilla blocks. */
public final class SwampTrees {
    private SwampTrees() {}

    public static void swamp(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village) {
        int x = chunk.getMinBlockX() + 8;
        int z = chunk.getMinBlockZ() + 8;
        int willowLoops = (int) (noise.simplexInstance(9).noise2f(x / 80f, z / 80f) * 60f - 15f);
        if (willowLoops > 0) {
            var willow = new TreeRTGSalixMyrtilloides();
            FixedTreeBatch.generate(world, random, chunk, village, willowLoops, 63, 70,
                    rng -> rng.nextInt(12) == 0, (access, rng, pos) -> {
                        // DecoTree draws both zero-width size ranges, though the willow has a fixed shape.
                        rng.nextInt(1);
                        rng.nextInt(1);
                        willow.generate(access, rng, pos);
                    });
        }
        var pine = new TreeRTGPinusPonderosa();
        pine.setNoLeaves(true);
        FixedTreeBatch.generate(world, random, chunk, village, 1, 63, 90,
                rng -> rng.nextInt(18) == 0, (access, rng, pos) -> {
                    pine.setTrunkSize(3 + rng.nextInt(4));
                    pine.setCrownSize(6 + rng.nextInt(7));
                    pine.generate(access, rng, pos);
                });
    }

    public static void mangrove(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village) {
        int originX = chunk.getMinBlockX() + 8;
        int originZ = chunk.getMinBlockZ() + 8;
        float frequency = noise.simplexInstance(9).noise2f(originX / 837f, originZ / 837f) * 3f + 6f;
        float averageHeight = noise.simplexInstance(8).noise2f(originX / 1237f, originZ / 1237f) + (4.4f - 1f);
        var budget = new TreeDensityLimiter(TreeDensity.area((int) frequency, world));
        var pentandra = new TreeRTGCeibaPentandra();
        var rosea = new TreeRTGCeibaRosea();
        useMangroveBlocks(pentandra);
        useMangroveBlocks(rosea);
        while (budget.notDone()) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            int y = world.canopyHeight(x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (village && !WoodlandTrees.clearVillageSite(world, pos)) return;
            TreeRTG tree = random.nextDouble() * 15 <= 10 ? pentandra : rosea;
            random.nextInt(1);
            random.nextInt(1);
            float heightIndex = averageHeight + random.nextFloat() * 0.25f * 2f - 0.25f;
            if (y > 70) heightIndex -= (y - 70) / 20f;
            int height = (int) (heightIndex * heightIndex);
            if (random.nextFloat() < 0.1f && height > 0) height = random.nextInt(height);
            if (height > 0) {
                tree.setTreeSize(height, random);
                if (budget.allowed(tree.estimatedSize(), random)) tree.generate(world, random, pos);
            } else if (budget.allowed(0.7f, random)) {
                new WorldGenShrubRTG(height, Blocks.MANGROVE_LOG.defaultBlockState(),
                        Blocks.MANGROVE_LEAVES.defaultBlockState(), false).generate(world, random, pos);
            }
        }
    }

    private static void useMangroveBlocks(TreeRTG tree) {
        tree.setLogBlock(Blocks.MANGROVE_LOG.defaultBlockState());
        tree.setLeavesBlock(Blocks.MANGROVE_LEAVES.defaultBlockState());
        tree.setBranchBlock(Blocks.MANGROVE_WOOD.defaultBlockState());
    }
}
