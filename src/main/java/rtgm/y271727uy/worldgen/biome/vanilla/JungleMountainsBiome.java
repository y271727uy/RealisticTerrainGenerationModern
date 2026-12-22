package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.util.RandomSource;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaPatch;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.JungleDecoration;
import rtgm.y271727uy.worldgen.feature.tree.JungleTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaJungleM. */
public final class JungleMountainsBiome extends RealisticBiome {
    public JungleMountainsBiome() { super("jungle_mountains", "jungle", 0.95f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainGrasslandMountains(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.mountainStone(0.6f);
    }

    @Override
    public void decorate(DecorationContext context) {
        JungleTrees.decorate(context.world(), context.random(), context.chunk(), context.village());
        FallenLogDecoration.jungle(context.world(), context.random(), context.chunk(), context.village(), false);
        JungleDecoration.flowers(context.world(), context.random(), context.chunk());
        JungleDecoration.cacti(context.world(), context.random(), context.chunk());
        BoulderDecoration.jungle(context.world(), context.random(), context.chunk(), context.village());
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return vegetation == VanillaVegetation.FLOWERS;
    }

    @Override
    public int patchCount(VanillaPatch patch, RandomSource random) {
        return switch (patch) {
            // Vanilla countExtra uses the final outcome of a weight-10 draw for the bonus tree.
            case JUNGLE_TREES -> 30 + (random.nextInt(10) == 9 ? 1 : 0);
            case JUNGLE_GRASS -> 30;
            default -> -1;
        };
    }

    @Override
    public boolean allowsRivers() { return false; }

    @Override
    public float surfaceWaterLakes() { return 0.5f; }
}
