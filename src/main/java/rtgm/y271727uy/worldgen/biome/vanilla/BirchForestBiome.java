package rtgm.y271727uy.worldgen.biome.vanilla;

import java.util.List;
import net.minecraft.world.level.block.Blocks;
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

/** Ported from RTGC RealisticBiomeVanillaBirchForest. */
public final class BirchForestBiome extends RealisticBiome {
    public BirchForestBiome() { super("birch_forest", "birch_forest", 0.6f); }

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
        collection(context, false);
        flowers(context);
        collection(context, false);
    }

    static void collection(DecorationContext context, boolean oldGrowth) {
        WoodlandTrees.decorate(context.world(), context.noise(), context.random(), context.chunk(), context.village(), true, oldGrowth);
        FallenLogDecoration.fixed(context.world(), context.random(), context.chunk(), context.village(), TreeMaterials.BIRCH, 8);
        // The tree collection's loop multiplier 1.5 truncates to one.
        ShrubDecoration.decorate(context.world(), context.random(), context.chunk(), context.village(), 1, 120, 1,
                TreeMaterials.OAK.log(), TreeMaterials.OAK.leaves());
    }

    static void flowers(DecorationContext context) {
        PlainsPlants.flowers(context.world(), context.random(), context.chunk(),
                List.of(Blocks.AZURE_BLUET.defaultBlockState(), Blocks.WHITE_TULIP.defaultBlockState()), 12);
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return switch (vegetation) {
            case TREES, FLOWERS -> true;
            default -> false;
        };
    }
}
