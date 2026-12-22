package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.Surfaces;
import rtgm.y271727uy.worldgen.feature.AridDecoration;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.tree.SavannaTrees;
import rtgm.y271727uy.worldgen.surface.SurfaceBase;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** Ported from RTGC RealisticBiomeVanillaSavannaPlateau. */
public final class SavannaPlateauBiome extends SavannaFamilyBiome {
    public SavannaPlateauBiome() { super("savanna_plateau", "savanna_plateau", 1.0f); }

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
        BoulderDecoration.savanna(context.world(), context.random(), context.chunk(), context.village(), true);
        shrubs(context, 2, 9);
        SavannaTrees.decorate(context.world(), context.noise(), context.random(), context.chunk(), context.village());
        AridDecoration.cacti(context.world(), context.random(), context.chunk(), 60, 160, 8, Surfaces.SAND);
        treeCollection(context);
        doubleGrass(context, 7, true);
    }

    @Override
    public float surfaceWaterLakes() { return 0f; }
}
