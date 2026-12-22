package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceIslandMountainStone;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPTropicalIsland. */
public final class TropicsBiome extends BopRealisticBiome {
    public TropicsBiome() { super("tropics", 0.95f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainIslandTropical(x, z, world, border);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceIslandMountainStone(Surfaces.GRASS, Surfaces.DIRT, 67, Surfaces.SAND, 0f);
    }

    @Override
    public void decorate(DecorationContext context) {
        FallenLogDecoration.log(context, TreeWood.PALM, 12, 3, 4, 80);
    }
}
