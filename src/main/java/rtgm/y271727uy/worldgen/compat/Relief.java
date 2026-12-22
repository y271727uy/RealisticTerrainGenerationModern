package rtgm.y271727uy.worldgen.compat;

import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.terrain.TerrainBase;

/** RTGC landforms offered to biomes that have no landscape class of their own. */
public enum Relief {
    PLAINS, FOREST, HILLS, PLATEAU, MOUNTAINS, PEAKS, JUNGLE, SWAMP, DUNES, BADLANDS, ISLAND, BEACH, OCEAN, DEEP_OCEAN;

    float height(TerrainNoise world, int x, int z, float border, float river, float ocean) {
        return switch (this) {
            case PLAINS -> TerrainBase.terrainGrasslandHills(x, z, world, river, 90f, 180f, 13f, 100f, 38f, 260f, 71f);
            case FOREST -> TerrainBase.terrainHighland(x, z, world, river, 0f, 140f, 68f, 200f);
            case HILLS -> TerrainBase.terrainHilly(x, z, world, river, 230f, 120f, 0f, 260f, 68f);
            case PLATEAU -> TerrainBase.terrainGrasslandMountains(x, z, world, river);
            case MOUNTAINS -> TerrainBase.terrainMountainRiver(x, z, world, river);
            case PEAKS -> TerrainBase.terrainMountain(x, z, world, river);
            case JUNGLE -> TerrainBase.terrainSwampMountain(x, z, world, river, 135f, 300f);
            case SWAMP -> TerrainBase.terrainMarsh(x, z, world, 62f, river);
            case DUNES -> TerrainBase.terrainDunes(x, z, world, river);
            case BADLANDS -> TerrainBase.terrainMesa(x, z, world, border, river);
            case ISLAND -> TerrainBase.terrainIslandTropical(x, z, world, border);
            case BEACH -> TerrainBase.terrainCoastDunes(x, z, world, river, ocean);
            case OCEAN -> TerrainBase.terrainOcean(x, z, world, true);
            case DEEP_OCEAN -> TerrainBase.terrainOcean(x, z, world, false);
        };
    }

    boolean sea() { return this == OCEAN || this == DEEP_OCEAN; }
    boolean steep() { return this == MOUNTAINS || this == PEAKS; }
}
