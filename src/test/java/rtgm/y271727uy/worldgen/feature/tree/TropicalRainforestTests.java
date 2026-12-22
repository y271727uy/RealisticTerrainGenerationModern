package rtgm.y271727uy.worldgen.feature.tree;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.ClimateRidges;
import rtgm.y271727uy.worldgen.TreePortTests;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.feature.GenerationFeatureWorld;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class TropicalRainforestTests {
    @GameTest(template = "empty")
    public static void tropicalCrownGeometry(GameTestHelper helper) throws Exception {
        // RTGC's original tree, branch and light algorithms with identical oak states for trunks and branches.
        record Sample(boolean mahogany, int terrain, int crown, String digest, long next) {}
        for (var sample : List.of(
                new Sample(true, 0, 6, "4408b2740a3a579e1e40c86bdc879ce925e83ca3620ebd242d7edf51dea65297", 3669284781355313437L),
                new Sample(true, 2, 8, "1d5abbb81e3c23185105893d03773430c1e985615f419968cb2c425f78fd896f", -6441935639314023416L),
                new Sample(false, 0, 6, "40606777b42e3f4926bb8fc3c2c0d4f3c945f88ece0bec1c656f6c2a3d3055d4", 7701511631760142711L),
                new Sample(false, 2, 8, "0a08c932a44077413ba4458f1066b29aae35b2fa3dcf03a8bc6a5cdc006912fc", 6987289320225035172L))) {
            TreeRTG tree = sample.mahogany() ? new MahoganyTree() : new MediumEucalyptusTree();
            tree.setTrunkSize(13);
            tree.setCrownSize(sample.crown());
            var world = new TreePortTests.TreeWorld(sample.terrain(), 64, -7, 11, 256);
            var random = new Random(1234L + sample.crown());
            helper.assertTrue(tree.generate(world, random, new BlockPos(-7, 65, 11)), "Tree did not grow");
            helper.assertTrue(world.digest().equals(sample.digest()) && random.nextLong() == sample.next(),
                    "Block layout or random stream differed from RTGC for " + sample);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tropicalSpeciesAndTakeover(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var noise = ((ClimateRidges) level.getChunkSource().randomState().sampler().weirdness()).noise();
        var border = new ChunkPos(-512, -568);
        var chain = new ChunkPos(-648, 600);
        helper.assertTrue(DecorationLayout.weights(noise.layout(), border)[RealisticBiomes.TROPICAL_RAINFOREST_BORDER.index()] >= 1f
                        && DecorationLayout.weights(noise.layout(), chain)[RealisticBiomes.TROPICAL_RAINFOREST_CHAIN.index()] >= 1f,
                "Wrong tropical rainforest anchors");
        for (var site : List.of(border, chain)) {
            var region = TreePortTests.flatRegion(helper, site, 64);
            helper.assertTrue(TreeReplacement.replaces(region, generator, site.getMiddleBlockPosition(65), rtgm.y271727uy.worldgen.biome.VanillaVegetation.TREES) == site.equals(border),
                    "Unexpected native tree forwarding at " + site);
        }

        record Species(int weight, Block log, Block leaves) {}
        for (var species : List.of(
                new Species(5, optional("mahogany_log", Blocks.JUNGLE_LOG), optional("mahogany_leaves", Blocks.JUNGLE_LEAVES)),
                new Species(11, Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES),
                new Species(15, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES),
                new Species(17, Blocks.OAK_LOG, optional("eucalyptus_leaves", Blocks.OAK_LEAVES)))) {
            var region = TreePortTests.flatRegion(helper, border, 64);
            var world = new GenerationFeatureWorld(region);
            var random = new Random(0) {
                private boolean choose = true;

                @Override public int nextInt(int bound) { return bound == 3 ? 0 : super.nextInt(bound); }
                @Override public double nextDouble() {
                    if (!choose) return super.nextDouble();
                    choose = false;
                    return species.weight() / 18d;
                }
            };
            RainforestTrees.decorateTropical(world, noise, random, border, false);
            boolean trunk = false, leaf = false;
            for (var pos : BlockPos.betweenClosed(border.getMinBlockX(), 72, border.getMinBlockZ(),
                    border.getMaxBlockX() + 16, 96, border.getMaxBlockZ() + 16)) {
                var state = region.getBlockState(pos);
                trunk |= state.is(species.log());
                leaf |= state.is(species.leaves());
            }
            helper.assertTrue(trunk && leaf, "Missing tropical wood or foliage at weight " + species.weight());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void naturalTropicalRainforest(GameTestHelper helper) {
        var level = helper.getLevel();
        var noise = ((ClimateRidges) level.getChunkSource().randomState().sampler().weirdness()).noise();
        var mahogany = optional("mahogany_wood", Blocks.JUNGLE_WOOD);
        var cursor = new BlockPos.MutableBlockPos();
        for (int cx = -512; cx <= -510; cx++) {
            for (int cz = -568; cz <= -566; cz++) {
                var chunk = level.getChunk(cx, cz, ChunkStatus.FEATURES, true);
                var area = chunk.getPos();
                var columns = noise.columns(area.getMinBlockX(), area.getMinBlockZ());
                for (int x = area.getMinBlockX(); x <= area.getMaxBlockX(); x++) {
                    for (int z = area.getMinBlockZ(); z <= area.getMaxBlockZ(); z++) {
                        int ground = (int) columns.height(x, z);
                        for (int y = ground + 10; y <= ground + 25; y++) {
                            if (chunk.getBlockState(cursor.set(x, y, z)).is(mahogany)) {
                                helper.succeed();
                                return;
                            }
                        }
                    }
                }
            }
        }
        helper.fail("No mahogany branches found in the naturally generated tropical rainforest");
    }

    private static Block optional(String name, Block fallback) {
        return BuiltInRegistries.BLOCK.getOptional(new ResourceLocation("biomesoplenty", name)).orElse(fallback);
    }
}
