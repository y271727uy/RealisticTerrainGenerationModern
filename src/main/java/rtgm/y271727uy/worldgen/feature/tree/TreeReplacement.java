package rtgm.y271727uy.worldgen.feature.tree;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import rtgm.y271727uy.worldgen.TerrainAccess;
import rtgm.y271727uy.worldgen.RtgBiomeSource;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;

/** Restrict takeover to migrated world-generation trees; player saplings use ServerLevel. */
public final class TreeReplacement {
    private TreeReplacement() {}
    public static boolean replaces(WorldGenLevel level, ChunkGenerator generator, BlockPos pos, VanillaVegetation vegetation) {
        RealisticBiome biome = decorationBiome(level, generator, pos);
        return biome != null && biome.replaces(vegetation);
    }

    /** The realistic biome whose decorations own this position, or null where native vegetation stays. */
    public static RealisticBiome decorationBiome(WorldGenLevel level, ChunkGenerator generator, BlockPos pos) {
        if (!(level instanceof WorldGenRegion region) || !(generator.getBiomeSource() instanceof RtgBiomeSource source)) return null;
        var noise = TerrainAccess.of(level.getLevel().getChunkSource().randomState());
        if (noise == null) return null;
        if (!DecorationLayout.usesRtgDecorations(source.decorationSettings(), noise, region.getCenter())) return null;
        if (DecorationLayout.riverStrength(noise, region.getCenter()) > DecorationLayout.RIVER_DECORATION_THRESHOLD) return null;
        int x = pos.getX(), z = pos.getZ();
        var columns = noise.columns(x, z);
        return columns.riverBed(x, z) ? null : columns.surface(x, z);
    }
}
