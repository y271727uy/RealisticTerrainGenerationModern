package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaMegaSpruceTaiga. */
public final class OldGrowthSpruceTaigaBiome extends RealisticBiome {
    public OldGrowthSpruceTaigaBiome() { super("old_growth_spruce_taiga", "old_growth_spruce_taiga", 0.25f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMountainRiver(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.sandyMountainSnow();
    }

    @Override
    public void decorate(DecorationContext context) {
        FallenLogDecoration.oldGrowth(context.world(), context.random(), context.chunk(), context.village());
    }
}
