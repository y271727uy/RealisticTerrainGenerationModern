package rtgm.y271727uy.worldgen.feature;

import rtgm.y271727uy.worldgen.VanillaPools;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.MiscOverworldFeatures;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SnowyDirtBlock;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.ClimateRidges;
import rtgm.y271727uy.worldgen.RtgBiomeSource;
import rtgm.y271727uy.worldgen.SnowSettings;
import rtgm.y271727uy.worldgen.TreePortTests;

@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class WorldgenFrostTests {
    @GameTest(template = "empty")
    public static void legacyAltitudeTemperature(GameTestHelper helper) {
        // Single-octave output from the 1.12.2 client, with Biome#getTemperature's float operations.
        int[][] samples = {{0, 64, 0, 0x3e800000}, {-35, 65, 19, 0x3e81783d},
                {23, 112, -87, 0x3e2fe7f8}, {-230, 177, -11, 0x3d745ccc},
                {12512, 224, -70, 0xbc65c460}, {30200000, 310, -30200000, 0xbe23d70a}};
        for (var s : samples) {
            float actual = WorldgenFrost.temperature(0.25f, s[0], s[1], s[2]);
            helper.assertTrue(Float.floatToIntBits(actual) == s[3], "Temperature differs at " + new BlockPos(s[0], s[1], s[2]));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void frostAltitudeAndCanopy(GameTestHelper helper) {
        if (VanillaPools.changed(helper)) return;
        var level = helper.getLevel();
        var noise = ((ClimateRidges) level.getChunkSource().randomState().sampler().weirdness()).noise();
        var ground = new BlockPos(752, 148, -1152);
        var chunk = new ChunkPos(ground);
        var region = TreePortTests.flatRegion(helper, chunk, ground.getY());
        var water = ground.east();
        var flow = ground.east(2);
        region.setBlock(water, Blocks.WATER.defaultBlockState(), 2);
        region.setBlock(flow, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1), 2);
        WorldgenFrost.decorate(region, noise, chunk, SnowSettings.DEFAULT);
        helper.assertTrue(region.getBlockState(water).is(Blocks.ICE) && region.getBlockState(flow).is(Blocks.WATER),
                "Only source water should freeze at the intermediate taiga elevation");
        helper.assertTrue(region.isEmptyBlock(ground.above()), "Snow arrived below the taiga snow line");

        var high = ground.atY(210);
        var highRegion = TreePortTests.flatRegion(helper, chunk, high.getY());
        var canopy = high.above(32);
        highRegion.setBlock(canopy, Blocks.OAK_LEAVES.defaultBlockState(), 2);
        highRegion.setBlock(high.east().above(33), Blocks.OAK_LEAVES.defaultBlockState(), 2);
        var existing = high.east(2).above();
        highRegion.setBlock(existing, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 4), 2);
        WorldgenFrost.decorate(highRegion, noise, chunk, SnowSettings.DEFAULT);
        helper.assertTrue(highRegion.getBlockState(canopy.above()).is(Blocks.SNOW) && highRegion.isEmptyBlock(high.above()),
                "The highest eligible leaf should collect the column's one snow layer");
        helper.assertTrue(highRegion.getBlockState(high.east().above()).is(Blocks.SNOW)
                        && highRegion.getBlockState(high.east()).getValue(SnowyDirtBlock.SNOWY)
                        && highRegion.isEmptyBlock(high.east().above(34)),
                "A canopy above the search range should leave snow on the ground");
        helper.assertTrue(highRegion.getBlockState(existing).getValue(SnowLayerBlock.LAYERS) == 4,
                "Existing coastal snow layers were overwritten");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void perWorldSnowSettings(GameTestHelper helper) {
        if (VanillaPools.changed(helper)) return;
        var level = helper.getLevel();
        var ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        var original = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var source = (RtgBiomeSource) original.getBiomeSource();
        var codec = RtgBiomeSource.CODEC;
        var json = codec.encodeStart(ops, source).result().orElseThrow().getAsJsonObject();
        helper.assertTrue(!json.has("use_snow_layers") && !json.has("snow_layer_temp")
                        && codec.parse(ops, json).result().orElseThrow().snowSettings().equals(SnowSettings.DEFAULT),
                "Worlds without snow settings should retain the original snow line");

        var ground = new BlockPos(752, 148, -1152);
        var center = new ChunkPos(ground);
        for (boolean enabled : new boolean[]{true, false}) {
            json.addProperty("use_snow_layers", enabled);
            json.addProperty("snow_layer_temp", enabled ? 1f : 0f);
            var configured = codec.parse(ops, json).result().orElseThrow();
            var saved = codec.encodeStart(ops, configured).result().orElseThrow();
            var restored = codec.parse(ops, saved).result().orElseThrow();
            helper.assertTrue(restored.snowSettings().equals(new SnowSettings(enabled, enabled ? 0.15f : 0.05f)),
                    "Custom snow settings should survive a save and reload with the legacy bounds");

            var generator = new NoiseBasedChunkGenerator(restored, original.generatorSettings());
            var surface = enabled ? ground : ground.atY(210);
            var region = TreePortTests.flatRegion(helper, center, surface.getY());
            var chunk = region.getChunk(center.x, center.z);
            region.setBlock(surface.east(), Blocks.WATER.defaultBlockState(), 2);
            generator.applyBiomeDecoration(region, chunk, level.structureManager().forWorldGenRegion(region));
            helper.assertTrue(region.getBlockState(surface.above()).is(Blocks.SNOW) == enabled,
                    "Biome decoration should use this world's snow settings at " + surface);
            helper.assertTrue(region.getBlockState(surface.east()).is(Blocks.ICE), "Ice should form in both worlds");
        }
        helper.assertTrue(source.snowSettings().equals(SnowSettings.DEFAULT), "Custom settings leaked into the default world");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void frozenRiverPopulation(GameTestHelper helper) {
        var level = helper.getLevel();
        var water = new BlockPos(-8180, 62, -696);
        var chunk = level.getChunk(water.getX() >> 4, water.getZ() >> 4, ChunkStatus.FEATURES, true);
        helper.assertTrue(chunk.getBlockState(water).is(Blocks.ICE) && chunk.getBlockState(water.below()).is(Blocks.WATER),
                "Population should freeze only the exposed water at the frozen river");

        var feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(MiscOverworldFeatures.FREEZE_TOP_LAYER);
        var region = TreePortTests.flatRegion(helper, new ChunkPos(water), 64);
        var origin = new ChunkPos(water).getWorldPosition();
        var nativeGenerator = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).overworld().orElseThrow().generator();
        helper.assertTrue(!feature.place(region, level.getChunkSource().getGenerator(), RandomSource.create(0), origin)
                        && feature.place(region, nativeGenerator, RandomSource.create(0), origin),
                "The native frost feature must defer only in RTGM generation");
        helper.succeed();
    }
}
