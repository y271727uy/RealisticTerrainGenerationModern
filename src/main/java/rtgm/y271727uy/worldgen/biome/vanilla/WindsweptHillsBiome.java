package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.tree.WindsweptTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceTundra;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaExtremeHills. */
public final class WindsweptHillsBiome extends WindsweptBiome {
    public WindsweptHillsBiome() { super("windswept_hills", "windswept_hills", 0.2f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMountain(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceTundra(Surfaces.GRASS, Surfaces.DIRT);
    }

    @Override
    protected void trees(DecorationContext context, float density) {
        WindsweptTrees.batch(context.world(), context.random(), context.chunk(), context.village(), (int) (density * 2f), 20,
                85, 12, 18, 10, 14);
    }

    @Override
    public boolean allowsRivers() { return false; }
}
