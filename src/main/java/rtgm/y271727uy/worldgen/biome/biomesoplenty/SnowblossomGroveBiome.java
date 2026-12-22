package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceMountainStone;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern Biomes O' Plenty biome without an RTGC version; uses RTGC's cherry blossom grove terrain and the biome's own vegetation. */
public final class SnowblossomGroveBiome extends BopRealisticBiome {
    public SnowblossomGroveBiome() { super("snowblossom_grove", -0.25f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHighland(x, z, world, river, 6f, 120f, 65f, 200f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceMountainStone(Surfaces.GRASS, Surfaces.DIRT, true, Surfaces.SAND, 0.45f, 1.5f, 60f, 65f, 1.5f);
    }
}
