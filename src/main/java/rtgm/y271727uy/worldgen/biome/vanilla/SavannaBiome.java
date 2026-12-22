package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceGrasslandMix1;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaSavanna. */
public final class SavannaBiome extends SavannaFamilyBiome {
    public SavannaBiome() { super("savanna", "savanna", 1.2f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainGrasslandFlats(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceGrasslandMix1(Surfaces.GRASS, Surfaces.DIRT, Surfaces.SAND,
                Surfaces.STONE, Surfaces.COBBLESTONE, 13f, 0.27f);
    }

    @Override
    public void decorate(DecorationContext context) {
        open(context);
        doubleGrass(context, 7, true);
    }
}
