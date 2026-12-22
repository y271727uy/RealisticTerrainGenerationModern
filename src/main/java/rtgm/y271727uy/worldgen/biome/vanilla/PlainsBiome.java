package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.PlainsPlants;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.PlainsTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaPlains. */
public final class PlainsBiome extends RealisticBiome {
    public PlainsBiome() { super("plains", "plains", 0.8f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainGrasslandFlats(x, z, world, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.grassland(Surfaces.GRASS);
    }

    @Override
    public void decorate(DecorationContext context) {
        PlainsPlants.crops(context.world(), context.random(), context.chunk());
        ShrubDecoration.plains(context.world(), context.random(), context.chunk(), context.village());
        PlainsPlants.flowers(context.world(), context.random(), context.chunk());
        PlainsTrees.decorate(context.world(), context.noise(), context.random(), context.chunk(), context.village());
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return switch (vegetation) {
            case TREES, FLOWERS -> true;
            default -> false;
        };
    }
}
