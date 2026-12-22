package rtgm.y271727uy.worldgen;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;
import rtgm.y271727uy.worldgen.feature.GenerationFeatureWorld;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.feature.WorldGenDoublePlantRTG;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class FlowerForestPortTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamDoublePlantScatter(GameTestHelper helper) throws Exception {
        int rows = 0;
        try (var fixture = ShrubPortTests.fixture("/rtgc-double-plant-golden.tsv")) {
            for (String line; (line = fixture.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] fields = line.split("\t");
                Random random = new Random(Long.parseLong(fields[0]));
                BlockState plant = switch (fields[1]) {
                    case "SUNFLOWER" -> Blocks.SUNFLOWER.defaultBlockState();
                    case "LILAC" -> Blocks.LILAC.defaultBlockState();
                    case "ROSE_BUSH" -> Blocks.ROSE_BUSH.defaultBlockState();
                    case "PEONY" -> Blocks.PEONY.defaultBlockState();
                    default -> throw new IllegalArgumentException(fields[1]);
                };
                int top = Integer.parseInt(fields[2]), corner = Integer.parseInt(fields[4]);
                var world = new ScatterWorld(top, Integer.parseInt(fields[3]), corner);
                BlockPos origin = new BlockPos(corner, top + 1 + Integer.parseInt(fields[5]), corner);
                boolean placed = WorldGenDoublePlantRTG.generate(world, random, origin, plant);
                helper.assertTrue(placed == Boolean.parseBoolean(fields[6])
                        && world.changes.size() == Integer.parseInt(fields[7]) && world.digest().equals(fields[8]),
                        "Legacy double plant locations differ: " + line);
                helper.assertTrue(random.nextLong() == Long.parseLong(fields[9]), "Double plant random stream differs: " + line);
                rows++;
            }
        }
        helper.assertTrue(rows == 1536, "Incomplete double plant fixture");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void modernFlowerForest(GameTestHelper helper) {
        var level = helper.getLevel();
        var randomState = level.getChunkSource().randomState();
        var noise = ((ClimateRidges) randomState.sampler().weirdness()).noise();
        var generator = level.getChunkSource().getGenerator();
        var registry = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var profile = RealisticBiomes.FLOWER_FOREST;
        ChunkPos selected = null;
        for (int x = -640; x <= 640 && selected == null; x += 8) {
            for (int z = -640; z <= 640; z += 8) {
                var candidate = new ChunkPos(x, z);
                int bx = candidate.getMinBlockX() + 8, bz = candidate.getMinBlockZ() + 8;
                if (noise.layout().profileAt(bx, bz) != profile
                        || DecorationLayout.weights(noise.layout(), candidate)[profile.index()] < .5f) continue;
                if (noise.rivers().carving(bx, bz) < -.8f || noise.columns(bx, bz).surface(bx, bz) != profile) continue;
                var preview = new BoulderPortTests.FixtureWorld(0, 64, bx, bz);
                RtgDecorationPipeline.decorate(preview, noise, candidate, false);
                if (preview.changed.values().stream().noneMatch(s -> s.getBlock() instanceof DoublePlantBlock)) continue;
                selected = candidate;
                break;
            }
        }
        helper.assertTrue(selected != null, "No flower forest candidate generated double plants");
        int sx = selected.getMinBlockX(), sz = selected.getMinBlockZ();
        var origin = new BlockPos(sx + 8, 65, sz + 8);
        var region = TreePortTests.flatRegion(helper, selected, 64);
        var forestFlowers = registry.getOrThrow(VegetationFeatures.FOREST_FLOWERS);
        boolean generated = forestFlowers.place(region, generator, RandomSource.create(1), origin);
        helper.assertTrue(!generated, "Native tall flower selector was not replaced");
        helper.assertTrue(!registry.getOrThrow(VegetationFeatures.FLOWER_FLOWER_FOREST)
                .place(region, generator, RandomSource.create(1), origin), "Native single-flower patch was not replaced");
        helper.assertTrue(!registry.getOrThrow(TreeFeatures.OAK)
                .place(region, generator, RandomSource.create(1), origin), "Native flower-forest trees were not replaced");
        var nativeRegion = TreePortTests.flatRegion(helper, selected, 64);
        var normalGenerator = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).overworld().orElseThrow().generator();
        helper.assertTrue(forestFlowers.place(nativeRegion, normalGenerator, RandomSource.create(1), origin),
                "Normal worlds lost their native tall flower selector");

        RtgDecorationPipeline.decorate(region, region.getChunk(selected.x, selected.z),
                level.structureManager().forWorldGenRegion(region), randomState);
        int single = 0, tall = 0;
        boolean acrossChunk = false;
        for (int x = sx - 16; x < sx + 32; x++) for (int z = sz - 16; z < sz + 32; z++) {
            for (int y = 64; y <= 68; y++) {
                var pos = new BlockPos(x, y, z);
                BlockState block = region.getBlockState(pos);
                if (block.is(BlockTags.SMALL_FLOWERS)) single++;
                if (!(block.getBlock() instanceof DoublePlantBlock)) continue;
                boolean lower = block.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER;
                BlockState other = region.getBlockState(lower ? pos.above() : pos.below());
                helper.assertTrue(other.is(block.getBlock()) && other.getValue(DoublePlantBlock.HALF)
                        != block.getValue(DoublePlantBlock.HALF), "Orphan double plant at " + pos);
                if (lower) tall++;
                if (x >= sx + 16 || z >= sz + 16) acrossChunk = true;
            }
        }
        helper.assertTrue(single > 50 && tall > 0 && acrossChunk, "Incomplete flower forest coverage " + single + "/" + tall);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void overwrittenDoublePlantCleanup(GameTestHelper helper) {
        var region = TreePortTests.flatRegion(helper, new ChunkPos(0, 0), 64);
        var world = new GenerationFeatureWorld(region);
        BlockState lower = Blocks.PEONY.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER);
        BlockState upper = lower.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER);
        var lostLower = new BlockPos(1, 65, 1);
        var lostUpper = new BlockPos(2, 65, 1);
        var intact = new BlockPos(3, 65, 1);
        for (var pos : new BlockPos[]{lostLower, lostUpper, intact}) {
            world.setBlockState(pos, lower, 2);
            world.setBlockState(pos.above(), upper, 2);
        }
        world.setBlockState(lostLower, Blocks.OAK_LOG.defaultBlockState(), 2);
        world.setBlockState(lostUpper.above(), Blocks.OAK_LEAVES.defaultBlockState(), 2);
        world.finishPlants();
        helper.assertTrue(region.getBlockState(lostLower).is(Blocks.OAK_LOG)
                && region.getBlockState(lostLower.above()).isAir(), "A trunk left an upper plant half");
        helper.assertTrue(region.getBlockState(lostUpper.above()).is(Blocks.OAK_LEAVES)
                && region.getBlockState(lostUpper).isAir(), "Leaves left a lower plant half");
        helper.assertTrue(region.getBlockState(intact).equals(lower)
                && region.getBlockState(intact.above()).equals(upper), "An intact double plant was disturbed");
        helper.succeed();
    }

    private static final class ScatterWorld implements FeatureWorld {
        private final int top, scenario, corner;
        private final TreeMap<String, BlockState> changes = new TreeMap<>();

        ScatterWorld(int top, int scenario, int corner) {
            this.top = top;
            this.scenario = scenario;
            this.corner = corner;
        }

        @Override public int minY() { return 0; }
        @Override public int maxY() { return 256; }
        @Override public int surfaceY(int x, int z) { return top + (scenario == 1 && x > corner ? 1 : 0); }
        @Override public BlockState getBlockState(BlockPos pos) {
            if (pos.getY() < minY() || pos.getY() >= maxY()) return Blocks.VOID_AIR.defaultBlockState();
            var changed = changes.get(key(pos));
            if (changed != null) return changed;
            int height = surfaceY(pos.getX(), pos.getZ());
            if (pos.getY() <= height) return (scenario == 3 ? Blocks.STONE : Blocks.DIRT).defaultBlockState();
            if (scenario == 2 && pos.getY() == height + 2 && ((pos.getX() + pos.getZ() - 2 * corner) & 1) == 0) {
                return Blocks.STONE.defaultBlockState();
            }
            return Blocks.AIR.defaultBlockState();
        }

        @Override public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
            changes.put(key(pos), state);
            return true;
        }

        private static String key(BlockPos p) { return p.getX() + "," + p.getY() + "," + p.getZ(); }

        String digest() throws Exception {
            StringBuilder text = new StringBuilder();
            changes.forEach((key, state) -> text.append(key).append('=')
                    .append(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()).append(':')
                    .append(state.getValue(DoublePlantBlock.HALF).getSerializedName()).append(';'));
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(text.toString().getBytes(StandardCharsets.UTF_8)));
        }
    }
}
