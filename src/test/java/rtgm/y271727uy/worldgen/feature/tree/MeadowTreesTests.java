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
public final class MeadowTreesTests {
    @GameTest(template = "empty")
    public static void meadowUsesFractionalTreeBudget(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var noise = ((ClimateRidges) level.getChunkSource().randomState().sampler().weirdness()).noise();
        var meadow = new ChunkPos(-632, 496);
        helper.assertTrue(DecorationLayout.weights(noise.layout(), meadow)[RealisticBiomes.MEADOW_BORDER.index()] >= 1f,
                "Wrong meadow anchor");
        float frequency = noise.simplexInstance(9).noise2f((meadow.getMinBlockX() + 8) / 837f,
                (meadow.getMinBlockZ() + 8) / 837f) * 0.5f + 0.5f;
        helper.assertTrue(frequency > 0f && frequency < 1f, "The meadow anchor must exercise a fractional batch");

        record Species(double choice, Block log, Block leaves) {}
        for (var species : List.of(
                new Species(0.4, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES),
                new Species(0.7, fir("fir_log", Blocks.SPRUCE_LOG), fir("fir_leaves", Blocks.SPRUCE_LEAVES)),
                new Species(0.9, Blocks.OAK_LOG, Blocks.OAK_LEAVES))) {
            var region = TreePortTests.flatRegion(helper, meadow, 64);
            helper.assertTrue(TreeReplacement.replaces(region, generator, meadow.getMiddleBlockPosition(65), rtgm.y271727uy.worldgen.biome.VanillaVegetation.TREES),
                    "The meadow should select its own tree collection");
            var random = new Random(321) {
                private boolean choose = true;
                private int floats;

                @Override public double nextDouble() {
                    if (!choose) return super.nextDouble();
                    choose = false;
                    return species.choice();
                }

                @Override public float nextFloat() {
                    return switch (++floats) {
                        case 1, 2, 3 -> 0.5f;
                        case 4 -> 0f; // Accept the positive area budget at this test site.
                        default -> super.nextFloat();
                    };
                }
            };
            MeadowTrees.decorate(new rtgm.y271727uy.worldgen.biome.DecorationContext(new GenerationFeatureWorld(region), noise, random, meadow, false, -1f));
            boolean log = false, leaves = false;
            for (var pos : BlockPos.betweenClosed(meadow.getMinBlockX(), 65, meadow.getMinBlockZ(),
                    meadow.getMaxBlockX() + 16, 95, meadow.getMaxBlockZ() + 16)) {
                var state = region.getBlockState(pos);
                log |= state.is(species.log());
                leaves |= state.is(species.leaves());
            }
            helper.assertTrue(log && leaves, "No meadow timber or foliage for choice " + species.choice());
        }
        helper.succeed();
    }

    private static Block fir(String key, Block fallback) {
        return BuiltInRegistries.BLOCK.getOptional(new ResourceLocation("biomesoplenty", key)).orElse(fallback);
    }
}
