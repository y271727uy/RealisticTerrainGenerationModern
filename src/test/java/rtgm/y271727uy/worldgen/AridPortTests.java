package rtgm.y271727uy.worldgen;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.feature.WorldGenReedRTG;
import rtgm.y271727uy.worldgen.feature.tree.TreeReplacement;
import rtgm.y271727uy.worldgen.feature.tree.WorldGenOakRTG;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AridPortTests {
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void upstreamOakAndReed(GameTestHelper helper) throws Exception {
        int rows = 0;
        try (var fixture = ShrubPortTests.fixture("/rtgc-arid-golden.tsv")) {
            for (String line; (line = fixture.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] row = line.split("\t");
                boolean oak = Boolean.parseBoolean(row[0]);
                int top = Integer.parseInt(row[2]), scenario = Integer.parseInt(row[3]), x = Integer.parseInt(row[4]);
                var origin = new BlockPos(x, top + 1, -1 - x);
                var world = new LegacyWorld(oak, top, scenario, origin);
                var random = new Random(Long.parseLong(row[1]));
                if (oak) {
                    helper.assertTrue(WorldGenOakRTG.generate(world, random, origin) == Boolean.parseBoolean(row[5]),
                            "Small oak success differs: " + line);
                } else {
                    WorldGenReedRTG.generate(world, random, origin);
                }
                helper.assertTrue(world.changes.size() == Integer.parseInt(row[6])
                                && world.digest().equals(row[7]) && random.nextLong() == Long.parseLong(row[8]),
                        "Old block placement or random stream differs: " + line + " actual "
                                + world.changes.size() + " " + world.digest());
                rows++;
            }
        }
        helper.assertTrue(rows == 512, "Incomplete arid fixture");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void modernDesertAndBadlands(GameTestHelper helper) {
        var level = helper.getLevel();
        var state = level.getChunkSource().randomState();
        var noise = ((ClimateRidges) state.sampler().weirdness()).noise();
        var generator = level.getChunkSource().getGenerator();
        var normal = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).overworld().orElseThrow().generator();
        var cactus = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(VegetationFeatures.PATCH_CACTUS);
        for (var profile : new RealisticBiome[]{RealisticBiomes.DESERT, RealisticBiomes.BADLANDS,
                RealisticBiomes.WOODED_BADLANDS, RealisticBiomes.ERODED_BADLANDS}) {
            boolean wooded = profile == RealisticBiomes.WOODED_BADLANDS;
            BlockState soil = (profile == RealisticBiomes.DESERT ? Blocks.SAND : wooded ? Blocks.GRASS_BLOCK
                    : Blocks.RED_SAND).defaultBlockState();
            ChunkPos chunk = findDecoratedChunk(noise, profile, soil);
            helper.assertTrue(chunk != null, "No decoration site for " + profile);
            var region = TreePortTests.flatRegion(helper, chunk, 78);
            int minX = chunk.getMinBlockX(), minZ = chunk.getMinBlockZ();
            var column = new BlockPos.MutableBlockPos();
            for (int dx = -16; dx < 32; dx++) for (int dz = -16; dz < 32; dz++) {
                region.setBlock(column.set(minX + dx, 78, minZ + dz), soil, 2);
            }
            RtgDecorationPipeline.decorate(region, region.getChunk(chunk.x, chunk.z),
                    level.structureManager().forWorldGenRegion(region), state);
            boolean generated = false;
            for (int dx = -16; dx < 32; dx++) for (int dz = -16; dz < 32; dz++) {
                for (int y = 79; y <= 86; y++) {
                    var block = region.getBlockState(column.set(minX + dx, y, minZ + dz));
                    generated |= wooded ? y >= 83 && block.is(Blocks.OAK_LOG) : block.is(Blocks.CACTUS);
                }
            }
            helper.assertTrue(generated, "RTGC decoration did not reach the generated region for " + profile);

            var nativeRegion = TreePortTests.flatRegion(helper, chunk, 78);
            for (int dx = -16; dx < 32; dx++) for (int dz = -16; dz < 32; dz++) {
                nativeRegion.setBlock(column.set(minX + dx, 78, minZ + dz), Blocks.SAND.defaultBlockState(), 2);
            }
            var origin = new BlockPos(minX + 8, 79, minZ + 8);
            helper.assertTrue(!cactus.place(nativeRegion, generator, RandomSource.create(1), origin),
                    "Vanilla cactus patch was still enabled for " + profile);
            helper.assertTrue(cactus.place(nativeRegion, normal, RandomSource.create(1), origin),
                    "Normal generator lost its cactus patch");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aridRiverBiomeRouting(GameTestHelper helper) {
        var noise = ((ClimateRidges) helper.getLevel().getChunkSource().randomState().sampler().weirdness()).noise();
        ChunkPos found = null;
        for (int x = -640; x <= 640 && found == null; x += 4) for (int z = -640; z <= 640; z += 4) {
            var chunk = new ChunkPos(x, z);
            int bx = chunk.getMinBlockX(), bz = chunk.getMinBlockZ();
            if (noise.rivers().strength(bx + 16, bz + 16) >= -0.8f
                    || noise.layout().profileAt(bx + 8, bz + 8) != RealisticBiomes.DESERT
                    || DecorationLayout.weights(noise.layout(), chunk)[RealisticBiomes.DESERT.index()] < 1f) continue;
            found = chunk;
            break;
        }
        helper.assertTrue(found != null, "No real desert river above the decoration threshold");
        var world = new BoulderPortTests.FixtureWorld(0, 64, found.getMinBlockX(), found.getMinBlockZ());
        world.groundOverride = Blocks.SAND.defaultBlockState();
        RtgDecorationPipeline.decorate(world, noise, found, false);
        helper.assertTrue(world.changed.isEmpty(), "The river core still ran the desert collection");
        var region = TreePortTests.flatRegion(helper, found, 64);
        var generator = helper.getLevel().getChunkSource().getGenerator();
        var origin = new BlockPos(found.getMinBlockX(), 65, found.getMinBlockZ());
        helper.assertTrue(TreeReplacement.decorationBiome(region, generator, origin) == null
                        && TreeReplacement.decorationBiome(region, generator, origin.offset(20, 0, 20)) == null,
                "The native river decoration inherited a desert override across the population boundary");
        helper.succeed();
    }

    private static ChunkPos findDecoratedChunk(TerrainNoise noise, RealisticBiome profile, BlockState ground) {
        for (int x = -640; x <= 640; x += 8) for (int z = -640; z <= 640; z += 8) {
            var chunk = new ChunkPos(x, z);
            int bx = chunk.getMinBlockX() + 8, bz = chunk.getMinBlockZ() + 8;
            if (noise.layout().profileAt(bx, bz) != profile
                    || DecorationLayout.weights(noise.layout(), chunk)[profile.index()] < 1f
                    || noise.rivers().carving(bx, bz) < -0.8f
                    || noise.columns(bx, bz).surface(bx, bz) != profile) continue;
            var preview = new BoulderPortTests.FixtureWorld(0, 78, bx, bz);
            if (!ground.is(Blocks.GRASS_BLOCK)) preview.groundOverride = ground;
            RtgDecorationPipeline.decorate(preview, noise, chunk, false);
            boolean generated = preview.changed.entrySet().stream().anyMatch(entry -> {
                if (profile != RealisticBiomes.WOODED_BADLANDS) return entry.getValue().is(Blocks.CACTUS);
                return entry.getValue().is(Blocks.OAK_LOG) && Integer.parseInt(entry.getKey().split(",")[1]) >= 83;
            });
            if (generated) return chunk;
        }
        return null;
    }

    static final class LegacyWorld implements FeatureWorld {
        final boolean oak;
        final int top, scenario;
        final BlockPos origin;
        final TreeMap<String, BlockState> changes = new TreeMap<>();

        LegacyWorld(boolean oak, int top, int scenario, BlockPos origin) {
            this.oak = oak;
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
            return oak ? oakTerrain(dx, dy, dz) : reedTerrain(dx, dy);
        }

        private BlockState oakTerrain(int dx, int dy, int dz) {
            if (dy < 0) return Blocks.DIRT.defaultBlockState();
            if (dy == 0) return (switch (scenario) {
                case 3 -> Blocks.SAND;
                case 4 -> Blocks.FARMLAND;
                case 6 -> Blocks.COARSE_DIRT;
                default -> Blocks.GRASS_BLOCK;
            }).defaultBlockState();
            if (scenario == 1 && dx == 1 && dz == 0 && dy == 2) return Blocks.STONE.defaultBlockState();
            if (scenario == 2 && dx == 0 && dz == 0 && dy == 2) return Blocks.OAK_LOG.defaultBlockState();
            if (scenario == 5 && dx == 0 && dz == 0 && dy == 3) return Blocks.OAK_LEAVES.defaultBlockState();
            if (scenario == 7 && dx == 2 && dz == 0 && dy == 2) return Blocks.GRASS.defaultBlockState();
            if (scenario == 7 && dx == 0 && dz == 0 && dy == 3) return Blocks.VINE.defaultBlockState();
            return Blocks.AIR.defaultBlockState();
        }

        private BlockState reedTerrain(int dx, int dy) {
            if (dy < 0) return Blocks.STONE.defaultBlockState();
            if (dy == 0) {
                if (scenario != 5 && Math.floorMod(dx, 4) == 0) return Blocks.WATER.defaultBlockState();
                return (switch (scenario) {
                    case 1 -> Blocks.RED_SAND;
                    case 2 -> Blocks.DIRT;
                    case 3 -> Blocks.PODZOL;
                    case 4 -> Blocks.CLAY;
                    case 6 -> Blocks.GRASS_BLOCK;
                    default -> Blocks.SAND;
                }).defaultBlockState();
            }
            if (scenario == 7 && dy == 2 && Math.floorMod(dx, 4) == 1) return Blocks.STONE.defaultBlockState();
            return Blocks.AIR.defaultBlockState();
        }

        @Override
        public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
            changes.put(ShrubPortTests.SparseWorld.key(pos), state);
            return true;
        }

        String digest() throws Exception {
            StringBuilder data = new StringBuilder();
            changes.forEach((pos, state) -> data.append(pos).append('=')
                    .append(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()).append(';'));
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(data.toString().getBytes(StandardCharsets.UTF_8)));
        }
    }
}
