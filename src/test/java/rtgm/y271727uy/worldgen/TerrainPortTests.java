package rtgm.y271727uy.worldgen;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TerrainPortTests {
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void upstreamRiverParity(GameTestHelper helper) throws Exception {
        Map<Long, TerrainNoise> banks = new HashMap<>();
        int count = 0;
        int carved = 0;
        try (var stream = TerrainPortTests.class.getResourceAsStream("/rtgc-river-golden.tsv")) {
            if (stream == null) throw new IllegalStateException("Missing upstream river fixture");
            try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                for (String row; (row = reader.readLine()) != null;) {
                    if (row.startsWith("#") || row.isBlank()) continue;
                    String[] fields = row.split("\t");
                    long seed = Long.parseLong(fields[0]);
                    int x = Integer.parseInt(fields[1]);
                    int z = Integer.parseInt(fields[2]);
                    var river = banks.computeIfAbsent(seed, TerrainNoise::new).rivers();
                    float strength = river.rawStrength(x, z);
                    float height = river.carve(x, z, strength, 120f);
                    helper.assertTrue(Float.floatToIntBits(strength) == Integer.parseUnsignedInt(fields[3], 16),
                            "RTGC river strength mismatch at " + x + "," + z + " seed=" + seed);
                    helper.assertTrue(Float.floatToIntBits(height) == Integer.parseUnsignedInt(fields[4], 16),
                            "RTGC river carving mismatch at " + x + "," + z + " seed=" + seed);
                    if (height < 119f) carved++;
                    count++;
                }
            }
        }
        helper.assertTrue(count == 1156 && carved > 30, "River fixture must exercise real river carving");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void upstreamTerrainParity(GameTestHelper helper) throws Exception {
        Map<Long, TerrainNoise> banks = new HashMap<>();
        int count = 0;
        try (var stream = TerrainPortTests.class.getResourceAsStream("/rtgc-terrain-golden.tsv")) {
            if (stream == null) throw new IllegalStateException("Missing independent RTGC fixture");
            try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                for (String row; (row = reader.readLine()) != null;) {
                    if (row.startsWith("#") || row.isBlank()) continue;
                    String[] fields = row.split("\t");
                    long seed = Long.parseLong(fields[0]);
                    int x = Integer.parseInt(fields[1]);
                    int z = Integer.parseInt(fields[2]);
                    float river = Float.parseFloat(fields[3]);
                    String method = fields[4];
                    TerrainNoise bank = banks.computeIfAbsent(seed, TerrainNoise::new);
                    float value = switch (method) {
                        case "oceanShallow" -> TerrainBase.terrainOcean(x, z, bank, true);
                        case "oceanDeep" -> TerrainBase.terrainOcean(x, z, bank, false);
                        case "terrainHilly" -> TerrainBase.terrainHilly(x, z, bank, river, 230f, 120f, 0f, 260f, 68f);
                        case "marsh" -> TerrainBase.terrainMarsh(x, z, bank, 62f, river);
                        case "highland" -> TerrainBase.terrainHighland(x, z, bank, river, 6f, 120f, 65f, 200f);
                        case "highlandDetail" -> TerrainBase.terrainHighland(x, z, bank, river, 0f, 140f, 68f, 200f, 0.3f);
                        case "swampMountain" -> TerrainBase.terrainSwampMountain(x, z, bank, river, 135f, 300f);
                        case "grasslandHills" -> TerrainBase.terrainGrasslandHills(x, z, bank, river, 50f, 180f, 13f, 100f, 28f, 260f, 70f);
                        case "duneValley" -> TerrainBase.terrainDuneValley(x, z, bank, river, 300f);
                        case "islandTundra" -> TerrainBase.terrainIslandTundra(x, z, bank, river);
                        case "islandTropical" -> TerrainBase.terrainIslandTropical(x, z, bank, river);
                        case "canyon" -> TerrainBase.terrainCanyon(x, z, bank, river,
                                new float[]{2f, .5f, 6.5f, .5f, 14f, .5f, 19f, .5f}, 1f - river / 2f, 35f, 8, false, 69f);
                        default -> (float) TerrainBase.class.getMethod(method,
                                int.class, int.class, TerrainNoise.class, float.class).invoke(null, x, z, bank, river);
                    };
                    int expected = Integer.parseUnsignedInt(fields[5], 16);
                    helper.assertTrue(Float.floatToIntBits(value) == expected,
                            "RTGC mismatch: " + method + " seed=" + seed + " x=" + x + " z=" + z);
                    count++;
                }
            }
        }
        helper.assertTrue(count == 1656, "Incomplete upstream fixture coverage");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void parallelTerrainNoise(GameTestHelper helper) {
        TerrainNoise shared = new TerrainNoise(123456789L);
        float[] expected = new float[2048];
        for (int i = 0; i < expected.length; i++) expected[i] = sample(shared, i);
        ExecutorService workers = Executors.newFixedThreadPool(4);
        try {
            CompletableFuture<?>[] runs = new CompletableFuture<?>[4];
            for (int worker = 0; worker < runs.length; worker++) {
                final int offset = worker;
                runs[worker] = CompletableFuture.runAsync(() -> {
                    for (int i = 0; i < expected.length; i++) {
                        int index = (i * 31 + offset) % expected.length;
                        if (Float.floatToIntBits(sample(shared, index)) != Float.floatToIntBits(expected[index])) {
                            throw new IllegalStateException("Concurrent cellular cache changed terrain at " + index);
                        }
                    }
                }, workers);
            }
            CompletableFuture.allOf(runs).join();
        } finally {
            workers.shutdownNow();
        }
        helper.succeed();
    }

    private static float sample(TerrainNoise noise, int index) {
        return TerrainBase.terrainMountain(index * 101 - 100000, index * 79 - 80000, noise, 1f);
    }
}
