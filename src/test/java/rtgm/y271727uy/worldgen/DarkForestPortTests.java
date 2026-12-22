package rtgm.y271727uy.worldgen;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.feature.WorldGenBigMushroomRTG;
import rtgm.y271727uy.worldgen.feature.tree.TreeRTG;
import rtgm.y271727uy.worldgen.feature.tree.TreeRTGAcaciaBucheri;
import rtgm.y271727uy.worldgen.feature.tree.TreeRTGCeibaPentandra;
import rtgm.y271727uy.worldgen.feature.tree.TreeRTGRhizophoraMucronata;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DarkForestPortTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamDarkForestTrees(GameTestHelper helper) throws Exception {
        int rows = 0;
        try (var fixture = ShrubPortTests.fixture("/rtgc-dark-forest-tree-golden.tsv")) {
            for (String line; (line = fixture.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] row = line.split("\t");
                Random random = new Random(Long.parseLong(row[0]));
                TreeRTG tree = switch (row[1]) {
                    case "ceiba" -> new TreeRTGCeibaPentandra();
                    case "mucronata" -> new TreeRTGRhizophoraMucronata(5f, 6);
                    case "mountain" -> new TreeRTGRhizophoraMucronata(13f, 4);
                    case "bucheri" -> new TreeRTGAcaciaBucheri(6);
                    default -> throw new IllegalArgumentException(row[1]);
                };
                tree.setLogBlock(Blocks.DARK_OAK_LOG.defaultBlockState());
                tree.setLeavesBlock(Blocks.DARK_OAK_LEAVES.defaultBlockState());
                tree.setTrunkSize(Integer.parseInt(row[2]));
                tree.setCrownSize(Integer.parseInt(row[3]));
                tree.setNoLeaves(Boolean.parseBoolean(row[4]));
                var pos = new BlockPos(Integer.parseInt(row[6]), Integer.parseInt(row[7]), Integer.parseInt(row[8]));
                var world = new TreePortTests.TreeWorld(Integer.parseInt(row[5]), 64, pos.getX(), pos.getZ(), 256);
                boolean result = tree.generate(world, random, pos);
                StringBuilder blocks = new StringBuilder();
                world.changed.forEach((key, state) -> {
                    blocks.append(key).append('=');
                    if (state.is(Blocks.DARK_OAK_WOOD)) {
                        blocks.append("dark_oak_log:none");
                    } else {
                        blocks.append(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
                        if (state.hasProperty(RotatedPillarBlock.AXIS)) {
                            blocks.append(':').append(state.getValue(RotatedPillarBlock.AXIS).name().toLowerCase(Locale.ROOT));
                        }
                    }
                    blocks.append(';');
                });
                helper.assertTrue(result == Boolean.parseBoolean(row[9]) && world.changed.size() == Integer.parseInt(row[10])
                                && digest(blocks).equals(row[11]) && random.nextLong() == Long.parseLong(row[12]),
                        "Roofed-forest tree geometry or random stream differs: " + line + " actual "
                                + world.changed.size() + " " + digest(blocks));
                rows++;
            }
        }
        helper.assertTrue(rows == 768, "Incomplete tree fixture");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamHugeMushrooms(GameTestHelper helper) throws Exception {
        int rows = 0;
        try (var fixture = ShrubPortTests.fixture("/rtgc-big-mushroom-golden.tsv")) {
            for (String line; (line = fixture.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] row = line.split("\t");
                Random random = new Random(Long.parseLong(row[0]));
                int top = Integer.parseInt(row[1]), scenario = Integer.parseInt(row[2]), x = Integer.parseInt(row[3]);
                int z = -1 - x;
                MushroomWorld world = new MushroomWorld(top, scenario, x, z);
                boolean result = WorldGenBigMushroomRTG.generate(world, random, new BlockPos(x, top + 1, z));
                StringBuilder blocks = new StringBuilder();
                for (var entry : world.changes.entrySet()) {
                    var state = entry.getValue();
                    blocks.append(entry.getKey()).append('=');
                    helper.assertTrue(!state.getValue(HugeMushroomBlock.DOWN), "Exposed downward mushroom face");
                    if (state.is(Blocks.MUSHROOM_STEM)) {
                        helper.assertTrue(!state.getValue(HugeMushroomBlock.UP) && state.getValue(HugeMushroomBlock.NORTH)
                                        && state.getValue(HugeMushroomBlock.EAST) && state.getValue(HugeMushroomBlock.SOUTH)
                                        && state.getValue(HugeMushroomBlock.WEST), "Incorrect stem faces");
                        blocks.append("stem:j;");
                        continue;
                    }
                    helper.assertTrue(state.getValue(HugeMushroomBlock.UP), "Hidden upward mushroom face");
                    int direction = 4;
                    if (state.getValue(HugeMushroomBlock.WEST)) direction--;
                    if (state.getValue(HugeMushroomBlock.EAST)) direction++;
                    if (state.getValue(HugeMushroomBlock.NORTH)) direction -= 3;
                    if (state.getValue(HugeMushroomBlock.SOUTH)) direction += 3;
                    blocks.append(state.is(Blocks.BROWN_MUSHROOM_BLOCK) ? "brown:" : "red:")
                            .append((char) ('a' + direction)).append(';');
                }
                helper.assertTrue(result == Boolean.parseBoolean(row[4]) && world.changes.size() == Integer.parseInt(row[5])
                                && digest(blocks).equals(row[6]) && random.nextLong() == Long.parseLong(row[7]),
                        "Huge mushroom geometry or random stream differs: " + line);
                rows++;
            }
        }
        helper.assertTrue(rows == 768, "Incomplete huge mushroom fixture");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void modernDarkForest(GameTestHelper helper) {
        var level = helper.getLevel();
        var randomState = level.getChunkSource().randomState();
        var noise = ((ClimateRidges) randomState.sampler().weirdness()).noise();
        var generator = level.getChunkSource().getGenerator();
        var registry = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var grid = registry.getOrThrow(VegetationFeatures.DARK_FOREST_VEGETATION);
        var tallFlowers = registry.getOrThrow(VegetationFeatures.FOREST_FLOWERS);
        var normal = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).overworld().orElseThrow().generator();
        for (var profile : new RealisticBiome[]{RealisticBiomes.DARK_FOREST, RealisticBiomes.DARK_FOREST_MOUNTAINS}) {
            boolean mountain = profile == RealisticBiomes.DARK_FOREST_MOUNTAINS;
            ChunkPos chunk = findDecoratedChunk(noise, profile);
            helper.assertTrue(chunk != null, "No chunk reached the roofed forest tree batches for " + profile);
            var origin = new BlockPos(chunk.getMinBlockX() + 8, 65, chunk.getMinBlockZ() + 8);
            var flowerRegion = TreePortTests.flatRegion(helper, chunk, 64);
            helper.assertTrue(tallFlowers.place(flowerRegion, generator, RandomSource.create(1), origin) == mountain,
                    "Wrong native forest flower selector scope for " + profile);
            var gridRegion = TreePortTests.flatRegion(helper, chunk, 64);
            boolean nativeGrid = false;
            for (int seed = 0; seed < 16 && !nativeGrid; seed++) {
                nativeGrid = grid.place(gridRegion, generator, RandomSource.create(seed), origin);
            }
            helper.assertTrue(nativeGrid == mountain, "Wrong native canopy selector scope for " + profile);
            var normalRegion = TreePortTests.flatRegion(helper, chunk, 64);
            boolean normalGrid = false;
            for (int seed = 0; seed < 16 && !normalGrid; seed++) {
                normalGrid = grid.place(normalRegion, normal, RandomSource.create(seed), origin);
            }
            helper.assertTrue(normalGrid, "Normal generator lost the canopy selector");
            if (!mountain) {
                helper.assertTrue(registry.getOrThrow(TreeFeatures.OAK)
                        .place(gridRegion, generator, RandomSource.create(1), origin),
                        "Replacing the regular dark forest selector suppressed unrelated trees");
            }

            var region = TreePortTests.flatRegion(helper, chunk, 64);
            RtgDecorationPipeline.decorate(region, region.getChunk(chunk.x, chunk.z),
                    level.structureManager().forWorldGenRegion(region), randomState);
            int logs = 0, leaves = 0, bark = 0;
            boolean crossed = false;
            for (int dx = -16; dx < 32; dx++) for (int dz = -16; dz < 32; dz++) {
                for (int y = 64; y <= 92; y++) {
                    var pos = new BlockPos(chunk.getMinBlockX() + dx, y, chunk.getMinBlockZ() + dz);
                    BlockState state = region.getBlockState(pos);
                    if (state.is(Blocks.DARK_OAK_WOOD)) bark++;
                    if (state.is(Blocks.DARK_OAK_LOG)) logs++;
                    if (!state.is(Blocks.DARK_OAK_LEAVES)) continue;
                    leaves++;
                    helper.assertTrue(state.getValue(LeavesBlock.DISTANCE) < 7, "Canopy starts decaying at " + pos);
                    if (dx < 0 || dx >= 16 || dz < 0 || dz >= 16) crossed = true;
                }
            }
            helper.assertTrue(logs > 10 && bark > 0 && leaves > 35 && crossed, "Incomplete canopy for " + profile);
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
            boolean bark = preview.changed.values().stream().anyMatch(state -> state.is(Blocks.DARK_OAK_WOOD));
            boolean crosses = preview.changed.entrySet().stream().anyMatch(entry -> {
                if (!entry.getValue().is(Blocks.DARK_OAK_LEAVES)) return false;
                String[] coords = entry.getKey().split(",");
                return Math.floorDiv(Integer.parseInt(coords[0]), 16) != chunk.x
                        || Math.floorDiv(Integer.parseInt(coords[2]), 16) != chunk.z;
            });
            if (bark && crosses && preview.changed.values().stream().filter(state -> state.is(Blocks.DARK_OAK_LOG)).count() > 10
                    && preview.changed.values().stream().filter(state -> state.is(Blocks.DARK_OAK_LEAVES)).count() > 35) {
                return chunk;
            }
        }
        return null;
    }

    private static String digest(StringBuilder data) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(data.toString().getBytes(StandardCharsets.UTF_8)));
    }

    private static final class MushroomWorld implements FeatureWorld {
        final int top, scenario, x, z;
        final TreeMap<String, BlockState> changes = new TreeMap<>();

        MushroomWorld(int top, int scenario, int x, int z) {
            this.top = top;
            this.scenario = scenario;
            this.x = x;
            this.z = z;
        }

        @Override public int minY() { return 0; }
        @Override public int maxY() { return 256; }
        @Override public int surfaceY(int x, int z) { return top; }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            BlockState changed = changes.get(ShrubPortTests.SparseWorld.key(pos));
            if (changed != null) return changed;
            if (pos.getY() <= top) {
                return (scenario == 3 ? Blocks.STONE : scenario == 4 ? Blocks.MYCELIUM : Blocks.GRASS_BLOCK)
                        .defaultBlockState();
            }
            int dy = pos.getY() - top;
            int dx = Math.abs(pos.getX() - x), dz = Math.abs(pos.getZ() - z);
            if ((scenario == 1 && dy == 5 && dx == 3 && dz == 0)
                    || (scenario == 5 && dy == 3 && dx == 2 && dz == 0)) return Blocks.STONE.defaultBlockState();
            if (scenario == 2 && dy == 5 && dx <= 2 && dz <= 2) return Blocks.DARK_OAK_LEAVES.defaultBlockState();
            return Blocks.AIR.defaultBlockState();
        }

        @Override
        public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
            changes.put(ShrubPortTests.SparseWorld.key(pos), state);
            return true;
        }
    }
}
