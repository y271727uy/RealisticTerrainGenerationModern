package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.feature.tree.BeachPalms;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceCoastDunes;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaBeach. */
public final class BeachBiome extends RealisticBiome {
    public BeachBiome() { super("beach", "beach", 0.8f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainCoastDunes(x, z, world, river, ocean);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceCoastDunes();
    }

    @Override
    public void decorate(DecorationContext context) {
        BeachPalms.decorate(context.world(), context.noise(), context.random(), context.chunk(), context.village());
    }
}
