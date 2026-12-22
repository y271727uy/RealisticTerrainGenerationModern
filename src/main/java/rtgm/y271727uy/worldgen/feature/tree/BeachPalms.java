package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Beach's default DecoTree parameters, with fractional batch density retained. */
public final class BeachPalms {
    private BeachPalms() {}

    public static void decorate(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village) {
        float distribution = noise.simplexInstance(9).noise2f((chunk.getMinBlockX() + 8) / 100f,
                (chunk.getMinBlockZ() + 8) / 100f) * 5f + 0.8f;
        int loops = TreeDensity.attempts(1, world, random);
        if (loops < 1 || village) return;
        BlockPos[] positions = new BlockPos[loops];
        int count = 0;
        for (int attempt = 0; attempt < loops * 2 && count < loops; attempt++) {
            int x = chunk.getMinBlockX() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + random.nextInt(16);
            int y = world.surfaceY(x, z);
            if (y < 63 || y > 68) continue;
            if (!(distribution > -0.2f && random.nextInt(12) == 0)) continue;
            positions[count++] = new BlockPos(x, y, z);
        }
        for (int i = 0; i < count; i++) {
            TreeRTGCocosNucifera palm = new TreeRTGCocosNucifera();
            palm.setTrunkSize(7 + random.nextInt(3));
            palm.setCrownSize(6 + random.nextInt(3));
            palm.generate(world, random, positions[i]);
        }
    }
}
