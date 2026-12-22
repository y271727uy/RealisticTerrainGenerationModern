package rtgm.y271727uy.worldgen.biome.biomesoplenty;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.BopTrees;
import rtgm.y271727uy.worldgen.feature.tree.TreeWood;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPLavenderFields. */
public final class LavenderFieldBiome extends BopRealisticBiome {
    public LavenderFieldBiome() { super("lavender_field", 0.8f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMountainSpikes(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.mountainStone(1.2f);
    }

    @Override
    public void decorate(DecorationContext context) {
        ShrubDecoration.shrubs(context, TreeWood.OAK, 3, 110, 10);
        BopTrees.lavenderFields(context);
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) { return vegetation == VanillaVegetation.TREES; }
}
