package rtgm.y271727uy.worldgen;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.feature.tree.TreeRTGPinusNigra;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class WindsweptPortTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamAustrianPine(GameTestHelper helper) throws Exception {
        int rows = 0;
        var digest = MessageDigest.getInstance("SHA-256");
        try (var fixture = ShrubPortTests.fixture("/rtgc-windswept-golden.tsv")) {
            for (String line; (line = fixture.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] row = line.split("\t");
                boolean spruce = Boolean.parseBoolean(row[1]);
                var pine = new TreeRTGPinusNigra();
                pine.setLogBlock((spruce ? Blocks.SPRUCE_LOG : Blocks.OAK_LOG).defaultBlockState());
                pine.setLeavesBlock((spruce ? Blocks.SPRUCE_LEAVES : Blocks.OAK_LEAVES).defaultBlockState());
                pine.setNoLeaves(Boolean.parseBoolean(row[2]));
                pine.setTrunkSize(Integer.parseInt(row[3]));
                pine.setCrownSize(Integer.parseInt(row[4]));
                int x = Integer.parseInt(row[6]);
                var world = new TreePortTests.TreeWorld(Integer.parseInt(row[5]), 64, x, -1 - x, 256);
                var random = new Random(Long.parseLong(row[0]));
                boolean placed = pine.generate(world, random, new BlockPos(x, 65, -1 - x));
                StringBuilder data = new StringBuilder();
                world.changed.forEach((pos, state) -> data.append(pos).append('=').append(legacyName(state)).append(';'));
                String hash = HexFormat.of().formatHex(digest.digest(data.toString().getBytes(StandardCharsets.UTF_8)));
                helper.assertTrue(placed == Boolean.parseBoolean(row[7]) && world.changed.size() == Integer.parseInt(row[8])
                                && hash.equals(row[9]) && random.nextLong() == Long.parseLong(row[10]),
                        "Austrian pine differs: " + line + " actual " + world.changed.size() + " " + hash);
                rows++;
            }
        }
        helper.assertTrue(rows == 768, "Incomplete Austrian pine fixture");
        helper.succeed();
    }

    private static String legacyName(BlockState state) {
        if (state.is(Blocks.OAK_WOOD)) return "oak_log:none";
        if (state.is(Blocks.SPRUCE_WOOD)) return "spruce_log:none";
        if (state.is(Blocks.SPRUCE_LOG)) return "spruce_log:y";
        if (state.is(Blocks.OAK_LOG)) return "oak_log:y";
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void modernWindsweptCollections(GameTestHelper helper) {
        var level = helper.getLevel();
        var state = level.getChunkSource().randomState();
        var noise = ((ClimateRidges) state.sampler().weirdness()).noise();
        var generator = level.getChunkSource().getGenerator();
        var registry = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        for (var profile : new RealisticBiome[]{RealisticBiomes.WINDSWEPT_HILLS, RealisticBiomes.WINDSWEPT_FOREST,
                RealisticBiomes.WINDSWEPT_GRAVELLY_HILLS}) {
            ChunkPos chunk = findChunk(noise, profile);
            helper.assertTrue(chunk != null, "No matching windswept chunk for " + profile);
            var region = TreePortTests.flatRegion(helper, chunk, 64);
            int x = chunk.getMinBlockX(), z = chunk.getMinBlockZ();
            helper.assertTrue(registry.getOrThrow(TreeFeatures.SPRUCE).place(
                    region, generator, RandomSource.create(1), new BlockPos(x + 8, 65, z + 8)),
                    "Native tree suppressed in " + profile);

            region = TreePortTests.flatRegion(helper, chunk, 64);
            RtgDecorationPipeline.decorate(region, region.getChunk(chunk.x, chunk.z),
                    level.structureManager().forWorldGenRegion(region), state);
            boolean crown = false;
            boolean boulder = false;
            for (int dx = -16; dx < 32; dx++) for (int dz = -16; dz < 32; dz++) {
                for (int y = 64; y <= 90; y++) {
                    BlockState block = region.getBlockState(new BlockPos(x + dx, y, z + dz));
                    if (y >= 74) crown |= block.is(Blocks.OAK_WOOD) || block.is(Blocks.SPRUCE_WOOD);
                    boulder |= block.is(Blocks.MOSSY_COBBLESTONE);
                }
            }
            helper.assertTrue(crown && boulder, "Austrian pine or mossy boulder missing in " + profile);
        }
        helper.succeed();
    }

    private static ChunkPos findChunk(TerrainNoise noise, RealisticBiome profile) {
        for (int cx = -640; cx <= 640; cx += 4) for (int cz = -640; cz <= 640; cz += 4) {
            var chunk = new ChunkPos(cx, cz);
            int x = chunk.getMinBlockX() + 8, z = chunk.getMinBlockZ() + 8;
            if (noise.layout().profileAt(x, z) != profile
                    || DecorationLayout.weights(noise.layout(), chunk)[profile.index()] < 0.99f
                    || noise.rivers().carving(x, z) < -0.8f
                    || noise.columns(x, z).surface(x, z) != profile) continue;
            var world = new TreePortTests.TreeWorld(0, 64, x, z, 256);
            RtgDecorationPipeline.decorate(world, noise, chunk, false);
            boolean tree = world.changed.values().stream().anyMatch(block -> block.is(Blocks.OAK_WOOD) || block.is(Blocks.SPRUCE_WOOD));
            boolean rock = world.changed.values().stream().anyMatch(block -> block.is(Blocks.MOSSY_COBBLESTONE));
            if (tree && rock) return chunk;
        }
        return null;
    }
}
