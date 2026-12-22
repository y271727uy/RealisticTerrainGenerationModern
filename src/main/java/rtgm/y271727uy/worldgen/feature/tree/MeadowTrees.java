package rtgm.y271727uy.worldgen.feature.tree;

import rtgm.y271727uy.worldgen.biome.DecorationContext;

/** Three sparse tree types from RealisticBiomeBOPMeadow. */
public final class MeadowTrees {
    private static final TreeMix TREES = new TreeMix(0.5f, 0.5f)
            .add(3, TreeMix.resizable(() -> proportioned(new MediumFirTree(), 0.25f, 0.15f), TreeWood.SPRUCE).adjust(-1f, -0.75f, 0f))
            .add(1, TreeMix.resizable(HimalayanBirchTree::new, TreeWood.FIR).adjust(-1f, -0.75f, 0f))
            .add(1, TreeMix.resizable(JacarandaTree::new, TreeWood.OAK).adjust(-1f, -0.75f, 0f));

    private MeadowTrees() {}

    public static void decorate(DecorationContext context) { TREES.decorate(context); }

    /** Sets the share of the total height given to the trunk: a minimum plus a random range. */
    static TreeRTG proportioned(TreeRTG tree, float lowestTrunk, float trunkRange) {
        tree.lowestVariableTrunkProportion = lowestTrunk;
        tree.trunkProportionVariability = trunkRange;
        return tree;
    }
}
