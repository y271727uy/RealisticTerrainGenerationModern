package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.MushroomPumpkinDecoration;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.BopTrees;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPBayou. */
public final class BayouBiome extends BopRealisticBiome {
    public BayouBiome() { super("bayou", 0.95f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainSwampRiver(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.grassland(Surfaces.GRASS);
    }

    @Override
    public void decorate(DecorationContext context) {
        ShrubDecoration.shrubs(context, TreeWood.OAK, 3, 90, 3);
        FallenLogDecoration.log(context, TreeWood.WILLOW, 4, 3, 6, 80);
        MushroomPumpkinDecoration.mushrooms(context.world(), context.random(), context.chunk());
        BopTrees.bayou(context);
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) { return vegetation == VanillaVegetation.TREES; }

    @Override
    public boolean hostsRiverBiome() { return false; }

    @Override
    public float surfaceWaterLakes() { return 0f; }
}
