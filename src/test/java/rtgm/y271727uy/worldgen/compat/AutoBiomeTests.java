package rtgm.y271727uy.worldgen.compat;

import java.nio.file.Files;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.data.worldgen.SurfaceRuleData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.ClimateRidges;
import rtgm.y271727uy.worldgen.ModernBiomeTests;
import rtgm.y271727uy.worldgen.RtgBiomeSource;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.biome.Climate;
import rtgm.y271727uy.worldgen.biome.Placement;
import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;

/** Runs with src/test/autopack, which plays an unknown mod, or once more after that pack was taken away. */
@GameTestHolder(RTGMod.MOD_ID + "_auto")
@PrefixGameTestTemplate(false)
public final class AutoBiomeTests {
    private static final boolean REMOVED = Boolean.getBoolean("rtgm.packRemoved");
    private static final boolean BOP = ModList.get().isLoaded("biomesoplenty");

    /** Vanilla biomes the pack removes, one through the tag and the others through landscape files. */
    private static final List<String> EXCLUDED = List.of("minecraft:cherry_grove", "minecraft:lukewarm_ocean",
            "minecraft:cold_ocean", "minecraft:snowy_beach", "minecraft:stony_shore");

    private static String where(String biome) {
        var id = AutoLandscape.id(new ResourceLocation(biome));
        var found = new TreeSet<String>();
        for (var climate : Climate.values()) for (var placement : Placement.values()) for (var member : RealisticBiomes.pool(climate, placement)) {
            if (member.id().equals(id)) found.add(climate + "/" + placement + "/" + ((AutoLandscape) member).relief());
        }
        return String.join(",", found);
    }

    private static void expect(GameTestHelper helper, String biome, String place) {
        helper.assertTrue(where(biome).equals(place), biome + " is at '" + where(biome) + "', expected '" + place + "'");
    }

    @GameTest(template = "empty")
    public static void unknownBiomesFindTheirPlace(GameTestHelper helper) {
        expect(helper, "wilds:amber_steppe", REMOVED ? "" : "COLD/CORE/PLAINS");
        expect(helper, "wilds:glass_peaks", REMOVED ? "" : "SNOW/CORE/PEAKS");
        expect(helper, "wilds:coral_sea", REMOVED ? "" : "COLD/OCEAN/OCEAN");
        expect(helper, "wilds:amber_shore", REMOVED ? "" : "COLD/COAST/BEACH");
        expect(helper, "wilds:season_grove", REMOVED ? "" : "COLD/CORE/PLAINS"); // its broken override is ignored
        expect(helper, "wilds:redrock", REMOVED ? "" : "HOT/SMALL/BADLANDS");
        expect(helper, "minecraft:sunflower_plains", "COLD/CORE/HILLS");
        for (String absent : List.of("hidden", "blocked", "backwards", "river_conflict", "forbidden", "echo_cave")) expect(helper, "wilds:" + absent, "");
        helper.assertTrue(RealisticBiomes.caves().contains(new ResourceLocation("wilds:echo_cave")) != REMOVED, "Cave biome " + RealisticBiomes.caves());
        for (var biome : RealisticBiomes.all()) helper.assertTrue(RealisticBiomes.all().get(biome.index()) == biome, "Index of " + biome);
        helper.succeed();
    }

    /** Every tagged surface biome of every mod has a landscape and can be located. */
    @GameTest(template = "empty")
    public static void nothingIsLeftOut(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var possible = helper.getLevel().getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
        var missing = new TreeSet<String>();
        for (var holder : registry.getTagOrEmpty(net.minecraft.tags.BiomeTags.IS_OVERWORLD)) {
            if (!possible.contains(holder)) missing.add(holder.unwrapKey().orElseThrow().location().toString());
        }
        missing.removeAll(List.of("wilds:blocked", "wilds:backwards", "wilds:river_conflict", "wilds:forbidden"));
        missing.removeAll(EXCLUDED);
        helper.assertTrue(missing.isEmpty(), "Never generated: " + missing);
        if (BOP) helper.assertTrue(TerraBlenderBridge.overworldBiomes(registry).stream().anyMatch(key -> key.location().getNamespace().equals("biomesoplenty")),
                "TerraBlender regions were not read");
        helper.succeed();
    }

    /** Exclusion covers written landscapes, default seas and shores, and wins over a landscape file. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void excludedBiomesNeverGenerate(GameTestHelper helper) {
        var possible = new TreeSet<String>();
        for (var holder : helper.getLevel().getChunkSource().getGenerator().getBiomeSource().possibleBiomes()) {
            possible.add(holder.unwrapKey().orElseThrow().location().toString());
        }
        for (String id : EXCLUDED) {
            helper.assertTrue(!possible.contains(id), id + " can still generate");
            helper.assertTrue(RealisticBiomes.excluded().contains(new ResourceLocation(id)), id + " was not saved as excluded");
        }
        helper.assertTrue(!possible.contains("wilds:forbidden"), "A landscape file overruled the exclude tag");
        var layout = new TerrainNoise(123456789L).layout();
        boolean sea = false;
        for (int x = -120; x < 120; x++) for (int z = -120; z < 120; z++) {
            var biome = layout.profileAt(x * 131, z * 131);
            sea |= biome.ocean();
            helper.assertTrue(!EXCLUDED.contains(biome.biome().toString()), biome + " is excluded but was selected");
        }
        helper.assertTrue(sea, "No sea is left");
        helper.succeed();
    }

    /** The river is no landscape, but vanilla sorts its features together with all others. */
    @GameTest(template = "empty")
    public static void fixedBiomesCountAsFeatureNeighbours(GameTestHelper helper) {
        if (REMOVED) {
            helper.succeed();
            return;
        }
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var conflict = biomes.getHolderOrThrow(ResourceKey.create(Registries.BIOME, new ResourceLocation("wilds:river_conflict")));
        var fixed = ((RtgBiomeSource) helper.getLevel().getChunkSource().getGenerator().getBiomeSource()).fixedBiomes();
        helper.assertTrue(WorldPalette.withoutFeatureCycles(biomes, List.of(conflict), List.of(), Set.of(), false).size() == 1,
                "The sample must conflict with the river alone");
        helper.assertTrue(WorldPalette.withoutFeatureCycles(biomes, List.of(conflict), fixed, Set.of(), false).isEmpty(), "The river was not checked");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void emptyClimateBorrowsLand(GameTestHelper helper) {
        Map<Climate, Map<Placement, List<ResourceLocation>>> pools = new EnumMap<>(Climate.class);
        pools.put(Climate.SNOW, Map.of(Placement.CORE, List.of(RealisticBiomes.SNOWY_PLAINS.id())));
        pools.put(Climate.COLD, Map.of(Placement.CORE, List.of(RealisticBiomes.TAIGA.id())));
        pools.put(Climate.HOT, Map.of(Placement.CORE, List.of(RealisticBiomes.SAVANNA.id())));
        var saved = new SavedPalette(pools, Map.of(), List.of(), List.of());
        var landscapes = new HashMap<ResourceLocation, RealisticBiome>();
        landscapes.put(RealisticBiomes.TAIGA.id(), RealisticBiomes.TAIGA);
        landscapes.put(RealisticBiomes.SAVANNA.id(), RealisticBiomes.SAVANNA);
        helper.assertTrue(WorldPalette.spareLand(Climate.SNOW, saved, landscapes, new HashSet<>()) == RealisticBiomes.TAIGA, "The nearest climate must help out");
        landscapes.clear();
        var excluded = new HashSet<>(Set.of(RealisticBiomes.SNOWY_PLAINS.biome()));
        helper.assertTrue(WorldPalette.spareLand(Climate.SNOW, saved, landscapes, excluded) == RealisticBiomes.SNOWY_PLAINS
                && excluded.isEmpty(), "Without any land the default must return");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void reliefsAreBounded(GameTestHelper helper) {
        var noise = new TerrainNoise(123456789L);
        for (var relief : Relief.values()) {
            float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
            for (int i = 0; i < 2000; i++) {
                float height = relief.height(noise, i * 97 - 90000, i * 61 - 50000, 1f, 1f, 2f);
                low = Math.min(low, height);
                high = Math.max(high, height);
            }
            helper.assertTrue(low > 15 && high < 256, relief + " spans " + low + ".." + high);
            helper.assertTrue(relief.sea() ? high < 63 : high >= 62, relief + " spans " + low + ".." + high);
        }
        helper.succeed();
    }

    /** The slot count of every pool is what keeps an existing world in place. */
    @GameTest(template = "empty")
    public static void worldKeepsItsPools(GameTestHelper helper) throws Exception {
        var file = helper.getLevel().getServer().getWorldPath(LevelResource.ROOT).resolve("data/rtgm_biomes.json");
        helper.assertTrue(Files.exists(file), "No saved pools");
        var saved = SavedPalette.read(file);
        saved.pools().forEach((climate, placements) -> placements.forEach((placement, ids) -> {
            var live = RealisticBiomes.pool(climate, placement);
            boolean shared = placement == Placement.OCEAN || placement == Placement.COAST || placement == Placement.DEEP_OCEAN;
            helper.assertTrue(shared || live.size() == ids.size(), climate + "/" + placement + " changed from " + ids + " to " + live);
            for (int i = 0; i < live.size() && !shared; i++) {
                boolean gone = REMOVED && ids.get(i).getPath().startsWith("auto/wilds/");
                helper.assertTrue(live.get(i).id().equals(ids.get(i)) != gone, "Slot " + i + " of " + climate + "/" + placement + " holds " + live.get(i));
            }
        }));
        helper.assertTrue(saved.reliefs().containsKey(new ResourceLocation("wilds:amber_steppe")), "The file must still list a removed biome");
        var copy = file.resolveSibling("rtgm_biomes_test.json");
        saved.write(copy);
        helper.assertTrue(saved.equals(SavedPalette.read(copy)), "Pools change when saved");
        Files.writeString(copy, "{broken");
        helper.assertTrue(SavedPalette.read(copy) == null && Files.exists(file.resolveSibling("rtgm_biomes_test.json.broken")), "A broken file must be kept aside");
        Map<Climate, Map<Placement, List<ResourceLocation>>> lost = new EnumMap<>(Climate.class);
        lost.put(Climate.HOT, Map.of(Placement.CORE, List.of(new ResourceLocation("a:b"), new ResourceLocation("a:c"))));
        helper.assertTrue(SavedPalette.resolve(lost, id -> null, RealisticBiomes::fallback).get(Climate.HOT).get(Placement.CORE)
                .equals(List.<RealisticBiome>of(RealisticBiomes.DESERT, RealisticBiomes.DESERT)), "A pool without members needs its default");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void surfaceRulesFollowTheOverworld(GameTestHelper helper) {
        var settings = helper.getLevel().registryAccess().registryOrThrow(Registries.NOISE_SETTINGS);
        var own = settings.getOrThrow(net.minecraft.resources.ResourceKey.create(Registries.NOISE_SETTINGS, new ResourceLocation("rtgm:overworld"))).surfaceRule();
        helper.assertTrue(own.equals(SurfaceRuleData.overworld()), "RTGM's settings must be recognised as unchanged");
        var normal = settings.getOrThrow(NoiseGeneratorSettings.OVERWORLD).surfaceRule();
        helper.assertTrue(BOP != ModSurfaceRules.orElse(own).equals(normal), "Wrong rules for unchanged settings");
        SurfaceRules.RuleSource custom = SurfaceRules.state(Blocks.GLASS.defaultBlockState());
        helper.assertTrue(BOP != ModSurfaceRules.orElse(custom).equals(custom), "A pack's own rules were replaced");
        ModSurfaceRules.orElse(own);
        helper.succeed();
    }

    /**
     * Real chunks in every landscape, including the automatic ones. The reopened world is checked on new land:
     * vanilla itself turns a removed biome inside a saved chunk into plains.
     */
    @GameTest(template = "empty", timeoutTicks = 24000)
    public static void automaticChunks(GameTestHelper helper) { ModernBiomeTests.modernChunks(helper, REMOVED ? 5000 : 0); }

    /** The modded surface must come from the mod's own rules, not from an RTGC painter. */
    @GameTest(template = "empty", timeoutTicks = 24000)
    public static void nativeSurfaces(GameTestHelper helper) {
        var level = helper.getLevel();
        var noise = ((ClimateRidges) level.getChunkSource().randomState().sampler().weirdness()).noise();
        var blocks = new TreeSet<String>();
        int chunks = 0;
        for (int a = -90; a <= 90 && chunks < 40; a++) for (int b = -90; b <= 90 && chunks < 40; b++) {
            var pos = new ChunkPos(a * 7, b * 7);
            int x = pos.getMinBlockX() + 8, z = pos.getMinBlockZ() + 8;
            if (!noise.layout().profileAt(x, z).biome().getPath().matches("volcanic_plains|wasteland|origin_valley|dryland|amber_steppe")) continue;
            if (noise.columns(x, z).riverBed(x, z)) continue;
            chunks++;
            var chunk = level.getChunk(pos.x, pos.z, ChunkStatus.SURFACE);
            var state = chunk.getBlockState(new BlockPos(x, chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), z));
            blocks.add(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        }
        com.mojang.logging.LogUtils.getLogger().info("RTGM exact native surfaces in {} chunks: {}", chunks, blocks);
        helper.assertTrue(REMOVED || chunks > 0 && blocks.contains("minecraft:grass_block"), "No native grass in " + blocks);
        helper.assertTrue(!BOP || blocks.stream().anyMatch(block -> block.startsWith("biomesoplenty:")), "No modded surface in " + blocks);
        helper.succeed();
    }
}
