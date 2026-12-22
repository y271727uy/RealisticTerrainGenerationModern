package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.world.level.ChunkPos;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.DecorationSettings;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;
import rtgm.y271727uy.worldgen.terrain.RtgTerrainLayout;

/** Source population seed and uniform 9x9 biome dispatch weights. */
public final class DecorationLayout {
    public static final float RIVER_DECORATION_THRESHOLD = 0.8f;
    private DecorationLayout() {}

    public static float riverStrength(TerrainNoise noise, ChunkPos chunk) {
        return -noise.rivers().strength(chunk.getMinBlockX() + 16, chunk.getMinBlockZ() + 16);
    }

    static RealisticBiome populationBiome(TerrainNoise noise, ChunkPos chunk) {
        return noise.layout().profileAt(chunk.getMinBlockX() + 16, chunk.getMinBlockZ() + 16);
    }

    public static boolean usesRtgDecorations(DecorationSettings settings, TerrainNoise noise, ChunkPos chunk) {
        return !settings.disableRtgDecorations() && (settings.disabledDecorationBiomes().isEmpty()
                || !settings.disabledDecorationBiomes().contains(populationBiome(noise, chunk).biome()));
    }

    public static long chunkSeed(long seed, int chunkX, int chunkZ) {
        Random random = new Random(seed);
        long x = random.nextLong() / 2L * 2L + 1L;
        long z = random.nextLong() / 2L * 2L + 1L;
        return (chunkX * x + chunkZ * z) ^ seed;
    }

    public static float[] weights(RtgTerrainLayout layout, ChunkPos chunk) {
        float[] weights = new float[RealisticBiomes.all().size()];
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            RealisticBiome profile = layout.profileAt(chunk.getMinBlockX() + 24 + x * 16,
                    chunk.getMinBlockZ() + 24 + z * 16);
            weights[profile.index()] += 0.01234569f;
        }
        return weights;
    }
}
