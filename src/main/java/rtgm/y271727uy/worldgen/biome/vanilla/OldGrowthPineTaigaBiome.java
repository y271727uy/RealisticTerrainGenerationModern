package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.MushroomPumpkinDecoration;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.OldGrowthTaigaTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaMegaTaiga. */
public final class OldGrowthPineTaigaBiome extends RealisticBiome {
    public OldGrowthPineTaigaBiome() { super("old_growth_pine_taiga", "old_growth_pine_taiga", 0.3f); }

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
        BoulderDecoration.oldGrowthPine(context.world(), context.random(), context.chunk(), context.village());
        OldGrowthTaigaTrees.decorate(context.world(), context.noise(), context.random(), context.chunk(), context.village());
        FallenLogDecoration.oldGrowth(context.world(), context.random(), context.chunk(), context.village());
        ShrubDecoration.oldGrowthPine(context.world(), context.random(), context.chunk(), context.village());
        MushroomPumpkinDecoration.decorate(context.world(), context.random(), context.chunk());
    }
}
