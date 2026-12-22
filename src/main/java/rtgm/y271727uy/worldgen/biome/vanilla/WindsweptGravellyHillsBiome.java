package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.tree.WindsweptTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceTundra;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaExtremeHillsM. */
public final class WindsweptGravellyHillsBiome extends WindsweptBiome {
    public WindsweptGravellyHillsBiome() { super("windswept_gravelly_hills", "windswept_gravelly_hills", 0.2f); }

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
        // The subclass's factory also supplies the inherited first batch.
        WindsweptTrees.batch(context.world(), context.random(), context.chunk(), context.village(), 4, 3, 85, 12, 18, 10, 14);
        WindsweptTrees.batch(context.world(), context.random(), context.chunk(), context.village(), 4, 3, 85, 10, 18, 10, 18);
        WindsweptTrees.batch(context.world(), context.random(), context.chunk(), context.village(), 4, 3, 95, 10, 12, 10, 12);
    }

    @Override
    public boolean allowsRivers() { return false; }
}
