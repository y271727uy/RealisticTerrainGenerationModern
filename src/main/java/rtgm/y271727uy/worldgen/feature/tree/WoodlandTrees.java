package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** The material chooser and shared tree budget of DecoVariableMaterialTree. */
public final class WoodlandTrees {
    private WoodlandTrees() {}

    public static void decorate(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk,
                                boolean village, boolean birch, boolean oldGrowth) {
        decorate(world, noise, random, chunk, village, birch, oldGrowth, false);
    }

    public static void flowerForest(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk,
                                    boolean village) {
        decorate(world, noise, random, chunk, village, false, false, true);
    }

    private static void decorate(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk,
                                 boolean village, boolean birch, boolean oldGrowth, boolean flowers) {
        int originX = chunk.getMinBlockX() + 8;
        int originZ = chunk.getMinBlockZ() + 8;
        var frequencyNoise = noise.simplexInstance(9);
        float frequency;
        if (flowers) {
            float distribution = frequencyNoise.noise2f(originX / 100f, originZ / 100f) * 1.5f + 2.5f;
            frequency = distribution * .5f;
        } else {
            frequency = frequencyNoise.noise2f(originX / 837f, originZ / 837f) * 2.5f + 4.5f;
        }
        float area = TreeDensity.area((int) frequency, world);
        if (area <= 0) return;
        float heightNoise = noise.simplexInstance(8).noise2f(originX / 1237f, originZ / 1237f);
        TreeDensityLimiter budget = new TreeDensityLimiter(area);
        int maxY = birch ? 230 : 120;

        for (int attempt = 0; budget.notDone() && attempt < 100; attempt++) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            int y = flowers ? world.firstAirY(x, z) : world.surfaceY(x, z);
            if (y < 63 || y > maxY) {
                budget.allowed(1f, random);
                continue;
            }
            BlockPos pos = new BlockPos(x, y, z);
            if (village && !clearVillageSite(world, pos)) return;
            float raw = noise.simplexInstance(7).noise2f(x / 631f, z / 631f);
            TreeMaterials materials = selectMaterials(raw, random, birch);
            VariableTree.woodland(materials, oldGrowth).generate(world, random, heightNoise, pos, budget);
        }
    }

    public static TreeMaterials selectMaterials(float raw, Random random, boolean birch) {
        TreeMaterials first = choose(raw, random, birch);
        // Wide oak crowns are less common because an oak result is sampled again.
        return first == TreeMaterials.OAK ? choose(raw, random, birch) : first;
    }

    private static TreeMaterials choose(float raw, Random random, boolean birch) {
        float value = birch ? -raw + random.nextFloat() * 1f + 1f : raw + random.nextFloat() * 1.4f - .7f;
        return TreeMaterials.forNoise(value);
    }

    static boolean clearVillageSite(FeatureWorld world, BlockPos pos) {
        if (world.getBlockState(pos).is(Blocks.FARMLAND) || world.getBlockState(pos.below()).is(Blocks.FARMLAND)) {
            return false;
        }
        return clearArea(world, pos.above());
    }

    static boolean clearArea(FeatureWorld world, BlockPos air) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if ((dx != 0 || dz != 0) && !world.getBlockState(air.offset(dx, 0, dz)).isAir()) return false;
            }
        }
        return true;
    }
}
