package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.util.RandomSource;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaPatch;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaJungleEdge. */
public final class SparseJungleBiome extends RealisticBiome {
    public SparseJungleBiome() { super("sparse_jungle", "sparse_jungle", 0.95f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHilly(x, z, world, river, 230f, 120f, 50f, 260f, 68f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.mountainStone(1f);
    }

    @Override
    public void decorate(DecorationContext context) {
        FallenLogDecoration.jungle(context.world(), context.random(), context.chunk(), context.village(), true);
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return vegetation == VanillaVegetation.FLOWERS;
    }

    @Override
    public int patchCount(VanillaPatch patch, RandomSource random) {
        return switch (patch) {
            case JUNGLE_GRASS -> 30;
            default -> -1;
        };
    }
}
