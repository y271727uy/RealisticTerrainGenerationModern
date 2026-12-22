package rtgm.y271727uy.worldgen;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

/** Runs against the real, data-pack-loaded registries, without shipping in the mod jar. */
@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class WorldgenTests {
    private static final ResourceKey<NoiseGeneratorSettings> SETTINGS = ResourceKey.create(
            Registries.NOISE_SETTINGS, new ResourceLocation(RTGMod.MOD_ID, "overworld"));
    private static final ResourceKey<WorldPreset> PRESET = ResourceKey.create(
            Registries.WORLD_PRESET, new ResourceLocation(RTGMod.MOD_ID, "realistic"));

    @GameTest(template = "empty")
    public static void presetRoundTrip(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        WorldPreset preset = registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(PRESET);
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
        JsonElement encoded = WorldPreset.DIRECT_CODEC.encodeStart(ops, preset).getOrThrow(false, message -> { });
        WorldPreset decoded = WorldPreset.DIRECT_CODEC.parse(ops, encoded).getOrThrow(false, message -> { });
        NoiseBasedChunkGenerator generator = (NoiseBasedChunkGenerator) decoded.overworld().orElseThrow().generator();
        helper.assertTrue(generator.generatorSettings().is(SETTINGS), "RTGM settings must survive serialization");
        var dimensions = decoded.createWorldDimensions().dimensions();
        helper.assertTrue(dimensions.getOrThrow(LevelStem.NETHER).generator() instanceof NoiseBasedChunkGenerator,
                "Nether must retain its noise generator");
        helper.assertTrue(dimensions.getOrThrow(LevelStem.END).generator() instanceof NoiseBasedChunkGenerator,
                "End must retain its noise generator");
        WorldPreset normal = registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(
                ResourceKey.create(Registries.WORLD_PRESET, new ResourceLocation("minecraft", "normal")));
        helper.assertTrue(((NoiseBasedChunkGenerator) normal.overworld().orElseThrow().generator())
                .generatorSettings().is(NoiseGeneratorSettings.OVERWORLD), "Normal worlds must keep vanilla settings");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void possibleRealisticBiomes(GameTestHelper helper) {
        var level = helper.getLevel();
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        var expected = new HashSet<>(List.of(Biomes.RIVER, Biomes.FROZEN_RIVER, Biomes.DEEP_DARK,
                Biomes.LUSH_CAVES, Biomes.DRIPSTONE_CAVES, RtgBiomeSource.VOLCANIC_ISLAND));
        for (var profile : RealisticBiomes.all()) expected.add(ResourceKey.create(Registries.BIOME, profile.biome()));
        for (var cave : RealisticBiomes.caves()) expected.add(ResourceKey.create(Registries.BIOME, cave));
        var possible = level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
        helper.assertTrue(possible.size() == expected.size() && expected.stream()
                        .map(biomes::getHolderOrThrow).allMatch(possible::contains),
                "RTGM must advertise exactly its terrain biomes, caves, rivers and volcanic island");
        helper.succeed();
    }

    /** Chunk generation optimisers replace the functions of the sampler that fills a chunk's biomes. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void wrappedClimateKeepsTheTerrain(GameTestHelper helper) {
        var level = helper.getLevel();
        var random = level.getChunkSource().randomState();
        var sampler = random.sampler();
        var source = (RtgBiomeSource) level.getChunkSource().getGenerator().getBiomeSource();
        helper.assertTrue(TerrainAccess.of(random) == ((ClimateRidges) sampler.weirdness()).noise(), "Wrong terrain bound to the world");
        var ridges = net.minecraft.world.level.levelgen.DensityFunctions.flatCache(sampler.weirdness());
        var wrapped = new net.minecraft.world.level.biome.Climate.Sampler(sampler.temperature(), sampler.humidity(),
                sampler.continentalness(), sampler.erosion(), sampler.depth(), ridges, sampler.spawnTarget());
        source.bindTerrain(TerrainAccess.of(random));
        for (int i = -20; i <= 20; i++) {
            helper.assertTrue(source.getNoiseBiome(i * 97, 20, i * -61, wrapped).equals(source.getNoiseBiome(i * 97, 20, i * -61, sampler)),
                    "A wrapped climate sampler changed the biome");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void seededHeightField(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        helper.assertTrue(((ClimateRidges) randomState(registries, 123456789L).sampler().weirdness())
                .noise().seed() == 123456789L, "Terrain must bind the exact world seed");
        helper.assertTrue(((ClimateRidges) randomState(registries, -987654321L).sampler().weirdness())
                .noise().seed() == -987654321L, "Worlds must have separate terrain noise banks");
        DensityFunction first = height(registries, 123456789L);
        DensityFunction repeated = height(registries, 123456789L);
        DensityFunction other = height(registries, -987654321L);
        double minimum = Double.POSITIVE_INFINITY;
        double maximum = Double.NEGATIVE_INFINITY;
        boolean seedChangesTerrain = false;
        // Full adjacent columns exercise the actual chunk blending/cache contract;
        // independent layout fixtures cover broad world geography separately.
        for (int[] origin : new int[][]{{0,0},{-16,-16},{2048,-4096},{-8192,8192},{4096,4096},{-4096,-4096}}) {
            for (int dx = 0; dx < 17; dx++) for (int dz = 0; dz < 17; dz++) {
                int x = origin[0] + dx, z = origin[1] + dz;
                var point = new DensityFunction.SinglePointContext(x, 0, z);
                double value = first.compute(point);
                helper.assertTrue(Double.isFinite(value) && value > -64 && value < 320, "Height outside bounds");
                helper.assertTrue(value == repeated.compute(point), "Same seed must reproduce terrain exactly");
                helper.assertTrue(Math.abs(value - first.compute(new DensityFunction.SinglePointContext(x, 200, z))) < 1.0E-10,
                        "Height must be independent of query Y");
                seedChangesTerrain |= Math.abs(value - other.compute(point)) > 1;
                // Includes positive/negative chunk borders; no per-chunk random seeds.
                double neighbour = first.compute(new DensityFunction.SinglePointContext(x - 1, 0, z));
                helper.assertTrue(Math.abs(value - neighbour) < 12,
                        "Abrupt one-block terrain discontinuity at " + x + "," + z + ": " + value + " / " + neighbour);
                minimum = Math.min(minimum, value);
                maximum = Math.max(maximum, value);
            }
        }
        helper.assertTrue(seedChangesTerrain, "Different seeds must produce different terrain");
        helper.assertTrue(maximum - minimum > 10, "Expected variation across sampled terrain");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void generatedColumns(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        WorldPreset preset = registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(PRESET);
        NoiseBasedChunkGenerator generator = (NoiseBasedChunkGenerator) preset.overworld().orElseThrow().generator();
        RandomState random = randomState(registries, 123456789L);
        DensityFunction height = height(registries, 123456789L);
        boolean ocean = false;
        boolean river = false;
        boolean mountain = false;
        for (int x = -8192; x <= 8192 && !(ocean && river && mountain); x += 64) {
            for (int z = -8192; z <= 8192 && !(ocean && river && mountain); z += 64) {
                var point = new DensityFunction.SinglePointContext(x, 0, z);
                TerrainNoise bank = ((ClimateRidges) random.sampler().weirdness()).noise();
                var profile = bank.layout().profileAt(x, z);
                boolean oceanCandidate = !ocean && bank.layout().getContinentValue(x,z) < -400;
                boolean riverCandidate = !river && bank.rivers().carving(x,z) < -0.95
                        && bank.layout().getContinentValue(x,z) > 100;
                boolean mountainCandidate = !mountain && !profile.ocean()
                        && profile.height(bank, x, z, 1f, 1f,
                        rtgm.y271727uy.worldgen.terrain.RtgTerrainLayout.getTerrainOceanValue(bank.layout().getContinentValue(x, z))) > 120;
                if (!(oceanCandidate || riverCandidate || mountainCandidate)) continue;
                double target = height.compute(point);
                boolean isOcean = target < 45;
                boolean isRiver = ((ClimateRidges) random.sampler().weirdness()).noise().rivers().carving(x, z) < -0.95
                        && random.router().continents().compute(point) > 0 && target < 62;
                boolean isMountain = target > 120;
                if ((!isOcean || ocean) && (!isRiver || river) && (!isMountain || mountain)) continue;
                NoiseColumn column = generator.getBaseColumn(x, z, helper.getLevel(), random);
                int surface = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, helper.getLevel(), random);
                helper.assertTrue(surface > 0 && surface < 256, "Generated surface outside expected range");
                helper.assertTrue(surface <= (int) target + 1, "Generated surface rises above RTGC height");
                helper.assertTrue(column.getBlock(280).isAir(), "Expected air above terrain");
                if (isOcean || isRiver) {
                    helper.assertTrue(column.getBlock(62).is(Blocks.WATER), "Ocean/river must contain sea-level water");
                }
                ocean |= isOcean;
                river |= isRiver;
                mountain |= isMountain;
            }
        }
        helper.assertTrue(ocean && river && mountain, "Missing generated columns: ocean=" + ocean + " river=" + river + " mountain=" + mountain);
        helper.succeed();
    }

    /** RTGC fills stone up to (int) height; only modern cave openings may lower a column. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void exactSurfaceHeights(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        var generator = registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(PRESET).overworld().orElseThrow().generator();
        RandomState random = randomState(registries, 123456789L);
        TerrainNoise bank = ((ClimateRidges) random.sampler().weirdness()).noise();
        int columns = 0, exact = 0, peak = 0;
        // Odd offsets visit every position inside the 4-block interpolation cells.
        for (int i = 0; i < 48; i++) for (int j = 0; j < 48; j++) {
            int x = -8192 + i * 341, z = -8192 + j * 347;
            int target = (int) bank.columns(x, z).height(x, z);
            int top = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, helper.getLevel(), random) - 1;
            helper.assertTrue(top <= target, "Column rises above RTGC height at " + x + "," + z + ": " + top + " > " + target);
            columns++;
            if (top == target) exact++;
            peak = Math.max(peak, target);
        }
        com.mojang.logging.LogUtils.getLogger().info("RTGM exact heights: {}/{} columns, peak {}", exact, columns, peak);
        helper.assertTrue(exact >= columns * 0.95, "Only " + exact + " of " + columns + " columns match RTGC height");
        helper.succeed();
    }

    private static DensityFunction height(RegistryAccess registries, long seed) {
        // Depth = (height - y) / 128, after RandomState has wired every input noise.
        DensityFunction depth = randomState(registries, seed).router().depth();
        return new DensityFunction.SimpleFunction() {
            @Override
            public double compute(FunctionContext context) {
                return depth.compute(context) * 128 + context.blockY();
            }

            @Override
            public double minValue() { return -10000; }

            @Override
            public double maxValue() { return 10000; }

            @Override
            public net.minecraft.util.KeyDispatchDataCodec<? extends DensityFunction> codec() {
                throw new UnsupportedOperationException("Test-only height view");
            }
        };
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void generatedWorld(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.assertTrue(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator
                && generator.generatorSettings().is(SETTINGS), "Test world must use the RTGM preset");
        // These requests run all normal generation stages, not just density sampling.
        for (int chunkX = 8; chunkX <= 9; chunkX++) {
            var chunk = level.getChunk(chunkX, 8);
            BlockPos floor = new BlockPos(chunkX * 16 + 8, -64, 136);
            helper.assertTrue(chunk.getBlockState(floor).is(Blocks.BEDROCK), "Missing bedrock surface rule");
            helper.assertTrue(chunk.getBlockState(floor.atY(280)).isAir(), "Unexpected blocks above terrain");
            int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8);
            helper.assertTrue(surface >= 62 && surface < 240, "Invalid completed chunk height");
        }
        helper.succeed();
    }

    private static RandomState randomState(RegistryAccess registries, long seed) {
        return RandomState.create(registries.registryOrThrow(Registries.NOISE_SETTINGS).getOrThrow(SETTINGS),
                registries.lookupOrThrow(Registries.NOISE), seed);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void riverBiomeAlignment(GameTestHelper helper) {
        if (VanillaPools.changed(helper)) return;
        var registries = helper.getLevel().registryAccess();
        var preset = registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(PRESET);
        var source = preset.overworld().orElseThrow().generator().getBiomeSource();
        var random = randomState(registries, 123456789L);
        record Sample(int x, int z, ResourceKey<Biome> expected) {}
        // All sites have river strength above 0.7. The cold ocean's jittered surface is beach.
        for (var sample : List.of(
                new Sample(-8192, -7776, Biomes.RIVER), new Sample(-8192, -704, Biomes.FROZEN_RIVER),
                new Sample(-8192, -736, Biomes.SNOWY_SLOPES), new Sample(-8192, 416, Biomes.SAVANNA),
                new Sample(-8192, -7712, Biomes.COLD_OCEAN), new Sample(-6784, 160, Biomes.SWAMP),
                new Sample(-7712, -7744, Biomes.MANGROVE_SWAMP))) {
            var biome = source.getNoiseBiome(sample.x() / 4, 32, sample.z() / 4, random.sampler());
            helper.assertTrue(biome.is(sample.expected()), "Wrong surface biome at " + sample + ": " + biome.unwrapKey());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void generatedRiverBeds(GameTestHelper helper) {
        if (VanillaPools.changed(helper)) return;
        for (var pos : List.of(new BlockPos(-8192, 60, -7776), new BlockPos(-8180, 56, -696))) {
            var chunk = helper.getLevel().getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.SURFACE, true);
            helper.assertTrue(chunk.getBlockState(pos.above()).is(Blocks.WATER) && chunk.getBlockState(pos).is(Blocks.SAND),
                    "Missing submerged sand at " + pos);
            for (int depth = 1; depth <= 5; depth++) {
                helper.assertTrue(chunk.getBlockState(pos.below(depth)).is(Blocks.GRAVEL), "Missing river gravel at " + pos.below(depth));
            }
        }
        // A submerged stone shelf above a cave is only two blocks thick.
        var shelf = new BlockPos(-8192, 47, -704);
        var chunk = helper.getLevel().getChunk(shelf.getX() >> 4, shelf.getZ() >> 4, ChunkStatus.SURFACE, true);
        helper.assertTrue(chunk.getBlockState(shelf).is(Blocks.SAND) && chunk.getBlockState(shelf.below()).is(Blocks.GRAVEL)
                        && chunk.getBlockState(shelf.below(2)).isAir(), "River sediment filled the cave below " + shelf);
        helper.succeed();
    }
}
