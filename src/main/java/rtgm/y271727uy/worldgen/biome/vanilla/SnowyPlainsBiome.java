package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaIcePlains. */
public final class SnowyPlainsBiome extends RealisticBiome {
    public SnowyPlainsBiome() { super("snowy_plains", "snowy_plains", 0.0f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainFlatLakes(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.sandyMountainSnow();
    }

    // The managed Ice Plains batch truncates its frequency (0.02 * noise + 0.01) to zero trees.
    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return vegetation == VanillaVegetation.TREES;
    }
}
