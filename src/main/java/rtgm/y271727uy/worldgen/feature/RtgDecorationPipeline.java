package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.RandomState;
import rtgm.y271727uy.worldgen.TerrainAccess;
import rtgm.y271727uy.worldgen.DecorationSettings;
import rtgm.y271727uy.worldgen.RtgBiomeSource;
import rtgm.y271727uy.worldgen.TreeDensitySettings;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

/** Runs every nearby biome's own decorations with RTGC's 9x9 chunk weights. */
public final class RtgDecorationPipeline {
    private RtgDecorationPipeline() {}

    public static void decorate(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, RandomState state) {
        var biomeSource = level.getLevel().getChunkSource().getGenerator().getBiomeSource();
        decorate(level, chunk, structures, state,
                biomeSource instanceof RtgBiomeSource source ? source.decorationSettings() : DecorationSettings.DEFAULT);
    }

    public static void decorate(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, RandomState state,
                                DecorationSettings settings) {
        placePonds(level, chunk, structures, state, settings);
        placeVegetation(level, chunk, structures, state, settings);
    }

    static void placePonds(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, RandomState state,
                           DecorationSettings settings) {
        var noise = TerrainAccess.of(state);
        if (noise == null) return;
        PondDecoration.decorate(new GenerationFeatureWorld(level), noise, chunk.getPos(),
                hasVillage(level, structures, chunk.getPos()), settings.lakes());
    }

    static void placeVegetation(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, RandomState state,
                                DecorationSettings settings) {
        var noise = TerrainAccess.of(state);
        if (noise == null) return;
        var chunkPos = chunk.getPos();
        if (!DecorationLayout.usesRtgDecorations(settings, noise, chunkPos)) return;
        boolean village = hasVillage(level, structures, chunkPos);
        var world = new GenerationFeatureWorld(level, settings);
        decorate(world, noise, chunkPos, village, settings.treeDensity());
        world.finishLeaves();
        world.finishPlants();
    }

    private static boolean hasVillage(WorldGenLevel level, StructureManager structures, net.minecraft.world.level.ChunkPos chunk) {
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        return !structures.startsForStructure(chunk, structure -> registry.wrapAsHolder(structure).is(StructureTags.VILLAGE)).isEmpty();
    }

    public static void decorate(FeatureWorld world, rtgm.y271727uy.worldgen.TerrainNoise noise,
                                net.minecraft.world.level.ChunkPos chunkPos, boolean village) {
        decorate(world, noise, chunkPos, village, TreeDensitySettings.DEFAULT);
    }

    private static void decorate(FeatureWorld access, rtgm.y271727uy.worldgen.TerrainNoise noise,
                                 net.minecraft.world.level.ChunkPos chunkPos, boolean village,
                                 TreeDensitySettings density) {
        float river = DecorationLayout.riverStrength(noise, chunkPos);
        // Both RTGC river adapters have empty custom collections and allow native vegetation.
        if (river > DecorationLayout.RIVER_DECORATION_THRESHOLD) return;
        var world = new DecorationSurface(access, chunkPos);
        float[] weights = DecorationLayout.weights(noise.layout(), chunkPos);
        Random random = new Random(DecorationLayout.chunkSeed(noise.seed(), chunkPos.x, chunkPos.z));
        var context = new DecorationContext(world, noise, random, chunkPos, village, river);
        for (RealisticBiome biome : RealisticBiomes.all()) {
            float weight = Math.min(1f, weights[biome.index()]);
            if (weight <= 0f || (weight < 1f && random.nextFloat() >= weight)) continue;
            world.treeDensityMultiplier(density.forBiome(biome.biome()));
            biome.decorate(context);
        }
    }
}
