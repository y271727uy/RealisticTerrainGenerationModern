package rtgm.y271727uy.worldgen.biome.vanilla;

import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.SavannaDecoration;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.tree.SavannaTrees;
import rtgm.y271727uy.worldgen.feature.tree.TreeMaterials;

/** Passes shared by the savanna variants. */
public abstract class SavannaFamilyBiome extends RealisticBiome {
    protected SavannaFamilyBiome(String id, String biome, float temperature) { super(id, biome, temperature); }

    /** The biome's own list on open savanna, followed by its tree collection. */
    protected static void open(DecorationContext context) {
        shrubs(context, 1, 12);
        fallenLog(context);
        SavannaTrees.decorate(context.world(), context.noise(), context.random(), context.chunk(), context.village());
        BoulderDecoration.savanna(context.world(), context.random(), context.chunk(), context.village(), false);
        treeCollection(context);
    }

    protected static void treeCollection(DecorationContext context) {
        doubleGrass(context, 3, false);
        shrubs(context, 2, 12);
        fallenLog(context);
        SavannaTrees.decorate(context.world(), context.noise(), context.random(), context.chunk(), context.village());
    }

    protected static void shrubs(DecorationContext context, int loops, int chance) {
        ShrubDecoration.decorate(context.world(), context.random(), context.chunk(), context.village(), loops, 160, chance,
                TreeMaterials.ACACIA.log(), TreeMaterials.ACACIA.leaves(), true);
    }

    private static void fallenLog(DecorationContext context) {
        FallenLogDecoration.fixed(context.world(), context.random(), context.chunk(), context.village(), TreeMaterials.ACACIA, 36, 80);
    }

    protected static void doubleGrass(DecorationContext context, int attempts, boolean vanilla) {
        SavannaDecoration.doubleGrass(context.world(), context.random(), context.chunk(), attempts, vanilla);
    }

    @Override
    public boolean replaces(VanillaVegetation vegetation) {
        return switch (vegetation) {
            case DEFAULT_FLOWERS, GRASS, CACTUS, SAVANNA_TREES -> true;
            default -> false;
        };
    }
}
