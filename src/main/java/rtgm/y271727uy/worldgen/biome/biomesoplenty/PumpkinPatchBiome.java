package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Modern Biomes O' Plenty biome without an RTGC version; uses RTGC's seasonal forest terrain and the biome's own vegetation. */
public final class PumpkinPatchBiome extends BopRealisticBiome {
    public PumpkinPatchBiome() { super("pumpkin_patch", 0.4f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHighland(x, z, world, river, 0f, 140f, 68f, 200f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.grassland(Surfaces.GRASS);
    }

    @Override
    public void decorate(DecorationContext context) {
        FallenLogDecoration.randomLog(context, 10, 3, 4, TreeWood.DARK_OAK, TreeWood.OAK, TreeWood.BIRCH);
    }
}
