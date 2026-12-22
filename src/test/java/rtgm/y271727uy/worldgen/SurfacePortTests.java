package rtgm.y271727uy.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.surface.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class SurfacePortTests {
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void surfaceProfilePipeline(GameTestHelper helper) throws Exception {
        if (VanillaPools.changed(helper)) return;
        Map<Long, TerrainNoise> banks = new HashMap<>();
        java.util.Set<String> required = java.util.Set.of("DESERT", "BEACH", "SNOWY_BEACH", "COLD_OCEAN", "DEEP_OCEAN",
                "BADLANDS", "WOODED_BADLANDS", "ERODED_BADLANDS", "WINDSWEPT_SAVANNA", "SAVANNA_PLATEAU",
                "MUSHROOM_FIELDS", "SAVANNA");
        java.util.Set<String> checked = new java.util.HashSet<>();
        try (var stream = SurfacePortTests.class.getResourceAsStream("/rtgc-layout-golden.tsv")) {
            if (stream == null) throw new IllegalStateException("Missing geographic surface anchors");
            try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null && checked.size() < required.size();) {
                    if (line.startsWith("#") || line.isBlank()) continue;
                    String[] row = line.split("\t");
                    String kind = row[6];
                    if (!required.contains(kind) || checked.contains(kind)) continue;
                    int terrainTop = kind.equals("SNOWY_BEACH") ? 300 : 80;
                    TerrainNoise bank = banks.computeIfAbsent(Long.parseLong(row[0]), TerrainNoise::new);
                    int anchorX = Integer.parseInt(row[1]), anchorZ = Integer.parseInt(row[2]);
                    var chunkPos = new ChunkPos(Math.floorDiv(anchorX, 16), Math.floorDiv(anchorZ, 16));
                    int originX = chunkPos.getMinBlockX(), originZ = chunkPos.getMinBlockZ();
                    var landscape = bank.columns(originX, originZ);
                    BlockPos target = null;
                    for (int x = 0; x < 16 && target == null; x++) for (int z = 0; z < 16; z++) {
                        if (landscape.surface(x, z).id().getPath().toUpperCase(java.util.Locale.ROOT).equals(kind) && !landscape.riverBed(x, z)) {
                            target = new BlockPos(originX + x, terrainTop, originZ + z);
                            break;
                        }
                    }
                    if (target == null) continue;
                    var chunk = new ProtoChunk(chunkPos, UpgradeData.EMPTY, helper.getLevel(),
                            helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME), null);
                    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
                    for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y <= terrainTop; y++) {
                        chunk.setBlockState(pos.set(originX + x, y, originZ + z), Blocks.STONE.defaultBlockState(), false);
                    }
                    boolean mesa = kind.equals("BADLANDS") || kind.equals("WOODED_BADLANDS") || kind.equals("ERODED_BADLANDS")
                            || kind.equals("WINDSWEPT_SAVANNA") || kind.equals("SAVANNA_PLATEAU");
                    if (mesa) {
                        chunk.setBlockState(new BlockPos(target.getX(), 70, target.getZ()), Blocks.AIR.defaultBlockState(), false);
                        chunk.setBlockState(new BlockPos(target.getX(), 68, target.getZ()), Blocks.WATER.defaultBlockState(), false);
                        chunk.setBlockState(new BlockPos(target.getX(), 67, target.getZ()), Blocks.LAVA.defaultBlockState(), false);
                        chunk.setBlockState(new BlockPos(target.getX(), 66, target.getZ()), Blocks.DEEPSLATE.defaultBlockState(), false);
                    }
                    var prepared = RtgSurfacePipeline.prepare(chunk, bank);
                    // Flat controlled slope isolates profile wiring and snow writeback.
                    java.util.Arrays.fill(prepared.heights(), terrainTop + 0.875f);
                    // Simulate a conflicting vanilla surface after snapshot capture.
                    chunk.setBlockState(target, Blocks.OBSIDIAN.defaultBlockState(), false);
                    prepared.apply();
                    var top = chunk.getBlockState(target);
                    var expected = kind.equals("SNOWY_BEACH") ? Blocks.SNOW_BLOCK
                            : kind.equals("DEEP_OCEAN") ? Blocks.GRAVEL
                            : kind.equals("MUSHROOM_FIELDS") ? Blocks.MYCELIUM : Blocks.SAND;
                    if (kind.equals("SAVANNA")) {
                        helper.assertTrue(top.is(Blocks.GRASS_BLOCK) || top.is(Blocks.SAND), "Savanna mix painter did not run");
                    } else helper.assertTrue(top.is(expected), kind + " painter was not applied to the blended profile: " + top);
                    if (mesa) {
                        for (int y : new int[]{64, 69}) {
                            var layer = chunk.getBlockState(new BlockPos(target.getX(), y, target.getZ()));
                            helper.assertTrue(layer.is(Blocks.ORANGE_TERRACOTTA) || layer.is(Blocks.LIGHT_GRAY_TERRACOTTA)
                                    || layer.is(Blocks.WHITE_TERRACOTTA), "Mesa geology missing below the outer skin at Y=" + y);
                        }
                        helper.assertTrue(chunk.getBlockState(new BlockPos(target.getX(), 63, target.getZ())).is(Blocks.STONE), "Mesa geology crossed the Y=63 cutoff");
                        helper.assertTrue(chunk.getBlockState(new BlockPos(target.getX(), 70, target.getZ())).isAir(), "Mesa filled a noise cave");
                        helper.assertTrue(chunk.getBlockState(new BlockPos(target.getX(), 68, target.getZ())).is(Blocks.WATER), "Mesa filled an aquifer");
                        helper.assertTrue(chunk.getBlockState(new BlockPos(target.getX(), 67, target.getZ())).is(Blocks.LAVA), "Mesa filled a lava cavity");
                        helper.assertTrue(chunk.getBlockState(new BlockPos(target.getX(), 66, target.getZ())).is(Blocks.DEEPSLATE), "Mesa replaced protected deepslate");
                    }
                    if (kind.endsWith("OCEAN")) {
                        helper.assertTrue(chunk.getBlockState(target.below(5)).is(expected), "Ocean skin must be six blocks thick");
                        helper.assertTrue(chunk.getBlockState(target.below(6)).is(Blocks.STONE), "Ocean skin exceeded six blocks");
                    }
                    if (kind.equals("SNOWY_BEACH")) {
                        var cap = chunk.getBlockState(target.above());
                        helper.assertTrue(cap.is(Blocks.SNOW) && cap.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) == 7,
                                "Fractional-height snow cap above Y=255 was lost during surface writeback");
                        var ceiling = new RtgSurfacePipeline.Snapshot(-64, 320);
                        SurfaceSnow.calcSnowHeight(0, 318, 0, ceiling, prepared.heights());
                        helper.assertTrue(ceiling.getBlockState(0, 319, 0).isAir(), "Snow cap must respect the build ceiling");
                    }
                    checked.add(kind);
                }
            }
        }
        helper.assertTrue(checked.equals(required), "Missing real surface profiles: " + required + " checked=" + checked);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void upstreamSurfaceParity(GameTestHelper helper) throws Exception {
        Map<Long, TerrainNoise> banks = new HashMap<>();
        Map<String, SurfaceBase> painters = new HashMap<>();
        int count = 0;
        boolean chaparralMixed = false;
        try (var stream = SurfacePortTests.class.getResourceAsStream("/rtgc-surface-golden.tsv")) {
            if (stream == null) throw new IllegalStateException("Missing old surface fixture");
            try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null;) {
                    if (line.startsWith("#") || line.isBlank()) continue;
                    String[] row = line.split("\t");
                    long seed = Long.parseLong(row[0]);
                    String kind = row[1];
                    int top = Integer.parseInt(row[2]), x = Integer.parseInt(row[5]), z = Integer.parseInt(row[6]);
                    float slope = Float.parseFloat(row[3]), river = Float.parseFloat(row[4]);
                    var column = new RtgSurfacePipeline.Snapshot(-64, 320);
                    for (int y = 0; y < 320; y++) column.setBlockState(x, y, z,
                            (y <= top ? Blocks.STONE : y <= 62 ? Blocks.WATER : Blocks.AIR).defaultBlockState());
                    float[] heights = new float[256];
                    for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) heights[i * 16 + j] = top + Float.parseFloat(row[8]) + (i - x) * slope;
                    SurfaceBase painter = painters.computeIfAbsent(kind, ignored -> switch (kind) {
                        case "grass" -> new SurfaceGrassland(Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState(),
                                Blocks.STONE.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState());
                        case "mountain" -> new SurfaceMountainStone(Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState(), false, null, 0f);
                        case "chain" -> new SurfaceMountainStoneMix1(Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState(),
                                false, null, 0f, 1.5f, 60f, 65f, 1.5f, Blocks.CYAN_TERRACOTTA.defaultBlockState(), 0.2f);
                        case "ocean_shallow", "ocean_deep" -> new SurfaceOcean(kind.equals("ocean_shallow"));
                        case "coast_ice" -> new SurfaceCoastIce();
                        case "tundra" -> new SurfaceTundra(Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState());
                        case "mountain_snow", "mountain_snow_beach" -> new SurfaceMountainSnow(Blocks.GRASS_BLOCK.defaultBlockState(),
                                Blocks.DIRT.defaultBlockState(), kind.equals("mountain_snow_beach"), Blocks.SAND.defaultBlockState(), 0.2f);
                        case "mesa", "mesa_river" -> new SurfaceMesa(Blocks.SAND.defaultBlockState(), Blocks.SAND.defaultBlockState(), (byte) 1);
                        case "savanna", "chaparral" -> new SurfaceGrasslandMix1(Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState(),
                                Blocks.SAND.defaultBlockState(), Blocks.STONE.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState(),
                                kind.equals("savanna") ? 13f : 26f, kind.equals("savanna") ? .27f : .35f);
                        case "mushroom" -> new SurfaceGrassland(Blocks.MYCELIUM.defaultBlockState(), Blocks.DIRT.defaultBlockState(),
                                Blocks.STONE.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState());
                        case "boreal" -> new SurfaceMountainSnow(Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState(), true,
                                Blocks.SAND.defaultBlockState(), .45f, 1.5f, 60f, 65f, .4f, 130f, 50f, 1.5f);
                        case "meadow", "rainforest" -> new SurfaceMountainStone(Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState(),
                                false, null, kind.equals("meadow") ? 1.2f : 1.3f);
                        case "coast" -> new SurfaceCoastDunes();
                        case "canyon" -> new SurfaceCanyon(Blocks.SAND.defaultBlockState(), Blocks.SAND.defaultBlockState(), (byte) 1, 0);
                        case "dune_valley" -> new SurfaceDuneValley(Blocks.RED_SAND.defaultBlockState(),
                                Blocks.RED_SAND.defaultBlockState(), 300f, false, false);
                        case "island" -> new SurfaceIslandMountainStone(Blocks.GRASS_BLOCK.defaultBlockState(),
                                Blocks.DIRT.defaultBlockState(), 67, Blocks.SAND.defaultBlockState(), 0f);
                        case "desert", "desert_river" -> new SurfaceDesertMountain(Blocks.SAND.defaultBlockState(),
                                Blocks.SANDSTONE.defaultBlockState(), false, null, 0f);
                        default -> throw new IllegalArgumentException(kind);
                    });
                    var context = new SurfaceContext(banks.computeIfAbsent(seed, TerrainNoise::new), new Random(seed ^ 921L));
                    painter.paintTerrain(column, Integer.parseInt(row[11]), Integer.parseInt(row[12]), x, z, -1, context, heights, river, null);
                    if (kind.equals("desert_river") || kind.equals("mesa_river")) new SurfaceRiverOasis().paintTerrain(column,
                            Integer.parseInt(row[11]), Integer.parseInt(row[12]), x, z, -1, context, heights, river, null);
                    String[] expected = row[7].split(",");
                    for (int depth = 0; depth < expected.length; depth++) {
                        String block = BuiltInRegistries.BLOCK.getKey(column.getBlockState(x, top - depth, z).getBlock()).getPath();
                        helper.assertTrue(block.equals(expected[depth]), "Surface mismatch " + kind + " top=" + top
                                + " slope=" + slope + " depth=" + depth + " expected=" + expected[depth] + " actual=" + block);
                    }
                    String[] cap = row[9].split(",");
                    for (int above = 1; above <= 2; above++) {
                        var state = column.getBlockState(x, top + above, z);
                        String actual = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                        if (state.is(Blocks.SNOW)) actual += ":" + state.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS);
                        helper.assertTrue(actual.equals(cap[above - 1]), "Snow cap mismatch " + kind + " above=" + above
                                + " expected=" + cap[above - 1] + " actual=" + actual);
                    }
                    var digest = java.security.MessageDigest.getInstance("SHA-256");
                    StringBuilder all = new StringBuilder();
                    for (int y = 0; y < 256; y++) {
                        var state = column.getBlockState(x, y, z);
                        all.append(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
                        if (state.is(Blocks.SNOW)) all.append(':').append(state.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS));
                        all.append(';');
                    }
                    String actualDigest = java.util.HexFormat.of().formatHex(digest.digest(all.toString().getBytes(StandardCharsets.UTF_8)));
                    helper.assertTrue(actualDigest.equals(row[10]), "Whole-column surface mismatch " + kind + " top=" + top + " slope=" + slope);
                    chaparralMixed |= kind.equals("chaparral") && column.getBlockState(x, top, z).is(Blocks.SAND);
                    count++;
                }
            }
        }
        helper.assertTrue(chaparralMixed, "Fixture must exercise the chaparral sand mix branch");
        helper.assertTrue(count == 49950, "Incomplete surface fixture coverage");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void modernSurfaceProtection(GameTestHelper helper) throws Exception {
        long seed = 123456789L;
        int worldX = 0, worldZ = 0;
        boolean found = false;
        try (var stream = SurfacePortTests.class.getResourceAsStream("/rtgc-blend-golden.tsv")) {
            if (stream == null) throw new IllegalStateException("Missing blended chain fixture");
            try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null;) {
                    if (line.startsWith("#") || line.isBlank()) continue;
                    String[] row = line.split("\t");
                    if (Long.parseLong(row[0]) == seed && row[4].endsWith("_CHAIN")) {
                        worldX = Integer.parseInt(row[1]); worldZ = Integer.parseInt(row[2]); found = true; break;
                    }
                }
            }
        }
        helper.assertTrue(found, "Expected a real mountain chain in the independent fixture");
        TerrainNoise noise = new TerrainNoise(seed);
        var chunkPos = new ChunkPos(Math.floorDiv(worldX, 16), Math.floorDiv(worldZ, 16));
        var chunk = new ProtoChunk(chunkPos, UpgradeData.EMPTY, helper.getLevel(),
                helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME), null);
        int originX = chunkPos.getMinBlockX(), originZ = chunkPos.getMinBlockZ();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            for (int y = 0; y <= 80; y++) {
                if (y >= 21 && y <= 30) continue;
                chunk.setBlockState(pos.set(originX + x, y, originZ + z), Blocks.STONE.defaultBlockState(), false);
            }
        }
        var prepared = RtgSurfacePipeline.prepare(chunk, noise);
        BlockPos deepslate = new BlockPos(worldX, 79, worldZ), bedrock = deepslate.below();
        chunk.setBlockState(deepslate, Blocks.DEEPSLATE.defaultBlockState(), false);
        chunk.setBlockState(bedrock, Blocks.BEDROCK.defaultBlockState(), false);
        prepared.apply();
        helper.assertTrue(chunk.getBlockState(deepslate).is(Blocks.DEEPSLATE), "Surface replaced modern deepslate");
        helper.assertTrue(chunk.getBlockState(bedrock).is(Blocks.BEDROCK), "Surface replaced modern bedrock");
        helper.assertTrue(chunk.getBlockState(new BlockPos(worldX, 20, worldZ)).is(Blocks.STONE), "Surface painted a deep noise-cave floor");
        boolean changed = false;
        for (int y = 75; y <= 80; y++) {
            if (y == 78 || y == 79) continue;
            changed |= !chunk.getBlockState(new BlockPos(worldX, y, worldZ)).is(Blocks.STONE);
        }
        helper.assertTrue(changed, "Real mountain-chain surface painter did not run");
        helper.succeed();
    }
}
