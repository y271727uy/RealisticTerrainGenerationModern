package rtgm.y271727uy.worldgen.feature;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import rtgm.y271727uy.worldgen.DecorationSettings;

/** Places RTG features at the corresponding modern stage without advancing the native random stream. */
public final class RtgDecorationRandom extends WorldgenRandom {
    private final WorldGenLevel level;
    private final ChunkAccess chunk;
    private final StructureManager structures;
    private final DecorationSettings settings;

    public RtgDecorationRandom(RandomSource source, WorldGenLevel level, ChunkAccess chunk, StructureManager structures,
                               DecorationSettings settings) {
        super(source);
        this.level = level;
        this.chunk = chunk;
        this.structures = structures;
        this.settings = settings;
    }

    @Override public void setFeatureSeed(long seed, int index, int step) {
        if (step >= GenerationStep.Decoration.LAKES.ordinal()) placePonds(level, chunk, structures, settings);
        if (step >= GenerationStep.Decoration.VEGETAL_DECORATION.ordinal()) place(level, chunk, structures, settings);
        super.setFeatureSeed(seed, index, step);
    }

    public static void place(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, DecorationSettings settings) {
        placePonds(level, chunk, structures, settings);
        DecorationPassState pass = (DecorationPassState) chunk;
        if (!pass.rtgm$decorationPlaced()) {
            pass.rtgm$decorationPlaced(true);
            RtgDecorationPipeline.placeVegetation(level, chunk, structures, level.getLevel().getChunkSource().randomState(), settings);
        }
    }

    private static void placePonds(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, DecorationSettings settings) {
        DecorationPassState pass = (DecorationPassState) chunk;
        if (!pass.rtgm$pondsPlaced()) {
            pass.rtgm$pondsPlaced(true);
            RtgDecorationPipeline.placePonds(level, chunk, structures, level.getLevel().getChunkSource().randomState(), settings);
        }
    }
}
