package rtgm.y271727uy.worldgen;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.surface.RtgSurfacePipeline;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

/**
 * One fingerprint per biome of its terrain, painted surface and decorations. Restructuring biome code must not
 * move any of them. After an intended change, rerun with -Drtgm.writeBiomeGolden=FILE and review the diff.
 */
@GameTestHolder(RTGMod.MOD_ID + "_biomes")
@PrefixGameTestTemplate(false)
public final class BiomeBehaviorTests {
    private static final long SEED = 123456789L;
    private static final int CHUNKS_PER_BIOME = 3;

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void biomeFingerprints(GameTestHelper helper) throws Exception {
        var noise = new TerrainNoise(SEED);
        Map<String, List<ChunkPos>> sites = new TreeMap<>();
        int wanted = RealisticBiomes.all().size();
        // Outward rings keep the chosen sites stable when the search limit changes.
        for (int ring = 0; ring < 260 && sites.values().stream().filter(l -> l.size() == CHUNKS_PER_BIOME).count() < wanted; ring++) {
            for (int a = -ring; a <= ring; a++) for (int b = -ring; b <= ring; b += Math.abs(a) == ring ? 1 : Math.max(1, 2 * ring)) {
                var chunk = new ChunkPos(a * 7, b * 7);
                int x = chunk.getMinBlockX() + 24, z = chunk.getMinBlockZ() + 24;
                var biome = noise.layout().profileAt(x, z);
                var found = sites.computeIfAbsent(name(biome), key -> new ArrayList<>());
                if (found.size() < CHUNKS_PER_BIOME && noise.layout().profileAt(x - 40, z - 40) == biome
                        && noise.layout().profileAt(x + 40, z + 40) == biome) found.add(chunk);
            }
        }
        var lines = new ArrayList<String>();
        for (var entry : sites.entrySet()) for (var chunk : entry.getValue()) {
            lines.add(entry.getKey() + "\t" + chunk.x + "\t" + chunk.z + "\t" + terrain(noise, chunk) + "\t"
                    + surface(helper, noise, chunk) + "\t" + decorations(noise, chunk));
        }
        String output = System.getProperty("rtgm.writeBiomeGolden");
        if (output != null) {
            Files.write(Path.of(output), lines, StandardCharsets.UTF_8);
        } else try (var input = BiomeBehaviorTests.class.getResourceAsStream(
                !RealisticBiomes.MODERN_PALETTE ? "/rtgm-biome-behavior.tsv"
                        : net.minecraftforge.fml.ModList.get().isLoaded("biomesoplenty") ? "/rtgm-biome-behavior-bop.tsv" : "/rtgm-biome-behavior-modern.tsv")) {
            var expected = new String(input.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            helper.assertTrue(expected.size() == lines.size(), "Expected " + expected.size() + " sites, got " + lines.size());
            for (int i = 0; i < lines.size(); i++) {
                helper.assertTrue(expected.get(i).equals(lines.get(i)), "Biome changed: " + expected.get(i) + " -> " + lines.get(i));
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void biomeRegistryContract(GameTestHelper helper) {
        var biomes = RealisticBiomes.all();
        for (int i = 0; i < biomes.size(); i++) helper.assertTrue(biomes.get(i).index() == i, "Unstable index for " + biomes.get(i));
        helper.assertTrue(biomes.stream().map(RealisticBiome::id).distinct().count() == biomes.size(), "Duplicate ids");
        for (var climate : rtgm.y271727uy.worldgen.biome.Climate.values()) {
            helper.assertTrue(!RealisticBiomes.pool(climate, rtgm.y271727uy.worldgen.biome.Placement.CORE).isEmpty(), "Empty core " + climate);
        }
        boolean rejected = false;
        try {
            RealisticBiomes.register(new rtgm.y271727uy.worldgen.biome.vanilla.OceanBiome("late_ocean", 0f, true));
        } catch (IllegalStateException expected) {
            rejected = true;
        }
        helper.assertTrue(rejected && RealisticBiomes.all().size() == biomes.size(), "Late registration must not move existing worlds");
        helper.succeed();
    }

    private static String terrain(TerrainNoise noise, ChunkPos chunk) throws Exception {
        var columns = noise.columns(chunk.getMinBlockX(), chunk.getMinBlockZ());
        var digest = MessageDigest.getInstance("SHA-256");
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            digest.update(ByteBuffer.allocate(13).putFloat(columns.height(x, z)).putFloat(columns.dryHeight(x, z))
                    .putFloat(columns.chainWeight(x, z)).put((byte) (columns.riverBed(x, z) ? 1 : 0)).array());
            digest.update(name(columns.surface(x, z)).getBytes(StandardCharsets.UTF_8));
        }
        return finish(digest);
    }

    private static String surface(GameTestHelper helper, TerrainNoise noise, ChunkPos pos) throws Exception {
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var chunk = new ProtoChunk(pos, UpgradeData.EMPTY, helper.getLevel(), registry, null);
        var columns = noise.columns(pos.getMinBlockX(), pos.getMinBlockZ());
        var cursor = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int top = (int) columns.height(x, z);
            for (int y = 20; y <= Math.max(62, top); y++) {
                chunk.setBlockState(cursor.set(pos.getMinBlockX() + x, y, pos.getMinBlockZ() + z),
                        (y <= top ? Blocks.STONE : Blocks.WATER).defaultBlockState(), false);
            }
        }
        RtgSurfacePipeline.prepare(chunk, noise).apply();
        var digest = MessageDigest.getInstance("SHA-256");
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 20; y < 256; y++) {
            digest.update(chunk.getBlockState(cursor.set(pos.getMinBlockX() + x, y, pos.getMinBlockZ() + z))
                    .toString().getBytes(StandardCharsets.UTF_8));
        }
        return finish(digest);
    }

    private static String decorations(TerrainNoise noise, ChunkPos chunk) throws Exception {
        var world = new GroundWorld(noise);
        RtgDecorationPipeline.decorate(world, noise, chunk, false);
        var digest = MessageDigest.getInstance("SHA-256");
        var sorted = new TreeMap<BlockPos, BlockState>(world.changes);
        for (var change : sorted.entrySet()) {
            digest.update((change.getKey().toShortString() + change.getValue()).getBytes(StandardCharsets.UTF_8));
        }
        return sorted.size() + ":" + finish(digest);
    }

    private static String name(RealisticBiome biome) {
        return biome.id().getPath().toUpperCase(java.util.Locale.ROOT);
    }

    private static String finish(MessageDigest digest) {
        return HexFormat.of().formatHex(digest.digest(), 0, 8);
    }

    /** Bare RTGC landform with a sandy or grassy skin, enough for every generator to find ground. */
    private static final class GroundWorld implements FeatureWorld {
        private final TerrainNoise noise;
        private final Map<BlockPos, BlockState> changes = new HashMap<>();

        private GroundWorld(TerrainNoise noise) { this.noise = noise; }

        /** The fingerprints were recorded at RTGC's positions. */
        @Override public int scatterOffset() { return 8; }

        @Override
        public int surfaceY(int x, int z) { return (int) noise.columns(x, z).height(x, z); }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            var changed = changes.get(pos);
            if (changed != null) return changed;
            int top = surfaceY(pos.getX(), pos.getZ());
            if (pos.getY() > top) return (pos.getY() < 63 ? Blocks.WATER : Blocks.AIR).defaultBlockState();
            if (pos.getY() < top - 3) return Blocks.STONE.defaultBlockState();
            String biome = noise.columns(pos.getX(), pos.getZ()).surface(pos.getX(), pos.getZ()).biome().getPath();
            if (biome.contains("badlands")) return Blocks.RED_SAND.defaultBlockState();
            if (biome.contains("desert") || biome.contains("beach")) {
                return Blocks.SAND.defaultBlockState();
            }
            return (pos.getY() == top ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState();
        }

        @Override
        public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
            changes.put(pos.immutable(), state);
            return true;
        }
    }
}
