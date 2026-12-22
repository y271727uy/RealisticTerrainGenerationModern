package rtgm.y271727uy.worldgen.terrain;

import com.mojang.serialization.JsonOps;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.RtgBiomeSource;

@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class StructureSettingsTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void structureSettingsGateNewStarts(GameTestHelper helper) {
        var level = helper.getLevel();
        var registries = level.registryAccess();
        var original = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var source = (RtgBiomeSource) original.getBiomeSource();
        var codec = RtgBiomeSource.CODEC;
        var ops = RegistryOps.create(JsonOps.INSTANCE, registries);
        var json = codec.encodeStart(ops, source).result().orElseThrow().getAsJsonObject();
        var keys = List.of("use_villages", "use_mineshafts", "use_temples", "use_monuments", "use_mansions", "use_strongholds");
        helper.assertTrue(keys.stream().noneMatch(json::has), "Previous presets should retain enabled structures");
        keys.forEach(key -> json.addProperty(key, false));
        var disabled = codec.parse(ops, json).result().orElseThrow();
        var saved = codec.encodeStart(ops, disabled).result().orElseThrow();
        var restored = codec.parse(ops, saved).result().orElseThrow();
        var structures = registries.registryOrThrow(Registries.STRUCTURE);
        for (var key : List.of(BuiltinStructures.VILLAGE_PLAINS, BuiltinStructures.VILLAGE_DESERT, BuiltinStructures.VILLAGE_SNOWY,
                BuiltinStructures.VILLAGE_SAVANNA, BuiltinStructures.VILLAGE_TAIGA, BuiltinStructures.MINESHAFT,
                BuiltinStructures.MINESHAFT_MESA, BuiltinStructures.DESERT_PYRAMID, BuiltinStructures.JUNGLE_TEMPLE,
                BuiltinStructures.SWAMP_HUT, BuiltinStructures.IGLOO, BuiltinStructures.OCEAN_MONUMENT,
                BuiltinStructures.WOODLAND_MANSION, BuiltinStructures.STRONGHOLD)) {
            var holder = structures.getHolderOrThrow(key);
            helper.assertTrue(source.structureSettings().allows(holder) && !restored.structureSettings().allows(holder),
                    "Unexpected structure setting for " + key.location());
        }
        helper.assertTrue(restored.structureSettings().allows(structures.getHolderOrThrow(BuiltinStructures.TRAIL_RUINS)),
                "A structure with no legacy switch was blocked");

        var configured = new NoiseBasedChunkGenerator(restored, original.generatorSettings());
        var sets = registries.registryOrThrow(Registries.STRUCTURE_SET);
        var randomState = level.getChunkSource().randomState();
        var originalState = original.createState(sets.asLookup(), randomState, level.getSeed());
        var disabledState = configured.createState(sets.asLookup(), randomState, level.getSeed());
        var placement = sets.getOrThrow(BuiltinStructureSets.MINESHAFTS).placement();
        var biomes = registries.registryOrThrow(Registries.BIOME);
        var mineshaft = structures.getOrThrow(BuiltinStructures.MINESHAFT);
        for (int x = 0; x < 24; x++) {
            for (int z = 0; z < 24; z++) {
                if (!placement.isStructureChunk(originalState, x, z)) continue;
                var pos = new ChunkPos(x, z);
                var enabledChunk = new ProtoChunk(pos, UpgradeData.EMPTY, level, biomes, null);
                original.createStructures(registries, originalState, level.structureManager(), enabledChunk, level.getStructureManager());
                var start = enabledChunk.getStartForStructure(mineshaft);
                if (start == null || !start.isValid()) continue;

                var disabledChunk = new ProtoChunk(pos, UpgradeData.EMPTY, level, biomes, null);
                configured.createStructures(registries, disabledState, level.structureManager(), disabledChunk, level.getStructureManager());
                helper.assertTrue(disabledChunk.getStartForStructure(mineshaft) == null,
                        "Disabled mineshaft was generated at " + pos);
                helper.succeed();
                return;
            }
        }
        helper.fail("Expected a mineshaft candidate in the seed fixture");
    }
}
