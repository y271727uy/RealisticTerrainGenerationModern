package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.PlainsPlants;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.TreeMaterials;
import rtgm.y271727uy.worldgen.feature.tree.WoodlandTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaForest. */
public final class ForestBiome extends RealisticBiome {
    public ForestBiome() { super("forest", "forest", 0.7f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainHilly(x, z, world, river, 230f, 120f, 0f, 260f, 68f);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.mountainStone(0f);
    }

    @Override
    public void decorate(DecorationContext context) {
        collection(context, 1);
        PlainsPlants.flowers(context.world(), context.random(), context.chunk(), PlainsPlants.FLOWERS, 6);
        collection(context, 2);
    }

    private static void collection(DecorationContext context, int shrubs) {
        WoodlandTrees.decorate(context.world(), context.noise(), context.random(), context.chunk(), context.village(), false, false);
        FallenLogDecoration.oakForest(context.world(), context.noise(), context.random(), context.chunk(), context.village());
        ShrubDecoration.decorate(context.world(), context.random(), context.chunk(), context.village(), shrubs, 140, 3,
                TreeMaterials.OAK.log(), TreeMaterials.OAK.leaves());
        ShrubDecoration.decorate(context.world(), context.random(), context.chunk(), context.village(), shrubs, 140, 9,
                TreeMaterials.SPRUCE.log(), TreeMaterials.SPRUCE.leaves());
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return switch (vegetation) {
            case TREES, FLOWERS -> true;
            default -> false;
        };
    }
}
