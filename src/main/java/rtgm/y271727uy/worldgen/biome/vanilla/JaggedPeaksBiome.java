package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceTundra;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern jagged peaks on the terrain of RTGC RealisticBiomeBOPAlps. */
public final class JaggedPeaksBiome extends RealisticBiome {
    public JaggedPeaksBiome() { super("jagged_peaks", "jagged_peaks", -0.7f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMountain(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceTundra(Blocks.SNOW_BLOCK.defaultBlockState(), Blocks.SNOW_BLOCK.defaultBlockState());
    }

    @Override
    public boolean allowsRivers() { return false; }

    @Override
    public boolean rockyCoast() { return true; }
}
