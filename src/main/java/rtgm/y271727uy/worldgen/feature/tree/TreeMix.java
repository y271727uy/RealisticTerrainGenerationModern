package rtgm.y271727uy.worldgen.feature.tree;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;
import rtgm.y271727uy.worldgen.feature.WorldGenShrubRTG;

/** RTGC's DecoTreeSet: weighted species drawing on one chunk-wide area budget. Immutable once built. */
final class TreeMix {
    @FunctionalInterface
    interface Species {
        /** @param heightNoise slowly varying value in -1..1 that sets the regional tree height */
        void generate(FeatureWorld world, Random random, float heightNoise, BlockPos pos, TreeDensityLimiter budget);
    }

    private record Entry(double weight, Species species) {}

    private final float amplitude, average;
    private final List<Entry> entries = new ArrayList<>();
    private double totalWeight;

    TreeMix(float amplitude, float average) {
        this.amplitude = amplitude;
        this.average = average;
    }

    TreeMix add(double weight, Species species) {
        entries.add(new Entry(weight, species));
        totalWeight += weight;
        return this;
    }

    void decorate(DecorationContext context) {
        var chunk = context.chunk();
        int originX = chunk.getMinBlockX() + 8;
        int originZ = chunk.getMinBlockZ() + 8;
        float frequency = context.noise().simplexInstance(9).noise2f(originX / 837f, originZ / 837f) * amplitude + average;
        if (frequency <= 0) return;
        float heightNoise = heightNoise(context);
        // RTGC truncates the count but lets a chunk below one tree keep its fraction.
        TreeSet.decorate(context.world(), context.noise(), context.random(), chunk, context.village(), amplitude, average,
                frequency < 1, (pos, budget) -> choose(context.random())
                        .generate(context.world(), context.random(), heightNoise, pos, budget));
    }

    static float heightNoise(DecorationContext context) {
        return context.noise().simplexInstance(8).noise2f((context.chunk().getMinBlockX() + 8) / 1237f,
                (context.chunk().getMinBlockZ() + 8) / 1237f);
    }

    private Species choose(Random random) {
        double target = totalWeight * random.nextDouble();
        for (Entry entry : entries) {
            target -= entry.weight;
            if (target <= 0) return entry.species;
        }
        return entries.get(entries.size() - 1).species;
    }

    /** A plain DecoTree entry with fixed trunk and crown ranges. */
    static Species sized(Supplier<TreeRTG> shape, TreeWood wood, int minTrunk, int maxTrunk, int minCrown, int maxCrown) {
        return (world, random, heightNoise, pos, budget) -> {
            TreeRTG tree = shape.get();
            wood.applyTo(tree);
            tree.setTrunkSize(minTrunk + random.nextInt(maxTrunk - minTrunk + 1));
            tree.setCrownSize(minCrown + random.nextInt(maxCrown - minCrown + 1));
            float area = tree.estimatedSize();
            if (budget.test(area, random)) budget.occupy(tree.generate(world, random, pos) ? area : 0.1f);
        };
    }

    static Resizable resizable(Supplier<TreeRTG> shape, TreeWood wood) { return new Resizable(shape, wood); }

    static Supplier<TreeRTG> withLeaves(Supplier<TreeRTG> shape, Function<Random, BlockState> leaves) {
        return () -> {
            TreeRTG tree = shape.get();
            tree.setLeafChoice(leaves);
            return tree;
        };
    }

    /** RTGC's TreeRTGResizable: one shape whose total height follows the regional noise. */
    static final class Resizable implements Species {
        private final Supplier<TreeRTG> shape;
        private final TreeWood wood;
        private float average = 4.4f, noiseRange = 2f, localRange = 0.25f;
        private int trunkSizes = 1, crownSizes = 1;

        private Resizable(Supplier<TreeRTG> shape, TreeWood wood) {
            this.shape = shape;
            this.wood = wood;
        }

        /** Changes to the average height root, its noise range and the tree-to-tree range. */
        Resizable adjust(float height, float noise, float local) {
            average += height;
            noiseRange += noise;
            localRange += local;
            return this;
        }

        /** Number of fixed sizes the wrapped tree declares; both are drawn and then overwritten. */
        Resizable unusedSizes(int trunks, int crowns) {
            trunkSizes = trunks;
            crownSizes = crowns;
            return this;
        }

        @Override
        public void generate(FeatureWorld world, Random random, float heightNoise, BlockPos pos, TreeDensityLimiter budget) {
            random.nextInt(trunkSizes);
            random.nextInt(crownSizes);
            float regional = heightNoise * noiseRange + average;
            float root = regional + random.nextFloat() * localRange * 2f - localRange;
            if (pos.getY() > 70) {
                root -= (pos.getY() - 70) / 20f;
                if (regional < 0) {
                    budget.occupy(0.3f);
                    return;
                }
            }
            int height = (int) (root * root);
            if (random.nextFloat() < 0.1f && height > 0) height = random.nextInt(height);
            if (height == 0) {
                if (budget.allowed(0.7f, random))
                    new WorldGenShrubRTG(0, wood.log(), wood.leaves(), false).generate(world, random, pos);
                return;
            }
            TreeRTG tree = shape.get();
            wood.applyTo(tree);
            tree.setTreeSize(height, random);
            // Tiny crowns report no area; the floor keeps the shared budget loop finite.
            if (budget.allowed(Math.max(0.1f, tree.estimatedSize()), random)) tree.generate(world, random, pos);
        }
    }
}
