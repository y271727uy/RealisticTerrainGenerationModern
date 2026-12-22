package rtgm.y271727uy.worldgen;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.feature.DecorationSurface;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.feature.tree.OldGrowthTaigaTrees;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OldGrowthTaigaPortTests {
    /** The probe replays vegetation only; a pond would remove the ground below it. */
    private static final DecorationSettings WITHOUT_PONDS = new DecorationSettings(false, List.of(),
            new LakeSettings(false, 10, false, 80), TreeDensitySettings.DEFAULT, DungeonSettings.DEFAULT, true, true, true);
    private static final Set<RealisticBiome> DECORATED_PROFILES = Set.of(RealisticBiomes.PLAINS, RealisticBiomes.BEACH,
            RealisticBiomes.TAIGA, RealisticBiomes.TAIGA_MOUNTAINS, RealisticBiomes.SNOWY_TAIGA,
            RealisticBiomes.OLD_GROWTH_PINE_TAIGA, RealisticBiomes.OLD_GROWTH_SPRUCE_TAIGA);

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamOldGrowthTrees(GameTestHelper helper) throws Exception {
        int rows = 0;
        Set<Integer> generatedChoices = new HashSet<>();
        try (var reader = ShrubPortTests.fixture("/rtgc-old-growth-golden.tsv")) {
            for (String line; (line = reader.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] row = line.split("\t");
                long seed = Long.parseLong(row[0]);
                Random random = new Random(seed);
                var world = new TreePortTests.TreeWorld(0, Integer.parseInt(row[2]), -32, 16, 256);
                OldGrowthTaigaTrees.decorate(world, random, new ChunkPos(-2, 1), Boolean.parseBoolean(row[3]),
                        Float.parseFloat(row[1]));
                helper.assertTrue(world.changed.size() == Integer.parseInt(row[4])
                        && spruceAwareDigest(world).equals(row[5]), "Old-growth tree batch differs: " + line);
                helper.assertTrue(random.nextLong() == Long.parseLong(row[6]), "Old-growth tree RNG differs: " + line);
                if (!world.changed.isEmpty()) generatedChoices.add(new Random(seed).nextInt(12));
                rows++;
            }
        }
        helper.assertTrue(rows == 768 && generatedChoices.stream().anyMatch(i -> i < 8)
                && generatedChoices.stream().anyMatch(i -> i >= 8 && i < 10)
                && generatedChoices.stream().anyMatch(i -> i >= 10), "Old-growth fixture missed a split branch");
        helper.succeed();
    }

    private static String spruceAwareDigest(TreePortTests.TreeWorld world) throws Exception {
        // Legacy all-bark logs have axis NONE, modern wood blocks keep their bark on all faces.
        StringBuilder encoded = new StringBuilder();
        world.changed.forEach((key, block) -> {
            encoded.append(key).append('=');
            if (block.is(Blocks.OAK_WOOD) || block.is(Blocks.SPRUCE_WOOD)) {
                encoded.append(block.is(Blocks.OAK_WOOD) ? "oak_log:none" : "spruce_log:none");
            } else {
                encoded.append(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block.getBlock()).getPath());
                if (block.hasProperty(RotatedPillarBlock.AXIS)) {
                    encoded.append(':').append(block.getValue(RotatedPillarBlock.AXIS).getName());
                }
            }
            encoded.append(';');
        });
        return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(encoded.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void modernOldGrowthCollections(GameTestHelper helper) throws Exception {
        var level = helper.getLevel();
        var state = level.getChunkSource().randomState();
        var noise = ((ClimateRidges) state.sampler().weirdness()).noise();
        var generator = level.getChunkSource().getGenerator();
        var config = (TreeConfiguration) level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(TreeFeatures.OAK).config();
        for (RealisticBiome profile : List.of(RealisticBiomes.OLD_GROWTH_PINE_TAIGA, RealisticBiomes.OLD_GROWTH_SPRUCE_TAIGA)) {
            boolean pine = profile == RealisticBiomes.OLD_GROWTH_PINE_TAIGA;
            ChunkPos selected = null;
            int isolatedCollections = 0, generatingChunks = 0;
            BoulderPortTests.FixtureWorld expected = null;
            // Scan the bound world seed. The coarse layout fixture has no pine row for some seeds.
            for (int x = -640; x <= 640 && selected == null; x += 8) {
                for (int z = -640; z <= 640; z += 8) {
                    var candidate = new ChunkPos(x, z);
                    int bx = candidate.getMinBlockX() + 8, bz = candidate.getMinBlockZ() + 8;
                    if (noise.layout().profileAt(bx, bz) != profile) continue;
                    float[] weights = DecorationLayout.weights(noise.layout(), candidate);
                    // Only one migrated collection may write the tested features.
                    if (weights[profile.index()] == 0 || RealisticBiomes.all().stream().anyMatch(
                            other -> other != profile && weights[other.index()] > 0 && (DECORATED_PROFILES.contains(other)
                                    || other.id().getPath().startsWith("bop/")))) continue;
                    isolatedCollections++;
                    var probe = new BoulderPortTests.FixtureWorld(0, 64, bx, bz);
                    RtgDecorationPipeline.decorate(probe, noise, candidate, false);
                    boolean generated = pine ? probe.changed.values().stream().anyMatch(b -> b.is(BlockTags.LEAVES))
                            && probe.changed.values().stream().anyMatch(b -> b.is(Blocks.MOSSY_COBBLESTONE))
                            : probe.changed.values().stream().anyMatch(b -> b.is(Blocks.SPRUCE_LOG)
                                    && b.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y);
                    if (!generated) continue;
                    generatingChunks++;
                    if (noise.columns(bx, bz).surface(bx, bz) != profile
                            || noise.rivers().carving(bx, bz) < -0.8f) continue;
                    selected = candidate;
                    expected = probe;
                    break;
                }
            }
            helper.assertTrue(selected != null, "Missing generating old-growth anchor for " + profile
                    + " (isolated=" + isolatedCollections + ", generating=" + generatingChunks + ')');
            var region = TreePortTests.flatRegion(helper, selected, 64);
            var origin = new BlockPos(selected.getMinBlockX() + 8, 65, selected.getMinBlockZ() + 8);
            var nativeRegion = TreePortTests.flatRegion(helper, selected, 64);
            helper.assertTrue(Feature.TREE.place(new FeaturePlaceContext<>(Optional.empty(), nativeRegion,
                    generator, RandomSource.create(2), origin, config)), "Native tree rejected in " + profile);
            RtgDecorationPipeline.decorate(region, region.getChunk(selected.x, selected.z),
                    level.structureManager().forWorldGenRegion(region), state, WITHOUT_PONDS);
            for (var entry : expected.changed.entrySet()) {
                String[] xyz = entry.getKey().split(",");
                var pos = new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
                var actual = region.getBlockState(pos);
                var wanted = entry.getValue();
                helper.assertTrue(wanted.is(BlockTags.LEAVES) ? wanted.getBlock() == actual.getBlock()
                        : wanted.equals(actual), profile + " changed decoration at " + pos + ": " + wanted + " -> " + actual);
                if (!pine) helper.assertTrue(actual.is(Blocks.SPRUCE_LOG), "Extra decoration in old-growth spruce taiga");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void oldGrowthMushroomAndPumpkinPatches(GameTestHelper helper) {
        var noise = ((ClimateRidges) helper.getLevel().getChunkSource().randomState().sampler().weirdness()).noise();
        var chunk = new ChunkPos(0, 0);
        Set<Direction> facing = new HashSet<>();
        Set<net.minecraft.world.level.block.Block> mushrooms = new HashSet<>();
        for (int seed = 0; seed < 256 && (facing.size() < 4 || mushrooms.size() < 2); seed++) {
            var open = new BoulderPortTests.FixtureWorld(0, 64, 8, 8);
            var podzol = new BoulderPortTests.FixtureWorld(0, 64, 8, 8);
            podzol.groundOverride = Blocks.PODZOL.defaultBlockState();
            // Village blocks the fixed tree/shrub batches. Plants still run in the open.
            RealisticBiomes.OLD_GROWTH_PINE_TAIGA.decorate(new DecorationContext(new DecorationSurface(open, chunk), noise, new Random(seed), chunk, true, 0f));
            RealisticBiomes.OLD_GROWTH_PINE_TAIGA.decorate(new DecorationContext(new DecorationSurface(podzol, chunk), noise, new Random(seed), chunk, true, 0f));
            for (var entry : open.changed.entrySet()) {
                var block = entry.getValue();
                helper.assertTrue(!block.is(Blocks.BROWN_MUSHROOM) && !block.is(Blocks.RED_MUSHROOM),
                        "Mushroom generated on unshaded grass");
                if (block.is(Blocks.CARVED_PUMPKIN)) {
                    helper.assertTrue(entry.getKey().split(",")[1].equals("65"), "Pumpkin floated above its support");
                    facing.add(block.getValue(CarvedPumpkinBlock.FACING));
                }
            }
            for (var block : podzol.changed.values()) {
                if (block.is(Blocks.BROWN_MUSHROOM) || block.is(Blocks.RED_MUSHROOM)) mushrooms.add(block.getBlock());
                helper.assertTrue(!block.is(Blocks.CARVED_PUMPKIN), "Pumpkin spawned on podzol");
            }
        }
        helper.assertTrue(facing.size() == 4 && mushrooms.size() == 2, "Missing legacy plant variants");
        helper.succeed();
    }
}
