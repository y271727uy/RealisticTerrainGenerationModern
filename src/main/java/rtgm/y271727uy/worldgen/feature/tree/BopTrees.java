package rtgm.y271727uy.worldgen.feature.tree;

import static rtgm.y271727uy.worldgen.feature.tree.MeadowTrees.proportioned;
import static rtgm.y271727uy.worldgen.feature.tree.TreeMix.resizable;
import static rtgm.y271727uy.worldgen.feature.tree.TreeMix.sized;
import static rtgm.y271727uy.worldgen.feature.tree.TreeMix.withLeaves;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import rtgm.y271727uy.worldgen.biome.DecorationContext;

/** Tree generators of RTGC's Biomes O' Plenty landscapes, one entry per realistic biome that defines its own. */
public final class BopTrees {
    private static final Supplier<TreeRTG> FLOWERING_ROBUR = withLeaves(TreeRTGQuercusRobur::new, RainforestTrees::floweringOak);

    private static final TreeMix BAYOU = new TreeMix(2.5f, 5.5f)
            .add(2, sized(TreeRTGQuercusFalcata::new, TreeWood.OAK, 3, 6, 4, 10))
            .add(4, sized(TreeRTGCeibaRosea::new, TreeWood.WILLOW, 2, 5, 5, 8))
            .add(2, sized(TreeRTGSalixMyrtilloides::new, TreeWood.WILLOW, 0, 0, 0, 0));
    private static final TreeMix LAVENDER_FIELDS = new TreeMix(1.5f, 1f)
            .add(1, resizable(JacarandaTree::new, TreeWood.JACARANDA).adjust(-0.5f, -1f, 0f));
    private static final TreeMix MAPLE_WOODS = new TreeMix(2f, 5f)
            .add(3, resizable(() -> proportioned(new MediumFirTree(), 0.3f, 0.15f), TreeWood.SPRUCE).adjust(0f, -0.75f, 0f))
            .add(4, resizable(() -> proportioned(new TreeRTGQuercusNigra(), 0.3f, 0.15f), TreeWood.MAPLE).adjust(-0.5f, -0.75f, 0f));
    private static final TreeMix MYSTIC_GROVE = new TreeMix(3f, 6f)
            .add(2, resizable(FLOWERING_ROBUR, TreeWood.OAK).adjust(-0.5f, -1f, 0f).unusedSizes(3, 5))
            .add(1, VariableTree.birch(TreeWood.MAGIC).adjust(-1f, -1f, 0f)::generate)
            .add(1, resizable(JacarandaTree::new, TreeWood.JACARANDA).adjust(-0.5f, -1f, 0f));
    private static final TreeMix SEASONAL_FOREST = new TreeMix(2.5f, 4.5f)
            .add(1, VariableTree.spruce(TreeWood.SPRUCE)::generate)
            .add(4, VariableTree.birch(TreeWood.YELLOW_AUTUMN)::generate)
            .add(4, VariableTree.oak(TreeWood.MAPLE)::generate)
            .add(5, VariableTree.oak(TreeWood.ORANGE_AUTUMN)::generate)
            .add(1, sized(BopTrees::leaflessPine, TreeWood.DEAD, 3, 6, 6, 14));
    private static final TreeMix WOODLAND = new TreeMix(2.5f, 5.5f)
            .add(2, VariableTree.oak(TreeWood.OAK).adjust(0f, 0f, 0.5f).saplings(0.2f)::generate)
            .add(1, VariableTree.birch(TreeWood.SPRUCE.withLeaves(TreeWood.BIRCH.leaves())).adjust(0f, 0f, 0.5f).saplings(0.2f)::generate);
    private static final VariableTree FIR = VariableTree.fir();
    private static final VariableTree ORCHARD = VariableTree.oak(TreeWood.OAK, TreeRTGQuercusFalcata::new)
            .adjust(-0.6f, -1f, 0f).leaves(RainforestTrees::floweringOak);

    private BopTrees() {}

    public static void bayou(DecorationContext context) {
        BAYOU.decorate(context);
        LeafVines.decorate(context, 20);
    }

    public static void lavenderFields(DecorationContext context) { LAVENDER_FIELDS.decorate(context); }
    public static void mapleWoods(DecorationContext context) { MAPLE_WOODS.decorate(context); }
    public static void mysticGrove(DecorationContext context) { MYSTIC_GROVE.decorate(context); }
    public static void seasonalForest(DecorationContext context) { SEASONAL_FOREST.decorate(context); }
    public static void woodland(DecorationContext context) { WOODLAND.decorate(context); }

    public static void coniferousForest(DecorationContext context) {
        variable(context, FIR, (int) distribution(context, 837f, 2.5f, 4.5f), 120);
    }

    // Keeps DecoVariableTree's default of one attempt; its distribution never reaches the count.
    public static void orchard(DecorationContext context) { variable(context, ORCHARD, 1, 230); }

    /** The two pine passes of DecoCollectionWoodland, which run before the woodland's shared tree set. */
    public static void woodlandPines(DecorationContext context) {
        float noise = distribution(context, 100f, 6f, 0.8f);
        pines(context, TreeRTGPinusPonderosa::new, noise >= -1 && noise <= 3, 6, 10, 8, 20);
        pines(context, TreeRTGPiceaSitchensis::new, noise >= -3 && noise <= -1, 4, 9, 6, 13);
    }

    private static void pines(DecorationContext context, Supplier<TreeRTG> shape, boolean allowed,
                              int minTrunk, int maxTrunk, int minCrown, int maxCrown) {
        TreeWood wood = context.random().nextBoolean() ? TreeWood.OAK : TreeWood.SPRUCE;
        FixedTreeBatch.generate(context.world(), context.random(), context.chunk(), context.village(), 6, 63, 85,
                random -> random.nextInt(1) == 0 && allowed, (world, random, pos) -> {
                    TreeRTG tree = shape.get();
                    wood.applyTo(tree);
                    tree.setTrunkSize(minTrunk + random.nextInt(maxTrunk - minTrunk + 1));
                    tree.setCrownSize(minCrown + random.nextInt(maxCrown - minCrown + 1));
                    tree.generate(world, random, pos);
                });
    }

    private static void variable(DecorationContext context, VariableTree tree, int count, int maxY) {
        var world = context.world();
        var random = context.random();
        float area = TreeDensity.area(count, world);
        if (area <= 0) return;
        float heightNoise = TreeMix.heightNoise(context);
        var budget = new TreeDensityLimiter(area);
        while (budget.notDone()) {
            int x = context.chunk().getMinBlockX() + context.world().scatterOffset() + random.nextInt(16);
            int z = context.chunk().getMinBlockZ() + context.world().scatterOffset() + random.nextInt(16);
            int y = world.firstAirY(x, z);
            if (y < 63 || y > maxY) {
                budget.allowed(1f, random);
                continue;
            }
            var pos = new BlockPos(x, y, z);
            if (context.village() && !WoodlandTrees.clearVillageSite(world, pos)) return;
            tree.generate(world, random, heightNoise, pos, budget);
        }
    }

    private static float distribution(DecorationContext context, float divisor, float amplitude, float average) {
        return context.noise().simplexInstance(9).noise2f((context.chunk().getMinBlockX() + 8) / divisor,
                (context.chunk().getMinBlockZ() + 8) / divisor) * amplitude + average;
    }

    private static TreeRTG leaflessPine() {
        var tree = new TreeRTGPinusPonderosa();
        tree.setNoLeaves(true);
        return tree;
    }
}
