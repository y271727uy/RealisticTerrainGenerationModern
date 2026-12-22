package rtgm.y271727uy.worldgen;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Random;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.DecorationLayout;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.feature.tree.TreeRTG;
import rtgm.y271727uy.worldgen.feature.tree.TreeRTGCeibaRosea;
import rtgm.y271727uy.worldgen.feature.tree.TreeRTGSalixMyrtilloides;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SwampPortTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamSwampTrees(GameTestHelper helper) throws Exception {
        int rows = 0;
        try (var fixture = ShrubPortTests.fixture("/rtgc-swamp-golden.tsv")) {
            for (String row; (row = fixture.readLine()) != null;) {
                if (row.startsWith("#")) continue;
                String[] fields = row.split("\t");
                var random = new Random(Long.parseLong(fields[0]));
                TreeRTG tree = Boolean.parseBoolean(fields[1]) ? new TreeRTGSalixMyrtilloides() : new TreeRTGCeibaRosea();
                tree.setBranchBlock(Blocks.OAK_WOOD.defaultBlockState());
                tree.setTrunkSize(4);
                tree.setCrownSize(9);
                tree.setNoLeaves(Boolean.parseBoolean(fields[2]));
                int top = Integer.parseInt(fields[3]);
                int scenario = Integer.parseInt(fields[4]);
                int x = Integer.parseInt(fields[5]);
                int y = Integer.parseInt(fields[6]);
                var world = new TreePortTests.TreeWorld(scenario, top, x, -1 - x, 256);
                boolean placed = tree.generate(world, random, new BlockPos(x, y, -1 - x));
                StringBuilder blocks = new StringBuilder();
                world.changed.forEach((pos, state) -> {
                    String name = state.is(Blocks.OAK_WOOD) ? "oak_log:none"
                            : state.is(Blocks.OAK_LOG) ? "oak_log:y"
                            : BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                    blocks.append(pos).append('=').append(name).append(';');
                });
                String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                        .digest(blocks.toString().getBytes(StandardCharsets.UTF_8)));
                helper.assertTrue(placed == Boolean.parseBoolean(fields[7])
                                && world.changed.size() == Integer.parseInt(fields[8])
                                && hash.equals(fields[9]) && random.nextLong() == Long.parseLong(fields[10]),
                        "Swamp tree geometry or random stream differs: " + row + " actual " + world.changed.size() + " " + hash);
                rows++;
            }
        }
        helper.assertTrue(rows == 576, "Incomplete swamp tree fixture");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void modernSwampAndMangrove(GameTestHelper helper) {
        if (VanillaPools.changed(helper)) return;
        var level = helper.getLevel();
        var state = level.getChunkSource().randomState();
        var noise = ((ClimateRidges) state.sampler().weirdness()).noise();
        var generator = level.getChunkSource().getGenerator();
        var registry = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var normal = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).overworld().orElseThrow().generator();
        for (var profile : new RealisticBiome[]{RealisticBiomes.SWAMP, RealisticBiomes.MANGROVE_SWAMP}) {
            boolean mangrove = profile == RealisticBiomes.MANGROVE_SWAMP;
            ChunkPos chunk = findChunk(noise, profile);
            helper.assertTrue(chunk != null, "No generating swamp chunk for " + profile);
            int x = chunk.getMinBlockX(), z = chunk.getMinBlockZ();
            var region = TreePortTests.flatRegion(helper, chunk, mangrove ? 61 : 64);
            if (mangrove) {
                for (int dx = -16; dx < 32; dx++) for (int dz = -16; dz < 32; dz++) {
                    region.setBlock(new BlockPos(x + dx, 61, z + dz), Blocks.MUD.defaultBlockState(), 2);
                    region.setBlock(new BlockPos(x + dx, 62, z + dz), Blocks.WATER.defaultBlockState(), 2);
                }
            }
            var probe = TreePortTests.flatRegion(helper, chunk, 64);
            var center = new BlockPos(x + 8, 65, z + 8);
            if (mangrove) {
                var selector = registry.getOrThrow(VegetationFeatures.MANGROVE_VEGETATION);
                var random = RandomSource.create(1);
                long undrawn = RandomSource.create(1).nextLong();
                helper.assertTrue(!selector.place(probe, generator, random, center) && random.nextLong() == undrawn,
                        "Vanilla mangrove selector still ran in RTGM");
                selector.place(probe, normal, random = RandomSource.create(1), center);
                helper.assertTrue(random.nextLong() != undrawn, "Normal world did not enter the mangrove selector");
            } else {
                helper.assertTrue(registry.getOrThrow(TreeFeatures.SWAMP_OAK)
                        .place(probe, generator, RandomSource.create(1), center), "Native regular swamp oak was disabled");
            }
            RtgDecorationPipeline.decorate(region, region.getChunk(chunk.x, chunk.z),
                    level.structureManager().forWorldGenRegion(region), state);
            var logs = mangrove ? Blocks.MANGROVE_WOOD : Blocks.OAK_WOOD;
            var leaves = mangrove ? Blocks.MANGROVE_LEAVES : Blocks.OAK_LEAVES;
            boolean roots = false, canopy = false;
            for (int dx = -16; dx < 32; dx++) for (int dz = -16; dz < 32; dz++) {
                int rootY = mangrove ? 62 : 66;
                roots |= region.getBlockState(new BlockPos(x + dx, rootY, z + dz)).is(logs);
                for (int y = mangrove ? 68 : 74; y <= 96; y++) {
                    canopy |= region.getBlockState(new BlockPos(x + dx, y, z + dz)).is(leaves);
                }
            }
            helper.assertTrue(roots && canopy, "Missing roots or canopy for " + profile + " roots=" + roots + ", canopy=" + canopy);
        }
        helper.succeed();
    }

    private static ChunkPos findChunk(TerrainNoise noise, RealisticBiome profile) {
        boolean mangrove = profile == RealisticBiomes.MANGROVE_SWAMP;
        for (int cx = -640; cx <= 640; cx += 4) for (int cz = -640; cz <= 640; cz += 4) {
            var chunk = new ChunkPos(cx, cz);
            int x = chunk.getMinBlockX() + 8, z = chunk.getMinBlockZ() + 8;
            if (noise.layout().profileAt(x, z) != profile
                    || DecorationLayout.weights(noise.layout(), chunk)[profile.index()] < 0.99f
                    || noise.rivers().carving(x, z) < -0.8f
                    || noise.columns(x, z).surface(x, z) != profile) continue;
            var preview = new TreePortTests.TreeWorld(0, mangrove ? 62 : 64, x, z, 256);
            FeatureWorld world = mangrove ? murkyWater(preview) : preview;
            RtgDecorationPipeline.decorate(world, noise, chunk, false);
            var log = mangrove ? Blocks.MANGROVE_WOOD : Blocks.OAK_WOOD;
            var leaf = mangrove ? Blocks.MANGROVE_LEAVES : Blocks.OAK_LEAVES;
            int rootY = mangrove ? 62 : 66;
            int canopyY = mangrove ? 68 : 74;
            boolean roots = preview.changed.entrySet().stream().anyMatch(entry -> entry.getValue().is(log)
                    && Integer.parseInt(entry.getKey().split(",")[1]) == rootY);
            boolean canopy = preview.changed.entrySet().stream().anyMatch(entry -> entry.getValue().is(leaf)
                    && Integer.parseInt(entry.getKey().split(",")[1]) >= canopyY);
            if (roots && canopy) return chunk;
        }
        return null;
    }

    private static FeatureWorld murkyWater(TreePortTests.TreeWorld fixture) {
        return new FeatureWorld() {
            @Override public int surfaceY(int x, int z) { return 62; }
            @Override
            public BlockState getBlockState(BlockPos pos) {
                BlockState state = fixture.changed.get(ShrubPortTests.SparseWorld.key(pos));
                if (state != null) return state;
                if (pos.getY() == 62) return Blocks.WATER.defaultBlockState();
                if (pos.getY() == 61) return Blocks.MUD.defaultBlockState();
                return fixture.getBlockState(pos);
            }
            @Override
            public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
                return fixture.setBlockState(pos, state, flags);
            }
        };
    }
}
