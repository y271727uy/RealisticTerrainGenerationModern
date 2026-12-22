package rtgm.y271727uy.worldgen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.biome.DecorationContext;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;
import rtgm.y271727uy.worldgen.biome.VanillaVegetation;
import rtgm.y271727uy.worldgen.biome.biomesoplenty.BopBiomes;
import rtgm.y271727uy.worldgen.compat.AutoLandscape;
import rtgm.y271727uy.worldgen.compat.Relief;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;
import rtgm.y271727uy.worldgen.surface.RtgSurfacePipeline;
import rtgm.y271727uy.worldgen.surface.SurfaceContext;

/** Every surface biome of the running game must have a landscape, and every such landscape must reach the world. */
@GameTestHolder(RTGMod.MOD_ID + "_biomes")
@PrefixGameTestTemplate(false)
public final class ModernBiomeTests {
    private static final Set<String> COASTS = Set.of("stony_shore", "dune_beach");
    private static final Set<String> UNDERGROUND = Set.of("minecraft:deep_dark", "minecraft:dripstone_caves", "minecraft:lush_caves",
            "biomesoplenty:glowing_grotto", "biomesoplenty:spider_nest");

    private static boolean modLoaded() { return ModList.get().isLoaded(BopBiomes.MOD_ID); }

    /** Compares the landscapes with the live registry, so a biome added or dropped by an update is reported. */
    @GameTest(template = "empty")
    public static void modernCoverage(GameTestHelper helper) {
        var entries = BopBiomes.create();
        helper.assertTrue(entries.stream().map(e -> e.biome().id()).distinct().count() == entries.size(), "Duplicate landscape id");
        var registered = RealisticBiomes.all().stream().map(b -> b.id().toString()).toList();
        for (var entry : entries) helper.assertTrue(registered.contains(entry.biome().id().toString()) == (modLoaded() && RealisticBiomes.MODERN_PALETTE),
                entry.biome() + " must be registered exactly when Biomes O' Plenty is loaded");
        if (!RealisticBiomes.MODERN_PALETTE) {
            helper.succeed();
            return;
        }
        var carried = new java.util.TreeSet<String>();
        for (var biome : RealisticBiomes.all()) carried.add(biome.biome().toString());
        var expected = new java.util.TreeSet<String>();
        for (var holder : helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getTagOrEmpty(BiomeTags.IS_OVERWORLD)) {
            var id = holder.unwrapKey().orElseThrow().location();
            if (id.getNamespace().equals("minecraft") || id.getNamespace().equals(BopBiomes.MOD_ID)) expected.add(id.toString());
        }
        expected.removeAll(UNDERGROUND);
        expected.removeAll(Set.of("minecraft:river", "minecraft:frozen_river")); // painted by the river network
        var missing = new java.util.TreeSet<>(expected);
        missing.removeAll(carried);
        var unknown = new java.util.TreeSet<>(carried);
        unknown.removeAll(expected);
        helper.assertTrue(missing.isEmpty() && unknown.isEmpty(), "Modern biomes without landscape " + missing + ", landscapes without biome " + unknown);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void bopTerrainAndSurface(GameTestHelper helper) {
        var noise = new TerrainNoise(123456789L);
        for (var entry : BopBiomes.create()) {
            var biome = entry.biome();
            float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
            for (int i = 0; i < 400; i++) {
                float height = biome.height(noise, i * 97 - 20000, i * 61 - 9000, 1f, i % 5 == 0 ? 0f : 1f, 2f);
                helper.assertTrue(Float.isFinite(height), "Unbounded height in " + biome);
                low = Math.min(low, height);
                high = Math.max(high, height);
            }
            helper.assertTrue(low > 20 && high < 256 && high >= 60, biome + " spans " + low + ".." + high);
            var painter = biome.surface();
            for (int top : new int[]{50, 64, 80, 130}) {
                var column = new RtgSurfacePipeline.Snapshot(-64, 320);
                for (int y = 0; y < 320; y++) column.setBlockState(8, y, 8,
                        (y <= top ? Blocks.STONE : y <= 62 ? Blocks.WATER : Blocks.AIR).defaultBlockState());
                float[] heights = new float[256];
                java.util.Arrays.fill(heights, top);
                painter.paintTerrain(column, 1008, -1992, 8, 8, -1, new SurfaceContext(noise, new Random(1)), heights, 1f, null);
                helper.assertTrue(column.getBlockState(8, top + 6, 8).isAir() || top < 62, biome + " painted into the air");
                helper.assertTrue(!column.getBlockState(8, top, 8).isAir(), biome + " removed its ground");
            }
        }
        helper.succeed();
    }

    /** The snowy mountain biomes keep their own blocks on the borrowed RTGC painters. */
    @GameTest(template = "empty")
    public static void snowyMountainSurfaces(GameTestHelper helper) {
        if (!RealisticBiomes.MODERN_PALETTE) {
            helper.succeed();
            return;
        }
        var noise = new TerrainNoise(123456789L);
        var expected = Map.of("jagged_peaks", List.of(Blocks.SNOW_BLOCK, Blocks.SNOW_BLOCK),
                "frozen_peaks", List.of(Blocks.SNOW_BLOCK, Blocks.PACKED_ICE), "grove", List.of(Blocks.SNOW_BLOCK, Blocks.DIRT));
        int checked = 0;
        for (var biome : RealisticBiomes.all()) {
            var blocks = expected.get(biome.id().getPath());
            if (blocks == null || !biome.id().getNamespace().equals("rtgm")) continue;
            checked++;
            for (int i = 0; i < 64; i++) {
                var column = new RtgSurfacePipeline.Snapshot(-64, 320);
                for (int y = 0; y <= 80; y++) column.setBlockState(8, y, 8, Blocks.STONE.defaultBlockState());
                float[] heights = new float[256];
                java.util.Arrays.fill(heights, 80);
                biome.surface().paintTerrain(column, i * 37, i * -53, 8, 8, -1, new SurfaceContext(noise, new Random(1)), heights, 1f, null);
                var top = column.getBlockState(8, 80, 8);
                helper.assertTrue(top.is(blocks.get(0)), biome + " is covered by " + top);
                helper.assertTrue(column.getBlockState(8, 78, 8).is(blocks.get(1)), biome + " hides " + column.getBlockState(8, 78, 8));
            }
        }
        helper.assertTrue(checked == 3, "Found only " + checked + " snowy mountain biomes");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void bopDecorations(GameTestHelper helper) {
        var noise = new TerrainNoise(123456789L);
        for (var entry : BopBiomes.create()) {
            var biome = entry.biome();
            boolean ownTrees = biome.replaces(VanillaVegetation.TREES);
            int logs = 0;
            long start = System.nanoTime();
            var changed = new HashMap<BlockPos, BlockState>();
            for (int i = 0; i < 48; i++) {
                var chunk = new ChunkPos(i * 37 - 800, i * 53 - 900);
                var world = new FlatWorld();
                biome.decorate(new DecorationContext(world, noise, new Random(i * 7919L), chunk, false, -1f));
                changed.putAll(world.changed);
                for (var state : world.changed.values()) if (state.is(BlockTags.LOGS)) logs++;
            }
            long millis = (System.nanoTime() - start) / 1_000_000 / 48;
            helper.assertTrue(millis < 250, biome + " needs " + millis + " ms per chunk");
            helper.assertTrue(!ownTrees || logs > 20, biome + " suppresses native trees but grew only " + logs + " logs");
        }
        helper.succeed();
    }

    /** Chunk generation drops blocks more than one chunk away, which would cut trees off in a straight line. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void decorationsStayWritable(GameTestHelper helper) {
        var problems = outOfReach(16);
        helper.assertTrue(problems.isEmpty(), "Decorations reach unwritable chunks: " + problems);
        helper.succeed();
    }

    static Map<String, Integer> outOfReach(int chunks) {
        var noise = new TerrainNoise(123456789L);
        var problems = new TreeMap<String, Integer>();
        for (var biome : RealisticBiomes.all()) for (int i = 0; i < chunks; i++) {
            var chunk = new ChunkPos(i * 37 - 800, i * 53 - 900);
            var world = new FlatWorld();
            biome.decorate(new DecorationContext(world, noise, new Random(i * 7919L), chunk, false, -1f));
            for (var pos : world.changed.keySet()) {
                int far = Math.max(Math.abs((pos.getX() >> 4) - chunk.x), Math.abs((pos.getZ() >> 4) - chunk.z));
                if (far > 1) problems.merge(biome.toString(), 1, Integer::sum);
            }
        }
        return problems;
    }

    /** Generates one decorated chunk inside every landscape of the running world. */
    @GameTest(template = "empty", timeoutTicks = 24000)
    public static void modernChunks(GameTestHelper helper) { modernChunks(helper, 0); }

    /** Searches around the given chunk coordinate. */
    public static void modernChunks(GameTestHelper helper, int origin) {
        if (!RealisticBiomes.MODERN_PALETTE) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var noise = ((ClimateRidges) level.getChunkSource().randomState().sampler().weirdness()).noise();
        Map<RealisticBiome, ChunkPos> sites = new TreeMap<>(java.util.Comparator.comparingInt(RealisticBiome::index));
        var wanted = RealisticBiomes.all().stream().filter(b -> b.index() > RealisticBiomes.TROPICAL_RAINFOREST_CHAIN.index()).toList();
        for (int ring = 0; ring < 400 && sites.size() < wanted.size(); ring++) {
            for (int a = -ring; a <= ring; a++) for (int b = -ring; b <= ring; b += Math.abs(a) == ring ? 1 : Math.max(1, 2 * ring)) {
                var chunk = new ChunkPos(origin + a * 7, origin + b * 7);
                int x = chunk.getMinBlockX() + 8, z = chunk.getMinBlockZ() + 8;
                var biome = noise.layout().profileAt(x, z);
                if (!wanted.contains(biome) || sites.containsKey(biome)) continue;
                var columns = noise.columns(x, z);
                boolean coast = COASTS.contains(biome.biome().getPath())
                        || biome instanceof AutoLandscape auto && auto.relief() == Relief.BEACH; // only 24 blocks wide
                if ((coast || noise.layout().profileAt(x - 24, z - 24) == biome && noise.layout().profileAt(x + 24, z + 24) == biome)
                        && !columns.riverBed(x, z) && columns.surface(x, z) == biome) sites.put(biome, chunk);
            }
        }
        var missing = new ArrayList<String>();
        for (var biome : wanted) if (!sites.containsKey(biome)) missing.add(biome.id().toString());
        helper.assertTrue(missing.isEmpty(), "Landscapes the layout never places: " + missing);
        var wrong = new ArrayList<String>();
        for (var site : sites.entrySet()) {
            var pos = site.getValue();
            int x = pos.getMinBlockX() + 8, z = pos.getMinBlockZ() + 8;
            var chunk = level.getChunk(pos.x, pos.z, ChunkStatus.FEATURES);
            int y = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
            // Skip plants, water and any tree over the sampled column.
            for (var state = chunk.getBlockState(new BlockPos(x, y, z)); !state.canOcclude() || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES);
                 state = chunk.getBlockState(new BlockPos(x, y, z))) y--;
            var carrier = chunk.getNoiseBiome(x >> 2, Math.max(y, 63) >> 2, z >> 2).unwrapKey().orElseThrow().location();
            int expected = (int) noise.columns(x, z).height(x, z);
            if (!carrier.equals(site.getKey().biome())) wrong.add(site.getKey() + " has biome " + carrier + " at " + pos);
            if (y > expected + 4 || y < expected - 60) wrong.add(site.getKey() + " floor " + y + ", expected " + expected + " at " + x + "," + z + " " + chunk.getBlockState(new BlockPos(x, y, z)) + " above " + chunk.getBlockState(new BlockPos(x, y + 1, z)));
        }
        com.mojang.logging.LogUtils.getLogger().info("RTGM exact modern landscapes generated: {}, not found: {}", sites.size(), missing);
        for (var site : sites.entrySet()) if (site.getKey() instanceof AutoLandscape) {
            com.mojang.logging.LogUtils.getLogger().info("RTGM site {} {}", site.getKey(), site.getValue());
        }
        helper.assertTrue(wrong.isEmpty(), "Landscapes that did not reach the world: " + wrong);
        helper.succeed();
    }

    private static final class FlatWorld implements FeatureWorld {
        private final Map<BlockPos, BlockState> changed = new HashMap<>();
        @Override public BlockState getBlockState(BlockPos pos) {
            var state = changed.get(pos);
            if (state != null) return state;
            int y = pos.getY();
            return (y > 68 ? Blocks.AIR : y == 68 ? Blocks.GRASS_BLOCK : y > 60 ? Blocks.DIRT : Blocks.STONE).defaultBlockState();
        }
        @Override public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
            changed.put(pos.immutable(), state);
            return true;
        }
        @Override public int surfaceY(int x, int z) { return 68; }
    }
}
