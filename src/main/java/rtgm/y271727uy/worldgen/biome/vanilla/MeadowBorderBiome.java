package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.tree.MeadowTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeBOPMeadow. */
public final class MeadowBorderBiome extends RealisticBiome {
    public MeadowBorderBiome() { super("meadow_border", "meadow", 0.5f); }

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
        MeadowTrees.decorate(context);
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return vegetation == VanillaVegetation.TREES;
    }
}
