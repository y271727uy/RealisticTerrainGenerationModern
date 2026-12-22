package rtgm.y271727uy.worldgen;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.util.RandomSource;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.BoulderDecoration;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.feature.DecorationSurface;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;
import rtgm.y271727uy.worldgen.feature.GenerationFeatureWorld;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.feature.ShrubDecoration;
import rtgm.y271727uy.worldgen.feature.FallenLogDecoration;
import rtgm.y271727uy.worldgen.feature.WorldGenBlob;
import rtgm.y271727uy.worldgen.feature.tree.TaigaTrees;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class BoulderPortTests {
    private static final List<Block> GROUND = List.of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE,
            Blocks.GRAVEL, Blocks.CLAY, Blocks.SAND);

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamBouldersAndTaigaShrubs(GameTestHelper helper) throws Exception {
        int blobs = 0, shrubs = 0, boulders = 0, generated = 0, waterDenied = 0;
        try (var reader = ShrubPortTests.fixture("/rtgc-boulder-golden.tsv")) {
            for (String line; (line = reader.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] row = line.split("\t");
                Random random = new Random(Long.parseLong(row[1]));
                FixtureWorld world;
                int count, hash, next;
                if (row[0].equals("blob")) {
                    int height = Integer.parseInt(row[5]), x = Integer.parseInt(row[6]), z = Integer.parseInt(row[7]);
                    world = new FixtureWorld(Integer.parseInt(row[4]), height, x, z);
                    boolean result = new WorldGenBlob(Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
                            Integer.parseInt(row[2]), GROUND, Boolean.parseBoolean(row[3])).generate(world, random,
                            new BlockPos(x, height + Integer.parseInt(row[8]), z));
                    helper.assertTrue(result == Boolean.parseBoolean(row[9]), "Blob return mismatch: " + line);
                    if (!result && (world.scenario == 5 || world.scenario == 6) && !Boolean.parseBoolean(row[3])) waterDenied++;
                    count = 10; hash = 11; next = 12; blobs++;
                } else {
                    ChunkPos chunk = new ChunkPos(Integer.parseInt(row[2]), Integer.parseInt(row[3]));
                    world = new FixtureWorld(Integer.parseInt(row[5]), Integer.parseInt(row[4]),
                            chunk.getMinBlockX() + 8, chunk.getMinBlockZ() + 8);
                    world.scatterOffset = 8;
                    if (row[0].equals("shrub")) {
                        ShrubDecoration.taiga(world, random, chunk, Boolean.parseBoolean(row[6]), 3);
                        shrubs++;
                    } else {
                        BoulderDecoration.taiga(world, random, chunk, Boolean.parseBoolean(row[6]));
                        boulders++;
                    }
                    count = 7; hash = 8; next = 9;
                }
                helper.assertTrue(world.changed.size() == Integer.parseInt(row[count])
                                && world.digest().equals(row[hash]), "Boulder/shrub geometry mismatch: " + line);
                helper.assertTrue(random.nextLong() == Long.parseLong(row[next]), "Boulder/shrub RNG mismatch: " + line);
                if (!world.changed.isEmpty()) generated++;
            }
        }
        helper.assertTrue(blobs == 6912 && shrubs == 11520 && boulders == 11520 && generated > 1000 && waterDenied > 0,
                "Incomplete boulder/shrub coverage: " + blobs + "/" + shrubs + "/" + boulders);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void modernTaigaCollection(GameTestHelper helper) throws Exception {
        if (VanillaPools.changed(helper)) return;
        var level = helper.getLevel();
        var state = level.getChunkSource().randomState();
        var noise = ((ClimateRidges) state.sampler().weirdness()).noise();
        ChunkPos selected = null;
        FixtureWorld expected = null;
        try (var reader = ShrubPortTests.fixture("/rtgc-layout-golden.tsv")) {
            for (String line; selected == null && (line = reader.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] row = line.split("\t");
                if (Long.parseLong(row[0]) != noise.seed() || !row[6].equals("TAIGA")) continue;
                int cx = Math.floorDiv(Integer.parseInt(row[1]), 16), cz = Math.floorDiv(Integer.parseInt(row[2]), 16);
                for (int x = cx - 20; x <= cx + 20 && selected == null; x++) {
                    for (int z = cz - 20; z <= cz + 20; z++) {
                        ChunkPos candidate = new ChunkPos(x, z);
                        float[] weights = DecorationLayout.weights(noise.layout(), candidate);
                        if (weights[RealisticBiomes.TAIGA.index()] < .999f) continue;
                        var probe = new FixtureWorld(0, 64, x * 16 + 8, z * 16 + 8);
                        RtgDecorationPipeline.decorate(probe, noise, candidate, false);
                        boolean shrub = probe.changed.entrySet().stream().anyMatch(e -> e.getValue().is(Blocks.SPRUCE_LOG)
                                && Integer.parseInt(e.getKey().split(",")[1]) <= 64);
                        if (!probe.nativeCalled && shrub && probe.changed.values().stream().anyMatch(s -> s.is(Blocks.MOSSY_COBBLESTONE))) {
                            selected = candidate; expected = probe; break;
                        }
                    }
                }
            }
        }
        helper.assertTrue(selected != null, "No pure taiga pass producing both shrubs and mossy boulders");
        var region = TreePortTests.flatRegion(helper, selected, 64);
        RtgDecorationPipeline.decorate(region, region.getChunk(selected.x, selected.z),
                level.structureManager().forWorldGenRegion(region), state);
        int rocks = 0, shrubLogs = 0;
        for (var entry : expected.changed.entrySet()) {
            String[] xyz = entry.getKey().split(",");
            BlockPos pos = new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
            BlockState actual = region.getBlockState(pos);
            helper.assertTrue(actual.getBlock() == entry.getValue().getBlock(), "Taiga collection region mismatch at " + pos);
            if (actual.is(Blocks.MOSSY_COBBLESTONE)) rocks++;
            if (actual.is(Blocks.SPRUCE_LOG) && pos.getY() <= 64) shrubLogs++;
            if (actual.hasProperty(LeavesBlock.DISTANCE)) {
                helper.assertTrue(actual.getValue(LeavesBlock.DISTANCE) < 7 && !actual.getValue(LeavesBlock.PERSISTENT),
                        "Taiga foliage initialized in the wrong decay state");
            }
        }
        helper.assertTrue(rocks > 0 && shrubLogs > 0, "Taiga collection did not reach the modern region");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void modernBlobCompatibility(GameTestHelper helper) throws Exception {
        var region = TreePortTests.flatRegion(helper, new ChunkPos(0, 0), -50);
        var world = new GenerationFeatureWorld(region);
        var blob = new WorldGenBlob(Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2, GROUND, true);
        var lower = new BlockPos(15, -49, 15);
        region.setBlock(lower, Blocks.TALL_GRASS.defaultBlockState(), 2);
        region.setBlock(lower.above(), Blocks.TALL_GRASS.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF,
                        net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
        helper.assertTrue(blob.generate(world, new Random(0), lower), "Negative-height boulder was rejected");
        helper.assertTrue(region.getBlockState(lower).is(Blocks.MOSSY_COBBLESTONE)
                && !region.getBlockState(lower.above()).is(Blocks.TALL_GRASS), "Boulder left an orphan double plant");
        boolean crossed = false;
        for (int x = 12; x <= 19; x++) for (int z = 12; z <= 19; z++) {
            if ((x >= 16 || z >= 16) && region.getBlockState(new BlockPos(x, -49, z)).is(Blocks.MOSSY_COBBLESTONE)) crossed = true;
            helper.assertTrue(region.getBlockState(new BlockPos(x, -50, z)).is(Blocks.GRASS_BLOCK), "Boulder overwrote solid ground");
        }
        helper.assertTrue(crossed, "Boulder test did not cross the chunk boundary");
        var high = TreePortTests.flatRegion(helper, new ChunkPos(0, 0), 318);
        helper.assertTrue(blob.generate(new GenerationFeatureWorld(high), new Random(0), new BlockPos(8, 319, 8)),
                "Boulder could not clip at the modern build ceiling");
        var center = new BlockPos(8, 65, 8);
        for (BlockState protectedState : List.of(Blocks.WATER.defaultBlockState(), Blocks.DANDELION.defaultBlockState(),
                Blocks.SUNFLOWER.defaultBlockState(), Blocks.OAK_LOG.defaultBlockState(), Blocks.OAK_LEAVES.defaultBlockState(),
                Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 3))) {
            var protectedWorld = new FixtureWorld(0, 64, 8, 8);
            protectedWorld.setBlockState(center, protectedState, 2);
            helper.assertTrue(blob.generate(protectedWorld, new Random(0), center)
                    && protectedWorld.getBlockState(center).equals(protectedState), "Boulder replaced protected block " + protectedState);
        }
        for (Block block : List.of(Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.RED_SAND, Blocks.GRANITE,
                Blocks.POLISHED_GRANITE, Blocks.DIORITE, Blocks.POLISHED_DIORITE, Blocks.ANDESITE, Blocks.POLISHED_ANDESITE)) {
            int placed = 0;
            for (int seed = 0; seed < 64; seed++) {
                var original = new FixtureWorld(0, 64, 8, 8);
                var variant = new FixtureWorld(0, 64, 8, 8);
                variant.groundOverride = block.defaultBlockState();
                var a = new Random(seed); var b = new Random(seed);
                BoulderDecoration.taiga(original, a, new ChunkPos(0, 0), false);
                BoulderDecoration.taiga(variant, b, new ChunkPos(0, 0), false);
                helper.assertTrue(original.digest().equals(variant.digest()) && a.nextLong() == b.nextLong(),
                        "Legacy ground metadata mapping changed boulders: " + block);
                placed += variant.changed.size();
            }
            helper.assertTrue(placed > 0, "Ground variant test did not place boulders");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void modernTaigaVariants(GameTestHelper helper) throws Exception {
        if (VanillaPools.changed(helper)) return;
        var level = helper.getLevel();
        var state = level.getChunkSource().randomState();
        var noise = ((ClimateRidges) state.sampler().weirdness()).noise();
        var generator = level.getChunkSource().getGenerator();
        var config = (TreeConfiguration) level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(TreeFeatures.OAK).config();
        for (RealisticBiome profile : List.of(RealisticBiomes.TAIGA_MOUNTAINS, RealisticBiomes.SNOWY_TAIGA)) {
            boolean cold = profile == RealisticBiomes.SNOWY_TAIGA;
            ChunkPos selected = null;
            FixtureWorld expected = null;
            try (var reader = ShrubPortTests.fixture("/rtgc-layout-golden.tsv")) {
                for (String line; selected == null && (line = reader.readLine()) != null;) {
                    if (line.startsWith("#")) continue;
                    String[] row = line.split("\t");
                    if (Long.parseLong(row[0]) != noise.seed()) continue;
                    if (!row[6].equals(profile.id().getPath().toUpperCase(java.util.Locale.ROOT)) && !(cold && row[6].equals("SNOWY_PLAINS"))) continue;
                    int cx = Math.floorDiv(Integer.parseInt(row[1]), 16);
                    int cz = Math.floorDiv(Integer.parseInt(row[2]), 16);
                    for (int x = cx - 64; x <= cx + 64 && selected == null; x += 2) {
                        for (int z = cz - 64; z <= cz + 64; z += 2) {
                            ChunkPos chunk = new ChunkPos(x, z);
                            int bx = chunk.getMinBlockX() + 8, bz = chunk.getMinBlockZ() + 8;
                            if (noise.layout().profileAt(bx, bz) != profile) continue;
                            if (DecorationLayout.weights(noise.layout(), chunk)[profile.index()] < 1f) continue;
                            if (noise.rivers().strength(bx + 8, bz + 8) < -0.8f) continue;
                            var probe = new FixtureWorld(0, 64, bx, bz);
                            var surface = new DecorationSurface(probe, chunk);
                            var random = new Random(DecorationLayout.chunkSeed(noise.seed(), x, z));
                            TaigaTrees.decorate(surface, noise, random, chunk, false, cold);
                            FallenLogDecoration.taiga(surface, random, chunk, false);
                            ShrubDecoration.taiga(surface, random, chunk, false, 3);
                            BoulderDecoration.taiga(surface, random, chunk, false);
                            if (cold) {
                                String beforeAdditionalTrees = probe.digest();
                                TaigaTrees.decorate(surface, noise, random, chunk, false, true);
                                FallenLogDecoration.taiga(surface, random, chunk, false);
                                ShrubDecoration.taiga(surface, random, chunk, false, 6);
                                if (beforeAdditionalTrees.equals(probe.digest())) continue;
                            }
                            if (probe.nativeCalled || probe.changed.isEmpty()
                                    || noise.columns(bx, bz).surface(bx, bz) != profile
                                    || noise.rivers().carving(bx, bz) < -0.8f) continue;
                            selected = chunk;
                            expected = probe;
                            break;
                        }
                    }
                }
            }
            helper.assertTrue(selected != null, "No generating layout anchor for " + profile);
            var region = TreePortTests.flatRegion(helper, selected, 64);
            var origin = new BlockPos(selected.getMinBlockX() + 8, 65, selected.getMinBlockZ() + 8);
            helper.assertTrue(!Feature.TREE.place(new FeaturePlaceContext<>(java.util.Optional.empty(),
                    region, generator, RandomSource.create(2), origin, config)), "Vanilla trees still active in " + profile);
            RtgDecorationPipeline.decorate(region, region.getChunk(selected.x, selected.z),
                    level.structureManager().forWorldGenRegion(region), state);
            for (var entry : expected.changed.entrySet()) {
                String[] xyz = entry.getKey().split(",");
                var pos = new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
                helper.assertTrue(region.getBlockState(pos).getBlock() == entry.getValue().getBlock(),
                        profile + " decoration sequence differs at " + pos);
            }
        }
        helper.succeed();
    }

    static final class FixtureWorld implements FeatureWorld {
        final TreeMap<String, BlockState> changed = new TreeMap<>();
        final int scenario, height, x, z;
        boolean nativeCalled;
        BlockState groundOverride;
        /** 8 reproduces RTGC's own positions. */
        int scatterOffset;
        @Override public int scatterOffset() { return scatterOffset; }
        FixtureWorld(int scenario, int height, int x, int z) {
            this.scenario = scenario; this.height = height; this.x = x; this.z = z;
        }
        @Override public int minY() { return 0; }
        @Override public int maxY() { return 256; }
        @Override public int surfaceY(int x, int z) { return height; }
        @Override public boolean smallTree(Random random, BlockPos pos, BlockState log, BlockState leaves) {
            nativeCalled = true; return false;
        }
        @Override public BlockState getBlockState(BlockPos pos) {
            if (pos.getY() < 0 || pos.getY() >= 256) return Blocks.AIR.defaultBlockState();
            BlockState changedState = changed.get(ShrubPortTests.SparseWorld.key(pos));
            if (changedState != null) return changedState;
            int dx = pos.getX() - x, dz = pos.getZ() - z, y = pos.getY();
            int top = height + (scenario == 10 && dx > 0 ? 1 : 0);
            if (scenario == 9) return Blocks.AIR.defaultBlockState();
            if (scenario == 6 && y == height - 1 && dx == 1 && dz == 0) return Blocks.WATER.defaultBlockState();
            if (scenario == 11 && y >= height && (dx != 0 || dz != 0)) return Blocks.AIR.defaultBlockState();
            if (y > top) {
                if (scenario == 7 && (y == top + 1 || y == top + 2)) {
                    int type = Math.floorMod(dx + dz, 4);
                    if (type == 3) return Blocks.TALL_GRASS.defaultBlockState();
                    if (y == top + 1) return (switch (type) {
                        case 0 -> Blocks.DANDELION; case 1 -> Blocks.VINE; default -> Blocks.SNOW;
                    }).defaultBlockState();
                }
                if (scenario == 8 && Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && (y == top + 1 || y == top + 2)) {
                    return (y == top + 1 ? Blocks.OAK_LOG : Blocks.OAK_LEAVES).defaultBlockState();
                }
                return Blocks.AIR.defaultBlockState();
            }
            if (groundOverride != null) return groundOverride;
            return (switch (scenario) {
                case 1 -> Blocks.STONE; case 2 -> Blocks.SAND; case 3 -> Blocks.CLAY; case 4 -> Blocks.OAK_LOG;
                case 5 -> y == top ? Blocks.WATER : Blocks.DIRT;
                default -> y == top ? Blocks.GRASS_BLOCK : Blocks.DIRT;
            }).defaultBlockState();
        }
        @Override public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
            if (pos.getY() < 0 || pos.getY() >= 256) return false;
            changed.put(ShrubPortTests.SparseWorld.key(pos), state); return true;
        }
        String digest() throws Exception {
            StringBuilder text = new StringBuilder();
            changed.forEach((key, state) -> text.append(key).append('=')
                    .append(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()).append(';'));
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.toString().getBytes(StandardCharsets.UTF_8)));
        }
    }
}
