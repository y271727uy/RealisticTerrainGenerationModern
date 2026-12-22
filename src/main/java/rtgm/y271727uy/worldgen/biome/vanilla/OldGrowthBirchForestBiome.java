package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.TreeMaterials;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaBirchForestM. */
public final class OldGrowthBirchForestBiome extends RealisticBiome {
    public OldGrowthBirchForestBiome() { super("old_growth_birch_forest", "old_growth_birch_forest", 0.6f); }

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
        BirchForestBiome.collection(context, true);
        BirchForestBiome.flowers(context);
        FallenLogDecoration.fixed(context.world(), context.random(), context.chunk(), context.village(), TreeMaterials.BIRCH, 20);
        ShrubDecoration.decorate(context.world(), context.random(), context.chunk(), context.village(), 1, 110, 1,
                TreeMaterials.OAK.log(), TreeMaterials.OAK.leaves());
        BirchForestBiome.collection(context, true);
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return switch (vegetation) {
            case TREES, FLOWERS -> true;
            default -> false;
        };
    }
}
