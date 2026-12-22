package rtgm.y271727uy.worldgen.feature;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.placement.CavePlacements;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.ClimateRidges;
import rtgm.y271727uy.worldgen.DecorationSettings;
import rtgm.y271727uy.worldgen.DungeonSettings;
import rtgm.y271727uy.worldgen.LakeSettings;
import rtgm.y271727uy.worldgen.RtgBiomeSource;
import rtgm.y271727uy.worldgen.TreePortTests;
import rtgm.y271727uy.worldgen.TreeDensitySettings;
import rtgm.y271727uy.worldgen.feature.tree.TreeRTGBetulaPopulifolia;
import rtgm.y271727uy.worldgen.feature.tree.TreeRTGCocosNucifera;
import rtgm.y271727uy.worldgen.feature.tree.TreeReplacement;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DecorationSettingsTests {
    @GameTest(template = "empty")
    public static void barkSettingChangesTrunkMaterial(GameTestHelper helper) {
        var level = helper.getLevel();
        var codec = RtgBiomeSource.CODEC;
        var ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        var original = (RtgBiomeSource) level.getChunkSource().getGenerator().getBiomeSource();
        var json = codec.encodeStart(ops, original).result().orElseThrow().getAsJsonObject();
        helper.assertTrue(!json.has("bark_covered_logs"), "Older presets should retain bark-covered trunks");
        var defaults = codec.parse(ops, json).result().orElseThrow().decorationSettings();
        json.addProperty("bark_covered_logs", false);
        var source = codec.parse(ops, json).result().orElseThrow();
        var saved = codec.encodeStart(ops, source).result().orElseThrow();
        var changed = codec.parse(ops, saved).result().orElseThrow().decorationSettings();

        var chunk = new ChunkPos(0, 0);
        var withBark = new DecorationSurface(new GenerationFeatureWorld(TreePortTests.flatRegion(helper, chunk, 64), defaults), chunk);
        var withoutBark = new DecorationSurface(new GenerationFeatureWorld(TreePortTests.flatRegion(helper, chunk, 64), changed), chunk);
        var pos = new BlockPos(8, 65, 8);
        var palm = new TreeRTGCocosNucifera();
        palm.setTrunkSize(9);
        palm.setCrownSize(8);
        var defaultRandom = new Random(1);
        var changedRandom = new Random(1);
        helper.assertTrue(palm.generate(withBark, defaultRandom, pos), "Default palm placement failed");
        helper.assertTrue(palm.generate(withoutBark, changedRandom, pos), "Palm placement failed when bark was disabled");
        helper.assertTrue(defaultRandom.nextLong() == changedRandom.nextLong(), "Bark changed the generation random stream");
        int logs = 0;
        for (var blockPos : BlockPos.betweenClosed(pos.offset(-18, 0, -18), pos.offset(18, 22, 18))) {
            var before = withBark.getBlockState(blockPos);
            var after = withoutBark.getBlockState(blockPos);
            if (before.is(Blocks.JUNGLE_WOOD)) {
                helper.assertTrue(after.is(Blocks.JUNGLE_LOG), "Expected a jungle log at " + blockPos);
                logs++;
            } else {
                helper.assertTrue(before == after, "Bark changed a non-trunk block at " + blockPos);
            }
        }
        helper.assertTrue(logs > 5, "Expected to inspect the palm trunk");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vegetationSettingsControlPlantingGround(GameTestHelper helper) {
        var level = helper.getLevel();
        var codec = RtgBiomeSource.CODEC;
        var ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        var original = (RtgBiomeSource) level.getChunkSource().getGenerator().getBiomeSource();
        var defaults = codec.encodeStart(ops, original).result().orElseThrow().getAsJsonObject();
        helper.assertTrue(!defaults.has("trees_can_generate_on_sand") && !defaults.has("shrubs_below_surface"),
                "Older presets should retain the default planting rules");
        var chunk = new ChunkPos(0, 0);
        var birchPos = new BlockPos(8, 65, 8);
        var sandyShrub = new BlockPos(4, 66, 4);
        var buriedShrub = new BlockPos(12, 65, 12);
        var shrub = new WorldGenShrubRTG(1, Blocks.OAK_LOG.defaultBlockState(),
                Blocks.OAK_LEAVES.defaultBlockState(), true);
        for (boolean allowSand : List.of(true, false)) {
            for (boolean allowBuried : List.of(true, false)) {
                var json = defaults.deepCopy();
                json.addProperty("trees_can_generate_on_sand", allowSand);
                json.addProperty("shrubs_below_surface", allowBuried);
                var source = codec.parse(ops, json).result().orElseThrow();
                var saved = codec.encodeStart(ops, source).result().orElseThrow();
                var restored = codec.parse(ops, saved).result().orElseThrow();
                var region = TreePortTests.flatRegion(helper, chunk, 64);
                region.setBlock(birchPos.below(), Blocks.RED_SAND.defaultBlockState(), 2);
                region.setBlock(sandyShrub.below(2), Blocks.SAND.defaultBlockState(), 2);
                var world = new DecorationSurface(new GenerationFeatureWorld(region, restored.decorationSettings()), chunk);
                var birch = new TreeRTGBetulaPopulifolia();
                birch.setTrunkSize(5);
                birch.setCrownSize(6);
                helper.assertTrue(birch.generate(world, new Random(0), birchPos) == allowSand,
                        "Birch on red sand ignored the planting rule");
                shrub.buildLeaves(world, new Random(0), sandyShrub.getX(), sandyShrub.getY(), sandyShrub.getZ(), 1);
                helper.assertTrue(region.getBlockState(sandyShrub.below()).is(Blocks.OAK_LOG) == allowSand,
                        "Shrub on sand ignored the planting rule");
                shrub.buildLeaves(world, new Random(0), buriedShrub.getX(), buriedShrub.getY(), buriedShrub.getZ(), 1);
                helper.assertTrue(region.getBlockState(buriedShrub.below()).is(Blocks.OAK_LOG) == allowBuried,
                        "Buried shrub trunk ignored the planting rule");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dungeonSettingsControlPlacementCounts(GameTestHelper helper) {
        var level = helper.getLevel();
        var original = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var codec = RtgBiomeSource.CODEC;
        var ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        var defaults = codec.encodeStart(ops, (RtgBiomeSource) original.getBiomeSource()).result().orElseThrow().getAsJsonObject();
        helper.assertTrue(!defaults.has("use_dungeons") && !defaults.has("dungeon_chance"),
                "Older presets should load the dungeon defaults");
        var registry = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        var upper = registry.getOrThrow(CavePlacements.MONSTER_ROOM);
        var deep = registry.getOrThrow(CavePlacements.MONSTER_ROOM_DEEP);
        record Sample(DungeonSettings settings, int upper, int deep) {}
        for (var sample : List.of(new Sample(DungeonSettings.DEFAULT, 6, 2),
                new Sample(new DungeonSettings(false, 16), 0, 0),
                new Sample(new DungeonSettings(true, 0), 0, 0),
                new Sample(new DungeonSettings(true, 21), 15, 6))) {
            var json = defaults.deepCopy();
            json.addProperty("use_dungeons", sample.settings().useDungeons());
            json.addProperty("dungeon_chance", sample.settings().dungeonChance());
            var configured = codec.parse(ops, json).result().orElseThrow();
            var saved = codec.encodeStart(ops, configured).result().orElseThrow();
            var restored = codec.parse(ops, saved).result().orElseThrow();
            helper.assertTrue(restored.decorationSettings().dungeons().equals(sample.settings()), "Dungeon settings did not round trip");
            var generator = new NoiseBasedChunkGenerator(restored, original.generatorSettings());
            helper.assertTrue(dungeonPlacementCount(level, generator, upper) == sample.upper()
                            && dungeonPlacementCount(level, generator, deep) == sample.deep(),
                    "Dungeon attempt counts did not follow " + sample.settings());
        }

        var normal = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)
                .overworld().orElseThrow().generator();
        helper.assertTrue(dungeonPlacementCount(level, normal, upper) == 10 && dungeonPlacementCount(level, normal, deep) == 4,
                "Normal presets should retain vanilla dungeon attempts");
        helper.succeed();
    }

    private static long dungeonPlacementCount(net.minecraft.world.level.WorldGenLevel level,
                                              net.minecraft.world.level.chunk.ChunkGenerator generator,
                                              net.minecraft.world.level.levelgen.placement.PlacedFeature feature) {
        var context = new PlacementContext(level, generator, Optional.of(feature));
        return feature.placement().get(0).getPositions(context, RandomSource.create(0), BlockPos.ZERO).count();
    }

    @GameTest(template = "empty")
    public static void treeDensitySettingsControlPopulation(GameTestHelper helper) {
        var level = helper.getLevel();
        var original = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var codec = RtgBiomeSource.CODEC;
        var ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        var json = codec.encodeStart(ops, (RtgBiomeSource) original.getBiomeSource()).result().orElseThrow().getAsJsonObject();
        helper.assertTrue(!json.has("tree_density_multiplier") && !json.has("tree_density_by_biome"),
                "Older saves should retain the original tree density");
        var center = new ChunkPos(-500, -576);
        var rainforest = RealisticBiomes.RAINFOREST_BORDER.biome();
        var flower = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation("biomesoplenty", "flowering_oak_leaves"))
                .orElse(Blocks.FLOWERING_AZALEA_LEAVES);
        for (var settings : List.of(TreeDensitySettings.DEFAULT, new TreeDensitySettings(0, java.util.Map.of()),
                new TreeDensitySettings(1, java.util.Map.of(rainforest, 0.0)),
                new TreeDensitySettings(2, java.util.Map.of(rainforest, 0.5)))) {
            json.addProperty("tree_density_multiplier", settings.multiplier());
            var byBiome = new JsonObject();
            settings.byBiome().forEach((biome, value) -> byBiome.addProperty(biome.toString(), value));
            json.add("tree_density_by_biome", byBiome);
            var configured = codec.parse(ops, json).result().orElseThrow();
            var saved = codec.encodeStart(ops, configured).result().orElseThrow();
            var restored = codec.parse(ops, saved).result().orElseThrow();
            helper.assertTrue(restored.decorationSettings().treeDensity().equals(settings), "Tree density did not round trip");
            var generator = new NoiseBasedChunkGenerator(restored, original.generatorSettings());
            var region = TreePortTests.flatRegion(helper, center, 64);
            var chunk = region.getChunk(center.x, center.z);
            generator.applyBiomeDecoration(region, chunk, level.structureManager().forWorldGenRegion(region));
            boolean canopy = BlockPos.betweenClosedStream(center.getWorldPosition().atY(72),
                    center.getWorldPosition().offset(31, 100, 31)).anyMatch(pos -> region.getBlockState(pos).is(flower));
            helper.assertTrue(canopy == (settings.forBiome(rainforest) > 0), "Rainforest tree density did not follow " + settings);
        }
        helper.assertTrue(new TreeDensitySettings(3, java.util.Map.of(rainforest, 2.0)).forBiome(rainforest) == 5,
                "Combined multiplier must stay within the legacy cap");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lakeSettingsControlPopulation(GameTestHelper helper) {
        var level = helper.getLevel();
        var original = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var codec = RtgBiomeSource.CODEC;
        var ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        var json = codec.encodeStart(ops, (RtgBiomeSource) original.getBiomeSource()).result().orElseThrow().getAsJsonObject();
        helper.assertTrue(!json.has("use_water_lakes") && !json.has("lava_lake_chance"), "Legacy saves should omit defaults");
        var center = new ChunkPos(-1016, 513);
        var start = center.getWorldPosition().atY(0);
        var end = start.offset(31, 53, 31);
        for (var settings : List.of(new LakeSettings(true, 1, false, 80), new LakeSettings(false, 1, false, 80),
                new LakeSettings(true, 0, true, 1), new LakeSettings(true, 0, true, -1))) {
            json.addProperty("use_water_lakes", settings.useWaterLakes());
            json.addProperty("water_lake_chance", settings.waterLakeChance());
            json.addProperty("use_lava_lakes", settings.useLavaLakes());
            json.addProperty("lava_lake_chance", settings.lavaLakeChance());
            var configured = codec.parse(ops, json).result().orElseThrow();
            var saved = codec.encodeStart(ops, configured).result().orElseThrow();
            var restored = codec.parse(ops, saved).result().orElseThrow();
            helper.assertTrue(restored.decorationSettings().lakes().equals(settings), "Lake settings did not round trip");
            var generator = new NoiseBasedChunkGenerator(restored, original.generatorSettings());
            var region = TreePortTests.flatRegion(helper, center, 64);
            for (var pos : BlockPos.betweenClosed(start, end)) region.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
            var chunk = region.getChunk(center.x, center.z);
            generator.applyBiomeDecoration(region, chunk, level.structureManager().forWorldGenRegion(region));
            int water = 0, lava = 0;
            for (var pos : BlockPos.betweenClosed(start, end.atY(64))) {
                var state = region.getBlockState(pos);
                if (state.is(Blocks.WATER)) water++;
                if (state.is(Blocks.LAVA)) lava++;
            }
            helper.assertTrue((water >= 10) == (settings.useWaterLakes() && settings.waterLakeChance() > 0)
                            && (lava >= 10) == (settings.useLavaLakes() && settings.lavaLakeChance() > 0),
                    "Pool placement did not follow " + settings + ", water=" + water + ", lava=" + lava);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void surfaceLakeMultipliersControlPopulation(GameTestHelper helper) {
        var level = helper.getLevel();
        var original = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var source = (RtgBiomeSource) original.getBiomeSource();
        var noise = ((ClimateRidges) level.getChunkSource().randomState().sampler().weirdness()).noise();
        var ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        var codec = RtgBiomeSource.CODEC;
        var defaults = codec.encodeStart(ops, source).result().orElseThrow().getAsJsonObject();
        var center = new ChunkPos(-1016, 513);
        var random = new Random(DecorationLayout.chunkSeed(noise.seed(), center.x, center.z));
        random.nextLong();
        random.nextInt(16);
        random.nextInt(16);
        // The search must start at or above the synthetic shoreline.
        int height = Math.min(64, random.nextInt(256));
        helper.assertTrue(height > 10, "The test seed must sample above the lowest pond height");
        var biome = DecorationLayout.populationBiome(noise, center).biome();
        var start = center.getWorldPosition().atY(height - 4);
        var end = start.offset(31, 4, 31);
        for (Block liquid : List.of(Blocks.WATER, Blocks.LAVA)) {
            boolean lava = liquid == Blocks.LAVA;
            String field = lava ? "surface_lava_lake_multiplier_by_biome" : "surface_water_lake_multiplier_by_biome";
            helper.assertTrue(!defaults.has(field), "Older saves should omit " + field);
            for (int multiplier : List.of(0, 1)) {
                var json = defaults.deepCopy();
                json.addProperty("disable_rtg_decorations", true);
                json.addProperty("use_water_lakes", !lava);
                json.addProperty("use_lava_lakes", lava);
                json.addProperty("water_lake_chance", 1);
                json.addProperty("lava_lake_chance", 1);
                var byBiome = new JsonObject();
                byBiome.addProperty(biome.toString(), multiplier);
                json.add(field, byBiome);
                var configured = codec.parse(ops, json).result().orElseThrow();
                var saved = codec.encodeStart(ops, configured).result().orElseThrow();
                var restored = codec.parse(ops, saved).result().orElseThrow();
                var generator = new NoiseBasedChunkGenerator(restored, original.generatorSettings());
                var region = TreePortTests.flatRegion(helper, center, height);
                generator.applyBiomeDecoration(region, region.getChunk(center.x, center.z),
                        level.structureManager().forWorldGenRegion(region));
                long exposed = BlockPos.betweenClosedStream(start.atY(height), end)
                        .filter(pos -> region.getBlockState(pos).is(liquid) && region.getBlockState(pos.above()).isAir())
                        .count();
                helper.assertTrue((exposed >= 10) == (multiplier == 1), "Exposed pond ignored " + field);
                if (lava && multiplier == 1) {
                    helper.assertTrue(BlockPos.betweenClosedStream(start, end)
                                    .anyMatch(pos -> region.getBlockState(pos).is(Blocks.STONE)),
                            "The surface lava pond should have a stone liner");
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void decorationSettingsControlGeneration(GameTestHelper helper) {
        var level = helper.getLevel();
        var original = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var source = (RtgBiomeSource) original.getBiomeSource();
        var noise = ((ClimateRidges) level.getChunkSource().randomState().sampler().weirdness()).noise();
        var ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        var codec = RtgBiomeSource.CODEC;
        var baseJson = codec.encodeStart(ops, source).result().orElseThrow().getAsJsonObject();
        helper.assertTrue(!baseJson.has("disable_rtg_decorations") && !baseJson.has("disabled_rtg_decoration_biomes"),
                "The default settings should be optional for older worlds");
        var center = new ChunkPos(-500, -576);
        var flower = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation("biomesoplenty", "flowering_oak_leaves"))
                .orElse(Blocks.FLOWERING_AZALEA_LEAVES);
        var rainforest = RealisticBiomes.RAINFOREST_BORDER.biome();
        helper.assertTrue(DecorationLayout.populationBiome(noise, center) == RealisticBiomes.RAINFOREST_BORDER,
                "The sample must populate as a rainforest");
        for (var settings : List.of(DecorationSettings.DEFAULT, new DecorationSettings(true, List.of()),
                new DecorationSettings(false, List.of(rainforest)), new DecorationSettings(false, List.of(RealisticBiomes.PLAINS.biome())))) {
            var json = baseJson.deepCopy();
            json.addProperty("disable_rtg_decorations", settings.disableRtgDecorations());
            var biomes = new JsonArray();
            settings.disabledDecorationBiomes().forEach(biome -> biomes.add(biome.toString()));
            json.add("disabled_rtg_decoration_biomes", biomes);
            var configured = codec.parse(ops, json).result().orElseThrow();
            var saved = codec.encodeStart(ops, configured).result().orElseThrow();
            var restored = codec.parse(ops, saved).result().orElseThrow();
            helper.assertTrue(restored.decorationSettings().equals(settings), "Settings did not round trip");
            var generator = new NoiseBasedChunkGenerator(restored, original.generatorSettings());
            var region = TreePortTests.flatRegion(helper, center, 64);
            var chunk = region.getChunk(center.x, center.z);
            boolean expected = !settings.disableRtgDecorations() && !settings.disabledDecorationBiomes().contains(rainforest);
            helper.assertTrue(TreeReplacement.replaces(region, generator, center.getMiddleBlockPosition(65), rtgm.y271727uy.worldgen.biome.VanillaVegetation.TREES) == expected,
                    "Native replacement should follow the same setting");
            generator.applyBiomeDecoration(region, chunk, level.structureManager().forWorldGenRegion(region));
            boolean planted = BlockPos.betweenClosedStream(center.getWorldPosition().atY(65),
                    center.getWorldPosition().offset(31, 100, 31)).anyMatch(pos -> region.getBlockState(pos).is(flower));
            helper.assertTrue(planted == expected, "Rainforest vegetation did not follow the chunk's decoration setting");
        }
        helper.succeed();
    }
}
