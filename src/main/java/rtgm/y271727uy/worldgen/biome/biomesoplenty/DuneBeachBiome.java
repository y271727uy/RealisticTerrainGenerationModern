package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceCoastDunes;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPWhiteBeach. */
public final class DuneBeachBiome extends BopRealisticBiome {
    public DuneBeachBiome() { super("dune_beach", 0.7f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainCoastDunes(x, z, world, river, ocean);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceCoastDunes();
    }
}
