package rtgm.y271727uy.worldgen;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.terrain.RtgTerrainLayout;
import rtgm.y271727uy.worldgen.terrain.TerrainBlend;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LayoutPortTests {
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void upstreamBlendedColumns(GameTestHelper helper) throws Exception {
        if (VanillaPools.changed(helper)) return;
        Map<Long, TerrainNoise> banks = new HashMap<>();
        int count = 0;
        try (var stream = LayoutPortTests.class.getResourceAsStream("/rtgc-blend-golden.tsv")) {
            if (stream == null) throw new IllegalStateException("Missing upstream blend fixture");
            try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null;) {
                    if (line.startsWith("#") || line.isBlank()) continue;
                    String[] row = line.split("\t");
                    long seed = Long.parseLong(row[0]);
                    int x = Integer.parseInt(row[1]), z = Integer.parseInt(row[2]);
                    TerrainBlend.Columns columns = banks.computeIfAbsent(seed, TerrainNoise::new).columns(x, z);
                    helper.assertTrue(Float.floatToIntBits(columns.height(x, z)) == Integer.parseUnsignedInt(row[3], 16),
                            "Upstream blended height mismatch at " + x + "," + z + " seed=" + seed);
                    helper.assertTrue(columns.surface(x, z).id().getPath().toUpperCase(java.util.Locale.ROOT).equals(row[4]),
                            "Upstream weighted surface selection mismatch at " + x + "," + z);
                    count++;
                }
            }
        }
        helper.assertTrue(count == 3072, "Incomplete blend fixture");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void upstreamLayoutParity(GameTestHelper helper) throws Exception {
        if (VanillaPools.changed(helper)) return;
        Map<Long, RtgTerrainLayout> layouts = new HashMap<>();
        int count = 0, climates = 0, islands = 0, ocean = 0;
        try (var stream = LayoutPortTests.class.getResourceAsStream("/rtgc-layout-golden.tsv")) {
            if (stream == null) throw new IllegalStateException("Missing upstream layout fixture");
            try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null;) {
                    if (line.startsWith("#") || line.isBlank()) continue;
                    String[] row = line.split("\t");
                    long seed = Long.parseLong(row[0]);
                    int x = Integer.parseInt(row[1]), z = Integer.parseInt(row[2]);
                    RtgTerrainLayout layout = layouts.computeIfAbsent(seed, RtgTerrainLayout::new);
                    String coordinate = " at " + x + "," + z + " seed=" + seed;
                    float shore = layout.getContinentValue(x, z);
                    helper.assertTrue(Float.floatToIntBits(shore) == Integer.parseUnsignedInt(row[3], 16),
                            "RTGC mainland mismatch" + coordinate);
                    helper.assertTrue(Float.floatToIntBits(layout.getClimateValue(x, z)) == Integer.parseUnsignedInt(row[4], 16),
                            "RTGC climate mismatch" + coordinate);
                    helper.assertTrue(layout.getClimateAt(x, z) == Integer.parseInt(row[5]), "Climate band mismatch" + coordinate);
                    helper.assertTrue(layout.profileAt(x, z).id().getPath().toUpperCase(java.util.Locale.ROOT).equals(row[6]), "RTGC pool selection mismatch" + coordinate);
                    int tier = layout.continents().getIslandSizeTier(x, z);
                    helper.assertTrue(tier == Integer.parseInt(row[7]), "Island tier mismatch" + coordinate);
                    climates |= 1 << (layout.getClimateAt(x, z) - 1);
                    if (tier >= 0) islands++;
                    if (shore < 0) ocean++;
                    count++;
                }
            }
        }
        helper.assertTrue(count == 1156 && climates == 15 && islands > 10 && ocean > 100,
                "Fixture must cover all climates, islands and open ocean");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void parallelLayoutAndBlending(GameTestHelper helper) {
        TerrainNoise shared = new TerrainNoise(123456789L);
        int[][] origins = {{0, 0}, {-16, -16}, {2048, -4096}, {-8192, 8192}};
        TerrainBlend.Columns[] expected = new TerrainBlend.Columns[origins.length];
        for (int i = 0; i < origins.length; i++) {
            expected[i] = TerrainBlend.build(shared, shared.layout(), origins[i][0] / 16, origins[i][1] / 16);
        }
        var workers = Executors.newFixedThreadPool(4);
        try {
            CompletableFuture<?>[] tasks = new CompletableFuture<?>[4];
            for (int worker = 0; worker < tasks.length; worker++) {
                int offset = worker;
                tasks[worker] = CompletableFuture.runAsync(() -> {
                    for (int sample = 0; sample < origins.length; sample++) {
                        int i = (sample + offset) % origins.length;
                        TerrainBlend.Columns actual = TerrainBlend.build(shared, shared.layout(), origins[i][0] / 16, origins[i][1] / 16);
                        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                            if (Float.floatToIntBits(actual.height(x, z)) != Float.floatToIntBits(expected[i].height(x, z))
                                    || actual.surface(x, z) != expected[i].surface(x, z)) {
                                throw new IllegalStateException("Parallel layout changed a blended column");
                            }
                        }
                    }
                }, workers);
            }
            CompletableFuture.allOf(tasks).join();
        } finally {
            workers.shutdownNow();
        }
        helper.succeed();
    }
}
