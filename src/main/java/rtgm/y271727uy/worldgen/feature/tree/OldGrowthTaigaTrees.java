package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Tree entries from DecoCollectionMegaTaiga, which accompany native trees. */
public final class OldGrowthTaigaTrees {
    private enum Batch {
        COLORADO_SPRUCE(TreeRTGPiceaPungens::new, 2, 6, 4, 14),
        SITKA_SPRUCE(TreeRTGPiceaSitchensis::new, 4, 9, 5, 14),
        PONDEROSA(TreeRTGPinusPonderosa::new, 6, 12, 12, 18);

        final Supplier<TreeRTG> factory;
        final int minTrunk, maxTrunk, minCrown, maxCrown;

        Batch(Supplier<TreeRTG> factory, int minTrunk, int maxTrunk, int minCrown, int maxCrown) {
            this.factory = factory;
            this.minTrunk = minTrunk;
            this.maxTrunk = maxTrunk;
            this.minCrown = minCrown;
            this.maxCrown = maxCrown;
        }
    }

    private OldGrowthTaigaTrees() {}

    public static void decorate(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village) {
        float distribution = noise.simplexInstance(9).noise2f((chunk.getMinBlockX() + 8) / 100f,
                (chunk.getMinBlockZ() + 8) / 100f) * 5f + 0.8f;
        decorate(world, random, chunk, village, distribution);
    }

    public static void decorate(FeatureWorld world, Random random, ChunkPos chunk, boolean village, float distribution) {
        int choice = random.nextInt(12);
        int loops = (int) (distribution * 3f);
        if (loops < 1) return;
        // DecoHelperRandomSplit continues decrementing choice after a match, running the suffix.
        if (choice < 8) generate(Batch.COLORADO_SPRUCE, loops, world, random, chunk, village);
        if (choice < 10) generate(Batch.SITKA_SPRUCE, loops, world, random, chunk, village);
        generate(Batch.PONDEROSA, loops, world, random, chunk, village);
    }

    private static void generate(Batch batch, int loops, FeatureWorld world, Random random,
                                 ChunkPos chunk, boolean village) {
        int count = TreeDensity.attempts(loops, world, random);
        if (count == 0 || village) return;
        BlockPos[] positions = new BlockPos[count];
        int valid = 0;
        for (int i = 0; i < count * 2 && valid < count; i++) {
            int x = chunk.getMinBlockX() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + random.nextInt(16);
            int y = world.surfaceY(x, z);
            if (y >= 63 && y <= 100) positions[valid++] = new BlockPos(x, y, z);
        }
        if (valid == 0) return;
        boolean oak = batch == Batch.PONDEROSA;
        TreeRTG tree = batch.factory.get();
        tree.setLogBlock((oak ? Blocks.OAK_LOG : Blocks.SPRUCE_LOG).defaultBlockState());
        tree.setLeavesBlock((oak ? Blocks.OAK_LEAVES : Blocks.SPRUCE_LEAVES).defaultBlockState());
        tree.setBranchBlock((batch == Batch.SITKA_SPRUCE ? Blocks.SPRUCE_WOOD : Blocks.OAK_WOOD).defaultBlockState());
        for (int i = 0; i < valid; i++) {
            tree.setTrunkSize(batch.minTrunk + random.nextInt(batch.maxTrunk - batch.minTrunk + 1));
            tree.setCrownSize(batch.minCrown + random.nextInt(batch.maxCrown - batch.minCrown + 1));
            tree.generate(world, random, positions[i]);
        }
    }
}
