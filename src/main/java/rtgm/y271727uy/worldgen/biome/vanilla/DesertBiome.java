package rtgm.y271727uy.worldgen.biome.vanilla;

import net.minecraft.world.level.block.Blocks;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.AridDecoration;
import rtgm.y271727uy.worldgen.feature.DeadBushDecoration;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.surface.SurfaceDesertMountain;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaDesert with its default dune height of 4. */
public final class DesertBiome extends RealisticBiome {
    public DesertBiome() { super("desert", "desert", 2.0f); }

    @Override
    protected float terrain(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        float duneHeight = 25f * (1f + world.simplexInstance(2).noise2f(x / 330f, z / 330f)) / 2f;
        return TerrainBase.terrainPolar(x, z, world, river, 200f, duneHeight, 70f, 40f, 64f)
                + TerrainBase.groundNoise(x, z, 1f, world);
    }

    @Override
    protected SurfaceBase createSurface() {
        return new SurfaceDesertMountain(Surfaces.SAND,
                Blocks.SANDSTONE.defaultBlockState(), false, null, 0f);
    }

    @Override
    public void decorate(DecorationContext context) {
        AridDecoration.oasis(context.world(), context.random(), context.chunk(), context.village(), context.river());
        AridDecoration.cacti(context.world(), context.random(), context.chunk(), 3, 90, 2, Surfaces.SAND);
        DeadBushDecoration.decorate(context.world(), context.random(), context.chunk(), 2, 128, 3);
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return vegetation == VanillaVegetation.CACTUS;
    }

    @Override
    public boolean oasisRiverbanks() { return true; }

    @Override
    public float surfaceWaterLakes() { return 0f; }
}
