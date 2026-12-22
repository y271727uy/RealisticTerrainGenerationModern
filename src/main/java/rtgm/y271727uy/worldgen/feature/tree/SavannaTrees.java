package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Squared noise distribution and variable area budget of DecoVariableAcacia. */
public final class SavannaTrees {
    private static final VariableTree ACACIA = VariableTree.savanna();

    private SavannaTrees() {}

    public static void decorate(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village) {
        int originX = chunk.getMinBlockX() + 8;
        int originZ = chunk.getMinBlockZ() + 8;
        float distribution = noise.simplexInstance(9).noise2f(originX / 100f, originZ / 100f) * 5f + 0.8f;
        float area = TreeDensity.area(distribution * distribution / 14f, world);
        if (area <= 0f) return;

        float heightNoise = noise.simplexInstance(8).noise2f(originX / 1237f, originZ / 1237f);
        var budget = new TreeDensityLimiter(area);
        while (budget.notDone()) {
            int x = chunk.getMinBlockX() + world.scatterOffset() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + world.scatterOffset() + random.nextInt(16);
            int y = world.firstAirY(x, z);
            if (y < 63 || y > 230 || random.nextInt(1) != 0) {
                budget.allowed(1f, random);
                continue;
            }
            if (village) return;
            ACACIA.generate(world, random, heightNoise, new BlockPos(x, y, z), budget);
        }
    }
}
