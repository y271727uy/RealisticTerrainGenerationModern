package rtgm.y271727uy.worldgen;

import rtgm.y271727uy.worldgen.noise.CellularNoise;
import rtgm.y271727uy.worldgen.noise.PerlinNoise;
import rtgm.y271727uy.worldgen.noise.SimplexNoise;
import rtgm.y271727uy.worldgen.noise.SpacedCellularNoise;
import rtgm.y271727uy.worldgen.terrain.RiverNetwork;
import rtgm.y271727uy.worldgen.terrain.LavaCaveLandmark;
import rtgm.y271727uy.worldgen.terrain.RtgTerrainLayout;
import rtgm.y271727uy.worldgen.terrain.TerrainBlend;
import rtgm.y271727uy.worldgen.terrain.VolcanoLandmark;
import java.util.LinkedHashMap;
import java.util.Map;

/** Per-RandomState noise bank, with RTGC's original seed + index convention. */
public final class TerrainNoise {
    private static final int LANDSCAPE_CACHE_SIZE = 128;
    private final SimplexNoise[] perlin = new SimplexNoise[10];
    private final CellularNoise cellular;
    private final long seed;
    private final RiverNetwork rivers;
    private final RtgTerrainLayout layout;
    private final VolcanoLandmark volcanoes;
    private final LavaCaveLandmark lavaCaves;
    private final Map<Long, TerrainBlend.Columns> chunks = new LinkedHashMap<>(LANDSCAPE_CACHE_SIZE, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, TerrainBlend.Columns> entry) {
            return size() > LANDSCAPE_CACHE_SIZE;
        }
    };

    /** Terrain density reads a column per block; stay off the shared lock while filling one chunk. */
    private final ThreadLocal<RecentChunk> recentChunk = new ThreadLocal<>();

    private record RecentChunk(long key, TerrainBlend.Columns columns) {}

    public TerrainNoise(long seed) {
        this.seed = seed;
        for (int i = 0; i < 3; i++) {
            perlin[i] = new PerlinNoise(seed + i);
        }
        cellular = new SpacedCellularNoise(seed);
        layout = new RtgTerrainLayout(seed);
        rivers = new RiverNetwork(seed, (PerlinNoise) perlin[0], layout.continents());
        volcanoes = new VolcanoLandmark(this);
        lavaCaves = new LavaCaveLandmark(this);
    }

    public long seed() {
        return seed;
    }

    public SimplexNoise simplexInstance(int index) {
        if (index < 0 || index >= perlin.length) throw new IllegalArgumentException("Invalid Perlin channel: " + index);
        if (index < 3) return perlin[index];
        synchronized (perlin) {
            if (perlin[index] == null) perlin[index] = new PerlinNoise(seed + index);
            return perlin[index];
        }
    }

    public CellularNoise cellularInstance(int index) {
        if (index != 0) throw new IllegalArgumentException("Only cellular channel 0 is used by the terrain kernel");
        return cellular;
    }

    public double getRiverSeparation() {
        return 975.0;
    }

    public RiverNetwork rivers() {
        return rivers;
    }

    public RtgTerrainLayout layout() { return layout; }

    public VolcanoLandmark volcanoes() { return volcanoes; }

    public LavaCaveLandmark lavaCaves() { return lavaCaves; }

    public TerrainBlend.Columns columns(int x, int z) {
        int chunkX = Math.floorDiv(x, 16), chunkZ = Math.floorDiv(z, 16);
        long key = (long) chunkX << 32 | chunkZ & 0xffffffffL;
        RecentChunk recent = recentChunk.get();
        if (recent != null && recent.key == key) return recent.columns;
        TerrainBlend.Columns columns = loadColumns(chunkX, chunkZ, key);
        recentChunk.set(new RecentChunk(key, columns));
        return columns;
    }

    private TerrainBlend.Columns loadColumns(int chunkX, int chunkZ, long key) {
        synchronized (chunks) {
            TerrainBlend.Columns cached = chunks.get(key);
            if (cached != null) return cached;
        }
        TerrainBlend.Columns result = TerrainBlend.build(this, layout, chunkX, chunkZ);
        synchronized (chunks) {
            TerrainBlend.Columns raced = chunks.get(key);
            if (raced != null) return raced;
            chunks.put(key, result);
        }
        return result;
    }
}
