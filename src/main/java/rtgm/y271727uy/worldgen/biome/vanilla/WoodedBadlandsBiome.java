package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.AridDecoration;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.DeadBushDecoration;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.AridTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaMesaPlateauF. */
public final class WoodedBadlandsBiome extends RealisticBiome {
    public WoodedBadlandsBiome() { super("wooded_badlands", "wooded_badlands", 2.0f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return TerrainBase.terrainMesa(x, z, world, border, river);
    }

    @Override
    protected SurfaceBase createSurface() {
        return Surfaces.mesa();
    }

    @Override
    public void decorate(DecorationContext context) {
        AridDecoration.oasis(context.world(), context.random(), context.chunk(), context.village(), context.river());
        BoulderDecoration.badlands(context.world(), context.random(), context.chunk(), context.village());
        ShrubDecoration.decorate(context.world(), context.random(), context.chunk(), context.village(), 2, 90, 4,
                Blocks.OAK_LOG.defaultBlockState(), Blocks.OAK_LEAVES.defaultBlockState(), true);
        DeadBushDecoration.decorate(context.world(), context.random(), context.chunk(), 3, 100, 1);
        AridDecoration.cacti(context.world(), context.random(), context.chunk(), 10, 100, 1, Blocks.RED_SAND.defaultBlockState());
        AridTrees.woodedBadlands(context.world(), context.noise(), context.random(), context.chunk(), context.village());
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return vegetation == VanillaVegetation.CACTUS;
    }

    @Override
    public boolean oasisRiverbanks() { return true; }

    @Override
    public float surfaceWaterLakes() { return 0.1f; }
}
