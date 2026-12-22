package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPGrove. Its trees used woods or shapes the modern biome no longer has; the biome's own vegetation grows instead. */
public final class ForestedFieldBiome extends BopRealisticBiome {
    public ForestedFieldBiome() { super("forested_field", 0.4f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHighland(x, z, world, river, 0f, 140f, 68f, 200f, 0.3f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.grassland(Surfaces.GRASS);
    }
}
