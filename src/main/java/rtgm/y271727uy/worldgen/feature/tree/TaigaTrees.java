package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Enabled variable-tree entry from DecoCollectionTaiga. */
public final class TaigaTrees {
    private TaigaTrees() {}
    private static TreeMaterials materials(float raw, Random random) {
        float value = -raw - random.nextFloat() * 1f - 1.0f;
        return value <= -1 ? TreeMaterials.SPRUCE : TreeMaterials.OAK;
    }

    public static void decorate(FeatureWorld world, TerrainNoise bank, Random random, ChunkPos chunk,
                                boolean village, boolean cold) {
        int ox = chunk.getMinBlockX() + 8, oz = chunk.getMinBlockZ() + 8;
        float frequency = bank.simplexInstance(9).noise2f(ox / 837f, oz / 837f) * 2.5f + 4.5f;
        // This is a float area budget: preserve the sub-unit remainder after the density multiplier.
        float budget = TreeDensity.area((int) frequency, world);
        if (budget <= 0) return;
        float heightNoise = bank.simplexInstance(8).noise2f(ox / 1237f, oz / 1237f);
        TreeDensityLimiter remaining = new TreeDensityLimiter(budget);
        for (int tries = 0; remaining.notDone() && tries < 100; tries++) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            int y = world.surfaceY(x, z);
            if (y < 63 || y > 120) { remaining.allowed(1f, random); continue; }
            BlockPos pos = new BlockPos(x, y, z);
            if (village && (world.getBlockState(pos).is(Blocks.FARMLAND)
                    || world.getBlockState(pos.below()).is(Blocks.FARMLAND))) return;
            var material = materials(bank.simplexInstance(7).noise2f(x / 631f, z / 631f), random);
            VariableTree.taiga(material, cold).generate(world, random, heightNoise, pos, remaining);
        }
    }
}
