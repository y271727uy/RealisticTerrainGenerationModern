package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.tree.WindsweptTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaExtremeHillsPlus. */
public final class WindsweptForestBiome extends WindsweptBiome {
    public WindsweptForestBiome() { super("windswept_forest", "windswept_forest", 0.2f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHilly(x, z, world, river, 230f, 120f, 50f, 260f, 68f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.mountainStone(1f);
    }

    @Override
    protected void trees(DecorationContext context, float density) {
        int loops = (int) (density * 3f);
        WindsweptTrees.batch(context.world(), context.random(), context.chunk(), context.village(), loops, 12, 85, 14, 20, 10, 14);
        WindsweptTrees.batch(context.world(), context.random(), context.chunk(), context.village(), loops, 12, 95, 10, 14, 8, 10);
    }

    @Override
    public boolean allowsRivers() { return false; }
}
