package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;
import rtgm.y271727uy.worldgen.feature.WorldGenShrubRTG;

/** RTGC's DecoVariableTree: shared height sampling, tree selection and area budget. */
public final class VariableTree {
    private final TreeWood wood;
    private final Supplier<TreeRTG> tall, medium, small;
    private final boolean acacia;
    private int tallMinimum = 12, smallMinimum = 6, nativeMinimum = 2, mediumRange = 6, smallRange = 3;
    private float averageHeightSqrt = 4.4f, heightNoiseVariability = 2f, localHeightSqrtVariability = 0.25f, saplingChance = .1f;
    private Function<Random, BlockState> leafChoice;

    private VariableTree(TreeWood wood, boolean acacia, Supplier<TreeRTG> tall, Supplier<TreeRTG> medium, Supplier<TreeRTG> small) {
        this.wood = wood;
        this.acacia = acacia;
        this.tall = tall;
        this.medium = medium;
        this.small = small;
    }

    static VariableTree oak(TreeWood wood) { return oak(wood, TreeRTGQuercusNigra::new); }

    static VariableTree oak(TreeWood wood, Supplier<TreeRTG> tall) {
        return broadleaf(new VariableTree(wood, false, tall, TreeRTGQuercusFalcata::new, TreeRTGQuercusRobur::new));
    }

    static VariableTree birch(TreeWood wood) {
        return broadleaf(new VariableTree(wood, false, TreeRTGBetulaPendula::new, TreeRTGBetulaNigra::new,
                TreeRTGCupressusSempervirens::new));
    }

    static VariableTree spruce(TreeWood wood) {
        return new VariableTree(wood, false, TreeRTGPinusPonderosa::new, TreeRTGPiceaSitchensis::new,
                TreeRTGCupressusSempervirens::new);
    }

    static VariableTree fir() {
        return biomesOPlenty(new VariableTree(TreeWood.FIR, false, MediumFirTree::new, MediumFirTree::new, MediumFirTree::new))
                .adjust(1f, 0f, 0f);
    }


    private static VariableTree broadleaf(VariableTree tree) {
        tree.averageHeightSqrt = 4.4f - 1.2f;
        tree.heightNoiseVariability = 1f;
        tree.tallMinimum = 8;
        return tree;
    }

    private static VariableTree biomesOPlenty(VariableTree tree) {
        tree.heightNoiseVariability += 0.2f;
        tree.smallMinimum = 1;
        tree.nativeMinimum = 10;
        return tree;
    }

    /** Changes to the average height root, its noise range and the tree-to-tree range. */
    VariableTree adjust(float height, float noise, float local) {
        averageHeightSqrt += height;
        heightNoiseVariability += noise;
        localHeightSqrtVariability += local;
        return this;
    }

    VariableTree saplings(float chance) {
        saplingChance = chance;
        return this;
    }

    VariableTree leaves(Function<Random, BlockState> choice) {
        leafChoice = choice;
        return this;
    }

    public static VariableTree taiga(TreeMaterials materials, boolean cold) {
        return spruce(materials.wood()).adjust(cold ? -1f : 0f, cold ? -0.5f : 0f, 0.75f);
    }

    public static VariableTree woodland(TreeMaterials materials, boolean oldGrowth) {
        return species(materials, materials.wood()).adjust(oldGrowth ? 2f : 0f, oldGrowth ? -1f : 0f, 0f);
    }

    public static VariableTree savanna() {
        var tree = new VariableTree(TreeMaterials.ACACIA.wood(), true, () -> new TreeRTGAcaciaAbyssinica(true),
                () -> new TreeRTGAcaciaAbyssinica(false), () -> new TreeRTGAcaciaBucheri(4));
        tree.averageHeightSqrt = 3f;
        tree.heightNoiseVariability = 1f;
        tree.mediumRange = 3;
        tree.smallRange = 4;
        return tree;
    }

    static VariableTree boreal(TreeMaterials species, BlockState leaves) {
        boolean oak = species == TreeMaterials.OAK;
        return species(species, species.wood().withLeaves(leaves)).adjust(oak ? -1.5f : -0.5f, oak ? -0.5f : 0f, 0f);
    }

    private static VariableTree species(TreeMaterials species, TreeWood wood) {
        return switch (species) {
            case OAK -> oak(wood);
            case BIRCH -> birch(wood);
            case SPRUCE -> spruce(wood);
            case ACACIA -> savanna();
        };
    }

    public void generate(FeatureWorld world, Random random, float heightNoise, BlockPos pos, TreeDensityLimiter budget) {
        float average = heightNoise * heightNoiseVariability + averageHeightSqrt;
        float actual = average + random.nextFloat() * localHeightSqrtVariability * 2f - localHeightSqrtVariability;
        int y = pos.getY();
        if (y > 70) {
            actual -= ((float) (y - 70)) / 20f;
            // The source checks the unadjusted average here.
            if (average < 0) {
                budget.occupy(0.3f);
                return;
            }
        }
        int height = (int) (actual * actual);
        if (random.nextFloat() < saplingChance && height > nativeMinimum) {
            height = nativeMinimum + random.nextInt(height - nativeMinimum);
        }
        if (height > tallMinimum + random.nextInt(9)) {
            place(world, random, pos, height, budget, tall.get(), false);
        } else if (height > 9 + random.nextInt(mediumRange)) {
            place(world, random, pos, height, budget, medium.get(), false);
        } else if (height > smallMinimum + random.nextInt(smallRange)) {
            place(world, random, pos, height, budget, small.get(), true);
        } else if (height > nativeMinimum + random.nextInt(2)) {
            if (budget.allowed(0.5f, random)) {
                if (acacia) WorldGenSavannaTreeRTG.generate(world, random, pos);
                else world.smallTree(random, pos, wood.log(), wood.leaves());
            }
        } else if (budget.allowed(0.7f, random)) {
            new WorldGenShrubRTG(height, wood.log(), wood.leaves(), false).generate(world, random, pos);
        }
    }

    private void place(FeatureWorld world, Random random, BlockPos pos, int height, TreeDensityLimiter budget,
                       TreeRTG tree, boolean small) {
        if (leafChoice != null) tree.setLeafChoice(leafChoice);
        if (small) {
            // The small-tree path sizes the tree before applying materials and adds two crown layers.
            tree.setTreeSize(height, random);
            wood.applyTo(tree);
            tree.setCrownSize(tree.getCrownSize() + 2);
        } else {
            wood.applyTo(tree);
            tree.setTreeSize(height, random);
        }
        tree.setNoLeaves(false);
        if (budget.allowed(tree.estimatedSize(), random)) tree.generate(world, random, pos);
    }
}
