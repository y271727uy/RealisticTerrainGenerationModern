package rtgm.y271727uy.worldgen;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.feature.tree.TreeDensityLimiter;
import rtgm.y271727uy.worldgen.feature.tree.TreeMaterials;
import rtgm.y271727uy.worldgen.feature.tree.VariableTree;
import rtgm.y271727uy.worldgen.feature.tree.WoodlandTrees;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WoodlandPortTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamWoodlandTrees(GameTestHelper helper) throws Exception {
        int geometries = 0, choices = 0;
        try (var fixture = ShrubPortTests.fixture("/rtgc-woodland-golden.tsv")) {
            for (String line; (line = fixture.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] fields = line.split("\t");
                var materials = TreeMaterials.valueOf(fields[0]);
                var random = new Random(Long.parseLong(fields[2]));
                int height = Integer.parseInt(fields[4]);
                var world = new VariableTaigaTests.RecordedWorld(height);
                var budget = new TreeDensityLimiter(Float.parseFloat(fields[5]));
                VariableTree.woodland(materials, Boolean.parseBoolean(fields[1])).generate(world, random,
                        Float.parseFloat(fields[3]), new BlockPos(-16, height, 15), budget);
                helper.assertTrue(Float.floatToIntBits(budget.remaining()) == Integer.parseUnsignedInt(fields[6], 16)
                        && budget.treesSoFar == Integer.parseInt(fields[7]), "Woodland area budget differs: " + line);
                helper.assertTrue(world.nativeCall.equals(fields[8]), "Woodland fallback differs: " + line);
                helper.assertTrue(world.base.changed.size() == Integer.parseInt(fields[9])
                        && world.digest().equals(fields[10]), "Woodland tree geometry differs: " + line);
                helper.assertTrue(random.nextLong() == Long.parseLong(fields[11]), "Woodland random stream differs: " + line);
                geometries++;
            }
        }
        try (var fixture = ShrubPortTests.fixture("/rtgc-woodland-materials-golden.tsv")) {
            for (String line; (line = fixture.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] fields = line.split("\t");
                var random = new Random(Long.parseLong(fields[0]));
                TreeMaterials result = WoodlandTrees.selectMaterials(Float.parseFloat(fields[1]), random,
                        Boolean.parseBoolean(fields[2]));
                helper.assertTrue(result.name().equals(fields[3]) && random.nextLong() == Long.parseLong(fields[4]),
                        "Woodland material redraw differs: " + line);
                choices++;
            }
        }
        helper.assertTrue(geometries == 2160 && choices == 336, "Incomplete woodland fixtures");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void modernWoodlandTakeover(GameTestHelper helper) {
        var level = helper.getLevel();
        var state = level.getChunkSource().randomState();
        var generator = level.getChunkSource().getGenerator();
        var noise = ((ClimateRidges) state.sampler().weirdness()).noise();
        var oak = (TreeConfiguration) level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(TreeFeatures.OAK).config();
        var flowers = (RandomPatchConfiguration) level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(VegetationFeatures.FLOWER_DEFAULT).config();
        for (var profile : List.of(RealisticBiomes.FOREST, RealisticBiomes.BIRCH_FOREST, RealisticBiomes.OLD_GROWTH_BIRCH_FOREST)) {
            ChunkPos selected = null;
            BoulderPortTests.FixtureWorld expected = null;
            for (int x = -640; x <= 640 && selected == null; x += 8) {
                for (int z = -640; z <= 640; z += 8) {
                    var chunk = new ChunkPos(x, z);
                    int bx = chunk.getMinBlockX() + 8, bz = chunk.getMinBlockZ() + 8;
                    if (noise.layout().profileAt(bx, bz) != profile
                            || DecorationLayout.weights(noise.layout(), chunk)[profile.index()] < 1f) continue;
                    if (noise.rivers().carving(bx, bz) < -.8f || noise.columns(bx, bz).surface(bx, bz) != profile) continue;
                    var probe = new BoulderPortTests.FixtureWorld(0, 64, bx, bz);
                    RtgDecorationPipeline.decorate(probe, noise, chunk, false);
                    if (probe.nativeCalled || probe.changed.entrySet().stream().noneMatch(entry ->
                            entry.getValue().is(BlockTags.LOGS) && Integer.parseInt(entry.getKey().split(",")[1]) > 70)) continue;
                    // Generation clips at the neighbouring chunks; the unbounded probe does not.
                    if (probe.changed.keySet().stream().map(key -> key.split(",")).anyMatch(xyz ->
                            Math.abs((Integer.parseInt(xyz[0]) >> 4) - chunk.x) > 1 || Math.abs((Integer.parseInt(xyz[2]) >> 4) - chunk.z) > 1)) continue;
                    selected = chunk;
                    expected = probe;
                    break;
                }
            }
            helper.assertTrue(selected != null, "Missing woodland canopy anchor for " + profile);
            var region = TreePortTests.flatRegion(helper, selected, 64);
            var origin = new BlockPos(selected.getMinBlockX() + 8, 65, selected.getMinBlockZ() + 8);
            helper.assertTrue(!Feature.TREE.place(new FeaturePlaceContext<>(Optional.empty(), region,
                    generator, RandomSource.create(2), origin, oak)), "Vanilla trees still active in " + profile);
            helper.assertTrue(!Feature.FLOWER.place(new FeaturePlaceContext<>(Optional.empty(), region,
                    generator, RandomSource.create(2), origin, flowers)), "Vanilla flowers still active in " + profile);
            RtgDecorationPipeline.decorate(region, region.getChunk(selected.x, selected.z),
                    level.structureManager().forWorldGenRegion(region), state);
            for (var entry : expected.changed.entrySet()) {
                String[] xyz = entry.getKey().split(",");
                var pos = new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
                var actual = region.getBlockState(pos);
                var wanted = entry.getValue();
                helper.assertTrue(wanted.is(BlockTags.LEAVES) ? wanted.getBlock() == actual.getBlock()
                        : wanted.equals(actual), profile + " changed decoration at " + pos
                        + ": expected " + wanted + ", found " + actual);
            }
        }
        helper.succeed();
    }
}
