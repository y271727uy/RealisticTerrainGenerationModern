package rtgm.y271727uy.worldgen.terrain;

import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.Carvers;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.CarverSettings;
import rtgm.y271727uy.worldgen.RtgBiomeSource;

@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class CarverSettingsTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void caveAndRavineSettingsChangeNativeCarving(GameTestHelper helper) {
        var level = helper.getLevel();
        var original = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var codec = RtgBiomeSource.CODEC;
        var ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        var json = codec.encodeStart(ops, (RtgBiomeSource) original.getBiomeSource()).result().orElseThrow().getAsJsonObject();
        helper.assertTrue(!json.has("use_caves") && !json.has("use_ravines"), "Old presets should use the carver defaults");

        var carvers = level.registryAccess().registryOrThrow(Registries.CONFIGURED_CARVER);
        var builder = new BiomeGenerationSettings.PlainBuilder();
        // Keep the two native carver types and their shapes, and force a start in the fixture's center chunk.
        for (var key : java.util.List.of(Carvers.CAVE, Carvers.CAVE_EXTRA_UNDERGROUND, Carvers.CANYON)) {
            var carverCodec = ConfiguredWorldCarver.DIRECT_CODEC;
            var entry = carverCodec.encodeStart(ops, carvers.getOrThrow(key)).result().orElseThrow().getAsJsonObject();
            entry.getAsJsonObject("config").addProperty("probability", 1.0);
            var carver = carverCodec.parse(ops, entry).result().orElseThrow();
            builder.addCarver(GenerationStep.Carving.AIR, Holder.direct(carver));
        }
        var generation = builder.build();
        var masks = new ArrayList<long[]>();
        for (var settings : new CarverSettings[]{new CarverSettings(false, false), new CarverSettings(true, false),
                new CarverSettings(false, true)}) {
            json.addProperty("use_caves", settings.useCaves());
            json.addProperty("use_ravines", settings.useRavines());
            var source = codec.parse(ops, json).result().orElseThrow();
            var saved = codec.encodeStart(ops, source).result().orElseThrow();
            var restored = codec.parse(ops, saved).result().orElseThrow();
            helper.assertTrue(restored.carverSettings().equals(settings), "Carver settings did not round trip");
            var generator = new NoiseBasedChunkGenerator(restored, original.generatorSettings());
            var center = new ChunkPos(0, 0);
            var region = stoneRegion(helper, center, generation);
            var chunk = (ProtoChunk) region.getChunk(center.x, center.z);
            generator.applyCarvers(region, level.getSeed(), level.getChunkSource().randomState(), level.getBiomeManager(),
                    level.structureManager().forWorldGenRegion(region), chunk, GenerationStep.Carving.AIR);
            masks.add(chunk.getOrCreateCarvingMask(GenerationStep.Carving.AIR).toArray());
        }
        helper.assertTrue(masks.get(0).length == 0, "A disabled carver modified the chunk");
        helper.assertTrue(masks.get(1).length != 0 && masks.get(2).length != 0 && !Arrays.equals(masks.get(1), masks.get(2)),
                "Expected distinct masks for cave-only and ravine-only generation");
        helper.succeed();
    }

    private static WorldGenRegion stoneRegion(GameTestHelper helper, ChunkPos center, BiomeGenerationSettings generation) {
        var level = helper.getLevel();
        var registry = level.registryAccess().registryOrThrow(Registries.BIOME);
        var chunks = new ArrayList<ChunkAccess>(17 * 17);
        for (int z = center.z - 8; z <= center.z + 8; z++) {
            for (int x = center.x - 8; x <= center.x + 8; x++) {
                var chunk = new ProtoChunk(new ChunkPos(x, z), UpgradeData.EMPTY, level, registry, null);
                chunk.setStatus(ChunkStatus.SURFACE);
                var settings = chunk.getPos().equals(center) ? generation : BiomeGenerationSettings.EMPTY;
                chunk.carverBiome(() -> settings);
                chunks.add(chunk);
            }
        }
        var target = chunks.get(8 * 17 + 8);
        var cursor = new BlockPos.MutableBlockPos();
        for (int x = center.getMinBlockX(); x <= center.getMaxBlockX(); x++)
            for (int z = center.getMinBlockZ(); z <= center.getMaxBlockZ(); z++)
                for (int y = level.getMinBuildHeight(); y < 180; y++)
                    target.setBlockState(cursor.set(x, y, z), Blocks.STONE.defaultBlockState(), false);
        return new WorldGenRegion(level, chunks, ChunkStatus.CARVERS, 0);
    }
}
