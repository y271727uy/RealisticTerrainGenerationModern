package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceCoastIce;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaColdBeach. */
public final class SnowyBeachBiome extends RealisticBiome {
    public SnowyBeachBiome() { super("snowy_beach", "snowy_beach", 0.05f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainCoastIce(x, z, world, river, ocean);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceCoastIce();
    }

    @Override
    public void decorate(DecorationContext context) {
        BoulderDecoration.snowyBeach(context.world(), context.random(), context.chunk(), context.village());
    }
}
