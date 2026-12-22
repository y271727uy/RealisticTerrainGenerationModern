package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern Biomes O' Plenty biome without an RTGC version; uses RTGC's bog terrain and the biome's own vegetation. */
public final class MuskegBiome extends BopRealisticBiome {
    public MuskegBiome() { super("muskeg", 0f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMarsh(x, z, world, 62f, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.grassland(Surfaces.GRASS);
    }

    @Override
    public boolean hostsRiverBiome() { return false; }

    @Override
    public float surfaceWaterLakes() { return 0f; }
}
