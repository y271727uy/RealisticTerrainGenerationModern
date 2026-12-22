package rtgm.y271727uy.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.feature.tree.TreeDensityLimiter;
import rtgm.y271727uy.worldgen.feature.tree.TreeRTGAcaciaAbyssinica;
import rtgm.y271727uy.worldgen.feature.tree.VariableTree;
import rtgm.y271727uy.worldgen.feature.tree.WorldGenSavannaTreeRTG;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class SavannaPortTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamAbyssinicaShapes(GameTestHelper helper) throws Exception {
        int rows = 0;
        try (var fixture = ShrubPortTests.fixture("/rtgc-abyssinica-golden.tsv")) {
            for (String line; (line = fixture.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] row = line.split("\t");
                var random = new Random(Long.parseLong(row[0]));
                var tree = new TreeRTGAcaciaAbyssinica(Boolean.parseBoolean(row[1]));
                tree.setTreeSize(Integer.parseInt(row[2]), random);
                tree.setNoLeaves(Boolean.parseBoolean(row[3]));
                int x = Integer.parseInt(row[5]), z = -1 - x;
                var world = new TreePortTests.TreeWorld(Integer.parseInt(row[4]), 64, x, z, 256);
                boolean placed = tree.generate(world, random, new BlockPos(x, 65, z));
                helper.assertTrue(tree.getTrunkSize() == Integer.parseInt(row[6]) && tree.getCrownSize() == Integer.parseInt(row[7])
                                && placed == Boolean.parseBoolean(row[8]) && world.changed.size() == Integer.parseInt(row[9])
                                && world.digest().equals(row[10]) && random.nextLong() == Long.parseLong(row[11]),
                        "Flat-top acacia geometry differs: " + line + " writes=" + world.changed.size() + " " + world.digest());
                rows++;
            }
        }
        helper.assertTrue(rows == 576, "Incomplete Abyssinica fixture");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamVariableAcacias(GameTestHelper helper) throws Exception {
        int rows = 0;
        var tree = VariableTree.savanna();
        try (var fixture = ShrubPortTests.fixture("/rtgc-variable-acacia-golden.tsv")) {
            for (String line; (line = fixture.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] row = line.split("\t");
                var random = new Random(Long.parseLong(row[0]));
                int y = Integer.parseInt(row[2]);
                var world = new TreePortTests.TreeWorld(0, y - 1, -16, 15, 256);
                var budget = new TreeDensityLimiter(Float.parseFloat(row[3]));
                tree.generate(world, random, Float.parseFloat(row[1]), new BlockPos(-16, y, 15), budget);
                helper.assertTrue(Float.floatToIntBits(budget.remaining()) == Integer.parseUnsignedInt(row[4], 16)
                                && budget.treesSoFar == Integer.parseInt(row[5])
                                && world.changed.size() == Integer.parseInt(row[6])
                                && world.digest().equals(row[7]) && random.nextLong() == Long.parseLong(row[8]),
                        "Variable acacia selection or budget differs: " + line + " writes=" + world.changed.size()
                                + " " + world.digest());
                rows++;
            }
        }
        helper.assertTrue(rows == 449, "Incomplete variable acacia fixture");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void upstreamVanillaSavannaTree(GameTestHelper helper) throws Exception {
        int rows = 0;
        try (var fixture = ShrubPortTests.fixture("/rtgc-savanna-tree-golden.tsv")) {
            for (String line; (line = fixture.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] row = line.split("\t");
                var random = new Random(Long.parseLong(row[1]));
                int top = Integer.parseInt(row[2]), scenario = Integer.parseInt(row[3]), x = Integer.parseInt(row[4]);
                var origin = new BlockPos(x, top + 1, -1 - x);
                var world = new AridPortTests.LegacyWorld(true, top, scenario, origin);
                boolean placed = WorldGenSavannaTreeRTG.generate(world, random, origin);
                helper.assertTrue(placed == Boolean.parseBoolean(row[5]) && world.changes.size() == Integer.parseInt(row[6])
                                && world.digest().equals(row[7]) && random.nextLong() == Long.parseLong(row[8]),
                        "Legacy vanilla savanna tree differs: " + line + " writes=" + world.changes.size()
                                + " " + world.digest());
                rows++;
            }
        }
        helper.assertTrue(rows == 256, "Incomplete legacy vanilla savanna tree fixture");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void modernSavannaDecoration(GameTestHelper helper) {
        var level = helper.getLevel();
        var randomState = level.getChunkSource().randomState();
        var noise = ((ClimateRidges) randomState.sampler().weirdness()).noise();
        var rtgm = level.getChunkSource().getGenerator();
        var normal = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).overworld().orElseThrow().generator();
        var registry = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        for (var profile : new RealisticBiome[]{RealisticBiomes.SAVANNA, RealisticBiomes.WINDSWEPT_SAVANNA, RealisticBiomes.SAVANNA_PLATEAU}) {
            ChunkPos chunk = findDecoratedChunk(noise, profile);
            helper.assertTrue(chunk != null, "No generating site for " + profile);
            var region = TreePortTests.flatRegion(helper, chunk, 64);
            int bx = chunk.getMinBlockX(), bz = chunk.getMinBlockZ();
            var origin = new BlockPos(bx + 8, 65, bz + 8);
            for (var key : java.util.List.of(VegetationFeatures.TREES_SAVANNA, VegetationFeatures.FLOWER_DEFAULT,
                    VegetationFeatures.PATCH_GRASS, VegetationFeatures.PATCH_TALL_GRASS)) {
                var feature = registry.getOrThrow(key);
                helper.assertTrue(!feature.place(region, rtgm, RandomSource.create(1), origin),
                        "Native vegetation still ran for " + profile + ": " + key.location());
                var normalRegion = TreePortTests.flatRegion(helper, chunk, 64);
                helper.assertTrue(feature.place(normalRegion, normal, RandomSource.create(1), origin),
                        "Normal world lost " + key.location());
            }
            var customTreeRegion = TreePortTests.flatRegion(helper, chunk, 64);
            helper.assertTrue(registry.getOrThrow(TreeFeatures.ACACIA).place(customTreeRegion, rtgm, RandomSource.create(1), origin),
                    "A direct tree placement outside the native selector was disabled");
            RtgDecorationPipeline.decorate(region, region.getChunk(chunk.x, chunk.z),
                    level.structureManager().forWorldGenRegion(region), randomState);
            boolean acacia = false, tallGrass = false, cactus = false;
            for (int dx = -16; dx < 32; dx++) for (int dz = -16; dz < 32; dz++) {
                for (int y = 63; y <= 86; y++) {
                    var pos = new BlockPos(bx + dx, y, bz + dz);
                    var state = region.getBlockState(pos);
                    acacia |= state.is(Blocks.ACACIA_LOG);
                    cactus |= state.is(Blocks.CACTUS);
                    if (state.is(Blocks.TALL_GRASS) && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER) {
                        var above = region.getBlockState(pos.above());
                        helper.assertTrue(above.is(Blocks.TALL_GRASS) && above.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER,
                                "A lower grass half was orphaned");
                        tallGrass = true;
                    }
                }
            }
            helper.assertTrue(acacia && tallGrass,
                    "Savanna vegetation did not reach " + profile + ": acacia=" + acacia + ", tall grass=" + tallGrass);
            if (profile == RealisticBiomes.SAVANNA_PLATEAU) helper.assertTrue(cactus, "Plateau cactus pass did not run");
        }
        helper.succeed();
    }

    private static ChunkPos findDecoratedChunk(TerrainNoise noise, RealisticBiome profile) {
        for (int x = -640; x <= 640; x += 8) for (int z = -640; z <= 640; z += 8) {
            var chunk = new ChunkPos(x, z);
            int bx = chunk.getMinBlockX() + 8, bz = chunk.getMinBlockZ() + 8;
            if (noise.layout().profileAt(bx, bz) != profile
                    || DecorationLayout.weights(noise.layout(), chunk)[profile.index()] < 1f
                    || noise.rivers().carving(bx, bz) < -0.8f
                    || noise.columns(bx, bz).surface(bx, bz) != profile) continue;
            var preview = new BoulderPortTests.FixtureWorld(0, 64, bx, bz);
            RtgDecorationPipeline.decorate(preview, noise, chunk, false);
            boolean acacia = preview.changed.values().stream().anyMatch(s -> s.is(Blocks.ACACIA_LOG));
            boolean grass = preview.changed.values().stream().anyMatch(s -> s.is(Blocks.TALL_GRASS));
            boolean cactus = preview.changed.values().stream().anyMatch(s -> s.is(Blocks.CACTUS));
            if (acacia && grass && (profile != RealisticBiomes.SAVANNA_PLATEAU || cactus)) return chunk;
        }
        return null;
    }
}
