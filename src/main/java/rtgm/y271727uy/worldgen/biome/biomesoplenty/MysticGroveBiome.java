package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.tree.BopTrees;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPMysticGrove. */
public final class MysticGroveBiome extends BopRealisticBiome {
    public MysticGroveBiome() { super("mystic_grove", 0.7f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHighland(x, z, world, river, 0f, 140f, 68f, 200f, 0.3f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.grassland(Surfaces.GRASS);
    }

    @Override
    public void decorate(DecorationContext context) {
        FallenLogDecoration.randomLog(context, 12, 3, 5, TreeWood.OAK, TreeWood.JACARANDA, TreeWood.MAGIC);
        BopTrees.mysticGrove(context);
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) { return vegetation == VanillaVegetation.TREES; }
}
