package rtgm.y271727uy.worldgen;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.placement.VegetationPlacements;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.feature.WorldGenJungleCacti;
import rtgm.y271727uy.worldgen.feature.tree.JungleTrees;
import rtgm.y271727uy.worldgen.feature.tree.WorldGenMegaJungleRTG;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class JunglePortTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamGiantJungleTrees(GameTestHelper helper) throws Exception {
        int rows = 0;
        try (var fixture = ShrubPortTests.fixture("/rtgc-mega-jungle-golden.tsv")) {
            for (String line; (line = fixture.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] row = line.split("\t");
                int top = Integer.parseInt(row[1]), scenario = Integer.parseInt(row[2]), x = Integer.parseInt(row[3]);
                var origin = new BlockPos(x, top + 1, -1 - x);
                var world = new FeatureFixture(top, scenario, origin);
                var random = new Random(Long.parseLong(row[0]));
                boolean placed = WorldGenMegaJungleRTG.generate(world, random, origin);
                helper.assertTrue(placed == Boolean.parseBoolean(row[4])
                                && world.changes.size() == Integer.parseInt(row[5])
                                && world.digest().equals(row[6]) && random.nextLong() == Long.parseLong(row[7]),
                        "Giant jungle tree differs from the 1.12 bytecode: " + line);
                rows++;
            }
        }
        helper.assertTrue(rows == 384, "Incomplete giant tree fixture");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void jungleCactusGroundAndNeighbors(GameTestHelper helper) {
        var root = new BlockPos(15, 65, -16);
        Random originOnly = new Random(0) {
            @Override public int nextInt(int bound) { return 0; }
        };
        for (var ground : new BlockState[]{Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState(),
                Blocks.SAND.defaultBlockState(), Blocks.RED_SAND.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState()}) {
            var world = new FeatureFixture(64, 0, root);
            world.setBlockState(root.below(), ground, 2);
            WorldGenJungleCacti.generate(world, originOnly, root, 6);
            boolean converts = ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.DIRT);
            boolean grows = converts || ground.is(Blocks.SAND);
            for (int dy = 0; dy <= 7; dy++) {
                helper.assertTrue(world.getBlockState(root.above(dy)).is(Blocks.CACTUS) == (grows && dy < 7),
                        "Wrong jungle cactus height on " + ground);
            }
            helper.assertTrue(world.getBlockState(root.below()) == (converts ? Blocks.RED_SAND.defaultBlockState() : ground),
                    "Wrong cactus substrate conversion");
        }
        for (var obstacle : new BlockState[]{Blocks.STONE.defaultBlockState(), Blocks.LAVA.defaultBlockState()}) {
            var world = new FeatureFixture(64, 0, root);
            world.setBlockState(root.east(), obstacle, 2);
            WorldGenJungleCacti.generate(world, originOnly, root, 6);
            helper.assertTrue(world.getBlockState(root).isAir() && world.getBlockState(root.below()).is(Blocks.RED_SAND),
                    "Blocked cactus must still change the substrate");
        }
        var wet = new FeatureFixture(64, 0, root);
        wet.setBlockState(root.above(), Blocks.WATER.defaultBlockState(), 2);
        WorldGenJungleCacti.generate(wet, originOnly, root, 6);
        helper.assertTrue(wet.getBlockState(root).isAir(), "The first cactus segment grew under water");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void jungleMangroveBatchUsesSourceDefaults(GameTestHelper helper) {
        var chunk = new ChunkPos(-1, 0);
        var origin = new BlockPos(chunk.getMinBlockX(), 65, chunk.getMinBlockZ());
        var world = new FeatureFixture(64, 0, origin);
        List<Integer> bounds = new ArrayList<>();
        var random = new Random(0) {
            @Override public int nextInt(int bound) { bounds.add(bound); return 0; }
            @Override public float nextFloat() { return 0.99f; }
            @Override public boolean nextBoolean() { return false; }
        };
        JungleTrees.decorate(world, random, chunk, false);
        helper.assertTrue(bounds.equals(List.of(3, 16, 16, 3, 1, 1, 2, 120, 120, 120, 120)),
                "Mangrove selection, zero size draws or number of branches changed: " + bounds);
        helper.assertTrue(world.changes.values().stream().anyMatch(state -> state.is(Blocks.OAK_LOG))
                        && world.changes.values().stream().anyMatch(state -> state.is(Blocks.OAK_LEAVES))
                        && world.changes.values().stream().allMatch(state -> state.is(Blocks.OAK_LOG) || state.is(Blocks.OAK_LEAVES)),
                "The separately constructed jungle mangrove must use the source's oak states");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void modernJungleDecoration(GameTestHelper helper) {
        var level = helper.getLevel();
        var randomState = level.getChunkSource().randomState();
        var noise = ((ClimateRidges) randomState.sampler().weirdness()).noise();
        var generator = level.getChunkSource().getGenerator();
        var normal = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).overworld().orElseThrow().generator();
        var placed = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        for (var profile : new RealisticBiome[]{RealisticBiomes.JUNGLE, RealisticBiomes.JUNGLE_MOUNTAINS, RealisticBiomes.SPARSE_JUNGLE}) {
            boolean sparse = profile == RealisticBiomes.SPARSE_JUNGLE;
            ChunkPos chunk = findChunk(noise, profile, true);
            helper.assertTrue(chunk != null, "No generating jungle fixture for " + profile);
            var region = TreePortTests.flatRegion(helper, chunk, 64);
            RtgDecorationPipeline.decorate(region, region.getChunk(chunk.x, chunk.z),
                    level.structureManager().forWorldGenRegion(region), randomState);
            boolean vine = false, cactus = false, log = false;
            for (int dx = -16; dx < 32; dx++) for (int dz = -16; dz < 32; dz++) {
                for (int y = 63; y <= 106; y++) {
                    var state = region.getBlockState(new BlockPos(chunk.getMinBlockX() + dx, y, chunk.getMinBlockZ() + dz));
                    vine |= state.is(Blocks.VINE);
                    cactus |= state.is(Blocks.CACTUS);
                    log |= state.is(Blocks.JUNGLE_LOG) && state.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y;
                }
            }
            helper.assertTrue(sparse ? log && !cactus && !vine : vine && cactus, "Incomplete jungle dispatch for " + profile);

            for (long seed : new long[]{0, 1, 123L}) {
                int oldTrees = sparse ? 2 : 30;
                int modernTrees = sparse ? 2 : 50;
                int bonus = RandomSource.create(seed).nextInt(10) == 9 ? 1 : 0;
                var treeKey = sparse ? VegetationPlacements.TREES_SPARSE_JUNGLE : VegetationPlacements.TREES_JUNGLE;
                helper.assertTrue(placementCount(region, generator, treeKey, chunk, seed) == oldTrees + bonus,
                        "Wrong RTGM jungle tree count for " + profile);
                helper.assertTrue(placementCount(region, normal, treeKey, chunk, seed) == modernTrees + bonus,
                        "Normal jungle tree count changed");
            }
            helper.assertTrue(placementCount(region, generator, VegetationPlacements.PATCH_GRASS_JUNGLE, chunk, 0) == 30,
                    "Wrong RTGM jungle grass count");
            helper.assertTrue(placementCount(region, normal, VegetationPlacements.PATCH_GRASS_JUNGLE, chunk, 0) == 25,
                    "Normal jungle grass count changed");
            var flowers = placed.getOrThrow(VegetationPlacements.FLOWER_WARM).feature().value();
            var openGround = TreePortTests.flatRegion(helper, chunk, 64);
            var origin = new BlockPos(chunk.getMinBlockX() + 8, 65, chunk.getMinBlockZ() + 8);
            helper.assertTrue(!flowers.place(openGround, generator, RandomSource.create(1), origin),
                    "Native flower patch was still placed for " + profile);
            helper.assertTrue(flowers.place(openGround, normal, RandomSource.create(1), origin),
                    "Normal generator lost its flower patch");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void darkForestNativePlantCounts(GameTestHelper helper) {
        var level = helper.getLevel();
        var noise = ((ClimateRidges) level.getChunkSource().randomState().sampler().weirdness()).noise();
        var generator = level.getChunkSource().getGenerator();
        var normal = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).overworld().orElseThrow().generator();
        for (var profile : new RealisticBiome[]{RealisticBiomes.DARK_FOREST, RealisticBiomes.DARK_FOREST_MOUNTAINS}) {
            boolean regular = profile == RealisticBiomes.DARK_FOREST;
            ChunkPos chunk = findChunk(noise, profile, false);
            helper.assertTrue(chunk != null, "No roofed forest placement site for " + profile);
            var region = TreePortTests.flatRegion(helper, chunk, 64);
            var grass = VegetationPlacements.PATCH_GRASS_FOREST;
            var flowers = VegetationPlacements.FLOWER_DEFAULT;
            helper.assertTrue(placementCount(region, generator, grass, chunk, 0) == (regular ? 3 : 2),
                    "Wrong roofed forest grass count for " + profile);
            helper.assertTrue(placementCount(region, normal, grass, chunk, 0) == 2, "Normal forest grass count changed");
            helper.assertTrue(placementCount(region, generator, flowers, chunk, 0) == (regular ? 1 : 0),
                    "Wrong roofed forest flower count for " + profile);
            helper.assertTrue(placementCount(region, normal, flowers, chunk, 0) == 0, "Normal forest flower rarity changed");
        }
        helper.succeed();
    }

    private static long placementCount(net.minecraft.world.level.WorldGenLevel level, ChunkGenerator generator,
                                      ResourceKey<PlacedFeature> key, ChunkPos chunk, long seed) {
        var feature = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).getOrThrow(key);
        var context = new PlacementContext(level, generator, Optional.of(feature));
        return feature.placement().get(0).getPositions(context, RandomSource.create(seed), chunk.getWorldPosition()).count();
    }

    private static ChunkPos findChunk(TerrainNoise noise, RealisticBiome profile, boolean requireDecoration) {
        for (int x = -640; x <= 640; x += 8) for (int z = -640; z <= 640; z += 8) {
            var chunk = new ChunkPos(x, z);
            int bx = chunk.getMinBlockX() + 8, bz = chunk.getMinBlockZ() + 8;
            if (noise.layout().profileAt(bx, bz) != profile
                    || DecorationLayout.weights(noise.layout(), chunk)[profile.index()] < 1f
                    || noise.rivers().carving(bx, bz) < -0.8f
                    || noise.columns(bx, bz).surface(bx, bz) != profile) continue;
            if (!requireDecoration) return chunk;
            var preview = new BoulderPortTests.FixtureWorld(0, 64, bx, bz);
            RtgDecorationPipeline.decorate(preview, noise, chunk, false);
            boolean cactus = preview.changed.values().stream().anyMatch(state -> state.is(Blocks.CACTUS));
            boolean vines = preview.changed.values().stream().anyMatch(state -> state.is(Blocks.VINE));
            if (profile == RealisticBiomes.SPARSE_JUNGLE) {
                boolean log = preview.changed.values().stream().anyMatch(state -> state.is(Blocks.JUNGLE_LOG)
                        && state.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y);
                if (log && !cactus && !vines) return chunk;
            } else if (cactus && vines) {
                return chunk;
            }
        }
        return null;
    }

    private static final class FeatureFixture implements FeatureWorld {
        final int top, scenario;
        final BlockPos origin;
        final TreeMap<String, BlockState> changes = new TreeMap<>();

        FeatureFixture(int top, int scenario, BlockPos origin) {
            this.top = top;
            this.scenario = scenario;
            this.origin = origin;
        }

        @Override public int minY() { return 0; }
        @Override public int maxY() { return 256; }
        @Override public int surfaceY(int x, int z) { return top; }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            var placed = changes.get(ShrubPortTests.SparseWorld.key(pos));
            if (placed != null) return placed;
            int dx = pos.getX() - origin.getX(), dy = pos.getY() - top, dz = pos.getZ() - origin.getZ();
            if (dy <= 0) {
                if (scenario == 3) return Blocks.SAND.defaultBlockState();
                if (scenario == 4 && dx == 1 && dz == 0) return Blocks.STONE.defaultBlockState();
                return (dy == 0 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState();
            }
            if (scenario == 1 && dy == 5 && dx == 2 && dz == -2) return Blocks.STONE.defaultBlockState();
            if (scenario == 2 && dy == 11 && Math.abs(dx) <= 3 && Math.abs(dz) <= 3) return Blocks.JUNGLE_LEAVES.defaultBlockState();
            if (scenario == 5 && dy == 3 && dx == 1 && dz == 1) return Blocks.ACACIA_LOG.defaultBlockState();
            if (scenario == 6 && dy == 2 && dx == 0 && dz == 0) return Blocks.OAK_SAPLING.defaultBlockState();
            if (scenario == 7 && dy == 6 && dx == -1 && dz == 0) return Blocks.VINE.defaultBlockState();
            return Blocks.AIR.defaultBlockState();
        }

        @Override
        public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
            changes.put(ShrubPortTests.SparseWorld.key(pos), state);
            return true;
        }

        String digest() throws Exception {
            StringBuilder data = new StringBuilder();
            changes.forEach((pos, state) -> {
                data.append(pos).append('=').append(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
                if (state.is(Blocks.VINE)) {
                    for (Direction face : Direction.Plane.HORIZONTAL) {
                        if (state.getValue(VineBlock.getPropertyForFace(face))) data.append(':').append(face.getName());
                    }
                }
                data.append(';');
            });
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(data.toString().getBytes(StandardCharsets.UTF_8)));
        }
    }
}
