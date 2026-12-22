package rtgm.y271727uy.worldgen.biome;

import java.util.Random;
import net.minecraft.world.level.ChunkPos;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** One biome's decoration pass over one chunk. {@code river} is 1 in a river centre and falls to -1 inland. */
public record DecorationContext(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk,
                                boolean village, float river) {}
