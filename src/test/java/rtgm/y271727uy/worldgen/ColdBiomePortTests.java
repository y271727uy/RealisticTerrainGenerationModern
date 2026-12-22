package rtgm.y271727uy.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.MiscOverworldFeatures;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.RtgDecorationPipeline;
import rtgm.y271727uy.worldgen.feature.tree.IceSpikeRTG;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class ColdBiomePortTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamIceSpike(GameTestHelper helper) throws Exception {
        int rows = 0;
        try (var fixture = ShrubPortTests.fixture("/rtgc-ice-spike-golden.tsv")) {
            for (String line; (line = fixture.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String[] row = line.split("\t");
                var spike = new IceSpikeRTG();
                spike.setCrownSize(Integer.parseInt(row[1]));
                int x = Integer.parseInt(row[3]);
                var world = new TreePortTests.TreeWorld(Integer.parseInt(row[2]), 64, x, -1 - x, 256);
                var random = new Random(Long.parseLong(row[0]));
                boolean placed = spike.generate(world, random, new BlockPos(x, 65, -1 - x));
                helper.assertTrue(placed == Boolean.parseBoolean(row[4]) && world.changed.size() == Integer.parseInt(row[5])
                                && world.digest().equals(row[6]) && random.nextLong() == Long.parseLong(row[7]),
                        "Packed ice spike differs: " + line + " actual " + world.changed.size() + " " + world.digest());
                rows++;
            }
        }
        helper.assertTrue(rows == 320, "Incomplete ice spike fixture");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void modernColdBiomeDecorations(GameTestHelper helper) {
        if (VanillaPools.changed(helper)) return;
        var level = helper.getLevel();
        var state = level.getChunkSource().randomState();
        var generator = level.getChunkSource().getGenerator();
        var noise = ((ClimateRidges) state.sampler().weirdness()).noise();
        var registry = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        for (var profile : new RealisticBiome[]{RealisticBiomes.ICE_SPIKES, RealisticBiomes.SNOWY_BEACH}) {
            BlockState expected = (profile == RealisticBiomes.ICE_SPIKES ? Blocks.PACKED_ICE : Blocks.COBBLESTONE)
                    .defaultBlockState();
            int minY = profile == RealisticBiomes.ICE_SPIKES ? 72 : 65;
            ChunkPos chunk = findChunk(noise, profile, expected, minY);
            helper.assertTrue(chunk != null, "No generated decoration for " + profile);
            var region = TreePortTests.flatRegion(helper, chunk, 64);
            int x = chunk.getMinBlockX(), z = chunk.getMinBlockZ();
            if (profile == RealisticBiomes.ICE_SPIKES) {
                var nativeRegion = TreePortTests.flatRegion(helper, chunk, 64);
                var snow = new BlockPos(x + 8, 64, z + 8);
                nativeRegion.setBlock(snow, Blocks.SNOW_BLOCK.defaultBlockState(), 2);
                helper.assertTrue(registry.getOrThrow(MiscOverworldFeatures.ICE_SPIKE)
                        .place(nativeRegion, generator, RandomSource.create(1), snow.above()),
                        "Native ice spike suppressed");
            }
            RtgDecorationPipeline.decorate(region, region.getChunk(chunk.x, chunk.z),
                    level.structureManager().forWorldGenRegion(region), state);
            boolean placed = false;
            for (int dx = -4; dx < 28; dx++) for (int dz = -4; dz < 28; dz++) {
                for (int y = minY; y <= 85; y++) {
                    placed |= region.getBlockState(new BlockPos(x + dx, y, z + dz)).equals(expected);
                }
            }
            helper.assertTrue(placed, "Missing cold decoration in " + profile);
        }

        ChunkPos plains = findChunk(noise, RealisticBiomes.SNOWY_PLAINS, null, 0);
        helper.assertTrue(plains != null, "No snowy plains chunk");
        var region = TreePortTests.flatRegion(helper, plains, 64);
        var spruce = registry.getOrThrow(TreeFeatures.SPRUCE);
        var pos = new BlockPos(plains.getMinBlockX() + 8, 65, plains.getMinBlockZ() + 8);
        helper.assertTrue(!spruce.place(region, generator, RandomSource.create(1), pos),
                "Native spruce replaced the empty RTGC Ice Plains tree batch");
        var normal = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(ResourceKey.create(Registries.WORLD_PRESET, new ResourceLocation("minecraft", "normal")))
                .overworld().orElseThrow().generator();
        helper.assertTrue(spruce.place(region, normal, RandomSource.create(1), pos),
                "Ice Plains tree gate leaked into the normal generator");
        helper.succeed();
    }

    private static ChunkPos findChunk(TerrainNoise noise, RealisticBiome profile, BlockState expected, int minY) {
        for (int cx = -640; cx <= 640; cx += 4) for (int cz = -640; cz <= 640; cz += 4) {
            var chunk = new ChunkPos(cx, cz);
            int x = chunk.getMinBlockX() + 8, z = chunk.getMinBlockZ() + 8;
            if (noise.layout().profileAt(x, z) != profile || noise.rivers().carving(x, z) < -0.8f
                    || noise.columns(x, z).surface(x, z) != profile) continue;
            if (expected == null) return chunk;
            var world = new TreePortTests.TreeWorld(0, 64, x, z, 256);
            RtgDecorationPipeline.decorate(world, noise, chunk, false);
            for (int dx = -4; dx < 28; dx++) for (int dz = -4; dz < 28; dz++) {
                for (int y = minY; y <= 85; y++) {
                    if (world.getBlockState(new BlockPos(x + dx, y, z + dz)).equals(expected)) return chunk;
                }
            }
        }
        return null;
    }
}
