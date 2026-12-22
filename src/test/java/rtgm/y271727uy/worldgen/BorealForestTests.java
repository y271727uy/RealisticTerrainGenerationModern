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
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.feature.GenerationFeatureWorld;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.feature.tree.BorealForestTrees;
import rtgm.y271727uy.worldgen.feature.tree.TreeReplacement;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BorealForestTests {
    @GameTest(template = "empty")
    public static void borealSpecies(GameTestHelper helper) {
        var noise = ((ClimateRidges) helper.getLevel().getChunkSource().randomState().sampler().weirdness()).noise();
        var chunk = new ChunkPos(-660, 464);
        var autumn = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation("biomesoplenty", "yellow_autumn_leaves"))
                .orElse(Blocks.BIRCH_LEAVES);
        record Sample(double choice, Block log, Block leaves) {}
        for (var sample : List.of(new Sample(0.45, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES),
                new Sample(0.9, Blocks.BIRCH_LOG, autumn), new Sample(0.95, Blocks.OAK_LOG, Blocks.OAK_LEAVES))) {
            var region = TreePortTests.flatRegion(helper, chunk, 64);
            var world = new GenerationFeatureWorld(region);
            var random = new Random(123) {
                @Override public double nextDouble() { return sample.choice(); }
            };
            BorealForestTrees.decorate(world, noise, random, chunk, false);
            world.finishLeaves();
            boolean log = false, leaves = false;
            for (var pos : BlockPos.betweenClosed(chunk.getMinBlockX(), 64, chunk.getMinBlockZ(),
                    chunk.getMaxBlockX() + 16, 104, chunk.getMaxBlockZ() + 16)) {
                var block = region.getBlockState(pos);
                log |= block.is(sample.log());
                leaves |= block.is(sample.leaves());
            }
            helper.assertTrue(log && leaves, "Wrong boreal timber or foliage at weight boundary " + sample.choice());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void borealBorderAndChain(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var noise = ((ClimateRidges) level.getChunkSource().randomState().sampler().weirdness()).noise();
        for (var chunk : List.of(new ChunkPos(-660, 464), new ChunkPos(-612, 520))) {
            boolean border = chunk.x == -660;
            var profile = border ? RealisticBiomes.BOREAL_BORDER : RealisticBiomes.BOREAL_CHAIN;
            helper.assertTrue(DecorationLayout.weights(noise.layout(), chunk)[profile.index()] >= 1f, "Wrong boreal anchor");
            var region = TreePortTests.flatRegion(helper, chunk, 64);
            var origin = chunk.getMiddleBlockPosition(65);
            helper.assertTrue(TreeReplacement.replaces(region, generator, origin, rtgm.y271727uy.worldgen.biome.VanillaVegetation.TREES) == border, "Wrong native takeover in " + profile);
            var world = new GenerationFeatureWorld(region);
            RtgDecorationPipeline.decorate(world, noise, chunk, false);
            boolean timber = BlockPos.betweenClosedStream(chunk.getMinBlockX(), 64, chunk.getMinBlockZ(),
                    chunk.getMaxBlockX() + 16, 100, chunk.getMaxBlockZ() + 16)
                    .anyMatch(pos -> region.getBlockState(pos).is(BlockTags.LOGS));
            helper.assertTrue(timber == border, "Wrong weighted tree batch in " + profile);
        }
        helper.succeed();
    }
}
