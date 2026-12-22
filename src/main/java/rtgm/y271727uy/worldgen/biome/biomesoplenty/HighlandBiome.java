package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceMountainStone;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPHighland. */
public final class HighlandBiome extends BopRealisticBiome {
    public HighlandBiome() { super("highland", 0.6f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHighland(x, z, world, river, 0f, 140f, 68f, 150f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceMountainStone(Surfaces.GRASS, Surfaces.DIRT, false, null, 1f, 1.5f, 85f, 20f, 4f);
    }

    @Override
    public boolean allowsRivers() { return false; }
}
