package rtgm.y271727uy.worldgen;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.gametest.*;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.*;
import rtgm.y271727uy.worldgen.terrain.*;

@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class ShrubPortTests {
    static BufferedReader fixture(String name) {
        var stream = ShrubPortTests.class.getResourceAsStream(name);
        if (stream == null) throw new IllegalStateException("Missing fixture " + name);
        return new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamShrubParity(GameTestHelper helper) throws Exception {
        int geometry = 0, deco = 0, generated = 0;
        try (var reader = fixture("/rtgc-shrub-golden.tsv")) {
            for (String line; (line = reader.readLine()) != null;) {
                if (line.startsWith("#") || line.isBlank()) continue;
                String[] row = line.split("\t");
                Random random = new Random(Long.parseLong(row[1]));
                int countIndex, hashIndex, nextIndex;
                SparseWorld world;
                if (row[0].equals("geometry")) {
                    world = new SparseWorld(Integer.parseInt(row[9]), 64, Boolean.parseBoolean(row[3]), Boolean.parseBoolean(row[4]));
                    boolean result = new WorldGenShrubRTG(Integer.parseInt(row[2]), Blocks.OAK_LOG.defaultBlockState(),
                            Blocks.OAK_LEAVES.defaultBlockState(), Boolean.parseBoolean(row[5])).generate(world, random,
                            new BlockPos(Integer.parseInt(row[6]), Integer.parseInt(row[7]), Integer.parseInt(row[8])));
                    helper.assertTrue(result == Boolean.parseBoolean(row[13]), "Shrub return mismatch");
                    countIndex = 10; hashIndex = 11; nextIndex = 12; geometry++;
                } else {
                    world = new SparseWorld(Integer.parseInt(row[5]), Integer.parseInt(row[4]), true, true);
                    world.scatterOffset = 8;
                    ShrubDecoration.plains(world, random, new ChunkPos(Integer.parseInt(row[2]), Integer.parseInt(row[3])), Boolean.parseBoolean(row[6]));
                    countIndex = 7; hashIndex = 8; nextIndex = 9; deco++;
                }
                helper.assertTrue(world.changed.size() == Integer.parseInt(row[countIndex]), "Shrub write count mismatch: " + line);
                helper.assertTrue(world.digest().equals(row[hashIndex]), "Shrub geometry mismatch: " + line);
                helper.assertTrue(random.nextLong() == Long.parseLong(row[nextIndex]), "Shrub random stream mismatch: " + line);
                if (!world.changed.isEmpty()) generated++;
            }
        }
        helper.assertTrue(geometry == 8960 && deco == 38400 && generated > 100, "Incomplete shrub branch coverage");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void upstreamDecorationLayout(GameTestHelper helper) throws Exception {
        if (VanillaPools.changed(helper)) return;
        Map<Long, RtgTerrainLayout> layouts = new HashMap<>();
        int count = 0;
        try (var reader = fixture("/rtgc-decoration-golden.tsv")) {
            for (String line; (line = reader.readLine()) != null;) {
                if (line.startsWith("#") || line.isBlank()) continue;
                String[] row = line.split("\t");
                long seed = Long.parseLong(row[0]);
                int x = Integer.parseInt(row[1]), z = Integer.parseInt(row[2]);
                helper.assertTrue(DecorationLayout.chunkSeed(seed, x, z) == Long.parseLong(row[3]), "Population seed mismatch");
                float[] weights = DecorationLayout.weights(layouts.computeIfAbsent(seed, RtgTerrainLayout::new), new ChunkPos(x, z));
                Map<String, Integer> expected = new HashMap<>();
                for (String part : row[4].split(",")) {
                    String[] entry = part.split(":");
                    expected.put(entry[0], Integer.parseUnsignedInt(entry[1], 16));
                }
                for (RealisticBiome profile : RealisticBiomes.all()) {
                    helper.assertTrue(Float.floatToIntBits(weights[profile.index()]) == expected.getOrDefault(profile.id().getPath().toUpperCase(java.util.Locale.ROOT), 0),
                            "Decoration weights mismatch " + seed + " chunk=" + x + "," + z + " profile=" + profile);
                }
                count++;
            }
        }
        helper.assertTrue(count == 320, "Incomplete population fixture");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void modernShrubRegion(GameTestHelper helper) throws Exception {
        if (VanillaPools.changed(helper)) return;
        var level = helper.getLevel();
        var random = level.getChunkSource().randomState();
        var bank = ((ClimateRidges) random.sampler().weirdness()).noise();
        ChunkPos selected = null;
        int candidates = 0;
        try (var reader = fixture("/rtgc-layout-golden.tsv")) {
            for (String line; selected == null && (line = reader.readLine()) != null;) {
                if (line.startsWith("#") || line.isBlank()) continue;
                String[] row = line.split("\t");
                if (Long.parseLong(row[0]) != bank.seed() || !row[6].equals("PLAINS")) continue;
                int cx = Math.floorDiv(Integer.parseInt(row[1]), 16), cz = Math.floorDiv(Integer.parseInt(row[2]), 16);
                for (int x = cx - 16; x <= cx + 16 && selected == null; x++) for (int z = cz - 16; z <= cz + 16; z++) {
                    var world = new SparseWorld(0, 64, true, true);
                    var pos = new ChunkPos(x, z);
                    RtgDecorationPipeline.decorate(world, bank, pos, false);
                    candidates++;
                    if (world.changed.values().stream().anyMatch(s -> s.is(Blocks.OAK_LOG)) && world.crossesChunk(pos) && world.lowCanopy()) { selected = pos; break; }
                }
            }
        }
        helper.assertTrue(selected != null, "Expected a real plains dispatch producing shrubs; seed=" + bank.seed() + " candidates=" + candidates);
        List<ChunkAccess> chunks = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int z = selected.z - 1; z <= selected.z + 1; z++) for (int x = selected.x - 1; x <= selected.x + 1; x++) {
            var pos = new ChunkPos(x, z);
            var chunk = new ProtoChunk(pos, UpgradeData.EMPTY, level, level.registryAccess().registryOrThrow(Registries.BIOME), null);
            for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) for (int y = 60; y <= 64; y++) {
                chunk.setBlockState(cursor.set(pos.getMinBlockX() + dx, y, pos.getMinBlockZ() + dz),
                        (y == 64 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), false);
            }
            chunk.setStatus(ChunkStatus.FEATURES);
            Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES));
            chunks.add(chunk);
        }
        WorldGenRegion region = new WorldGenRegion(level, chunks, ChunkStatus.FEATURES, 1);
        var center = chunks.get(4);
        RtgDecorationPipeline.decorate(region, center, level.structureManager().forWorldGenRegion(region), random);
        var expectedWorld = new SparseWorld(0, 64, true, true);
        RtgDecorationPipeline.decorate(expectedWorld, bank, selected, false);
        helper.assertTrue(expectedWorld.crossesChunk(selected), "Integration fixture must cross a chunk boundary");
        for (var entry : expectedWorld.changed.entrySet()) {
            String[] xyz = entry.getKey().split(",");
            var pos = new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
            helper.assertTrue(region.getBlockState(pos).getBlock() == entry.getValue().getBlock(), "Modern region placement differs at " + pos);
        }
        int logs = 0, leaves = 0;
        for (ChunkAccess chunk : chunks) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 60; y < 72; y++) {
            BlockState state = chunk.getBlockState(cursor.set(chunk.getPos().getMinBlockX() + x, y, chunk.getPos().getMinBlockZ() + z));
            if (state.is(Blocks.OAK_LOG)) logs++;
            if (state.is(Blocks.OAK_LEAVES)) {
                leaves++;
                helper.assertTrue(state.getValue(LeavesBlock.DISTANCE) < 7 && !state.getValue(LeavesBlock.PERSISTENT), "Shrub foliage starts in the wrong decay state");
            }
        }
        helper.assertTrue(logs > 0 && leaves > 0, "Decoration did not reach the modern region");
        var village = new SparseWorld(0, 64, true, true);
        RtgDecorationPipeline.decorate(village, bank, selected, true);
        helper.assertTrue(village.changed.values().stream().noneMatch(s -> s.is(Blocks.OAK_LOG) || s.is(Blocks.BIRCH_LOG) || s.is(Blocks.OAK_LEAVES) || s.is(Blocks.BIRCH_LEAVES)), "Woody decorations entered a village");
        var vanilla = net.minecraft.world.level.levelgen.RandomState.create(level.registryAccess().registryOrThrow(Registries.NOISE_SETTINGS)
                        .getOrThrow(net.minecraft.world.level.levelgen.NoiseGeneratorSettings.OVERWORLD),
                level.registryAccess().lookupOrThrow(Registries.NOISE), level.getSeed());
        String before = digestRegion(chunks);
        RtgDecorationPipeline.decorate(region, center, level.structureManager().forWorldGenRegion(region), vanilla);
        helper.assertTrue(before.equals(digestRegion(chunks)), "Vanilla random state must not run RTGM decoration");
        helper.succeed();
    }

    private static String digestRegion(List<ChunkAccess> chunks) {
        StringBuilder result = new StringBuilder();
        for (var chunk : chunks) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 60; y < 72; y++) {
            result.append(chunk.getBlockState(new BlockPos(chunk.getPos().getMinBlockX() + x, y, chunk.getPos().getMinBlockZ() + z))).append(';');
        }
        return result.toString();
    }

    static final class SparseWorld implements FeatureWorld {
        final TreeMap<String, BlockState> changed = new TreeMap<>();
        final int scenario, height;
        final boolean sand, below;
        /** 8 reproduces RTGC's own positions. */
        int scatterOffset;
        @Override public int scatterOffset() { return scatterOffset; }
        SparseWorld(int scenario, int height, boolean sand, boolean below) {
            this.scenario = scenario; this.height = height; this.sand = sand; this.below = below;
        }
        @Override public boolean treesOnSand() { return sand; }
        @Override public boolean shrubsBelowSurface() { return below; }
        @Override public int surfaceY(int x, int z) { return height; }
        @Override public BlockState getBlockState(BlockPos pos) {
            if (pos.getY() < 0 || pos.getY() >= 256) return Blocks.AIR.defaultBlockState();
            String key = key(pos);
            if (changed.containsKey(key)) return changed.get(key);
            int top = height + (scenario == 6 && pos.getX() > 0 ? 1 : 0);
            if (scenario == 7) return Blocks.AIR.defaultBlockState();
            if (pos.getY() > top) {
                if (scenario == 4 && pos.getY() == top + 1 && Math.abs(pos.getX()) <= 8 && Math.abs(pos.getZ()) <= 8) {
                    return (switch (Math.floorMod(pos.getX() + pos.getZ(), 5)) {
                        case 0 -> Blocks.SUGAR_CANE; case 1 -> Blocks.STONE; case 2 -> Blocks.SNOW;
                        case 3 -> Blocks.VINE; default -> Blocks.DANDELION;
                    }).defaultBlockState();
                }
                return Blocks.AIR.defaultBlockState();
            }
            if (scenario == 1) return Blocks.SAND.defaultBlockState();
            if (scenario == 2) return Blocks.STONE.defaultBlockState();
            if (scenario == 3 && pos.getY() == top) return Blocks.WATER.defaultBlockState();
            if (scenario == 5 && pos.getY() == top) return Blocks.SNOW.defaultBlockState();
            return (pos.getY() == top ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState();
        }
        @Override public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
            if (pos.getY() < 0 || pos.getY() >= 256) return false;
            changed.put(key(pos), state); return true;
        }
        static String key(BlockPos pos) { return pos.getX() + "," + pos.getY() + "," + pos.getZ(); }
        boolean lowCanopy() {
            for (String key : changed.keySet()) if (Integer.parseInt(key.split(",")[1]) > 68) return false;
            return true;
        }
        boolean crossesChunk(ChunkPos chunk) {
            for (String key : changed.keySet()) {
                String[] xyz = key.split(",");
                if (Math.floorDiv(Integer.parseInt(xyz[0]), 16) != chunk.x
                        || Math.floorDiv(Integer.parseInt(xyz[2]), 16) != chunk.z) return true;
            }
            return false;
        }
        String digest() throws Exception {
            StringBuilder text = new StringBuilder();
            changed.forEach((k, v) -> text.append(k).append('=').append(BuiltInRegistries.BLOCK.getKey(v.getBlock()).getPath()).append(';'));
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.toString().getBytes(StandardCharsets.UTF_8)));
        }
    }
}
