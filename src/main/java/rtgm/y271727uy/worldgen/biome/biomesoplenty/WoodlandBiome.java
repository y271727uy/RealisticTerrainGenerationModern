package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.PlainsPlants;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.BopTrees;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPWoodland. */
public final class WoodlandBiome extends BopRealisticBiome {
    public WoodlandBiome() { super("woodland", 0.8f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHighland(x, z, world, river, 0f, 140f, 68f, 200f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.grassland(Surfaces.GRASS);
    }

    @Override
    public void decorate(DecorationContext context) {
        BopTrees.woodlandPines(context);
        boolean oak = context.random().nextBoolean();
        FallenLogDecoration.log(context, oak ? TreeWood.OAK : TreeWood.SPRUCE, oak ? 10 : 24, 3, 6, 80);
        ShrubDecoration.shrubs(context, TreeWood.OAK, 3, 140, 3);
        ShrubDecoration.shrubs(context, TreeWood.SPRUCE, 3, 140, 9);
        PlainsPlants.flowers(context.world(), context.random(), context.chunk(), PlainsPlants.FLOWERS, 6);
        BopTrees.woodland(context);
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) { return vegetation == VanillaVegetation.TREES; }
}
