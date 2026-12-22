package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.TaigaTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaColdTaiga. */
public final class SnowyTaigaBiome extends RealisticBiome {
    public SnowyTaigaBiome() { super("snowy_taiga", "snowy_taiga", -0.5f); }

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
        TaigaTrees.decorate(context.world(), context.noise(), context.random(), context.chunk(), context.village(), true);
        FallenLogDecoration.taiga(context.world(), context.random(), context.chunk(), context.village());
        ShrubDecoration.taiga(context.world(), context.random(), context.chunk(), context.village(), 3);
        BoulderDecoration.taiga(context.world(), context.random(), context.chunk(), context.village());
        // IRealisticBiome.rDecorate invokes treeGenerator after the biome's own decorations.
        TaigaTrees.decorate(context.world(), context.noise(), context.random(), context.chunk(), context.village(), true);
        FallenLogDecoration.taiga(context.world(), context.random(), context.chunk(), context.village());
        ShrubDecoration.taiga(context.world(), context.random(), context.chunk(), context.village(), 6);
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return vegetation == VanillaVegetation.TREES;
    }
}
