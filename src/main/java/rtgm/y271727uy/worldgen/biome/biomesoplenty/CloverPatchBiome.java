package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern Biomes O' Plenty biome without an RTGC version; uses RTGC's grassland terrain and the biome's own vegetation. */
public final class CloverPatchBiome extends BopRealisticBiome {
    public CloverPatchBiome() { super("clover_patch", 0.6f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainGrasslandHills(x, z, world, river, 90f, 180f, 13f, 100f, 38f, 260f, 71f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.grassland(Surfaces.GRASS);
    }
}
