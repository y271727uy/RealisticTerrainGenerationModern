package rtgm.y271727uy.worldgen;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.feature.GenerationFeatureWorld;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.feature.tree.RainforestTrees;
import rtgm.y271727uy.worldgen.feature.tree.TreeRTGBetulaPopulifolia;
import rtgm.y271727uy.worldgen.feature.tree.TreeReplacement;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RainforestTests {
    @GameTest(template = "empty")
    public static void grayBirchGeometry(GameTestHelper helper) throws Exception {
        // Unmodified RTGC TreeRTGBetulaPopulifolia, BlockCenteredPresence and SkylightTracker.
        record Sample(int scenario, String digest, long next) {}
        for (var sample : List.of(
                new Sample(0, "0e6ae034f6be98572502c7982380580e2ce424fced16cc341e0cd84374d3f0f1", 3149092806866409834L),
                new Sample(1, "78728e69ff5ca03fbdafa0a305622bfa4f999ecde3a4ac0ac2d0efdfd7acb230", 3149092806866409834L),
                new Sample(2, "d7387344e6a2361322d6cb98a0b6aa8651796f0ec419f66203712a87a73702df", -6448666179945804974L),
                new Sample(5, "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", -6519408338692630574L))) {
            var tree = new TreeRTGBetulaPopulifolia();
            tree.setTrunkSize(5);
            tree.setCrownSize(10);
            var random = new Random(1234);
            var world = new TreePortTests.TreeWorld(sample.scenario(), 64, -7, 11, 256);
            boolean grew = tree.generate(world, random, new BlockPos(-7, 65, 11));
            helper.assertTrue(grew == (sample.scenario() != 5) && world.digest().equals(sample.digest())
                    && random.nextLong() == sample.next(), "Gray birch differed from RTGC in scenario " + sample.scenario());
        }
        helper.succeed();
    }

    private static Block optional(String name, Block fallback) {
        return BuiltInRegistries.BLOCK.getOptional(new ResourceLocation("biomesoplenty", name)).orElse(fallback);
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void naturalRainforestCanopy(GameTestHelper helper) {
        var level = helper.getLevel();
        var noise = ((ClimateRidges) level.getChunkSource().randomState().sampler().weirdness()).noise();
        var flower = optional("flowering_oak_leaves", Blocks.FLOWERING_AZALEA_LEAVES);
        var anchor = new ChunkPos(-500, -576);
        var cursor = new BlockPos.MutableBlockPos();
        for (int cx = anchor.x; cx <= anchor.x + 1; cx++) {
            for (int cz = anchor.z; cz <= anchor.z + 1; cz++) {
                var chunk = level.getChunk(cx, cz, ChunkStatus.FEATURES, true);
                var area = chunk.getPos();
                var columns = noise.columns(area.getMinBlockX(), area.getMinBlockZ());
                for (int x = area.getMinBlockX(); x <= area.getMaxBlockX(); x++) {
                    for (int z = area.getMinBlockZ(); z <= area.getMaxBlockZ(); z++) {
                        int ground = (int) columns.height(x, z);
                        for (int y = ground + 4; y <= ground + 24; y++) {
                            if (chunk.getBlockState(cursor.set(x, y, z)).is(flower)) {
                                helper.succeed();
                                return;
                            }
                        }
                    }
                }
            }
        }
        helper.fail("Missing flowering foliage in the naturally generated rainforest canopy");
    }

    @GameTest(template = "empty")
    public static void rainforestSpecies(GameTestHelper helper) {
        var noise = ((ClimateRidges) helper.getLevel().getChunkSource().randomState().sampler().weirdness()).noise();
        var chunk = new ChunkPos(-500, -576);
        var flower = optional("flowering_oak_leaves", Blocks.FLOWERING_AZALEA_LEAVES);
        record Sample(int weight, Block wood, Block leaf, boolean persistent) {}
        for (var sample : List.of(
                new Sample(1, Blocks.JUNGLE_WOOD, Blocks.JUNGLE_LEAVES, true),
                new Sample(2, optional("palm_log", Blocks.JUNGLE_LOG), optional("palm_leaves", Blocks.JUNGLE_LEAVES), true),
                new Sample(4, Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, false),
                new Sample(7, Blocks.DARK_OAK_LOG, flower, false),
                new Sample(12, Blocks.OAK_LOG, flower, false))) {
            var region = TreePortTests.flatRegion(helper, chunk, 64);
            var world = new GenerationFeatureWorld(region);
            Random random = new Random(0) {
                @Override public double nextDouble() { return sample.weight() / 13d; }
            };
            RainforestTrees.decorate(world, noise, random, chunk, false);
            world.finishLeaves();
            boolean wood = false, leaf = false;
            for (var pos : BlockPos.betweenClosed(chunk.getMinBlockX(), 65, chunk.getMinBlockZ(),
                    chunk.getMaxBlockX() + 16, 96, chunk.getMaxBlockZ() + 16)) {
                var state = region.getBlockState(pos);
                wood |= state.is(sample.wood());
                leaf |= state.is(sample.leaf()) && state.getValue(LeavesBlock.PERSISTENT) == sample.persistent();
            }
            helper.assertTrue(wood && leaf, "Missing wood or foliage at rainforest weight " + sample.weight());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rainforestBorderAndChain(GameTestHelper helper) {
        var level = helper.getLevel();
        var noise = ((ClimateRidges) level.getChunkSource().randomState().sampler().weirdness()).noise();
        var flower = optional("flowering_oak_leaves", Blocks.FLOWERING_AZALEA_LEAVES);
        for (var chunk : List.of(new ChunkPos(-500, -576), new ChunkPos(-692, -472))) {
            boolean border = chunk.x == -500;
            var profile = border ? RealisticBiomes.RAINFOREST_BORDER : RealisticBiomes.RAINFOREST_CHAIN;
            helper.assertTrue(DecorationLayout.weights(noise.layout(), chunk)[profile.index()] >= 1f, "Wrong rainforest anchor");
            var region = TreePortTests.flatRegion(helper, chunk, 64);
            helper.assertTrue(TreeReplacement.replaces(region, level.getChunkSource().getGenerator(),
                    chunk.getMiddleBlockPosition(65), rtgm.y271727uy.worldgen.biome.VanillaVegetation.TREES) == border, "Wrong rainforest takeover");
            var world = new GenerationFeatureWorld(region);
            RtgDecorationPipeline.decorate(world, noise, chunk, false);
            boolean shrub = false, timber = false;
            for (var pos : BlockPos.betweenClosed(chunk.getMinBlockX(), 64, chunk.getMinBlockZ(),
                    chunk.getMaxBlockX() + 16, 96, chunk.getMaxBlockZ() + 16)) {
                var state = region.getBlockState(pos);
                shrub |= pos.getY() < 68 && state.is(flower);
                timber |= pos.getY() > 70 && state.is(BlockTags.LOGS);
            }
            helper.assertTrue(shrub == border && timber == border, "Wrong rainforest tree or shrub collection for " + profile);
        }
        helper.succeed();
    }
}
