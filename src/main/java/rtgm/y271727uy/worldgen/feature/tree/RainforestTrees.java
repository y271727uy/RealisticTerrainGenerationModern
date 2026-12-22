package rtgm.y271727uy.worldgen.feature.tree;

import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Tree collection from RealisticBiomeBOPRainforest. */
public final class RainforestTrees {
    private static final BlockState PALM_LOG = optional("palm_log", Blocks.JUNGLE_LOG);
    private static final BlockState PALM_LEAVES = optional("palm_leaves", Blocks.JUNGLE_LEAVES);
    private static final BlockState FLOWERING = optional("flowering_oak_leaves", Blocks.FLOWERING_AZALEA_LEAVES);
    private static final BlockState MAHOGANY_LOG = optional("mahogany_log", Blocks.JUNGLE_LOG);
    private static final BlockState MAHOGANY_WOOD = optional("mahogany_wood", Blocks.JUNGLE_WOOD);
    private static final BlockState MAHOGANY_LEAVES = optional("mahogany_leaves", Blocks.JUNGLE_LEAVES);
    private static final BlockState EUCALYPTUS_LEAVES = optional("eucalyptus_leaves", Blocks.OAK_LEAVES);

    private RainforestTrees() {}

    private static BlockState optional(String path, Block fallback) {
        return BuiltInRegistries.BLOCK.getOptional(new ResourceLocation("biomesoplenty", path))
                .orElse(fallback).defaultBlockState();
    }

    public static BlockState floweringOak(Random random) {
        return random.nextInt(5) == 0 ? FLOWERING : Blocks.OAK_LEAVES.defaultBlockState();
    }

    public static void decorate(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village) {
        decorate(world, noise, random, chunk, village, 6.5f, RainforestTrees::select);
    }

    public static void decorateTropical(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village) {
        decorate(world, noise, random, chunk, village, 7.5f, RainforestTrees::selectTropical);
    }

    private static void decorate(FeatureWorld world, TerrainNoise noise, Random random, ChunkPos chunk, boolean village,
                                 float average, Function<Random, TreeRTG> select) {
        TreeSet.decorate(world, noise, random, chunk, village, average, (pos, budget) -> {
            var tree = select.apply(random);
            float area = tree.estimatedSize();
            if (budget.test(area, random)) budget.occupy(tree.generate(world, random, pos) ? area : 0.1f);
        });
    }

    private static TreeRTG selectTropical(Random random) {
        double choice = random.nextDouble() * 18;
        TreeRTG tree;
        boolean darkOak = choice > 11 && choice <= 15;
        if (choice <= 5) {
            tree = new MahoganyTree();
            tree.setLogBlock(MAHOGANY_LOG);
            tree.setBranchBlock(MAHOGANY_WOOD);
            tree.setLeavesBlock(MAHOGANY_LEAVES);
        } else if (choice <= 15) {
            tree = new TreeRTGBetulaPopulifolia();
            tree.setLogBlock((darkOak ? Blocks.DARK_OAK_LOG : Blocks.JUNGLE_LOG).defaultBlockState());
            tree.setBranchBlock(tree.getTrunkLog(tree.logBlock));
            tree.setLeavesBlock((darkOak ? Blocks.DARK_OAK_LEAVES : Blocks.JUNGLE_LEAVES).defaultBlockState());
        } else {
            tree = new MediumEucalyptusTree();
            tree.setBranchBlock(Blocks.OAK_WOOD.defaultBlockState());
            tree.setLeavesBlock(EUCALYPTUS_LEAVES);
        }
        tree.setTrunkSize(darkOak ? 10 + random.nextInt(5) : 12 + random.nextInt(3));
        tree.setCrownSize((darkOak ? 8 : 6) + random.nextInt(3));
        return tree;
    }

    private static TreeRTG select(Random random) {
        double choice = random.nextDouble() * 13;
        if (choice <= 2) {
            TreeRTG palm = choice <= 1 ? new TreeRTGCocosNucifera() : new TreeBOPPalm(PALM_LOG, PALM_LEAVES);
            palm.setTrunkSize(9 + random.nextInt(1));
            palm.setCrownSize(9 + random.nextInt(3));
            return palm;
        }
        if (choice <= 7) {
            var birch = new TreeRTGBetulaPopulifolia();
            if (choice <= 4) {
                birch.setLogBlock(Blocks.JUNGLE_LOG.defaultBlockState());
                birch.setLeavesBlock(Blocks.JUNGLE_LEAVES.defaultBlockState());
            } else {
                birch.setLogBlock(Blocks.DARK_OAK_LOG.defaultBlockState());
                birch.setLeafChoice(RainforestTrees::floweringOak);
            }
            birch.setBranchBlock(birch.getTrunkLog(birch.logBlock));
            birch.setTrunkSize(4 + random.nextInt(3));
            birch.setCrownSize(8 + random.nextInt(4));
            return birch;
        }
        var oak = new TreeRTGQuercusRobur();
        oak.setBranchBlock(Blocks.OAK_WOOD.defaultBlockState());
        oak.setLeafChoice(RainforestTrees::floweringOak);
        oak.setTrunkSize(4 + random.nextInt(4));
        oak.setCrownSize(9 + random.nextInt(4));
        return oak;
    }
}
